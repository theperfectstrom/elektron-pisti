package com.elektron.pisti.update

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

enum class UpdatePhase { OFFER, DOWNLOADING, READY, INSTALLING, ERROR }

data class UpdateUi(
    val offer: UpdateOffer,
    val phase: UpdatePhase = UpdatePhase.OFFER,
    val progress: Int = 0,
    val error: String? = null,
    val needsPermission: Boolean = false,
)

/**
 * Açılışta (ve uygulamaya her dönüşte) sürüm bilgisini okur; yeni sürüm varsa pencere gösterilir.
 * İnternet yoksa sessizce vazgeçer: oyun çevrimdışı oynanmaya devam eder.
 */
class UpdateViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = UpdateRepository(application)
    private val _ui = MutableStateFlow<UpdateUi?>(null)
    val ui: StateFlow<UpdateUi?> = _ui.asStateFlow()
    private var checking = false
    private var dismissedCode = -1
    private var file: File? = null
    private var downloadJob: Job? = null

    init {
        viewModelScope.launch { runCatching { repository.cleanup() } }
    }

    fun onResume() {
        val current = _ui.value
        if (current?.phase == UpdatePhase.INSTALLING || current?.phase == UpdatePhase.READY) {
            // Kurulum ekranından ya da izin ayarından dönüldü: izin durumu yeniden okunur.
            _ui.value = current.copy(phase = UpdatePhase.READY, needsPermission = !repository.canInstall())
        }
        refresh()
    }

    private fun refresh() {
        val phase = _ui.value?.phase
        if (checking || phase == UpdatePhase.DOWNLOADING || phase == UpdatePhase.INSTALLING || phase == UpdatePhase.READY) return
        checking = true
        viewModelScope.launch {
            try {
                val offer = repository.fetch()
                _ui.value = when {
                    offer == null -> null
                    !offer.required && offer.release.versionCode == dismissedCode -> null
                    else -> UpdateUi(offer)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Ağ yok ya da sunucu hatası: oyun etkilenmesin, pencere gösterilmez; neden günlüğe yazılır.
                Log.w(TAG, "Güncelleme kontrolü başarısız", e)
                _ui.value = null
            } finally {
                checking = false
            }
        }
    }

    fun dismiss() {
        val current = _ui.value ?: return
        if (current.offer.required) return
        dismissedCode = current.offer.release.versionCode
        downloadJob?.cancel()
        downloadJob = null
        file = null
        _ui.value = null
    }

    fun download() {
        val offer = _ui.value?.offer ?: return
        if (downloadJob?.isActive == true) return
        _ui.value = UpdateUi(offer, UpdatePhase.DOWNLOADING)
        downloadJob = viewModelScope.launch {
            try {
                val result = withTimeout(DOWNLOAD_TIMEOUT_MS) {
                    repository.download(offer) { progress ->
                        viewModelScope.launch { _ui.value = UpdateUi(offer, UpdatePhase.DOWNLOADING, progress) }
                    }
                }
                file = result
                _ui.value = UpdateUi(offer, UpdatePhase.READY, FULL_PERCENT, needsPermission = !repository.canInstall())
            } catch (e: TimeoutCancellationException) {
                _ui.value = UpdateUi(offer, UpdatePhase.ERROR, error = "İndirme zaman aşımına uğradı; tekrar deneyin")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _ui.value = UpdateUi(offer, UpdatePhase.ERROR, error = e.message ?: "Güncelleme indirilemedi")
            }
        }
    }

    fun install(context: Context) {
        val current = _ui.value ?: return
        val ready = file ?: return
        if (current.phase != UpdatePhase.READY) return
        if (!repository.canInstall()) {
            openPermissionSettings(context, current)
            return
        }
        _ui.value = current.copy(phase = UpdatePhase.INSTALLING)
        viewModelScope.launch {
            try {
                val intent = withContext(Dispatchers.IO) {
                    repository.validate(ready, current.offer)
                    repository.installIntent(ready)
                }
                context.startActivity(intent)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _ui.value = current.copy(phase = UpdatePhase.ERROR, error = e.message ?: "Kurulum başlatılamadı")
            }
        }
    }

    private fun openPermissionSettings(context: Context, current: UpdateUi) {
        try {
            context.startActivity(repository.permissionIntent())
        } catch (e: Exception) {
            _ui.value = current.copy(phase = UpdatePhase.ERROR, error = "Kurulum izni ayarları açılamadı")
        }
    }

    private companion object {
        const val TAG = "Guncelleme"
        const val DOWNLOAD_TIMEOUT_MS = 120_000L
        const val FULL_PERCENT = 100
    }
}
