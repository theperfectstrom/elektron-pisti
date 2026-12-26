package com.elektron.pisti

/** Kart yüksekliği / genişliği. */
const val CARD_HEIGHT_PER_WIDTH = 1.4f
private const val TEXT_PER_CARD_WIDTH = 0.4f
// Kartta iki satır (harf + simge) alt alta ve "10" yan yana sığsın diye yazının üst sınırı.
private const val CARD_TEXT_LINES = 2.1f
private const val TEN_WIDTH_PER_EM = 1.25f
private const val CARD_INNER_MARGIN = 8f

/**
 * Kart yazısının boyu (dp): kart genişliğiyle büyür, [scale] ile çarpılır, [minimum]'un altına
 * inmez; ama hiçbir zaman kartın dışına taşacak kadar büyümez.
 */
fun fitCardText(cardWidthDp: Float, scale: Float, minimum: Int = 0): Float {
    val desired = maxOf(minimum.toFloat(), cardWidthDp * TEXT_PER_CARD_WIDTH) * scale
    val byHeight = (cardWidthDp * CARD_HEIGHT_PER_WIDTH - CARD_INNER_MARGIN) / CARD_TEXT_LINES
    val byWidth = (cardWidthDp - CARD_INNER_MARGIN) / TEN_WIDTH_PER_EM
    return minOf(desired, byHeight, byWidth)
}

/** Kartın ortasındaki bir simgenin yeri: simge alanında 0..1; alt yarıdakiler gerçek kartlardaki gibi ters durur. */
data class PipSpot(val x: Float, val y: Float) {
    val upsideDown: Boolean
        get() = y > HALF
}

private const val HALF = 0.5f
private const val LEFT = 0f
private const val RIGHT = 1f
private const val THIRD = 1f / 3
private const val SIXTH = 1f / 6

private val CORNERS = listOf(PipSpot(LEFT, 0f), PipSpot(RIGHT, 0f), PipSpot(LEFT, 1f), PipSpot(RIGHT, 1f))
private val SIDE_MIDDLES = listOf(PipSpot(LEFT, HALF), PipSpot(RIGHT, HALF))
private val SIDE_THIRDS = listOf(
    PipSpot(LEFT, THIRD), PipSpot(RIGHT, THIRD), PipSpot(LEFT, 1 - THIRD), PipSpot(RIGHT, 1 - THIRD),
)

/** Sayı kartlarında (2–10) simgelerin klasik dizilişi; as ve resimli kartlarda boş. */
fun pipSpots(rank: Int): List<PipSpot> = when (rank) {
    2 -> listOf(PipSpot(HALF, 0f), PipSpot(HALF, 1f))
    3 -> listOf(PipSpot(HALF, 0f), PipSpot(HALF, HALF), PipSpot(HALF, 1f))
    4 -> CORNERS
    5 -> CORNERS + PipSpot(HALF, HALF)
    6 -> CORNERS + SIDE_MIDDLES
    7 -> CORNERS + SIDE_MIDDLES + PipSpot(HALF, HALF / 2)
    8 -> CORNERS + SIDE_MIDDLES + PipSpot(HALF, HALF / 2) + PipSpot(HALF, 1 - HALF / 2)
    9 -> CORNERS + SIDE_THIRDS + PipSpot(HALF, HALF)
    10 -> CORNERS + SIDE_THIRDS + PipSpot(HALF, SIXTH) + PipSpot(HALF, 1 - SIXTH)
    else -> emptyList()
}
