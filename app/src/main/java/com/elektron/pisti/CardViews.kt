package com.elektron.pisti

import android.annotation.SuppressLint
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextGeometricTransform
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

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

/** Kartların nasıl çizileceği: yüz seti, sırt rengi, renk düzeni ve köşedeki değerin boyu. */
data class CardLook(
    val fourColor: Boolean,
    val face: CardFaceStyle,
    val back: CardBack,
    val corner: CornerSize = CornerSize.LARGE,
)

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
 * oynanabilen sarı çerçeve alır. [bigIndex]: görselli sette sol üstteki küçük basılı değerin üstüne
 * iri değer ve simge konur (eldeki kartlar uzaktan okunsun diye).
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
        val tint = if (dimmed) ColorFilter.tint(DimTint, BlendMode.Multiply) else null
        if (set != null) {
            DrawnFace(card, set, look, tint)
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

// Çizilen kart yüzü (kart genişliğine oranlar). Köşe değeri iki yan şeritte durur (sol üst, ters sağ alt);
// simgeler ve resim aradaki alana çizilir: köşe büyüdükçe orta küçülür, hiçbir şey üst üste binmez.
private const val CORNER_MARGIN_RATIO = 0.04f
private const val CORNER_SUIT_SHRINK = 0.95f
/** Yan şeridin genişliği (değer yazı boyu cinsinden), her kartta aynı: ortadaki simgeler her kartta eşit boyda. */
private const val CORNER_COLUMN_EM = 0.8f
private const val PIP_WIDTH_RATIO = 0.42f
private const val PIP_HEIGHT_RATIO = 0.2f
private const val ACE_PIP_RATIO = 0.8f
/** Simge yazı tipinde harf kutusu çizilen simgeden büyük: istenen boya göre yazı boyu. */
private const val GLYPH_FONT_PER_SIZE = 1.2f
/**
 * Resimli kartlarda (vale, kız, papaz) görselin basılı köşe değerleri sol üstte ve sağ altta, kenar
 * şeridinde; iki yandan bu oranda kırpılınca yalnız resim kalır. Klasik ve Dört renk setinde oran tam
 * resim çerçevesinin dışı (çerçeve yarım kalmasın); Fransız setinde çerçeve yok, resim kenara dayanıyor.
 */
private val COURT_CROP_RATIO = mapOf("byron" to 0.125f, "hera" to 0.145f, "bellot" to 0.15f)
private const val DEFAULT_COURT_CROP_RATIO = 0.15f
/** Görselin kendi kart kenarı çizgisi üstte ve altta: resmin üstünde başıboş çizgi kalmasın diye kırpılır. */
private const val COURT_CROP_TOP_RATIO = 0.04f
/** Dört renk seti (hera) her zaman dört renk basılır. */
private const val FOUR_COLOR_SET = "hera"
private val PrintRed = Color(0xFFC00000)
private val PrintBlack = Color(0xFF111111)
private val PrintBlue = Color(0xFF2C35BF)
private val PrintGreen = Color(0xFF299829)

private fun printColor(suit: Suit, fourColor: Boolean): Color = when (suit) {
    Suit.SPADES -> PrintBlack
    Suit.HEARTS -> PrintRed
    Suit.DIAMONDS -> if (fourColor) PrintBlue else PrintRed
    Suit.CLUBS -> if (fourColor) PrintGreen else PrintBlack
}

/** Klasik iskambil yüzü: köşe değerleri, gerçek dizilişte simgeler; resimli kartlarda setin resmi. */
@Composable
private fun BoxScope.DrawnFace(card: Card, set: String, look: CardLook, tint: ColorFilter?) {
    val measurer = rememberTextMeasurer()
    val fourColor = look.fourColor || set == FOUR_COLOR_SET
    val color = printColor(card.suit, fourColor)
    val court = card.rank in RANK_JACK..RANK_KING
    // Dört renkte resim de dört renkli setten: köşe mavi karo, resim kırmızı karo olup renkler karışmasın.
    val artSet = if (fourColor) FOUR_COLOR_SET else set
    val art = if (court) courtArt(card, artSet) else null
    val spots = remember(card.rank) { pipSpots(card.rank) }
    Canvas(modifier = Modifier.matchParentSize()) {
        val margin = size.width * CORNER_MARGIN_RATIO
        val rankPx = size.width * look.corner.ratio
        val column = rankPx * CORNER_COLUMN_EM + margin * 2
        val room = column - margin * 2
        val rankStyle = faceStyle(color, rankPx.toSp(), bold = true)
        var rank = measurer.measure(card.label, rankStyle)
        // "10" iki rakam: şeride sığsın diye yatayda daraltılır (yükseklik aynı kalır).
        if (rank.size.width > room) {
            val squeeze = TextGeometricTransform(scaleX = room / rank.size.width)
            rank = measurer.measure(card.label, rankStyle.copy(textGeometricTransform = squeeze))
        }
        val suit = measurer.measure(card.suit.symbol, faceStyle(color, (rankPx * CORNER_SUIT_SHRINK).toSp(), bold = false))
        drawCorner(rank, suit, column, margin)
        rotate(180f) { drawCorner(rank, suit, column, margin) }
        val area = Rect(column, margin * 2, size.width - column, size.height - margin * 2)
        when {
            art != null -> drawFitted(art, area, tint)
            spots.isEmpty() -> drawPip(measurer, card.suit, color, area.center, minOf(area.width, area.height) * ACE_PIP_RATIO, upsideDown = false)
            else -> {
                val pip = minOf(area.width * PIP_WIDTH_RATIO, area.height * PIP_HEIGHT_RATIO)
                val left = area.left + pip / 2
                val top = area.top + pip / 2
                val spanX = area.width - pip
                val spanY = area.height - pip
                spots.forEach { spot ->
                    val center = Offset(left + spanX * spot.x, top + spanY * spot.y)
                    drawPip(measurer, card.suit, color, center, pip, upsideDown = spot.upsideDown)
                }
            }
        }
    }
}

private fun faceStyle(color: Color, size: TextUnit, bold: Boolean) = TextStyle(
    color = color,
    fontSize = size,
    lineHeight = size,
    fontFamily = FontFamily.Serif,
    fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
)

/** Sol üst köşe: değer ve altında simge, şeridin ortasında. (Sağ alt köşe aynısının ters çevrilmişi.) */
private fun DrawScope.drawCorner(rank: TextLayoutResult, suit: TextLayoutResult, column: Float, margin: Float) {
    drawText(rank, topLeft = Offset((column - rank.size.width) / 2, margin))
    drawText(suit, topLeft = Offset((column - suit.size.width) / 2, margin + rank.size.height))
}

private fun DrawScope.drawPip(
    measurer: TextMeasurer,
    suit: Suit,
    color: Color,
    center: Offset,
    size: Float,
    upsideDown: Boolean,
) {
    val glyph = measurer.measure(suit.symbol, faceStyle(color, (size * GLYPH_FONT_PER_SIZE).toSp(), bold = false))
    val topLeft = Offset(center.x - glyph.size.width / 2f, center.y - glyph.size.height / 2f)
    if (upsideDown) {
        rotate(180f, pivot = center) { drawText(glyph, topLeft = topLeft) }
    } else {
        drawText(glyph, topLeft = topLeft)
    }
}

/** Resmi alana en-boy oranını koruyarak sığdırır, ortalar. */
private fun DrawScope.drawFitted(painter: Painter, area: Rect, tint: ColorFilter?) {
    val source = painter.intrinsicSize
    val scale = minOf(area.width / source.width, area.height / source.height)
    val drawn = Size(source.width * scale, source.height * scale)
    translate(area.left + (area.width - drawn.width) / 2, area.top + (area.height - drawn.height) / 2) {
        with(painter) { draw(drawn, colorFilter = tint) }
    }
}

/** Setin vale/kız/papaz görseli, basılı köşe değerleri iki yandan kırpılmış. */
@Composable
private fun courtArt(card: Card, set: String): Painter {
    val bitmap = ImageBitmap.imageResource(drawableId(cardImageName(card, set)))
    return remember(bitmap) {
        val cut = (bitmap.width * (COURT_CROP_RATIO[set] ?: DEFAULT_COURT_CROP_RATIO)).roundToInt()
        val cutTop = (bitmap.height * COURT_CROP_TOP_RATIO).roundToInt()
        BitmapPainter(bitmap, IntOffset(cut, cutTop), IntSize(bitmap.width - cut * 2, bitmap.height - cutTop * 2))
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
