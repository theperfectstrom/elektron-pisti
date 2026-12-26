package com.elektron.pisti

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlinx.coroutines.delay

// Yaşlı oyuncular için: yüksek karşıtlık, iri yazı. Düzen: rakip üstte, deste solda, yığın ortada,
// alınan kart sayıları sağda, el altta; pişti ve el sonu pencerelerle duyurulur.
private val PanelColor = Color(0xE6102A14)
private val BalloonColor = Color(0xF0102A14)
private val Gold = Color(0xFFFFC107)
private val TurnGlow = Color(0xFF4CAF50)
private val Scrim = Color(0x99000000)
private val ButtonColor = Color(0xFFFFD600)
private val ButtonText = Color(0xFF111111)
private val SoftGreen = Color(0xFF3E6B43)
private val HintColor = Color(0xFFE0E0E0)
private val CountBlue = Color(0xFF1565C0)
private val AvatarBot = Color(0xFF6A1B9A)
private val AvatarYou = Color(0xFF1565C0)

private const val CARD_ASPECT = CARD_HEIGHT_PER_WIDTH
private val CARD_GAP = 6.dp
private val BUTTON_MIN_HEIGHT = 56.dp
private val TEXT_HUGE = 48.sp
private val TEXT_LARGE = 24.sp
private val TEXT_NORMAL = 18.sp
private val TEXT_SMALL = 16.sp
private val MENU_ICON_SIZE = 56.dp
private val MENU_BOTTOM_SPACE = 56.dp
private val MENU_ICON_TEXT = 34.sp
private val AVATAR_SIZE = 48.dp
private val BADGE_BORDER = 3.dp
private val BALLOON_BORDER = 2.dp
private const val FELT_LIGHT = 0.12f
private const val FELT_DARK = 0.25f

// Rakip eli: kart genişliği ekranın bu oranı, kartlar arası kayma kart genişliğinin bu oranı.
// Rakibin kartları masadaki kartların yanında küçük kalıp sırıtmasın.
private const val OPPONENT_CARD_RATIO = 0.22f
private const val OPPONENT_STEP_RATIO = 0.55f
private const val OPPONENT_FAN_DEGREES = 5f

// Masa ortası: yığın kartının genişliği alanın bu oranlarıyla sınırlı.
private const val PILE_CARD_WIDTH_RATIO = 0.36f
private const val PILE_CARD_HEIGHT_RATIO = 0.62f
private const val DECK_SCALE = 0.55f
/** Yığında altta görünen en çok kart; daha fazlası çizilmez (performans). */
private const val PILE_VISIBLE = 5
private const val PILE_MAX_TILT = 14f
private const val PILE_SHIFT_RATIO = 0.08f
private const val CAPTURE_LABEL_MS = 1400L

// Yelpaze el: kart başına eğim, ortadan uzaklaştıkça aşağı inme ve kartlar arası en fazla kayma.
private const val FAN_DEGREES = 4f
private val FAN_DROP = 4.dp
private val FAN_DROP_ROOM = 28.dp
private val FAN_SIDE_MARGIN = 8.dp
private const val FAN_MAX_STEP_RATIO = 0.8f
private const val MILLIS_PER_SECOND = 1000L
/** Açılan kapalı kartlar en az bu kadar görünür: üç kartı okumaya zaman kalsın. */
private const val REVEAL_MIN_SECONDS = 3
/** Açılan kartın genişliği: ekranın bu oranı (üç kart yan yana sığar), yüksekliğin bu oranını geçmez. */
private const val REVEAL_CARD_WIDTH_RATIO = 0.27f
private const val REVEAL_CARD_HEIGHT_RATIO = 0.4f

/** Oyun ekranındaki kullanıcı eylemleri; ViewModel'e bağlanır. */
data class GameActions(
    val onPlay: (Card) -> Unit,
    val onNextRound: () -> Unit,
    val onNewGame: () -> Unit,
    val onHome: () -> Unit,
    val onOpenSettings: () -> Unit,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameScreen(state: GameState, settings: GameSettings, actions: GameActions) {
    var showMenu by remember { mutableStateOf(false) }
    var showRules by remember { mutableStateOf(false) }
    val look = CardLook(settings.fourColorDeck, settings.cardFace, settings.cardBack, settings.cornerSize)
    val motion = CardMotion(settings.animationsOn, settings.speed.trickPauseMs)
    Box(modifier = Modifier.fillMaxSize().background(feltBrush(Color(settings.tableTheme.argb)))) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(6.dp),
        ) {
            TopBar(onMenu = { showMenu = true })
            OpponentHand(state.hands[BOT_SEAT].size, look.back)
            PlayerBadge(state, BOT_SEAT, settings.showScoreOnTable)
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                TableMiddle(state, settings, look, motion)
            }
            PlayerBadge(state, HUMAN_SEAT, settings.showScoreOnTable)
            Spacer(modifier = Modifier.height(6.dp))
            Hand(state, settings, look, motion, actions.onPlay)
        }
        PistiBalloon(state, settings.messageSeconds)
        RevealBalloon(state, look, settings.messageSeconds, settings.showOpponentRevealed)
        RoundResultPopup(state, actions)
    }
    if (showMenu) {
        // Yarı açık durmasın: yarıdayken son satırlar gezinme çubuğunun altında kalıyordu.
        ModalBottomSheet(
            onDismissRequest = { showMenu = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            GameMenu(
                state = state,
                showScore = !settings.showScoreOnTable,
                onDismiss = { showMenu = false },
                onShowRules = { showRules = true },
                actions = actions,
            )
        }
    }
    if (showRules) {
        RulesDialog(onDismiss = { showRules = false })
    }
}

/** Keçe görünümü: ortası biraz aydınlık, kenarlar koyu (masa lambası altındaki gibi). */
private fun feltBrush(base: Color): Brush =
    Brush.radialGradient(listOf(lerp(base, Color.White, FELT_LIGHT), base, lerp(base, Color.Black, FELT_DARK)))

/** Solda menü; ayarlar 66'daki gibi menünün içinde. */
@Composable
private fun TopBar(onMenu: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth()) {
        IconButton(
            onClick = onMenu,
            modifier = Modifier.size(MENU_ICON_SIZE).semantics { contentDescription = "Menü" },
        ) {
            Text("☰", color = Color.White, fontSize = MENU_ICON_TEXT)
        }
    }
}

/** Rakibin kapalı kartları üstte küçük bir yelpaze. */
@Composable
private fun OpponentHand(count: Int, back: CardBack) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val cardWidth = maxWidth * OPPONENT_CARD_RATIO
        val step = cardWidth * OPPONENT_STEP_RATIO
        val fanWidth = cardWidth + step * (Rules.HAND_SIZE - 1)
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .width(fanWidth)
                .height(cardWidth * CARD_ASPECT),
        ) {
            val middle = (count - 1) / 2f
            val start = (Rules.HAND_SIZE - count) / 2f
            repeat(count) { index ->
                CardBackView(
                    back = back,
                    modifier = Modifier
                        .offset(x = step * (start + index))
                        .size(cardWidth, cardWidth * CARD_ASPECT)
                        .rotate(-(index - middle) * OPPONENT_FAN_DEGREES),
                )
            }
        }
    }
}

/** Oyuncu kutusu: simge, ad, skor, pişti sayısı; sırası gelince yeşil yanar. */
@Composable
private fun PlayerBadge(state: GameState, seat: Int, showScore: Boolean) {
    val active = state.phase == Phase.PLAYING && state.turn == seat
    val bot = seat == BOT_SEAT
    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
        Row(
            modifier = Modifier
                .background(PanelColor, RoundedCornerShape(50))
                .border(BADGE_BORDER, if (active) TurnGlow else SoftGreen, RoundedCornerShape(50))
                .padding(start = 6.dp, end = 18.dp, top = 4.dp, bottom = 4.dp)
                .semantics { contentDescription = if (active) "Sıra ${seatName(state, seat)}" else seatName(state, seat) },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(AVATAR_SIZE)
                    .background(if (bot) AvatarBot else AvatarYou, CircleShape)
                    .border(2.dp, Gold, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                // Emoji yerine baş harf: Android 5 gibi eski sürümlerde emoji boş kutu çıkıyor.
                Text(seatName(state, seat).take(1), color = Color.White, fontSize = TEXT_LARGE, fontWeight = FontWeight.Black)
            }
            Column {
                Text(
                    text = seatName(state, seat),
                    color = if (active) Highlight else Color.White,
                    fontSize = TEXT_LARGE,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Bu el ${state.runningPoints(seat)}  ·  Pişti ${state.pistiCount[seat]}",
                    color = HintColor,
                    fontSize = TEXT_SMALL,
                )
            }
            if (showScore) {
                Text("${state.scores[seat]}", color = Gold, fontSize = TEXT_LARGE * 1.3f, fontWeight = FontWeight.Black)
            }
        }
        CaptureLabel(state, seat, Modifier.align(Alignment.CenterEnd))
    }
}

/** Alımdan sonra oyuncu kutusunun yanında kısa süre "+puan" belirir. */
@Composable
private fun CaptureLabel(state: GameState, seat: Int, modifier: Modifier) {
    val capture = state.lastCapture ?: return
    if (capture.seat != seat || capture.points == 0) return
    var visible by remember(capture.serial) { mutableStateOf(true) }
    LaunchedEffect(capture.serial) {
        delay(CAPTURE_LABEL_MS)
        visible = false
    }
    AnimatedVisibility(visible = visible, enter = fadeIn(), exit = fadeOut(), modifier = modifier.padding(end = 12.dp)) {
        Text("+${capture.points}", color = Gold, fontSize = TEXT_HUGE * 0.8f, fontWeight = FontWeight.Black)
    }
}

/** Masanın ortası: deste solda, yığın ortada, alınan kart sayıları sağda. */
@Composable
private fun TableMiddle(state: GameState, settings: GameSettings, look: CardLook, motion: CardMotion) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val pileWidth = minOf(maxWidth * PILE_CARD_WIDTH_RATIO, maxHeight * PILE_CARD_HEIGHT_RATIO / CARD_ASPECT) *
            settings.tableCardSize.scale
        Column(modifier = Modifier.align(Alignment.CenterStart), horizontalAlignment = Alignment.CenterHorizontally) {
            DeckView(state.stock.size, look.back, pileWidth * DECK_SCALE, Modifier)
            PilePoints(state)
        }
        PileView(state, look, motion, pileWidth, settings.cardTextSize.scale, Modifier.align(Alignment.Center))
        CountColumn(state, Modifier.align(Alignment.CenterEnd))
    }
}

/** Dağıtılmayı bekleyen deste; üstünde kaç kart kaldığı. */
@Composable
private fun DeckView(count: Int, back: CardBack, width: Dp, modifier: Modifier) {
    if (count == 0) return
    CardBackView(
        back = back,
        modifier = modifier.size(width, width * CARD_ASPECT).semantics { contentDescription = "Destede $count kart" },
    ) {
        Text(
            text = "$count",
            color = Color.White,
            fontSize = TEXT_LARGE,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.background(Color(0xAA000000), RoundedCornerShape(8.dp)).padding(horizontal = 6.dp),
        )
    }
}

/** Destenin yanında yerde biriken puan: yığını alan bunu kazanır. */
@Composable
private fun PilePoints(state: GameState) {
    if (state.pile.isEmpty()) return
    Column(
        modifier = Modifier
            .padding(top = 8.dp)
            .background(PanelColor, RoundedCornerShape(12.dp))
            .border(2.dp, Gold, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .semantics { contentDescription = "Yerde ${state.visiblePilePoints()} puan" },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Yerde", color = HintColor, fontSize = TEXT_SMALL)
        Text("${state.visiblePilePoints()} puan", color = Gold, fontSize = TEXT_LARGE, fontWeight = FontWeight.Bold)
    }
}

/**
 * Yerdeki yığın: kartlar hafif dağınık üst üste; en üstteki tam görünür. Kapalı açılış kartları
 * sırt olarak çizilir. Alım sırasında yığın, alanın tarafına kayarak kaybolur.
 */
@Composable
private fun PileView(
    state: GameState,
    look: CardLook,
    motion: CardMotion,
    width: Dp,
    textScale: Float,
    modifier: Modifier,
) {
    val height = width * CARD_ASPECT
    val collecting = state.phase == Phase.CAPTURING
    val visible = state.pile.withIndex().toList().takeLast(PILE_VISIBLE)
    Box(
        modifier = modifier
            .size(width * (1 + PILE_SHIFT_RATIO * 4), height * (1 + PILE_SHIFT_RATIO * 2))
            .collectedCardMotion(motion, collecting, towardBelow = state.turn == HUMAN_SEAT),
        contentAlignment = Alignment.Center,
    ) {
        visible.forEach { (index, card) ->
            // Her kartın eğimi kartın kendisinden türetilir: yığın her çizimde aynı dağınıklıkta durur.
            val seed = abs(card.hashCode())
            val tilt = (seed % (PILE_MAX_TILT * 2).toInt()) - PILE_MAX_TILT
            val shiftX = width * PILE_SHIFT_RATIO * ((seed / 7) % 3 - 1)
            val shiftY = height * PILE_SHIFT_RATIO * ((seed / 11) % 3 - 1) / 2
            val isTop = index == state.pile.lastIndex
            key(card) {
                val cardModifier = Modifier
                    .offset(x = shiftX, y = shiftY)
                    .then(if (isTop) Modifier.playedCardMotion(motion, fromBelow = state.lastPlayedBy() == HUMAN_SEAT) else Modifier)
                    .size(width, height)
                    .rotate(if (isTop) tilt / 2 else tilt)
                // Kapalı açılış kartları alım anında açılır: kural gereği herkes görür.
                if (index < state.hiddenInPile && !collecting) {
                    CardBackView(look.back, cardModifier)
                } else {
                    CardFace(card = card, look = look, modifier = cardModifier, textScale = textScale)
                }
            }
        }
    }
}

/** Yığının üstündeki kartı kim attı: alım sırasında sıra hâlâ alandadır, yoksa sıra geçmiştir. */
private fun GameState.lastPlayedBy(): Int = if (phase == Phase.CAPTURING) turn else Rules.other(turn)

/** Sağ sütun: rakibin aldığı kart sayısı, yerdeki kart sayısı, senin aldığın kart sayısı. */
@Composable
private fun CountColumn(state: GameState, modifier: Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(28.dp),
    ) {
        CountBox(state.captured[BOT_SEAT].size, "${state.botName} aldı")
        Box(
            modifier = Modifier
                .size(52.dp)
                .background(PanelColor, CircleShape)
                .border(2.dp, SoftGreen, CircleShape)
                .semantics { contentDescription = "Yerde ${state.pile.size} kart" },
            contentAlignment = Alignment.Center,
        ) {
            Text("${state.pile.size}", color = Color.White, fontSize = TEXT_LARGE, fontWeight = FontWeight.Bold)
        }
        CountBox(state.captured[HUMAN_SEAT].size, "Sen aldın")
    }
}

@Composable
private fun CountBox(count: Int, description: String) {
    Box(
        modifier = Modifier
            .background(CountBlue, RoundedCornerShape(8.dp))
            .border(2.dp, Color.White, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 2.dp)
            .semantics { contentDescription = "$description: $count kart" },
    ) {
        Text("$count", color = Color.White, fontSize = TEXT_LARGE, fontWeight = FontWeight.Bold)
    }
}

/** Elindeki 4 kart: yığını alabilecek kartlar sarı çerçeveyle gösterilir. */
@Composable
private fun Hand(
    state: GameState,
    settings: GameSettings,
    look: CardLook,
    motion: CardMotion,
    onPlay: (Card) -> Unit,
) {
    val hand = state.hands[HUMAN_SEAT]
    val humanTurn = state.phase == Phase.PLAYING && state.turn == HUMAN_SEAT
    val capturing = if (humanTurn) hand.filter { Rules.captures(it, state.top) } else emptyList()
    when (settings.handLayout) {
        HandLayout.FAN -> FanHand(hand, capturing, humanTurn, settings, look, motion, onPlay)
        HandLayout.ROWS -> RowHand(hand, capturing, humanTurn, settings, look, motion, onPlay)
    }
}

/** Gerçek eldeki gibi yelpaze: kartlar üst üste biner; sol üstteki iri yazı hep açıkta kalır. */
@Composable
private fun FanHand(
    hand: List<Card>,
    capturing: List<Card>,
    humanTurn: Boolean,
    settings: GameSettings,
    look: CardLook,
    motion: CardMotion,
    onPlay: (Card) -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val cardWidth = maxWidth * settings.cardSize.fanWidthRatio
        val cardHeight = cardWidth * CARD_ASPECT
        val count = hand.size
        val step = if (count > 1) {
            minOf((maxWidth - cardWidth - FAN_SIDE_MARGIN * 2) / (count - 1), cardWidth * FAN_MAX_STEP_RATIO)
        } else {
            cardWidth
        }
        val start = (maxWidth - cardWidth - step * (count - 1)) / 2
        val middle = (count - 1) / 2f
        Box(modifier = Modifier.fillMaxWidth().height(cardHeight + FAN_DROP_ROOM)) {
            hand.forEachIndexed { index, card ->
                key(card) {
                    val fromMiddle = index - middle
                    // Kart atılınca kalanlar yeni yerlerine kayar; animasyon kapalıysa anında geçer.
                    val shiftSpec: AnimationSpec<Dp> = if (motion.enabled) tween(HAND_SHIFT_MS) else snap()
                    val x by animateDpAsState(start + step * index, shiftSpec, label = "elX")
                    val y by animateDpAsState(FAN_DROP * (fromMiddle * fromMiddle), shiftSpec, label = "elY")
                    val tilt by animateFloatAsState(
                        fromMiddle * FAN_DEGREES,
                        if (motion.enabled) tween(HAND_SHIFT_MS) else snap(),
                        label = "elEgim",
                    )
                    CardFace(
                        card = card,
                        look = look,
                        textScale = settings.cardTextSize.scale,
                        highlight = card in capturing,
                        modifier = Modifier
                            .offset(x = x, y = y)
                            .drawnCardMotion(motion)
                            .size(cardWidth, cardHeight)
                            .rotate(tilt)
                            .clickable(enabled = humanTurn) { onPlay(card) },
                    )
                }
            }
        }
    }
}

/** Kartlar üst üste binmez; her kart tam görünür ve kolay dokunulur. */
@Composable
private fun RowHand(
    hand: List<Card>,
    capturing: List<Card>,
    humanTurn: Boolean,
    settings: GameSettings,
    look: CardLook,
    motion: CardMotion,
    onPlay: (Card) -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val perRow = settings.cardSize.cardsPerRow
        val cardWidth = (maxWidth - CARD_GAP * (perRow - 1)) / perRow
        Column(
            verticalArrangement = Arrangement.spacedBy(CARD_GAP),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth(),
        ) {
            hand.chunked(perRow).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(CARD_GAP)) {
                    row.forEach { card ->
                        key(card) {
                            CardFace(
                                card = card,
                                look = look,
                                textScale = settings.cardTextSize.scale,
                                highlight = card in capturing,
                                        modifier = Modifier
                                    .drawnCardMotion(motion)
                                    .size(cardWidth, cardWidth * CARD_ASPECT)
                                    .clickable(enabled = humanTurn) { onPlay(card) },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Pişti yapılınca masanın ortasında büyük balon; süre ayarlardan ("Mesajların ekranda kalma süresi"). */
@Composable
private fun PistiBalloon(state: GameState, seconds: Int) {
    val announcement = announcement(state) ?: return
    val serial = state.lastCapture?.serial
    var visible by remember(serial) { mutableStateOf(true) }
    LaunchedEffect(serial) {
        delay(seconds * MILLIS_PER_SECOND)
        visible = false
    }
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        AnimatedVisibility(visible = visible, enter = fadeIn() + scaleIn(), exit = fadeOut()) {
            Column(
                modifier = Modifier
                    .background(BalloonColor, RoundedCornerShape(24.dp))
                    .border(BALLOON_BORDER, Gold, RoundedCornerShape(24.dp))
                    .padding(horizontal = 28.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("PİŞTİ!", color = Gold, fontSize = TEXT_HUGE * 1.3f, fontWeight = FontWeight.Black)
                Text("+${announcement.points}", color = Color.White, fontSize = TEXT_HUGE, fontWeight = FontWeight.Black)
                Text(announcement.title, color = Gold, fontSize = TEXT_LARGE, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * İlk alımda alttaki kapalı kartlar gösterilir: üç kart ekranın ortasında, ekran genişliğine göre büyük.
 * Rakibin aldıkları ayardan kapatılabilir. Süre dolunca ya da ekranda herhangi bir yere dokununca kapanır.
 */
@Composable
private fun RevealBalloon(state: GameState, look: CardLook, seconds: Int, showOpponent: Boolean) {
    val capture = state.lastCapture ?: return
    val title = revealTitle(state) ?: return
    if (capture.seat == BOT_SEAT && !showOpponent) return
    var visible by remember(capture.serial) { mutableStateOf(true) }
    LaunchedEffect(capture.serial) {
        delay(maxOf(seconds, REVEAL_MIN_SECONDS) * MILLIS_PER_SECOND)
        visible = false
    }
    if (!visible) return
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            // Boşluğa (ya da baloncuğa) dokunmak mesajı kapatır.
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { visible = false },
        contentAlignment = Alignment.Center,
    ) {
        val cardWidth = minOf(maxWidth * REVEAL_CARD_WIDTH_RATIO, maxHeight * REVEAL_CARD_HEIGHT_RATIO / CARD_ASPECT)
        Column(
            modifier = Modifier
                .background(BalloonColor, RoundedCornerShape(24.dp))
                .border(BALLOON_BORDER, Gold, RoundedCornerShape(24.dp))
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(title, color = Gold, fontSize = TEXT_LARGE, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                capture.revealed.forEach { card ->
                    CardFace(
                        card = card,
                        look = look,
                        modifier = Modifier.size(cardWidth, cardWidth * CARD_ASPECT),
                    )
                }
            }
            Text("Kapatmak için dokun", color = HintColor, fontSize = TEXT_SMALL)
        }
    }
}

/** El sonu: masa kararır, ortada puan dökümü (sen / rakip) ve toplam skor. */
@Composable
private fun RoundResultPopup(state: GameState, actions: GameActions) {
    if (!state.isOver()) return
    val result = roundResult(state)
    val gameOver = state.phase == Phase.GAME_OVER
    Box(
        modifier = Modifier.fillMaxSize().background(Scrim).clickable(enabled = false) {},
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .padding(20.dp)
                .widthIn(max = 440.dp)
                .background(BalloonColor, RoundedCornerShape(20.dp))
                .border(BALLOON_BORDER, Gold, RoundedCornerShape(20.dp))
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val icon = when (result.won) {
                true -> "🏆"
                false -> "🃏"
                null -> "⚖"
            }
            Text(icon, fontSize = TEXT_HUGE)
            Text(result.title, color = Gold, fontSize = TEXT_LARGE * 1.15f, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            ResultRow("", "Sen", state.botName, bold = true)
            result.rows.forEach { (label, you, bot) ->
                ResultRow(label, you, bot, bold = label == "Bu el")
            }
            ResultRow("Skor", result.score.substringBefore(" :"), result.score.substringAfter(": "), bold = true, gold = true)
            Spacer(modifier = Modifier.height(4.dp))
            if (gameOver) {
                Button(
                    onClick = actions.onNewGame,
                    colors = ButtonDefaults.buttonColors(containerColor = ButtonColor, contentColor = ButtonText),
                    modifier = Modifier.heightIn(min = BUTTON_MIN_HEIGHT),
                ) {
                    Text("Yeni oyun", fontSize = TEXT_LARGE, fontWeight = FontWeight.Bold)
                }
                TextButton(onClick = actions.onHome) {
                    Text("Ana menü", fontSize = TEXT_NORMAL, color = Color.White)
                }
            } else {
                Button(
                    onClick = actions.onNextRound,
                    colors = ButtonDefaults.buttonColors(containerColor = SoftGreen, contentColor = Color.White),
                    modifier = Modifier.heightIn(min = BUTTON_MIN_HEIGHT),
                ) {
                    Text("Sonraki el", fontSize = TEXT_LARGE, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ResultRow(label: String, you: String, bot: String, bold: Boolean, gold: Boolean = false) {
    val weight = if (bold) FontWeight.Bold else FontWeight.Normal
    val valueColor = if (gold) Gold else Color.White
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = HintColor, fontSize = TEXT_NORMAL, modifier = Modifier.weight(1.6f))
        Text(you, color = valueColor, fontSize = TEXT_NORMAL, fontWeight = weight, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
        Text(bot, color = valueColor, fontSize = TEXT_NORMAL, fontWeight = weight, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
    }
}

/** Alttan açılan menü. */
@Composable
private fun GameMenu(
    state: GameState,
    showScore: Boolean,
    onDismiss: () -> Unit,
    onShowRules: () -> Unit,
    actions: GameActions,
) {
    fun close(then: () -> Unit): () -> Unit = {
        onDismiss()
        then()
    }
    // Uzun menü küçük ekranda kaydırılır; son satır gezinme çubuğunun altında kalmaz.
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp),
    ) {
        if (showScore) {
            Text(
                text = "Sen ${state.scores[HUMAN_SEAT]} – ${state.botName} ${state.scores[BOT_SEAT]}  ·  Hedef ${state.target}",
                fontSize = TEXT_LARGE,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
        }
        lastCaptureText(state)?.let {
            Text(it, fontSize = TEXT_NORMAL, color = HintColor, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
        }
        MenuItem("↻", "Yeni oyun", "Maçı 0 : 0 ile yeniden başlat", onClick = close(actions.onNewGame))
        MenuItem("⚙", "Ayarlar", "Zorluk, kartlar, ses", onClick = close(actions.onOpenSettings))
        MenuItem("📖", "Kurallar", "Pişti nasıl oynanır, puanlar", onClick = close(onShowRules))
        MenuItem("⌂", "Ana menü", "Oyun kaldığı yerde bekler", onClick = close(actions.onHome))
        // Alt sayfada gezinme çubuğu payı sıfır okunuyor (MIUI); son satır düğmelerin altında kalmasın.
        Spacer(modifier = Modifier.height(MENU_BOTTOM_SPACE))
    }
}

@Composable
private fun MenuItem(icon: String, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(icon, fontSize = TEXT_LARGE, modifier = Modifier.width(32.dp), textAlign = TextAlign.Center)
        Column {
            Text(title, fontSize = TEXT_LARGE, fontWeight = FontWeight.Bold)
            Text(subtitle, fontSize = TEXT_SMALL, color = HintColor)
        }
    }
}

@Composable
private fun RulesDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pişti Kuralları", fontSize = TEXT_LARGE) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                RULES.forEach { Text("• $it", fontSize = TEXT_NORMAL) }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Tamam", fontSize = TEXT_NORMAL) }
        },
    )
}
