package com.elektron.pisti

import android.content.Context

/** Ayarları SharedPreferences'ta saklar; okuma çağıranın IO iş parçacığında yapılmalı. */
class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): GameSettings = parseSettings(
        difficultyName = prefs.getString(KEY_DIFFICULTY, null),
        speedName = prefs.getString(KEY_SPEED, null),
        lengthName = prefs.getString(KEY_LENGTH, null),
        cardSizeName = prefs.getString(KEY_CARD_SIZE, null),
        fourColorDeck = storedBoolean(KEY_FOUR_COLOR),
        soundOn = storedBoolean(KEY_SOUND),
        vibrationOn = storedBoolean(KEY_VIBRATION),
        tableCardSizeName = prefs.getString(KEY_TABLE_CARD_SIZE, null),
        cardTextSizeName = prefs.getString(KEY_CARD_TEXT_SIZE, null),
        tableThemeName = prefs.getString(KEY_TABLE_THEME, null),
        cardBackName = prefs.getString(KEY_CARD_BACK, null),
        cardFaceName = prefs.getString(KEY_CARD_FACE, null),
        handLayoutName = prefs.getString(KEY_HAND_LAYOUT, null),
        animationsOn = storedBoolean(KEY_ANIMATIONS),
        messageSeconds = if (prefs.contains(KEY_MESSAGE_SECONDS)) prefs.getInt(KEY_MESSAGE_SECONDS, 0) else null,
        showScoreOnTable = storedBoolean(KEY_SCORE_ON_TABLE),
        cornerSizeName = prefs.getString(KEY_CORNER_SIZE, null),
        showOpponentRevealed = storedBoolean(KEY_OPPONENT_REVEALED),
        pistiVoiceOn = storedBoolean(KEY_PISTI_VOICE),
    )

    private fun storedBoolean(key: String): Boolean? =
        if (prefs.contains(key)) prefs.getBoolean(key, false) else null

    /** apply() diske arka planda yazar. */
    fun save(settings: GameSettings) {
        prefs.edit()
            .putString(KEY_DIFFICULTY, settings.difficulty.name)
            .putString(KEY_SPEED, settings.speed.name)
            .putString(KEY_LENGTH, settings.length.name)
            .putString(KEY_CARD_SIZE, settings.cardSize.name)
            .putString(KEY_TABLE_CARD_SIZE, settings.tableCardSize.name)
            .putString(KEY_CARD_TEXT_SIZE, settings.cardTextSize.name)
            .putString(KEY_TABLE_THEME, settings.tableTheme.name)
            .putString(KEY_CARD_BACK, settings.cardBack.name)
            .putString(KEY_CARD_FACE, settings.cardFace.name)
            .putString(KEY_HAND_LAYOUT, settings.handLayout.name)
            .putBoolean(KEY_ANIMATIONS, settings.animationsOn)
            .putBoolean(KEY_FOUR_COLOR, settings.fourColorDeck)
            .putBoolean(KEY_SOUND, settings.soundOn)
            .putBoolean(KEY_VIBRATION, settings.vibrationOn)
            .putInt(KEY_MESSAGE_SECONDS, settings.messageSeconds)
            .putBoolean(KEY_SCORE_ON_TABLE, settings.showScoreOnTable)
            .putString(KEY_CORNER_SIZE, settings.cornerSize.name)
            .putBoolean(KEY_OPPONENT_REVEALED, settings.showOpponentRevealed)
            .putBoolean(KEY_PISTI_VOICE, settings.pistiVoiceOn)
            .apply()
    }

    private companion object {
        const val PREFS_NAME = "pisti_ayarlar"
        const val KEY_DIFFICULTY = "zorluk"
        const val KEY_SPEED = "bot_hizi"
        const val KEY_LENGTH = "oyun_uzunlugu"
        const val KEY_CARD_SIZE = "kart_boyutu"
        const val KEY_TABLE_CARD_SIZE = "yerdeki_kart_boyutu"
        const val KEY_CARD_TEXT_SIZE = "kart_yazisi"
        const val KEY_TABLE_THEME = "masa_rengi"
        const val KEY_CARD_BACK = "kart_sirti"
        const val KEY_CARD_FACE = "kart_yuzu"
        const val KEY_HAND_LAYOUT = "el_duzeni"
        const val KEY_ANIMATIONS = "animasyon"
        const val KEY_FOUR_COLOR = "dort_renk"
        const val KEY_SOUND = "ses"
        const val KEY_VIBRATION = "titresim"
        const val KEY_MESSAGE_SECONDS = "mesaj_suresi"
        const val KEY_SCORE_ON_TABLE = "skor_masada"
        const val KEY_CORNER_SIZE = "kose_boyutu"
        const val KEY_OPPONENT_REVEALED = "rakip_kapali_kartlar"
        const val KEY_PISTI_VOICE = "hahay_pisti_sesi"
    }
}
