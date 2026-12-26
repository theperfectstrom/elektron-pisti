package com.elektron.pisti

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlin.random.Random

/**
 * "Hahay pişti!" ve oyun sonu kayıtları (erkek/kadın) kullanıcının sağladığı seslerdir; diğer oyun sesleri Kenney'nin CC0 setlerinden kısa kayıtlardır (Casino Audio, Interface Sounds,
 * Music Jingles). Kart atma dört kayıttan rastgele biriyle ve biraz farklı hızda çalınır ki
 * tekrar tekrar aynı duyulmasın. Sıra gelince titretir. Ses medya kanalından çıkar.
 */
class FeedbackPlayer(context: Context) {
    private val vibrator: Vibrator? = findVibrator(context)
    private val pool: SoundPool = SoundPool.Builder()
        .setMaxStreams(MAX_STREAMS)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()

    // SoundPool dosyaları arka planda yükler; yüklenmeden çalma isteği sessizce boşa gider.
    private val cardPlaced = listOf(
        R.raw.card_place_1, R.raw.card_place_2, R.raw.card_place_3, R.raw.card_place_4,
    ).map { pool.load(context, it, 1) }
    // Dağıtım: deste karıştırma yerine her kart için kısa bir kayma sesi, gerçek dağıtım gibi art arda.
    private val dealSlides = listOf(
        R.raw.card_slide_1, R.raw.card_slide_3, R.raw.card_slide_5,
    ).map { pool.load(context, it, 1) }
    private val handler = Handler(Looper.getMainLooper())
    private val sounds: Map<FeedbackEvent, Int> = mapOf(
        FeedbackEvent.YOUR_TURN to R.raw.sira_sende,
        FeedbackEvent.CAPTURE_WON to R.raw.card_slide_3,
        FeedbackEvent.CAPTURE_LOST to R.raw.card_slide_3,
        FeedbackEvent.PISTI_MALE to R.raw.hahay_erkek,
        FeedbackEvent.PISTI_FEMALE to R.raw.hahay_kadin,
        FeedbackEvent.WINNER_MALE to R.raw.bitis_erkek,
        FeedbackEvent.WINNER_FEMALE to R.raw.bitis_kadin,
        FeedbackEvent.ROUND_GOOD to R.raw.tur_kazandin,
        FeedbackEvent.ROUND_BAD to R.raw.tur_kaybettin,
        FeedbackEvent.GAME_WON to R.raw.oyun_kazandin,
        FeedbackEvent.GAME_LOST to R.raw.oyun_kaybettin,
    ).mapValues { (_, resource) -> pool.load(context, resource, 1) }
    /** "Hahay pişti!" sesi kapalıyken pişti kısa bir zil sesiyle bildirilir. */
    private val pistiChime: Int = pool.load(context, R.raw.pisti, 1)

    fun play(event: FeedbackEvent, settings: GameSettings) {
        when (soundChoice(event, settings.soundOn, settings.pistiVoiceOn)) {
            SoundChoice.NONE -> Unit
            SoundChoice.PISTI_CHIME -> pool.play(pistiChime, VOLUME, VOLUME, 1, 0, NORMAL_RATE)
            SoundChoice.NORMAL -> playSound(event)
        }
        if (settings.vibrationOn && event == FeedbackEvent.YOUR_TURN) vibrate()
    }

    fun release() {
        handler.removeCallbacksAndMessages(null)
        pool.release()
    }

    private fun playSound(event: FeedbackEvent) {
        if (event == FeedbackEvent.DEALT) {
            playDeal()
            return
        }
        if (event == FeedbackEvent.CARD_PLAYED) {
            val rate = Random.nextFloat() * (MAX_CARD_RATE - MIN_CARD_RATE) + MIN_CARD_RATE
            pool.play(cardPlaced.random(), VOLUME, VOLUME, 1, 0, rate)
            return
        }
        val sound = sounds[event] ?: return
        pool.play(sound, VOLUME, VOLUME, 1, 0, NORMAL_RATE)
    }

    /** Kartlar tek tek dağıtılıyormuş gibi kısa kayma sesleri, her biri biraz farklı tonda. */
    private fun playDeal() {
        repeat(DEAL_CARD_SOUNDS) { index ->
            handler.postDelayed({
                val rate = Random.nextFloat() * (MAX_CARD_RATE - MIN_CARD_RATE) + MIN_CARD_RATE
                pool.play(dealSlides[index % dealSlides.size], DEAL_VOLUME, DEAL_VOLUME, 1, 0, rate)
            }, index * DEAL_INTERVAL_MS)
        }
    }

    private fun vibrate() {
        val target = vibrator ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            target.vibrate(VibrationEffect.createOneShot(TURN_VIBRATION_MS, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            // Android 8 öncesinde (ör. Android 5 tablet) titreşim efekti yok; süreyle titretilir.
            @Suppress("DEPRECATION")
            target.vibrate(TURN_VIBRATION_MS)
        }
    }

    private fun findVibrator(context: Context): Vibrator? {
        val found = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        return found?.takeIf { it.hasVibrator() }
    }

    private companion object {
        const val MAX_STREAMS = 4
        const val VOLUME = 1f
        const val NORMAL_RATE = 1f
        const val MIN_CARD_RATE = 0.94f
        const val MAX_CARD_RATE = 1.06f
        const val TURN_VIBRATION_MS = 300L
        const val DEAL_CARD_SOUNDS = 8
        const val DEAL_INTERVAL_MS = 90L
        const val DEAL_VOLUME = 0.7f
    }
}
