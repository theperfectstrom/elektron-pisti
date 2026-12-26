package com.elektron.pisti

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PistiTest {
    private fun c(suit: Suit, rank: Int) = Card(suit, rank)

    private val s5 = c(Suit.SPADES, 5)
    private val h5 = c(Suit.HEARTS, 5)
    private val d5 = c(Suit.DIAMONDS, 5)
    private val c7 = c(Suit.CLUBS, 7)
    private val h7 = c(Suit.HEARTS, 7)
    private val sJ = c(Suit.SPADES, RANK_JACK)
    private val hJ = c(Suit.HEARTS, RANK_JACK)
    private val sA = c(Suit.SPADES, RANK_ACE)
    private val hK = c(Suit.HEARTS, RANK_KING)
    private val club2 = c(Suit.CLUBS, RANK_TWO)
    private val diamond10 = c(Suit.DIAMONDS, RANK_TEN)

    private fun state(
        human: List<Card>,
        bot: List<Card>,
        pile: List<Card> = emptyList(),
        stock: List<Card> = emptyList(),
        turn: Int = HUMAN_SEAT,
        hidden: Int = 0,
        lastCapturer: Int = NO_SEAT,
    ) = GameState(
        phase = Phase.PLAYING,
        hands = listOf(human, bot),
        stock = stock,
        pile = pile,
        hiddenInPile = hidden,
        dealer = BOT_SEAT,
        turn = turn,
        target = 51,
        lastCapturer = lastCapturer,
        seen = pile.drop(hidden),
        botName = "Ayşe",
    )

    @Test
    fun deckHas52CardsWorth10PointsBesidesMostCards() {
        val deck = fullDeck()
        assertEquals(52, deck.size)
        // 4 as + 4 vale + sinek 2 (2) + karo 10 (3) = 13
        assertEquals(13, deck.sumOf { it.points })
    }

    @Test
    fun dealOpensFourCardsWithoutJackOnTopAndGivesFourEach() {
        repeat(200) { seed ->
            val game = Engine.newGame(Random(seed), target = 51)
            assertEquals(4, game.pile.size)
            assertFalse("Açık kart vale olmamalı", game.pile.last().isJack)
            assertEquals(3, game.hiddenInPile)
            assertEquals(listOf(4, 4), game.hands.map { it.size })
            assertEquals(40, game.stock.size)
            assertEquals(HUMAN_SEAT, game.turn)
            assertEquals(52, (game.hands.flatten() + game.pile + game.stock).toSet().size)
        }
    }

    @Test
    fun sameRankCapturesTheWholePile() {
        val start = state(human = listOf(h5, c7), bot = listOf(sA), pile = listOf(hK, c(Suit.CLUBS, 3), s5))
        val played = Engine.playCard(start, h5)
        assertEquals(Phase.CAPTURING, played.phase)
        val after = Engine.collect(played)
        assertEquals(4, after.captured[HUMAN_SEAT].size)
        assertTrue(after.pile.isEmpty())
        assertEquals(BOT_SEAT, after.turn)
        assertEquals(0, after.pistiCount[HUMAN_SEAT])
        assertEquals(HUMAN_SEAT, after.lastCapturer)
    }

    @Test
    fun differentRankJustAddsToPile() {
        val start = state(human = listOf(c7, h5), bot = listOf(sA), pile = listOf(s5))
        val after = Engine.playCard(start, c7)
        assertEquals(Phase.PLAYING, after.phase)
        assertEquals(listOf(s5, c7), after.pile)
        assertEquals(BOT_SEAT, after.turn)
    }

    @Test
    fun jackCapturesAnythingButIsPistiOnlyOnJack() {
        val onSingle = Engine.collect(Engine.playCard(state(human = listOf(sJ, h5), bot = listOf(sA), pile = listOf(c7)), sJ))
        assertEquals(0, onSingle.pistiPoints[HUMAN_SEAT])
        assertEquals(2, onSingle.captured[HUMAN_SEAT].size)
        val jackOnJack = Engine.collect(Engine.playCard(state(human = listOf(sJ, h5), bot = listOf(sA), pile = listOf(hJ)), sJ))
        assertEquals(Rules.JACK_PISTI_POINTS, jackOnJack.pistiPoints[HUMAN_SEAT])
        assertEquals(1, jackOnJack.pistiCount[HUMAN_SEAT])
    }

    @Test
    fun matchingASingleCardIsPisti() {
        val after = Engine.collect(Engine.playCard(state(human = listOf(h5, c7), bot = listOf(sA), pile = listOf(s5)), h5))
        assertEquals(Rules.PISTI_POINTS, after.pistiPoints[HUMAN_SEAT])
        assertEquals(1, after.pistiCount[HUMAN_SEAT])
        assertEquals(Capture(HUMAN_SEAT, cards = 2, points = 10, pisti = 10, serial = 1), after.lastCapture)
        assertEquals("Pişti yaptın!", announcement(after)?.title)
    }

    @Test
    fun capturingHiddenOpeningCardsRevealsThem() {
        val hiddenCard = c(Suit.CLUBS, 4)
        val start = state(human = listOf(h5, c7), bot = listOf(sA), pile = listOf(hiddenCard, s5), hidden = 1)
        assertFalse(hiddenCard in start.seen)
        val after = Engine.collect(Engine.playCard(start, h5))
        assertTrue(hiddenCard in after.seen)
        assertEquals(0, after.hiddenInPile)
        assertEquals(listOf(hiddenCard), after.lastCapture?.revealed)
        assertEquals("Aldığın kapalı kartlar", revealTitle(after))
        // Sonraki alımda açılacak kapalı kart kalmaz.
        assertNull(revealTitle(after.copy(lastCapture = after.lastCapture?.copy(revealed = emptyList()))))
    }

    @Test
    fun emptyHandsAreRefilledFromStockNonDealerFirst() {
        val stock = fullDeck().filter { it !in listOf(h5, c7, sA, s5) }.take(8)
        val start = state(human = listOf(h5), bot = listOf(sA), pile = listOf(c7), stock = stock, turn = BOT_SEAT)
        val botPlayed = Engine.playCard(start, sA)
        val after = Engine.playCard(botPlayed, h5)
        assertEquals(listOf(4, 4), after.hands.map { it.size })
        assertTrue(after.stock.isEmpty())
        assertEquals(HUMAN_SEAT, after.turn)
    }

    @Test
    fun lastCapturerTakesTheRestAndRoundIsScored() {
        val start = state(human = listOf(h7), bot = listOf(club2), pile = listOf(diamond10), turn = BOT_SEAT, lastCapturer = HUMAN_SEAT)
        val afterBot = Engine.playCard(start, club2)
        val end = Engine.playCard(afterBot, h7)
        assertEquals(Phase.ROUND_OVER, end.phase)
        val scores = requireNotNull(end.roundScores)
        // İnsan son alan olduğu için yerdeki 3 kartı (karo 10, sinek 2, kupa 7) alır.
        assertEquals(3, scores[HUMAN_SEAT].cards)
        assertEquals(3, scores[HUMAN_SEAT].diamondTen)
        assertEquals(2, scores[HUMAN_SEAT].clubTwo)
        assertEquals(3, scores[HUMAN_SEAT].mostCards)
        assertEquals(8, scores[HUMAN_SEAT].total)
        assertEquals(listOf(8, 0), end.scores)
    }

    @Test
    fun equalCardCountGivesNobodyTheThreePoints() {
        val scores = scoreRound(listOf(listOf(sA, h5), listOf(c7, hK)), listOf(0, 10))
        assertEquals(0, scores[HUMAN_SEAT].mostCards)
        assertEquals(0, scores[BOT_SEAT].mostCards)
        assertEquals(1, scores[HUMAN_SEAT].total)
        assertEquals(10, scores[BOT_SEAT].total)
    }

    @Test
    fun gameEndsWhenTargetReachedAndContinuesOnTie() {
        val start = state(human = listOf(h7), bot = listOf(club2), pile = listOf(diamond10), turn = BOT_SEAT, lastCapturer = HUMAN_SEAT)
            .copy(scores = listOf(45, 40))
        val end = Engine.playCard(Engine.playCard(start, club2), h7)
        assertEquals(Phase.GAME_OVER, end.phase)
        assertEquals("Oyunu kazandın!", roundResult(end).title)
        val tied = start.copy(scores = listOf(43, 51))
        val tiedEnd = Engine.playCard(Engine.playCard(tied, club2), h7)
        assertEquals(listOf(51, 51), tiedEnd.scores)
        assertEquals(Phase.ROUND_OVER, tiedEnd.phase)
    }

    @Test
    fun fullGamesFinishForEveryDifficultyAndNoCardIsLost() {
        for (difficulty in Difficulty.entries) {
            repeat(15) { seed ->
                val random = Random(seed)
                var game = Engine.newGame(random, target = 51)
                var steps = 0
                while (game.phase != Phase.GAME_OVER) {
                    if (game.phase == Phase.PLAYING || game.phase == Phase.CAPTURING) {
                        val total = game.hands.sumOf { it.size } + game.stock.size + game.pile.size +
                            game.captured.sumOf { it.size }
                        assertEquals(52, total)
                    }
                    game = when (game.phase) {
                        Phase.CAPTURING -> Engine.collect(game)
                        Phase.ROUND_OVER -> Engine.nextRound(game, random)
                        else -> Engine.playCard(game, Bot.chooseCard(game, difficulty, random))
                    }
                    steps++
                    assertTrue("Oyun bitmedi", steps < 20000)
                }
                assertTrue(game.scores.max() >= 51)
            }
        }
    }

    @Test
    fun botTakesPistiAndPrefersMatchOverJack() {
        val pisti = state(human = listOf(sA), bot = listOf(h5, sJ, c7), pile = listOf(s5), turn = BOT_SEAT)
        assertEquals(h5, Bot.chooseCard(pisti, Difficulty.NORMAL))
        val bigPile = state(human = listOf(sA), bot = listOf(hJ, c7, d5), pile = listOf(club2, diamond10, h5, sA), turn = BOT_SEAT)
        assertEquals(hJ, Bot.chooseCard(bigPile, Difficulty.NORMAL))
    }

    @Test
    fun botDoesNotLeadAJackOrAValuableCardOnAnEmptyPile() {
        val start = state(human = listOf(c7, h7, d5, s5), bot = listOf(sJ, sA, hK, c(Suit.CLUBS, 3)), turn = BOT_SEAT)
        val card = Bot.chooseCard(start, Difficulty.HARD)
        assertNotEquals(sJ, card)
        assertNotEquals(sA, card)
    }

    @Test
    fun veryHardBotSolvesTheLastDealExactly() {
        // Deste bitti, her şey görüldü. İnsanın elinde kupa 5 ve sinek 7 var. Yerde maça 5.
        // Bot karo 5 ile alırsa pişti yapar (10 puan); vale ile alırsa pişti olmaz.
        val known = listOf(s5, h5, c7, d5, sJ)
        val seen = fullDeck() - known.toSet() + s5
        val start = state(human = listOf(h5, c7), bot = listOf(d5, sJ), pile = listOf(s5), turn = BOT_SEAT)
            .copy(seen = seen, captured = listOf(emptyList(), fullDeck() - known.toSet()))
        assertTrue(Endgame.solvable(start))
        assertEquals(d5, Bot.chooseCard(start, Difficulty.VERY_HARD))
    }

    @Test
    fun endgameWaitsWhileOpeningCardsAreHidden() {
        val start = state(human = listOf(h5), bot = listOf(d5), pile = listOf(c7, s5), turn = BOT_SEAT, hidden = 1)
        assertFalse(Endgame.solvable(start))
        assertNull(Endgame.bestMove(start))
    }

    @Test
    fun opponentNameIsPickedPerGameAndKeptBetweenRounds() {
        val names = (0 until 30).map { Engine.newGame(Random(it), target = 51).botName }.toSet()
        assertTrue(names.all { it in OPPONENTS.map { it.name } })
        assertTrue(names.size > 3)
        val game = Engine.newGame(Random(3), target = 51)
        assertEquals(game.botName, Engine.nextRound(game, Random(4)).botName)
    }

    @Test
    fun settingsFallBackToTheChosenDefaults() {
        val broken = parseSettings("YOK", null, "ACAYIP", null, null, messageSeconds = 99, cardFaceName = "SIMPLE")
        assertEquals(GameSettings(), broken)
        assertEquals(CardFaceStyle.ENGLISH, broken.cardFace)
        assertEquals(Difficulty.VERY_HARD, broken.difficulty)
        assertEquals(TableCardSize.EXTRA_LARGE, broken.tableCardSize)
        assertEquals(51, broken.length.target)
        assertEquals(GameLength.LONG, parseSettings(null, null, "LONG", null, null).length)
        assertEquals(151, GameLength.LONG.target)
        assertTrue(GameSettings().showOpponentRevealed)
        assertFalse(parseSettings(null, null, null, null, null, showOpponentRevealed = false).showOpponentRevealed)
    }

    @Test
    fun soundsFollowTheTable() {
        val start = state(human = listOf(h5, c7), bot = listOf(sA), pile = listOf(s5))
        val played = Engine.playCard(start, h5)
        assertTrue(FeedbackEvent.CARD_PLAYED in feedbackEvents(start, played))
        val collected = Engine.collect(played)
        val events = feedbackEvents(played, collected)
        assertTrue(FeedbackEvent.CAPTURE_WON in events)
        assertTrue(FeedbackEvent.PISTI_MALE in events)
        val random = Random(9)
        val over = Engine.newGame(random, target = 51).copy(phase = Phase.ROUND_OVER, roundScores = scoreRound(listOf(emptyList(), emptyList()), listOf(0, 0)))
        assertTrue(FeedbackEvent.DEALT in feedbackEvents(over, Engine.nextRound(over, random)))
    }

    @Test
    fun cardImagesAreNamedLikeTheGeneratedFiles() {
        assertEquals("kart_hera_d10", cardImageName(diamond10, "hera"))
        assertEquals("kart_byron_c2", cardImageName(club2, "byron"))
        assertEquals("kart_bellot_sj", cardImageName(sJ, "bellot"))
        assertNull(CardFaceStyle.BIG.resourceSet)
    }

    @Test
    fun roundResultListsEveryScoreLine() {
        val start = state(human = listOf(h7), bot = listOf(club2), pile = listOf(diamond10), turn = BOT_SEAT, lastCapturer = HUMAN_SEAT)
        val end = Engine.playCard(Engine.playCard(start, club2), h7)
        val result = roundResult(end)
        assertEquals("Eli kazandın!", result.title)
        assertEquals(Triple("Karo 10", "3", "0"), result.rows.first { it.first == "Karo 10" })
        assertEquals(Triple("Bu el", "8", "0"), result.rows.last())
        assertEquals("8 : 0", result.score)
    }

    @Test
    fun soundsWaitForTheCardToLand() {
        assertEquals(PLAY_MS.toLong(), soundDelayMs(FeedbackEvent.CARD_PLAYED, animationsOn = true))
        assertEquals(PLAY_MS.toLong(), soundDelayMs(FeedbackEvent.YOUR_TURN, animationsOn = true))
        assertEquals(0L, soundDelayMs(FeedbackEvent.CARD_PLAYED, animationsOn = false))
        assertEquals(DEAL_SOUND_DELAY_MS, soundDelayMs(FeedbackEvent.DEALT, animationsOn = false))
        assertEquals(0L, soundDelayMs(FeedbackEvent.PISTI_MALE, animationsOn = true))
    }

    @Test
    fun pistiVoiceFollowsWhoMadeIt() {
        val female = state(human = listOf(sA), bot = listOf(h5)).copy(botName = "Ayşe", botFemale = true)
        assertEquals(FeedbackEvent.PISTI_FEMALE, pistiVoice(female, BOT_SEAT))
        assertEquals(FeedbackEvent.PISTI_MALE, pistiVoice(female, HUMAN_SEAT))
        assertEquals(FeedbackEvent.PISTI_MALE, pistiVoice(female.copy(botName = "Can", botFemale = false), BOT_SEAT))
        val game = Engine.newGame(Random(1), target = 51, opponent = Opponent("Zeynep", true))
        assertTrue(Engine.nextRound(game, Random(2)).botFemale)
        assertTrue(OPPONENTS.none { it.name == "Deniz" })
        assertTrue(GameSettings().pistiVoiceOn)
        assertFalse(parseSettings(null, null, null, null, null, pistiVoiceOn = false).pistiVoiceOn)
    }

    @Test
    fun winnerShoutsAtGameEnd() {
        val start = state(human = listOf(h7), bot = listOf(club2), pile = listOf(diamond10), turn = BOT_SEAT, lastCapturer = HUMAN_SEAT)
            .copy(scores = listOf(45, 40))
        val afterBot = Engine.playCard(start, club2)
        val end = Engine.playCard(afterBot, h7)
        val events = feedbackEvents(afterBot, end)
        assertTrue(FeedbackEvent.GAME_WON in events)
        assertTrue(FeedbackEvent.WINNER_MALE in events)
        val femaleBot = end.copy(botFemale = true)
        assertEquals(FeedbackEvent.WINNER_FEMALE, winnerVoice(femaleBot, BOT_SEAT))
        assertEquals(FeedbackEvent.WINNER_MALE, winnerVoice(femaleBot, HUMAN_SEAT))
    }

    @Test
    fun pilePointsCountOnlyVisibleCards() {
        val start = state(human = listOf(c7), bot = listOf(h5), pile = listOf(sA, club2, diamond10, hK), hidden = 3)
        assertEquals(0, start.visiblePilePoints())
        val opened = start.copy(hiddenInPile = 0)
        assertEquals(6, opened.visiblePilePoints())
        assertEquals(1.2f, TableCardSize.HUGE.scale)
    }

    @Test
    fun voiceReactionsDoNotDependOnCardSounds() {
        // Kart sesleri kapalı, sesli tepkiler açık: "Hahay pişti" ve kazanan sesi yine çalar.
        assertEquals(SoundChoice.NORMAL, soundChoice(FeedbackEvent.PISTI_FEMALE, soundOn = false, voiceOn = true))
        assertEquals(SoundChoice.NORMAL, soundChoice(FeedbackEvent.WINNER_MALE, soundOn = false, voiceOn = true))
        assertEquals(SoundChoice.NONE, soundChoice(FeedbackEvent.CARD_PLAYED, soundOn = false, voiceOn = true))
        assertEquals(SoundChoice.NONE, soundChoice(FeedbackEvent.GAME_WON, soundOn = false, voiceOn = true))
        // Sesli tepkiler kapalı: pişti zili ve oyun sonu müziği "Ses" ayarına bağlı.
        assertEquals(SoundChoice.PISTI_CHIME, soundChoice(FeedbackEvent.PISTI_MALE, soundOn = true, voiceOn = false))
        assertEquals(SoundChoice.NONE, soundChoice(FeedbackEvent.PISTI_MALE, soundOn = false, voiceOn = false))
        assertEquals(SoundChoice.NORMAL, soundChoice(FeedbackEvent.GAME_LOST, soundOn = true, voiceOn = false))
        assertEquals(SoundChoice.NONE, soundChoice(FeedbackEvent.WINNER_FEMALE, soundOn = true, voiceOn = false))
        // İkisi de açık: kazananın sesi müziğin yerine çalar.
        assertEquals(SoundChoice.NONE, soundChoice(FeedbackEvent.GAME_WON, soundOn = true, voiceOn = true))
    }
}
