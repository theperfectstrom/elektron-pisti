package com.elektron.pisti

import android.content.Context
import android.content.SharedPreferences

/** İstatistikleri ayarlardan ayrı SharedPreferences dosyasında saklar; okuma IO iş parçacığında yapılmalı. */
class StatsStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): Stats = Stats(
        gamesWon = int(KEY_GAMES_WON),
        gamesLost = int(KEY_GAMES_LOST),
        gamesAbandoned = int(KEY_GAMES_ABANDONED),
        currentStreak = int(KEY_CURRENT_STREAK),
        bestStreak = int(KEY_BEST_STREAK),
        bestGameScore = int(KEY_BEST_GAME),
        wonByDifficulty = Difficulty.entries.map { int(KEY_WON_PREFIX + it.name) },
        lostByDifficulty = Difficulty.entries.map { int(KEY_LOST_PREFIX + it.name) },
        roundsWon = int(KEY_ROUNDS_WON),
        roundsLost = int(KEY_ROUNDS_LOST),
        roundsDrawn = int(KEY_ROUNDS_DRAWN),
        roundPointsTotal = int(KEY_ROUND_POINTS),
        bestRoundScore = int(KEY_BEST_ROUND),
        mostCardsRounds = int(KEY_MOST_CARDS),
        pistis = int(KEY_PISTIS),
        jackPistis = int(KEY_JACK_PISTIS),
        botPistis = int(KEY_BOT_PISTIS),
        bestPistisInRound = int(KEY_BEST_PISTIS),
        diamondTens = int(KEY_DIAMOND_TENS),
        clubTwos = int(KEY_CLUB_TWOS),
        biggestCapture = int(KEY_BIGGEST_CAPTURE),
    )

    private fun int(key: String): Int = prefs.getInt(key, 0)

    /** apply() diske arka planda yazar. */
    fun save(stats: Stats) {
        val editor = prefs.edit()
            .putInt(KEY_GAMES_WON, stats.gamesWon)
            .putInt(KEY_GAMES_LOST, stats.gamesLost)
            .putInt(KEY_GAMES_ABANDONED, stats.gamesAbandoned)
            .putInt(KEY_CURRENT_STREAK, stats.currentStreak)
            .putInt(KEY_BEST_STREAK, stats.bestStreak)
            .putInt(KEY_BEST_GAME, stats.bestGameScore)
            .putInt(KEY_ROUNDS_WON, stats.roundsWon)
            .putInt(KEY_ROUNDS_LOST, stats.roundsLost)
            .putInt(KEY_ROUNDS_DRAWN, stats.roundsDrawn)
            .putInt(KEY_ROUND_POINTS, stats.roundPointsTotal)
            .putInt(KEY_BEST_ROUND, stats.bestRoundScore)
            .putInt(KEY_MOST_CARDS, stats.mostCardsRounds)
            .putInt(KEY_PISTIS, stats.pistis)
            .putInt(KEY_JACK_PISTIS, stats.jackPistis)
            .putInt(KEY_BOT_PISTIS, stats.botPistis)
            .putInt(KEY_BEST_PISTIS, stats.bestPistisInRound)
            .putInt(KEY_DIAMOND_TENS, stats.diamondTens)
            .putInt(KEY_CLUB_TWOS, stats.clubTwos)
            .putInt(KEY_BIGGEST_CAPTURE, stats.biggestCapture)
        Difficulty.entries.forEach { putDifficulty(editor, it, stats) }
        editor.apply()
    }

    private fun putDifficulty(editor: SharedPreferences.Editor, difficulty: Difficulty, stats: Stats) {
        editor.putInt(KEY_WON_PREFIX + difficulty.name, stats.wonByDifficulty[difficulty.ordinal])
        editor.putInt(KEY_LOST_PREFIX + difficulty.name, stats.lostByDifficulty[difficulty.ordinal])
    }

    private companion object {
        const val PREFS_NAME = "pisti_istatistik"
        const val KEY_GAMES_WON = "oyun_kazanilan"
        const val KEY_GAMES_LOST = "oyun_kaybedilen"
        const val KEY_GAMES_ABANDONED = "oyun_yarida"
        const val KEY_CURRENT_STREAK = "seri"
        const val KEY_BEST_STREAK = "en_uzun_seri"
        const val KEY_BEST_GAME = "en_yuksek_oyun"
        const val KEY_WON_PREFIX = "kazanilan_"
        const val KEY_LOST_PREFIX = "kaybedilen_"
        const val KEY_ROUNDS_WON = "el_kazanilan"
        const val KEY_ROUNDS_LOST = "el_kaybedilen"
        const val KEY_ROUNDS_DRAWN = "el_berabere"
        const val KEY_ROUND_POINTS = "el_puan_toplami"
        const val KEY_BEST_ROUND = "en_yuksek_el"
        const val KEY_MOST_CARDS = "kart_cogunlugu"
        const val KEY_PISTIS = "pisti"
        const val KEY_JACK_PISTIS = "vale_pisti"
        const val KEY_BOT_PISTIS = "rakip_pisti"
        const val KEY_BEST_PISTIS = "elde_en_cok_pisti"
        const val KEY_DIAMOND_TENS = "karo_10"
        const val KEY_CLUB_TWOS = "sinek_2"
        const val KEY_BIGGEST_CAPTURE = "en_buyuk_yigin"
    }
}
