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
