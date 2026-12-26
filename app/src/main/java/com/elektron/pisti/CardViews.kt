package com.elektron.pisti

import android.annotation.SuppressLint
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val CardWhite = Color(0xFFFFFFFF)
val Highlight = Color(0xFFFFD600)
private val CardDimmed = Color(0xFF9E9E9E)
private val DimTint = Color(0xFF8A8A8A)
private val SpadeBlack = Color(0xFF111111)
private val HeartRed = Color(0xFFD50000)
private val DiamondBlue = Color(0xFF0D47A1)
private val ClubGreen = Color(0xFF1B5E20)
private val CARD_CORNER = 6.dp
val CARD_SHADOW = 3.dp
private val HIGHLIGHT_BORDER = 4.dp

/** Kartların nasıl çizileceği: yüz seti, sırt rengi ve (sade yüzde) renk düzeni. */
data class CardLook(val fourColor: Boolean, val face: CardFaceStyle, val back: CardBack)

fun suitColor(suit: Suit, fourColor: Boolean): Color = when (suit) {
    Suit.SPADES -> SpadeBlack
    Suit.HEARTS -> HeartRed
    Suit.DIAMONDS -> if (fourColor) DiamondBlue else HeartRed
    Suit.CLUBS -> if (fourColor) ClubGreen else SpadeBlack
}

/** Görsel dosya adı: kart_<set>_<renk harfi><değer>, ör. kart_hera_h10 (bkz. araclar/kart_gorselleri.py). */
fun cardImageName(card: Card, set: String): String {
    val suit = when (card.suit) {
        Suit.SPADES -> "s"
        Suit.HEARTS -> "h"
        Suit.DIAMONDS -> "d"
        Suit.CLUBS -> "c"
    }
    val rank = when (card.rank) {
        RANK_JACK -> "j"
        RANK_QUEEN -> "q"
        RANK_KING -> "k"
        RANK_ACE -> "a"
        else -> card.rank.toString()
    }
    return "kart_${set}_$suit$rank"
}

fun cardBackImageName(back: CardBack): String = "sirt_bellot_${back.resourceSuffix}"

/** Görseller adla bulunur: 72 kart + 16 sırt için ayrı ayrı R.drawable listesi tutmamak için. */
@SuppressLint("DiscouragedApi")
@Composable
private fun drawableId(name: String): Int {
    val context = LocalContext.current
    return remember(name) { context.resources.getIdentifier(name, "drawable", context.packageName) }
}

/**
 * Kart yüzü. Varsayılan "Büyük" yüz okunabilirlik için çizilir: sol üstte kocaman değer ve simge
 * (yelpazede örtülmeyen şeritte kalır), ortada büyük simge; resimli kartlarda ince altın iç çerçeve.
 * Görselli setlerde açık lisanslı çizim kartın tamamını kaplar. Oynanamayan kart griye döner,
 * oynanabilen sarı çerçeve alır.
 */
@Composable
fun CardFace(
    card: Card,
    look: CardLook,
    modifier: Modifier,
    textScale: Float = 1f,
    highlight: Boolean = false,
    dimmed: Boolean = false,
) {
    val set = look.face.resourceSet
    val shape = RoundedCornerShape(CARD_CORNER)
    // Sarı çerçeve kartın dışında bir halka: içe çizilince kart resminin kenarını ve köşesini örtüyordu.
    val frame = if (highlight) {
        val ringShape = RoundedCornerShape(CARD_CORNER + HIGHLIGHT_BORDER)
        modifier.shadow(CARD_SHADOW, ringShape).background(Highlight, ringShape).padding(HIGHLIGHT_BORDER)
    } else {
        modifier.shadow(CARD_SHADOW, shape)
    }
    Box(modifier = frame.clip(shape).background(if (dimmed) CardDimmed else CardWhite)) {
        if (set != null) {
            Image(
                painter = painterResource(drawableId(cardImageName(card, set))),
                contentDescription = "${card.label}${card.suit.symbol}",
                contentScale = ContentScale.FillBounds,
                colorFilter = if (dimmed) ColorFilter.tint(DimTint, BlendMode.Multiply) else null,
                modifier = Modifier.matchParentSize(),
            )
        } else {
            BigFace(card, suitColor(card.suit, look.fourColor), textScale)
        }
        Box(modifier = Modifier.matchParentSize().border(1.dp, Color.DarkGray, shape))
    }
}

// Büyük yüz oranları (kart genişliğine göre): değer, köşe simgesi, ortadaki simge.
private const val BIG_RANK_RATIO = 0.4f
private const val BIG_CORNER_SUIT_RATIO = 0.3f
private const val BIG_CENTER_SUIT_RATIO = 0.62f
private const val BIG_MAX_TEXT_SCALE = 1.2f
private const val BIG_EDGE_RATIO = 0.06f
private const val COURT_FRAME_RATIO = 0.05f
private val CourtGold = Color(0xFFC9A227)

@Composable
private fun BoxScope.BigFace(card: Card, color: Color, textScale: Float) {
    BoxWithConstraints(modifier = Modifier.matchParentSize()) {
        val fontScale = LocalDensity.current.fontScale
        // Ayardaki yazı büyütmesi uygulanır ama değer kartın dışına taşmasın diye sınırlanır.
        val scale = minOf(textScale, BIG_MAX_TEXT_SCALE)
        val unit = maxWidth.value * scale / fontScale
        val edge = maxWidth * BIG_EDGE_RATIO
        if (card.rank in RANK_JACK..RANK_KING) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .padding(maxWidth * COURT_FRAME_RATIO)
                    .border(2.dp, CourtGold, RoundedCornerShape(4.dp)),
            )
        }
        Column(
            modifier = Modifier.align(Alignment.TopStart).padding(start = edge, top = edge / 2),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BigText(card.label, color, (unit * BIG_RANK_RATIO).sp, bold = true)
            BigText(card.suit.symbol, color, (unit * BIG_CORNER_SUIT_RATIO).sp, bold = false)
        }
        BigText(
            text = card.suit.symbol,
            color = color,
            size = (unit * BIG_CENTER_SUIT_RATIO).sp,
            bold = false,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = edge, bottom = edge),
        )
    }
}

@Composable
private fun BigText(text: String, color: Color, size: TextUnit, bold: Boolean, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = color,
        fontWeight = if (bold) FontWeight.Black else FontWeight.Normal,
        fontSize = size,
        lineHeight = size,
        maxLines = 1,
        softWrap = false,
        style = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false)),
        modifier = modifier,
    )
}

/** Kapalı kart: seçilen renkteki sırt görseli; üstüne (deste sayısı gibi) içerik konabilir. */
@Composable
fun CardBackView(
    back: CardBack,
    modifier: Modifier,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val shape = RoundedCornerShape(CARD_CORNER)
    Box(
        modifier = modifier.shadow(CARD_SHADOW, shape).clip(shape).background(CardWhite),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(drawableId(cardBackImageName(back))),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.matchParentSize(),
        )
        content()
    }
}
