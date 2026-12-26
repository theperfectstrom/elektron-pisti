package com.elektron.pisti

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** Kart hareketleri; ayarlardan kapatılınca hiçbiri uygulanmaz, kartlar anında yer değiştirir. */
data class CardMotion(val enabled: Boolean, val trickPauseMs: Long)

const val HAND_SHIFT_MS = 280
/** Atılan kartın masaya kayma süresi; kart sesi kart yerine oturunca çalınsın diye dışarıdan da okunur. */
const val PLAY_MS = 320
private const val COLLECT_MS = 380
/** Toplama hareketi, el gerçekten toplanmadan biraz önce bitsin (kartlar yarıda kesilmesin). */
private const val COLLECT_MARGIN_MS = 80L
private const val DRAW_MS = 360
private const val COLLECT_SHRINK = 0.35f
private val PLAY_TRAVEL = 260.dp
private val COLLECT_TRAVEL = 240.dp
private val DRAW_TRAVEL = 70.dp

/** Atılan kart, atanın tarafından (insan aşağıdan, Can yukarıdan) kayarak masadaki yerine gelir. */
@Composable
fun Modifier.playedCardMotion(motion: CardMotion, fromBelow: Boolean): Modifier {
    if (!motion.enabled) return this
    val direction = if (fromBelow) 1f else -1f
    val travel = with(LocalDensity.current) { PLAY_TRAVEL.toPx() } * direction
    val shift = remember { Animatable(travel) }
    LaunchedEffect(Unit) {
        shift.animateTo(0f, tween(PLAY_MS, easing = FastOutSlowInEasing))
    }
    return graphicsLayer { translationY = shift.value }
}

/**
 * El bitince iki kart, eli alanın tarafına kayıp küçülerek kaybolur.
 * Hareket, botun el toplama beklemesinin sonuna denk getirilir; önce oyuncu kartları rahatça görür.
 */
@Composable
fun Modifier.collectedCardMotion(motion: CardMotion, collecting: Boolean, towardBelow: Boolean): Modifier {
    if (!motion.enabled) return this
    val direction = if (towardBelow) 1f else -1f
    val travel = with(LocalDensity.current) { COLLECT_TRAVEL.toPx() } * direction
    val progress = remember { Animatable(0f) }
    LaunchedEffect(collecting) {
        if (collecting) {
            delay(maxOf(0L, motion.trickPauseMs - COLLECT_MS - COLLECT_MARGIN_MS))
            progress.animateTo(1f, tween(COLLECT_MS, easing = FastOutSlowInEasing))
        } else {
            progress.snapTo(0f)
        }
    }
    return graphicsLayer {
        val p = progress.value
        translationY = p * travel
        alpha = 1f - p
        scaleX = 1f - p * COLLECT_SHRINK
        scaleY = 1f - p * COLLECT_SHRINK
    }
}

/** Desteden çekilen kart yukarıdan süzülüp belirerek ele girer. */
@Composable
fun Modifier.drawnCardMotion(motion: CardMotion): Modifier {
    if (!motion.enabled) return this
    val travel = with(LocalDensity.current) { DRAW_TRAVEL.toPx() }
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, tween(DRAW_MS, easing = FastOutSlowInEasing))
    }
    return graphicsLayer {
        translationY = (progress.value - 1f) * travel
        alpha = progress.value
    }
}
