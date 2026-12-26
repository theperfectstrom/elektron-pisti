package com.elektron.pisti

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val StatsYellow = Color(0xFFFFD600)
private val StatsDark = Color(0xFF111111)
private val SectionBackground = Color(0x99000000)
private val LossColor = Color(0xFFE57373)
private val DrawColor = Color(0xFF9E9E9E)
private val TITLE_SIZE = 30.sp
private val SECTION_SIZE = 24.sp
private val ROW_SIZE = 20.sp
private val HINT_SIZE = 17.sp
private val BAR_HEIGHT = 18.dp
private val BUTTON_HEIGHT = 64.dp

/** Ana menüden açılan istatistik ekranı; "Sıfırla" onay ister. */
@Composable
fun StatsScreen(stats: Stats, background: Color, onReset: () -> Unit, onBack: () -> Unit) {
    var confirmReset by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("İstatistikler", color = Color.White, fontSize = TITLE_SIZE, fontWeight = FontWeight.Bold)
        GamesSection(stats)
        DifficultySection(stats)
        RoundsSection(stats)
        HighlightsSection(stats)
        Button(
            onClick = onBack,
            colors = ButtonDefaults.buttonColors(containerColor = StatsYellow, contentColor = StatsDark),
            modifier = Modifier.fillMaxWidth().heightIn(min = BUTTON_HEIGHT),
        ) {
            Text("Tamam", fontSize = SECTION_SIZE, fontWeight = FontWeight.Bold)
        }
        OutlinedButton(
            onClick = { confirmReset = true },
            modifier = Modifier.fillMaxWidth().heightIn(min = BUTTON_HEIGHT),
        ) {
            Text("İstatistikleri sıfırla", fontSize = ROW_SIZE, color = Color.White)
        }
    }
    if (confirmReset) {
        ResetDialog(
            onConfirm = {
                confirmReset = false
                onReset()
            },
            onCancel = { confirmReset = false },
        )
    }
}

@Composable
private fun GamesSection(stats: Stats) {
    StatsSection("Oyunlar") {
        WinBar(won = stats.gamesWon, lost = stats.gamesLost)
        StatRow("Bitirilen oyun", stats.gamesPlayed.toString())
        StatRow("Kazandın", stats.gamesWon.toString())
        StatRow("Kaybettin", stats.gamesLost.toString())
        StatRow("Kazanma oranı", percentText(stats.gamesWon, stats.gamesPlayed))
        StatRow("Şu anki galibiyet serisi", stats.currentStreak.toString())
        StatRow("En uzun galibiyet serisi", stats.bestStreak.toString())
        StatRow("Bir oyunda en yüksek puan", stats.bestGameScore.toString())
        StatRow("Yarıda bırakılan", stats.gamesAbandoned.toString())
    }
}

@Composable
private fun DifficultySection(stats: Stats) {
    StatsSection("Zorluğa göre oyunlar", hint = "Kazandın – kaybettin (kazanma oranı)") {
        Difficulty.entries.forEach { difficulty ->
            val won = stats.wonByDifficulty[difficulty.ordinal]
            val lost = stats.lostByDifficulty[difficulty.ordinal]
            val value = if (won + lost == 0) "–" else "$won – $lost (${percentText(won, won + lost)})"
            StatRow(difficulty.label, value)
        }
    }
}

@Composable
private fun RoundsSection(stats: Stats) {
    StatsSection("Eller") {
        WinBar(won = stats.roundsWon, lost = stats.roundsLost, drawn = stats.roundsDrawn)
        StatRow("Oynanan el", stats.roundsPlayed.toString())
        StatRow("Kazandın", stats.roundsWon.toString())
        StatRow("Kaybettin", stats.roundsLost.toString())
        StatRow("Berabere", stats.roundsDrawn.toString())
        StatRow("Kazanma oranı", percentText(stats.roundsWon, stats.roundsPlayed))
        StatRow("Ortalama el puanı", average(stats.roundPointsTotal, stats.roundsPlayed)?.toString() ?: "–")
        StatRow("Bir elde en yüksek puan", stats.bestRoundScore.toString())
        StatRow("Kart çoğunluğunu aldın", stats.mostCardsRounds.toString())
        StatRow("Karo 10'u aldın", stats.diamondTens.toString())
        StatRow("Sinek 2'yi aldın", stats.clubTwos.toString())
    }
}

@Composable
private fun HighlightsSection(stats: Stats) {
    StatsSection("Piştiler") {
        StatRow("Yaptığın pişti", stats.pistis.toString())
        StatRow("Bunların vale piştisi (20)", stats.jackPistis.toString())
        StatRow("Rakibin piştisi", stats.botPistis.toString())
        StatRow("Bir elde en çok pişti", stats.bestPistisInRound.toString())
        StatRow("Tek seferde en büyük yığın", "${stats.biggestCapture} kart")
    }
}

private fun percentText(part: Int, total: Int): String = percent(part, total)?.let { "%$it" } ?: "–"

@Composable
private fun StatsSection(title: String, hint: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SectionBackground)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(title, color = StatsYellow, fontSize = SECTION_SIZE, fontWeight = FontWeight.Bold)
        if (hint != null) Text(hint, color = Color.White, fontSize = HINT_SIZE)
        content()
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Color.White, fontSize = ROW_SIZE, modifier = Modifier.weight(1f))
        Text(value, color = Color.White, fontSize = ROW_SIZE, fontWeight = FontWeight.Bold)
    }
}

/** Kazanılan (sarı), berabere (gri), kaybedilen (kırmızı) oranını gösteren çubuk; hiç sonuç yoksa çizilmez. */
@Composable
private fun WinBar(won: Int, lost: Int, drawn: Int = 0) {
    if (won + lost + drawn == 0) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(BAR_HEIGHT)
            .clip(RoundedCornerShape(BAR_HEIGHT / 2)),
    ) {
        BarPart(won, StatsYellow)
        BarPart(drawn, DrawColor)
        BarPart(lost, LossColor)
    }
}

@Composable
private fun RowScope.BarPart(count: Int, color: Color) {
    if (count == 0) return
    Box(modifier = Modifier.weight(count.toFloat()).fillMaxHeight().background(color))
}

@Composable
private fun ResetDialog(onConfirm: () -> Unit, onCancel: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text("İstatistikler silinsin mi?", fontSize = SECTION_SIZE) },
        text = { Text("Bütün sayılar sıfırlanır; geri alınamaz.", fontSize = ROW_SIZE) },
        confirmButton = {
            TextButton(onClick = onCancel) { Text("Vazgeç", fontSize = ROW_SIZE) }
        },
        dismissButton = {
            TextButton(onClick = onConfirm) { Text("Sıfırla", fontSize = ROW_SIZE, color = LossColor) }
        },
    )
}
