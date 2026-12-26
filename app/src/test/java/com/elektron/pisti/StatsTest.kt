package com.elektron.pisti

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StatsTest {
    private val playing = Engine.newGame(Random(1), target = 51)

    /** Toplamı [total] olan döküm; kalan puan aslardan gelir. */
    private fun score(total: Int, most: Int = 0, diamondTen: Int = 0, clubTwo: Int = 0) = RoundScore(
        cards = 26,
        mostCards = most,
        aces = total - most - diamondTen - clubTwo,
        jacks = 0,
        clubTwo = clubTwo,
        diamondTen = diamondTen,
        pisti = 0,
    )

    private fun roundOver(
        human: RoundScore,
        bot: RoundScore,
        phase: Phase = Phase.ROUND_OVER,
        scores: List<Int> = listOf(0, 0),
        humanPistis: Int = 0,
    ) = playing.copy(
        phase = phase,
        roundScores = listOf(human, bot),
        scores = scores,
        pistiCount = listOf(humanPistis, 0),
    )

    private fun capture(seat: Int, pisti: Int, cards: Int = 2, serial: Int = 1) =
        playing.copy(lastCapture = Capture(seat, cards, points = pisti, pisti = pisti, serial = serial))

    @Test
    fun capturesCountPistisAndBiggestPile() {
        var stats = Stats().afterTransition(playing, capture(HUMAN_SEAT, Rules.PISTI_POINTS), Difficulty.NORMAL)
        val jack = capture(HUMAN_SEAT, Rules.JACK_PISTI_POINTS, serial = 2)
        stats = stats.afterTransition(capture(HUMAN_SEAT, Rules.PISTI_POINTS), jack, Difficulty.NORMAL)
        stats = stats.afterTransition(jack, capture(HUMAN_SEAT, 0, cards = 9, serial = 3), Difficulty.NORMAL)
        stats = stats.afterTransition(playing, capture(BOT_SEAT, Rules.PISTI_POINTS), Difficulty.NORMAL)
        assertEquals(2, stats.pistis)
        assertEquals(1, stats.jackPistis)
        assertEquals(1, stats.botPistis)
        assertEquals(9, stats.biggestCapture)
    }

    @Test
    fun sameCaptureIsNotCountedTwice() {
        val captured = capture(HUMAN_SEAT, Rules.PISTI_POINTS)
        val stats = Stats().afterTransition(playing, captured, Difficulty.NORMAL)
        assertEquals(stats, stats.afterTransition(captured, captured.copy(turn = BOT_SEAT), Difficulty.NORMAL))
    }

    @Test
    fun roundEndCountsResultAndCards() {
        val end = roundOver(score(8, most = 3, diamondTen = 3), score(5, clubTwo = 2), humanPistis = 2)
        val stats = Stats().afterTransition(playing, end, Difficulty.NORMAL)
        assertEquals(1, stats.roundsWon)
        assertEquals(8, stats.roundPointsTotal)
        assertEquals(8, stats.bestRoundScore)
        assertEquals(1, stats.mostCardsRounds)
        assertEquals(1, stats.diamondTens)
        assertEquals(0, stats.clubTwos)
        assertEquals(2, stats.bestPistisInRound)
        val drawn = stats.afterTransition(playing, roundOver(score(4), score(4)), Difficulty.NORMAL)
        assertEquals(1, drawn.roundsDrawn)
        assertEquals(6, average(drawn.roundPointsTotal, drawn.roundsPlayed))
    }

    @Test
    fun gameOverUpdatesStreakAndDifficulty() {
        val win = roundOver(score(10), score(3), Phase.GAME_OVER, scores = listOf(60, 40))
        val stats = Stats().afterTransition(playing, win, Difficulty.VERY_HARD)
        assertEquals(1, stats.gamesWon)
        assertEquals(1, stats.currentStreak)
        assertEquals(60, stats.bestGameScore)
        assertEquals(1, stats.wonByDifficulty[Difficulty.VERY_HARD.ordinal])
        val loss = roundOver(score(3), score(10), Phase.GAME_OVER, scores = listOf(30, 55))
        val after = stats.afterTransition(playing, loss, Difficulty.EASY)
        assertEquals(0, after.currentStreak)
        assertEquals(1, after.bestStreak)
        assertEquals(1, after.lostByDifficulty[Difficulty.EASY.ordinal])
        assertEquals(after, after.afterTransition(loss, loss, Difficulty.EASY))
    }

    @Test
    fun percentAndAverageHandleZero() {
        assertNull(percent(1, 0))
        assertNull(average(5, 0))
        assertEquals(33, percent(1, 3))
    }

    @Test
    fun speedSettingKeepsSlowAndVeryFast() {
        assertEquals(BotSpeed.SLOW, parseSettings(null, "SLOW", null, null, null).speed)
        assertEquals(BotSpeed.VERY_FAST, parseSettings(null, "VERY_FAST", null, null, null).speed)
    }

    @Test
    fun cornerSizeSettingIsStored() {
        assertEquals(CornerSize.LARGE, parseSettings(null, null, null, null, null).cornerSize)
        assertEquals(CornerSize.HUGE, parseSettings(null, null, null, null, null, cornerSizeName = "HUGE").cornerSize)
    }

    @Test
    fun numberCardsHaveOnePipPerValue() {
        for (rank in 2..10) {
            val spots = pipSpots(rank)
            assertEquals(rank, spots.size)
            assertEquals(rank, spots.toSet().size)
            spots.forEach { assertTrue(it.x in 0f..1f && it.y in 0f..1f) }
        }
        assertTrue(pipSpots(RANK_ACE).isEmpty())
        assertTrue(pipSpots(RANK_KING).isEmpty())
    }

    @Test
    fun statsScreenReturnsHome() {
        assertEquals(Screen.HOME, backTarget(Screen.STATS, Screen.HOME))
    }
}
