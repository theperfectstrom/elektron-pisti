package com.elektron.pisti

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val MenuYellow = Color(0xFFFFD600)
private val MenuDark = Color(0xFF111111)
private val MENU_BUTTON_HEIGHT = 72.dp
private val MENU_TEXT = 26.sp
private val BODY_TEXT = 20.sp

/** Açılış ekranı: büyük, alt alta düğmeler. Geri tuşu burada uygulamayı kapatır. */
@Composable
fun HomeScreen(
    state: GameState,
    background: Color,
    canContinue: Boolean,
    onContinue: () -> Unit,
    onNewGame: () -> Unit,
    onSettings: () -> Unit,
    onStats: () -> Unit,
    onAbout: () -> Unit,
) {
    // Sığarsa ortalı durur; küçük ekranda kaydırılır (düğmeler büyük, taşmasın).
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                // Kaydırmadan sonra: içerik en az ekran boyu olsun ki ortalama çalışsın.
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        ) {
            HomeContent(state, canContinue, onContinue, onNewGame, onSettings, onStats, onAbout)
        }
    }
}

@Composable
private fun HomeContent(
    state: GameState,
    canContinue: Boolean,
    onContinue: () -> Unit,
    onNewGame: () -> Unit,
    onSettings: () -> Unit,
    onStats: () -> Unit,
    onAbout: () -> Unit,
) {
    Text("PİŞTİ", color = MenuYellow, fontSize = 72.sp, fontWeight = FontWeight.Black)
    Text("Pişti kart oyunu", color = Color.White, fontSize = BODY_TEXT)
    Spacer(modifier = Modifier.height(16.dp))
    if (canContinue) {
        MenuButton("Devam et", primary = true, onClick = onContinue)
        Text(
            text = "Süren oyun: Sen ${state.scores[HUMAN_SEAT]} – ${state.botName} ${state.scores[BOT_SEAT]}",
            color = Color.White,
            fontSize = BODY_TEXT,
        )
    }
    MenuButton("Yeni oyun", primary = !canContinue, onClick = onNewGame)
    MenuButton("İstatistikler", primary = false, onClick = onStats)
    MenuButton("Ayarlar", primary = false, onClick = onSettings)
    MenuButton("Hakkında", primary = false, onClick = onAbout)
}

@Composable
private fun MenuButton(text: String, primary: Boolean, onClick: () -> Unit) {
    val modifier = Modifier.fillMaxWidth().heightIn(min = MENU_BUTTON_HEIGHT)
    if (primary) {
        Button(
            onClick = onClick,
            colors = ButtonDefaults.buttonColors(containerColor = MenuYellow, contentColor = MenuDark),
            modifier = modifier,
        ) {
            Text(text, fontSize = MENU_TEXT, fontWeight = FontWeight.Bold)
        }
    } else {
        OutlinedButton(onClick = onClick, border = BorderStroke(2.dp, Color.White), modifier = modifier) {
            Text(text, fontSize = MENU_TEXT, color = Color.White)
        }
    }
}

/** Uygulama hakkında bilgi ve kısa oyun kuralları. */
@Composable
fun AboutScreen(versionName: String, background: Color, onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("PİŞTİ", color = MenuYellow, fontSize = 48.sp, fontWeight = FontWeight.Black)
        Text("Sürüm $versionName", color = Color.White, fontSize = BODY_TEXT)
        Text(
            text = "Türk usulü Pişti, bilgisayara karşı. Oynamak için internet gerekmez, reklam yoktur, hiçbir veri toplanmaz. İnternet yalnızca yeni sürüm kontrolü için kullanılır.",
            color = Color.White,
            fontSize = BODY_TEXT,
        )
        Text("Nasıl oynanır?", color = MenuYellow, fontSize = MENU_TEXT, fontWeight = FontWeight.Bold)
        RULES.forEach { rule ->
            Text("• $rule", color = Color.White, fontSize = BODY_TEXT, textAlign = TextAlign.Start)
        }
        Text("Görseller ve sesler", color = MenuYellow, fontSize = MENU_TEXT, fontWeight = FontWeight.Bold)
        CREDITS.forEach { credit ->
            Text("• $credit", color = Color.White, fontSize = BODY_TEXT, textAlign = TextAlign.Start)
        }
        Spacer(modifier = Modifier.height(8.dp))
        MenuButton("Tamam", primary = true, onClick = onBack)
    }
}

/** Açık lisanslı kaynaklar; LGPL kart arkaları/yüzleri için kaynak ve lisans burada belirtilir. */
private val CREDITS = listOf(
    "Dört renk kartlar: heratexx, \"Classic 4 color poker deck\" (CC0) – opengameart.org",
    "Klasik kartlar: Byron Knoll, \"Vector Playing Cards\" (kamu malı) – github.com/notpeter/Vector-Playing-Cards",
    "Fransız kartlar ve kart arkaları: David Bellot, \"SVG-cards\" (LGPL-2.1) – github.com/htdebeer/SVG-cards",
    "Sesler: Kenney, Casino Audio, Interface Sounds, Music Jingles (CC0) – kenney.nl",
    "\"Hahay pişti!\" ve oyun sonu sesleri: oyun için hazırlanmış erkek ve kadın kayıtları",
)
