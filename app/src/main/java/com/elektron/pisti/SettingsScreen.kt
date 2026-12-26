package com.elektron.pisti

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val SectionBackground = Color(0x99000000)
private val Selected = Color(0xFFFFD600)
private val SelectedText = Color(0xFF111111)
private val OPTION_MIN_HEIGHT = 56.dp
// Üç seçenek dar ekranda yan yana sığsın diye varsayılan 24 dp yerine.
private val OPTION_PADDING = PaddingValues(horizontal = 4.dp)
private val TITLE_SIZE = 26.sp
private val LABEL_SIZE = 22.sp
private const val OPTION_MAX_LINES = 2
private val HINT_SIZE = 17.sp

@Composable
fun SettingsScreen(
    settings: GameSettings,
    onChange: (GameSettings) -> Unit,
    onNewGame: () -> Unit,
    onClose: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            // Seçilen masa rengi burada da görünür: değişiklik anında fark edilsin.
            .background(Color(settings.tableTheme.argb))
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Ayarlar", color = Color.White, fontSize = TITLE_SIZE, fontWeight = FontWeight.Bold)

        Section("Zorluk", hint = settings.difficulty.hint) {
            Choices(Difficulty.entries, settings.difficulty, { it.label }) {
                onChange(settings.copy(difficulty = it))
            }
        }
        Section("Rakip hızı", hint = "Rakibin kart atma ve eli toplama hızı") {
            Choices(BotSpeed.entries, settings.speed, { it.label }) {
                onChange(settings.copy(speed = it))
            }
        }
        Section("Oyun uzunluğu", hint = "Oyunun kaç puana kadar süreceği; yeni oyunda geçerli olur") {
            Choices(GameLength.entries, settings.length, { it.label }) {
                onChange(settings.copy(length = it))
            }
        }
        Section("El düzeni", hint = "Yelpaze: kartlar gerçek eldeki gibi üst üste. Sıralı: her kart tam görünür") {
            Choices(HandLayout.entries, settings.handLayout, { it.label }) {
                onChange(settings.copy(handLayout = it))
            }
        }
        Section("Elindeki kartlar", hint = "Kartların boyu; sıralı düzende büyük iki sıraya dizilir") {
            Choices(CardSize.entries, settings.cardSize, { it.label }) {
                onChange(settings.copy(cardSize = it))
            }
        }
        Section("Yerdeki kartlar", hint = "Yerdeki yığının ve destenin büyüklüğü") {
            Choices(TableCardSize.entries, settings.tableCardSize, { it.label }) {
                onChange(settings.copy(tableCardSize = it))
            }
        }
        Section("Kart yazısı", hint = "Kartlardaki harf, rakam ve simgelerin büyüklüğü") {
            Choices(CardTextSize.entries, settings.cardTextSize, { it.label }) {
                onChange(settings.copy(cardTextSize = it))
            }
        }
        Section("Kart renkleri", hint = "Dört renkte karo mavi, sinek yeşil olur; renkler birbirine karışmaz") {
            Choices(listOf(true, false), settings.fourColorDeck, { if (it) "Dört renk" else "Klasik" }) {
                onChange(settings.copy(fourColorDeck = it))
            }
        }
        Section("Masa rengi", hint = "Oyun masasının, menünün ve ayarların zemini") {
            Choices(TableTheme.entries, settings.tableTheme, { it.label }) {
                onChange(settings.copy(tableTheme = it))
            }
        }
        Section("Kart yüzü", hint = "Büyük: sol üstte kocaman değer ve simge, en kolay okunan. Dört renk, Klasik, Fransız: gerçek iskambil çizimleri") {
            ImageChoices(
                options = CardFaceStyle.entries,
                selected = settings.cardFace,
                label = { it.label },
                onSelect = { onChange(settings.copy(cardFace = it)) },
            ) { style, modifier ->
                val look = CardLook(settings.fourColorDeck, style, settings.cardBack, settings.cornerSize)
                CardFace(Card(Suit.HEARTS, RANK_KING), look, modifier)
            }
        }
        Section("Köşedeki rakamlar", hint = "Kartların köşesindeki değer ve simgenin boyu; büyüdükçe ortadaki simgeler küçülür (Klasik, Dört renk, Fransız)") {
            Choices(CornerSize.entries, settings.cornerSize, { it.label }) {
                onChange(settings.copy(cornerSize = it))
            }
        }
        Section("Kart arkası", hint = "Rakibin kartlarının ve destenin deseni") {
            ImageChoices(
                options = CardBack.entries,
                selected = settings.cardBack,
                label = { it.label },
                onSelect = { onChange(settings.copy(cardBack = it)) },
            ) { back, modifier ->
                CardBackView(back, modifier)
            }
        }
        Section("Mesajların ekranda kalma süresi", hint = "Pişti duyurusunun görünme süresi: ${settings.messageSeconds} sn") {
            Slider(
                value = settings.messageSeconds.toFloat(),
                onValueChange = { onChange(settings.copy(messageSeconds = it.roundToInt())) },
                valueRange = MIN_MESSAGE_SECONDS.toFloat()..MAX_MESSAGE_SECONDS.toFloat(),
                steps = MAX_MESSAGE_SECONDS - MIN_MESSAGE_SECONDS - 1,
                colors = SliderDefaults.colors(thumbColor = Selected, activeTrackColor = Selected),
            )
        }
        Section("Rakibin aldığı kapalı kartlar", hint = "İlk alımda rakibin aldığı kapalı kartlar da gösterilsin mi") {
            Choices(listOf(true, false), settings.showOpponentRevealed, { if (it) "Göster" else "Gösterme" }) {
                onChange(settings.copy(showOpponentRevealed = it))
            }
        }
        Section("Skoru masada göster", hint = "Kapalıyken skor menüde gösterilir") {
            Choices(listOf(true, false), settings.showScoreOnTable, { if (it) "Açık" else "Kapalı" }) {
                onChange(settings.copy(showScoreOnTable = it))
            }
        }
        Section("Kart animasyonları", hint = "Kart atma, yığını toplama ve dağıtma hareketleri") {
            Choices(listOf(true, false), settings.animationsOn, { if (it) "Açık" else "Kapalı" }) {
                onChange(settings.copy(animationsOn = it))
            }
        }
        Section("Ses", hint = "Kart, dağıtım, sıra ve müzik sesleri; sesli tepkiler bundan ayrı açılıp kapanır") {
            Choices(listOf(true, false), settings.soundOn, { if (it) "Açık" else "Kapalı" }) {
                onChange(settings.copy(soundOn = it))
            }
        }
        Section("Sesli tepkiler", hint = "Pişti yapılınca \"Hahay pişti!\", oyun bitince kazananın sesi; kadın rakipte kadın sesiyle. Kapalıyken zil ve müzik") {
            Choices(listOf(true, false), settings.pistiVoiceOn, { if (it) "Açık" else "Kapalı" }) {
                onChange(settings.copy(pistiVoiceOn = it))
            }
        }
        Section("Titreşim", hint = "Sıra sana gelince telefon kısa bir süre titrer") {
            Choices(listOf(true, false), settings.vibrationOn, { if (it) "Açık" else "Kapalı" }) {
                onChange(settings.copy(vibrationOn = it))
            }
        }

        OutlinedButton(
            onClick = onNewGame,
            modifier = Modifier.fillMaxWidth().heightIn(min = OPTION_MIN_HEIGHT),
        ) {
            Text("Yeni oyun başlat", color = Color.White, fontSize = LABEL_SIZE)
        }
        Button(
            onClick = onClose,
            colors = ButtonDefaults.buttonColors(containerColor = Selected, contentColor = SelectedText),
            modifier = Modifier.fillMaxWidth().heightIn(min = OPTION_MIN_HEIGHT),
        ) {
            Text("Tamam", fontSize = LABEL_SIZE, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun Section(title: String, hint: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(SectionBackground, RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(title, color = Color.White, fontSize = LABEL_SIZE, fontWeight = FontWeight.Bold)
        content()
        Text(hint, color = Color(0xFFE0E0E0), fontSize = HINT_SIZE)
    }
}

/** Seçili olan sarı dolu, diğerleri çerçeveli; seçim tek dokunuşla değişir. */
@Composable
private fun <T> Choices(options: List<T>, selected: T, label: (T) -> String, onSelect: (T) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            val modifier = Modifier.weight(1f).heightIn(min = OPTION_MIN_HEIGHT)
            if (isSelected) {
                Button(
                    onClick = { onSelect(option) },
                    colors = ButtonDefaults.buttonColors(containerColor = Selected, contentColor = SelectedText),
                    contentPadding = OPTION_PADDING,
                    modifier = modifier,
                ) {
                    OptionText("✓ ${label(option)}", bold = true)
                }
            } else {
                OutlinedButton(onClick = { onSelect(option) }, contentPadding = OPTION_PADDING, modifier = modifier) {
                    OptionText(label(option), bold = false)
                }
            }
        }
    }
}

@Composable
private fun OptionText(text: String, bold: Boolean) {
    Text(
        text = text,
        fontSize = LABEL_SIZE,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        color = if (bold) SelectedText else Color.White,
        textAlign = TextAlign.Center,
        // "✓ Çok büyük" gibi uzun adlar dar düğmede kesilmesin, iki satıra insin.
        maxLines = OPTION_MAX_LINES,
        lineHeight = LABEL_SIZE,
    )
}

private val PREVIEW_WIDTH = 64.dp
private const val IMAGE_CHOICES_PER_ROW = 4

/** Görselli seçim: her seçenek küçük bir kart olarak çizilir, seçili olan sarı çerçeve alır. */
@Composable
private fun <T> ImageChoices(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    preview: @Composable (T, Modifier) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.chunked(IMAGE_CHOICES_PER_ROW).forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { option ->
                    val isSelected = option == selected
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .border(if (isSelected) 3.dp else 0.dp, if (isSelected) Selected else Color.Transparent, RoundedCornerShape(8.dp))
                            .clickable { onSelect(option) }
                            .padding(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        preview(option, Modifier.size(PREVIEW_WIDTH, PREVIEW_WIDTH * CARD_HEIGHT_PER_WIDTH))
                        Text(
                            text = if (isSelected) "✓ ${label(option)}" else label(option),
                            color = if (isSelected) Selected else Color.White,
                            fontSize = HINT_SIZE,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                        )
                    }
                }
                repeat(IMAGE_CHOICES_PER_ROW - row.size) { Spacer(modifier = Modifier.weight(1f)) }
            }
        }
    }
}
