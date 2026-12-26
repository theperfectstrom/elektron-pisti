package com.elektron.pisti

/** Oyuncunun (insan) birikmiş istatistikleri; yalnız cihazda saklanır. */
data class Stats(
    val gamesWon: Int = 0,
    val gamesLost: Int = 0,
    val gamesAbandoned: Int = 0,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    /** Bitirilen oyunlarda ulaşılan en yüksek toplam puan. */
    val bestGameScore: Int = 0,
    /** [Difficulty.ordinal] sırasıyla. */
    val wonByDifficulty: List<Int> = perDifficulty(),
    val lostByDifficulty: List<Int> = perDifficulty(),
    val roundsWon: Int = 0,
    val roundsLost: Int = 0,
    val roundsDrawn: Int = 0,
    /** Ortalama el puanı için bütün ellerde toplanan puan. */
    val roundPointsTotal: Int = 0,
    val bestRoundScore: Int = 0,
    /** Kart çoğunluğunu (3 puan) aldığın eller. */
    val mostCardsRounds: Int = 0,
    val pistis: Int = 0,
    val jackPistis: Int = 0,
    val botPistis: Int = 0,
    val bestPistisInRound: Int = 0,
    val diamondTens: Int = 0,
    val clubTwos: Int = 0,
    /** Tek seferde alınan en büyük yığın (kart sayısı). */
    val biggestCapture: Int = 0,
) {
    val gamesPlayed: Int
        get() = gamesWon + gamesLost

    val roundsPlayed: Int
        get() = roundsWon + roundsLost + roundsDrawn
}

fun perDifficulty(): List<Int> = List(Difficulty.entries.size) { 0 }

/** Yüzde, tam sayıya yuvarlanmış; [total] sıfırsa null (gösterilecek oran yok). */
fun percent(part: Int, total: Int): Int? =
    if (total <= 0) null else Math.round(part * 100f / total)

/** Ortalama, tam sayıya yuvarlanmış; [count] sıfırsa null. */
fun average(sum: Int, count: Int): Int? =
    if (count <= 0) null else Math.round(sum.toFloat() / count)

/** Durum geçişinden istatistik çıkarır: yığın alımı, el sonu ve oyun sonu. */
fun Stats.afterTransition(old: GameState, new: GameState, difficulty: Difficulty): Stats {
    var stats = this
    val capture = new.lastCapture
    if (capture != null && capture != old.lastCapture) stats = stats.withCapture(capture)
    if (!old.isOver() && new.isOver()) stats = stats.withRound(new)
    if (old.phase != Phase.GAME_OVER && new.phase == Phase.GAME_OVER) stats = stats.withGame(new, difficulty)
    return stats
}

/** Bitmemiş oyun yerine yeni oyun açıldı. */
fun Stats.afterAbandon(): Stats = copy(gamesAbandoned = gamesAbandoned + 1)

private fun Stats.withCapture(capture: Capture): Stats {
    val pisti = capture.pisti > 0
    if (capture.seat != HUMAN_SEAT) return copy(botPistis = botPistis + if (pisti) 1 else 0)
    return copy(
        pistis = pistis + if (pisti) 1 else 0,
        jackPistis = jackPistis + if (capture.pisti == Rules.JACK_PISTI_POINTS) 1 else 0,
        biggestCapture = maxOf(biggestCapture, capture.cards),
    )
}

private fun Stats.withRound(state: GameState): Stats {
    val scores = state.roundScores ?: return this
    val human = scores[HUMAN_SEAT]
    val bot = scores[BOT_SEAT]
    return copy(
        roundsWon = roundsWon + if (human.total > bot.total) 1 else 0,
        roundsLost = roundsLost + if (human.total < bot.total) 1 else 0,
        roundsDrawn = roundsDrawn + if (human.total == bot.total) 1 else 0,
        roundPointsTotal = roundPointsTotal + human.total,
        bestRoundScore = maxOf(bestRoundScore, human.total),
        mostCardsRounds = mostCardsRounds + if (human.mostCards > 0) 1 else 0,
        bestPistisInRound = maxOf(bestPistisInRound, state.pistiCount[HUMAN_SEAT]),
        diamondTens = diamondTens + if (human.diamondTen > 0) 1 else 0,
        clubTwos = clubTwos + if (human.clubTwo > 0) 1 else 0,
    )
}

private fun Stats.withGame(state: GameState, difficulty: Difficulty): Stats {
    val won = Engine.winnerSeat(state) == HUMAN_SEAT
    val streak = if (won) currentStreak + 1 else 0
    val wonBy = wonByDifficulty.toMutableList()
    val lostBy = lostByDifficulty.toMutableList()
    if (won) wonBy[difficulty.ordinal] += 1 else lostBy[difficulty.ordinal] += 1
    return copy(
        gamesWon = gamesWon + if (won) 1 else 0,
        gamesLost = gamesLost + if (won) 0 else 1,
        currentStreak = streak,
        bestStreak = maxOf(bestStreak, streak),
        bestGameScore = maxOf(bestGameScore, state.scores[HUMAN_SEAT]),
        wonByDifficulty = wonBy,
        lostByDifficulty = lostBy,
    )
}
