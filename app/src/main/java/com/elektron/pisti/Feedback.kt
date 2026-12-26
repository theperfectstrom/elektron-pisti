package com.elektron.pisti

/** Oyuncuya ses ya da titreşimle bildirilen anlar. */
enum class FeedbackEvent {
    DEALT,
    YOUR_TURN,
    CARD_PLAYED,
    CAPTURE_WON,
    CAPTURE_LOST,
    /** Pişti: sen ya da erkek rakip yaptıysa erkek, kadın rakip yaptıysa kadın sesiyle "Hahay pişti!". */
    PISTI_MALE,
    PISTI_FEMALE,
    ROUND_GOOD,
    ROUND_BAD,
    GAME_WON,
    GAME_LOST,
    /** Oyun sonu kazananın sesi: sen ya da erkek rakip kazandıysa erkek, kadın rakip kazandıysa kadın. */
    WINNER_MALE,
    WINNER_FEMALE,
}

/** Bir olayda ne çalınacağı: hiçbiri, olayın kendi sesi ya da (sesli tepki kapalıyken) pişti zili. */
enum class SoundChoice { NONE, NORMAL, PISTI_CHIME }

/**
 * "Ses" ayarı kart, dağıtım, sıra ve müzik seslerini; "Sesli tepkiler" ayarı "Hahay pişti!" ve
 * kazanan sesini ayrı ayrı yönetir: biri kapanınca öteki susmaz. Oyun sonunda sesli tepki açıksa
 * kazananın sesi müziğin yerine çalar.
 */
fun soundChoice(event: FeedbackEvent, soundOn: Boolean, voiceOn: Boolean): SoundChoice = when (event) {
    FeedbackEvent.PISTI_MALE, FeedbackEvent.PISTI_FEMALE -> when {
        voiceOn -> SoundChoice.NORMAL
        soundOn -> SoundChoice.PISTI_CHIME
        else -> SoundChoice.NONE
    }
    FeedbackEvent.WINNER_MALE, FeedbackEvent.WINNER_FEMALE -> if (voiceOn) SoundChoice.NORMAL else SoundChoice.NONE
    FeedbackEvent.GAME_WON, FeedbackEvent.GAME_LOST -> if (soundOn && !voiceOn) SoundChoice.NORMAL else SoundChoice.NONE
    else -> if (soundOn) SoundChoice.NORMAL else SoundChoice.NONE
}

/** Pişti sesinin cinsiyeti: oyuncunun sesi erkek, rakibinki adına göre. */
fun pistiVoice(state: GameState, seat: Int): FeedbackEvent =
    if (seat == BOT_SEAT && state.botFemale) FeedbackEvent.PISTI_FEMALE else FeedbackEvent.PISTI_MALE

/** Oyun sonu kazananın sesi; cinsiyet pişti sesindeki gibi belirlenir. */
fun winnerVoice(state: GameState, seat: Int): FeedbackEvent =
    if (seat == BOT_SEAT && state.botFemale) FeedbackEvent.WINNER_FEMALE else FeedbackEvent.WINNER_MALE

/** Sıra insandaysa ve bir kart seçmesi bekleniyorsa true. */
fun humanMustAct(state: GameState): Boolean =
    state.phase == Phase.PLAYING && state.turn == HUMAN_SEAT

/** İki durum arasındaki geçişte oyuncuya bildirilecek anlar; sırayla çalınır. */
fun feedbackEvents(old: GameState, new: GameState): List<FeedbackEvent> {
    val events = mutableListOf<FeedbackEvent>()
    val newDeal = new.phase == Phase.PLAYING && new.hands.all { it.size == Rules.HAND_SIZE } &&
        new.hands != old.hands
    if (newDeal) events += FeedbackEvent.DEALT
    if (new.seen.size > old.seen.size && new.pile.size > old.pile.size) events += FeedbackEvent.CARD_PLAYED
    val capture = new.lastCapture
    if (capture != null && capture != old.lastCapture) {
        events += if (capture.seat == HUMAN_SEAT) FeedbackEvent.CAPTURE_WON else FeedbackEvent.CAPTURE_LOST
        if (capture.pisti > 0) events += pistiVoice(new, capture.seat)
    }
    if (new.phase == Phase.ROUND_OVER && old.phase != Phase.ROUND_OVER) {
        val scores = requireNotNull(new.roundScores)
        events += if (scores[HUMAN_SEAT].total >= scores[BOT_SEAT].total) FeedbackEvent.ROUND_GOOD else FeedbackEvent.ROUND_BAD
    }
    if (new.phase == Phase.GAME_OVER && old.phase != Phase.GAME_OVER) {
        val winner = Engine.winnerSeat(new)
        events += if (winner == HUMAN_SEAT) FeedbackEvent.GAME_WON else FeedbackEvent.GAME_LOST
        events += winnerVoice(new, winner)
    }
    if (humanMustAct(new) && !humanMustAct(old)) events += FeedbackEvent.YOUR_TURN
    return events
}

/** Dağıtım sesi, masa ilk kez çizilene kadar bekler (yavaş cihazda ilk çizim gecikir). */
const val DEAL_SOUND_DELAY_MS = 350L

/**
 * Sesin ne kadar sonra çalınacağı: kart ve "sıra sende" sesi, kart kayarak yerine oturunca; dağıtım sesi masa
 * görününce. Böylece ses görüntünün önüne geçmez. Diğer anlar hemen bildirilir.
 */
fun soundDelayMs(event: FeedbackEvent, animationsOn: Boolean): Long = when (event) {
    FeedbackEvent.CARD_PLAYED, FeedbackEvent.YOUR_TURN -> if (animationsOn) PLAY_MS.toLong() else 0L
    FeedbackEvent.DEALT -> DEAL_SOUND_DELAY_MS
    else -> 0L
}
