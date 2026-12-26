package com.elektron.pisti.update

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val TITLE_SIZE = 22.sp
private val BODY_SIZE = 18.sp
private val ButtonYellow = Color(0xFFFFD600)
private val ButtonText = Color(0xFF111111)
private val NOTES_MAX_HEIGHT = 220.dp
private const val PERCENT = 100f

/** Yeni sürüm penceresi: notlar, indirme ilerlemesi, kurulum; isteğe bağlı sürümde "Daha sonra". */
@Composable
fun UpdateDialog(ui: UpdateUi, onDownload: () -> Unit, onInstall: () -> Unit, onDismiss: () -> Unit) {
    val required = ui.offer.required
    AlertDialog(
        onDismissRequest = { if (!required) onDismiss() },
        title = { Text("Yeni sürüm: ${ui.offer.release.versionName}", fontSize = TITLE_SIZE, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(
                    modifier = Modifier.heightIn(max = NOTES_MAX_HEIGHT).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ui.offer.release.notes.forEach { Text("• $it", fontSize = BODY_SIZE) }
                }
                PhaseText(ui)
            }
        },
        confirmButton = {
            val (label, action) = when (ui.phase) {
                UpdatePhase.OFFER, UpdatePhase.ERROR -> "Güncelle" to onDownload
                UpdatePhase.READY -> (if (ui.needsPermission) "Kurulum izni ver" else "Kur") to onInstall
                UpdatePhase.DOWNLOADING, UpdatePhase.INSTALLING -> null to {}
            }
            if (label != null) {
                Button(
                    onClick = action,
                    colors = ButtonDefaults.buttonColors(containerColor = ButtonYellow, contentColor = ButtonText),
                ) {
                    Text(label, fontSize = BODY_SIZE, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            if (!required) {
                TextButton(onClick = onDismiss) { Text("Daha sonra", fontSize = BODY_SIZE) }
            }
        },
    )
}

@Composable
private fun PhaseText(ui: UpdateUi) {
    when (ui.phase) {
        UpdatePhase.DOWNLOADING -> {
            Text("İndiriliyor: %${ui.progress}", fontSize = BODY_SIZE)
            LinearProgressIndicator(progress = { ui.progress / PERCENT })
        }
        UpdatePhase.READY -> Text(
            text = if (ui.needsPermission) "Kurmak için bu uygulamaya yükleme izni verin, sonra geri dönün." else "İndirildi. Kurulum ekranında onaylayın; oyununuz silinmez.",
            fontSize = BODY_SIZE,
        )
        UpdatePhase.INSTALLING -> Text("Kurulum ekranı açılıyor…", fontSize = BODY_SIZE)
        UpdatePhase.ERROR -> Text(ui.error ?: "Bir sorun oluştu", color = Color(0xFFFF8A80), fontSize = BODY_SIZE)
        UpdatePhase.OFFER -> if (ui.offer.required) Text("Bu güncelleme zorunludur.", fontSize = BODY_SIZE)
    }
}
