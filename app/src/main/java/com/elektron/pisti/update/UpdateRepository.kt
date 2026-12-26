package com.elektron.pisti.update

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** Sürüm bilgisini okur, APK'yı indirir ve doğrular; ağ ve disk işi IO iş parçacığında yapılır. */
class UpdateRepository(private val context: Context) {
    private val directory = File(context.filesDir, UPDATE_DIR)

    suspend fun fetch(): UpdateOffer? = withContext(Dispatchers.IO) {
        val connection = open(UpdatePolicy.MANIFEST_URL)
        try {
            check(connection.responseCode == HttpURLConnection.HTTP_OK) { "Güncelleme sunucusuna ulaşılamadı" }
            val bytes = connection.inputStream.use { readLimited(it, UpdatePolicy.MAX_MANIFEST_BYTES) }
            parse(String(bytes, Charsets.UTF_8))
        } finally {
            connection.disconnect()
        }
    }

    private fun parse(text: String): UpdateOffer? {
        val json = JSONObject(text)
        require(json.getInt("schemaVersion") == 1) { "Sürüm bilgisi biçimi desteklenmiyor" }
        require(json.getString("packageName") == context.packageName) { "Sürüm bilgisi başka uygulamaya ait" }
        val artifactsJson = json.getJSONArray("artifacts")
        val artifacts = (0 until artifactsJson.length()).map { index ->
            val item = artifactsJson.getJSONObject(index)
            UpdateArtifact(
                url = item.getString("url"),
                sha256 = item.getString("sha256"),
                sizeBytes = item.getLong("sizeBytes"),
                certificateSha256 = item.getString("signingCertificateSha256"),
            )
        }
        val notesJson = json.getJSONArray("notes")
        val release = UpdateRelease(
            versionCode = json.getInt("versionCode"),
            versionName = json.getString("versionName"),
            minVersionCode = json.getInt("minVersionCode"),
            notes = (0 until notesJson.length()).map { notesJson.getString(it) },
            artifacts = artifacts,
        )
        return UpdatePolicy.offer(json.getBoolean("enabled"), release, installedCode(), installedSignatures())
    }

    /** İndirir; önceden indirilmiş ve doğrulanmış dosya varsa yeniden indirmez. */
    suspend fun download(offer: UpdateOffer, onProgress: (Int) -> Unit): File = withContext(Dispatchers.IO) {
        directory.mkdirs()
        val target = File(directory, "update-${offer.release.versionCode}-${offer.artifact.sha256.take(SHORT_HASH).lowercase()}.apk")
        if (target.isFile && runCatching { validate(target, offer) }.isSuccess) {
            onProgress(FULL_PERCENT)
            return@withContext target
        }
        val part = File(directory, target.name.removeSuffix(".apk") + "-download.apk")
        val connection = open(offer.artifact.url)
        try {
            check(connection.responseCode == HttpURLConnection.HTTP_OK) { "Güncelleme indirilemedi (HTTP ${connection.responseCode})" }
            copyWithProgress(connection, part, offer.artifact.sizeBytes, onProgress)
            validate(part, offer)
            check(!target.exists() || target.delete()) { "Önceki indirme kaldırılamadı" }
            check(part.renameTo(target)) { "İndirme kaydedilemedi" }
            target
        } finally {
            connection.disconnect()
            if (part.exists()) part.delete()
        }
    }

    private suspend fun copyWithProgress(connection: HttpURLConnection, part: File, size: Long, onProgress: (Int) -> Unit) {
        val declared = connection.contentLength.toLong()
        check(declared < 0 || declared == size) { "Dosya boyutu eşleşmiyor" }
        var total = 0L
        var percent = -1
        connection.inputStream.use { input ->
            part.outputStream().use { output ->
                val buffer = ByteArray(BUFFER_BYTES)
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val read = input.read(buffer)
                    if (read < 0) break
                    total += read
                    check(total <= size && total <= UpdatePolicy.MAX_APK_BYTES) { "Dosya boyutu sınırı aşıldı" }
                    output.write(buffer, 0, read)
                    val next = (total * FULL_PERCENT / size).toInt()
                    if (next != percent) {
                        percent = next
                        onProgress(next)
                    }
                }
            }
        }
        check(total == size) { "İndirme eksik kaldı" }
    }

    /** Özet, paket adı, sürüm ve imza eşleşmezse kurulum başlatılmaz. */
    fun validate(file: File, offer: UpdateOffer) {
        check(file.length() == offer.artifact.sizeBytes) { "İndirme geçersiz" }
        check(sha256(file).equals(offer.artifact.sha256, ignoreCase = true)) { "Dosya doğrulanamadı; kurulum başlatılmadı" }
        val archive = context.packageManager.getPackageArchiveInfo(file.absolutePath, signatureFlags())
            ?: error("APK okunamadı")
        val allowed = UpdatePolicy.archiveAllowed(
            packageName = archive.packageName,
            expectedPackage = context.packageName,
            archiveCode = versionCodeOf(archive),
            offerCode = offer.release.versionCode,
            installedCode = installedCode(),
            archiveSignatures = signaturesOf(archive),
            installedSignatures = installedSignatures(),
            manifestCertificate = offer.artifact.certificateSha256,
        )
        check(allowed) { "Uygulama sürümü veya imzası eşleşmiyor" }
        check(archive.versionName == offer.release.versionName) { "Sürüm adı eşleşmiyor" }
    }

    /** Android 8+ uygulama başına kurulum izni ister; öncesinde (Android 5 tablet) sistem kendisi sorar. */
    fun canInstall(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O || context.packageManager.canRequestPackageInstalls()

    // Yalnızca canInstall() false iken çağrılır; bu da yalnız Android 8+'ta olur.
    @SuppressLint("InlinedApi")
    fun permissionIntent(): Intent =
        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))

    /**
     * Android 7+ dosyayı FileProvider ile paylaşır. Öncesinde kurulum ekranı content:// okuyamaz;
     * dosya uygulamanın harici klasörüne kopyalanıp file:// ile açılır.
     */
    fun installIntent(file: File): Intent {
        val intent = Intent(Intent.ACTION_VIEW)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", file)
            intent.setDataAndType(uri, APK_MIME)
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } else {
            val shared = File(context.getExternalFilesDir(null) ?: error("Paylaşılan klasör yok"), file.name)
            file.copyTo(shared, overwrite = true)
            intent.setDataAndType(Uri.fromFile(shared), APK_MIME)
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return intent
    }

    /** Kurulu sürümden eski ya da bir haftadan eski indirmeleri siler. */
    suspend fun cleanup() = withContext(Dispatchers.IO) {
        val installed = installedCode()
        val folders = listOfNotNull(directory, context.getExternalFilesDir(null))
        folders.flatMap { it.listFiles().orEmpty().toList() }.filter { it.isFile }.forEach { file ->
            val match = UPDATE_FILE.matchEntire(file.name) ?: return@forEach
            val obsolete = (match.groupValues[1].toIntOrNull() ?: 0) <= installed
            if (obsolete || System.currentTimeMillis() - file.lastModified() > WEEK_MS) file.delete()
        }
    }

    private fun open(url: String): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = false
            setRequestProperty("Cache-Control", "no-cache")
        }

    private fun readLimited(input: java.io.InputStream, limit: Int): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(BUFFER_SMALL)
        while (output.size() <= limit) {
            val read = input.read(buffer, 0, minOf(buffer.size, limit + 1 - output.size()))
            if (read < 0) break
            output.write(buffer, 0, read)
        }
        check(output.size() <= limit) { "Sürüm bilgisi çok büyük" }
        return output.toByteArray()
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(BUFFER_BYTES)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return hex(digest.digest())
    }

    @Suppress("DEPRECATION")
    private fun signatureFlags(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES

    private fun installedInfo(): PackageInfo = context.packageManager.getPackageInfo(context.packageName, signatureFlags())

    private fun installedSignatures(): Set<String> = signaturesOf(installedInfo())

    private fun installedCode(): Int = versionCodeOf(installedInfo()).toInt()

    @Suppress("DEPRECATION")
    private fun versionCodeOf(info: PackageInfo): Long =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode else info.versionCode.toLong()

    @Suppress("DEPRECATION")
    private fun signaturesOf(info: PackageInfo): Set<String> {
        val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.signingInfo?.apkContentsSigners else info.signatures
        return signatures.orEmpty().map { hex(MessageDigest.getInstance("SHA-256").digest(it.toByteArray())) }.toSet()
    }

    private fun hex(bytes: ByteArray): String = bytes.joinToString("") { "%02x".format(it) }

    private companion object {
        const val UPDATE_DIR = "app_updates"
        const val APK_MIME = "application/vnd.android.package-archive"
        const val SHORT_HASH = 12
        const val FULL_PERCENT = 100
        const val BUFFER_BYTES = 64 * 1024
        const val BUFFER_SMALL = 4096
        const val CONNECT_TIMEOUT_MS = 3000
        const val READ_TIMEOUT_MS = 6000
        const val WEEK_MS = 7L * 24 * 60 * 60 * 1000
        val UPDATE_FILE = Regex("update-([0-9]+)-[a-f0-9]{12}(-download)?\\.apk")
    }
}
