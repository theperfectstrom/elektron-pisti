package com.elektron.pisti

import kotlin.random.Random

/** CAPTURING: alan kart yığının üstüne kondu, toplanmayı bekliyor (oyuncu ne olduğunu görsün). */
enum class Phase { PLAYING, CAPTURING, ROUND_OVER, GAME_OVER }

const val HUMAN_SEAT = 0
const val BOT_SEAT = 1
const val NO_SEAT = -1

/** Rakip; cinsiyeti "Hahay pişti!" sesinin kadın ya da erkek olmasını belirler. */
data class Opponent(val name: String, val female: Boolean)

/** Rakip her yeni oyunda bu listeden rastgele seçilir (cinsiyeti belirsiz ad yok). */
val OPPONENTS = listOf(
    Opponent("Can", false), Opponent("Ayşe", true), Opponent("Mehmet", false), Opponent("Zeynep", true),
    Opponent("Ali", false), Opponent("Elif", true), Opponent("Hasan", false), Opponent("Fatma", true),
    Opponent("Mustafa", false), Opponent("Emine", true), Opponent("Ahmet", false), Opponent("Hatice", true),
    Opponent("Hüseyin", false), Opponent("Selin", true), Opponent("Murat", false), Opponent("Ece", true),
    Opponent("Kemal", false), Opponent("Leyla", true), Opponent("Osman", false), Opponent("Nur", true),
)

/**
 * Son yığın alımı; masada "+puan", pişti balonu ve ilk alımda açılan kapalı kartlar için.
 * [revealed]: alttaki kapalı açılış kartları; kural gereği ilk alımda herkese gösterilir.
 * [serial] her alımda artar.
 */
data class Capture(
    val seat: Int,
    val cards: Int,
    val points: Int,
    val pisti: Int,
    val serial: Int,
    val revealed: List<Card> = emptyList(),
)

data class GameState(
    val phase: Phase,
    val hands: List<List<Card>>,
    /** Dağıtılmayı bekleyen kartlar. */
    val stock: List<Card>,
    /** Yerdeki yığın; son eleman en üstteki (görünen) kart. */
    val pile: List<Card>,
    /** Yığının altındaki kapalı açılış kartları; ilk alımda açılır. */
    val hiddenInPile: Int,
    val dealer: Int,
    val turn: Int,
    val target: Int,
    val scores: List<Int> = List(Rules.PLAYERS) { 0 },
    val round: Int = 1,
    val captured: List<List<Card>> = List(Rules.PLAYERS) { emptyList() },
    val pistiPoints: List<Int> = List(Rules.PLAYERS) { 0 },
    val pistiCount: List<Int> = List(Rules.PLAYERS) { 0 },
    val lastCapturer: Int = NO_SEAT,
    /** Herkesin gördüğü kartlar (açık oynananlar, açılış kartı, alınınca açılan kapalılar); bot hafızası. */
    val seen: List<Card> = emptyList(),
    val lastCapture: Capture? = null,
    /** CAPTURING sırasında, alım tamamlanınca yazılacak pişti puanı. */
    val pendingPisti: Int = 0,
    val roundScores: List<RoundScore>? = null,
    val botName: String = OPPONENTS.first().name,
    val botFemale: Boolean = OPPONENTS.first().female,
) {
    val top: Card?
        get() = pile.lastOrNull()

    /** Oyuncunun o ana kadar kazandığı el içi puan (kart puanları + pişti); kart çoğunluğu el sonunda eklenir. */
    fun runningPoints(seat: Int): Int = captured[seat].sumOf { it.points } + pistiPoints[seat]

    /** Yerde görünen kartların puanı; kapalı açılış kartları açılana kadar sayılmaz (bilgi vermesin). */
    fun visiblePilePoints(): Int = pile.drop(hiddenInPile).sumOf { it.points }

    fun isOver(): Boolean = phase == Phase.ROUND_OVER || phase == Phase.GAME_OVER
}

object Engine {
    fun newGame(random: Random, target: Int, opponent: Opponent = OPPONENTS.random(random)): GameState {
        require(target > 0) { "Hedef puan pozitif olmalı: $target" }
        // İlk elde dağıtan bot olur; böylece oyuna insan başlar.
        return deal(BOT_SEAT, List(Rules.PLAYERS) { 0 }, round = 1, target = target, random = random)
            .copy(botName = opponent.name, botFemale = opponent.female)
    }

    fun nextRound(state: GameState, random: Random): GameState =
        deal(Rules.other(state.dealer), state.scores, state.round + 1, state.target, random)
            .copy(botName = state.botName, botFemale = state.botFemale)

    /** Ortaya 4 kart (en üstteki açık), sonra dağıtmayan başlayarak 4'er kart. */
    fun deal(dealer: Int, scores: List<Int>, round: Int, target: Int, random: Random): GameState {
        val deck = fullDeck().shuffled(random).toMutableList()
        // Açık kart vale olmasın: valeyle ilk el bütün yığını almak açılışı anlamsız kılar.
        if (deck[Rules.OPENING_PILE - 1].isJack) {
            val swap = deck.indices.first { it >= Rules.OPENING_PILE && !deck[it].isJack }
            deck[Rules.OPENING_PILE - 1] = deck[swap].also { deck[swap] = deck[Rules.OPENING_PILE - 1] }
        }
        val pile = deck.take(Rules.OPENING_PILE)
        val rest = deck.drop(Rules.OPENING_PILE)
        val first = Rules.other(dealer)
        val hands = MutableList(Rules.PLAYERS) { emptyList<Card>() }
        hands[first] = rest.take(Rules.HAND_SIZE).sortedWith(handOrder)
        hands[dealer] = rest.drop(Rules.HAND_SIZE).take(Rules.HAND_SIZE).sortedWith(handOrder)
        return GameState(
            phase = Phase.PLAYING,
            hands = hands,
            stock = rest.drop(Rules.HAND_SIZE * Rules.PLAYERS),
            pile = pile,
            hiddenInPile = Rules.OPENING_PILE - 1,
            dealer = dealer,
            turn = first,
            target = target,
            scores = scores,
            round = round,
            seen = listOf(pile.last()),
        )
    }

    /** Kart atılır; alıyorsa yığının üstünde bekler (CAPTURING), almıyorsa sıra geçer. */
    fun playCard(state: GameState, card: Card): GameState {
        require(state.phase == Phase.PLAYING) { "Kart oynama sırası değil" }
        val seat = state.turn
        require(card in state.hands[seat]) { "Elde olmayan kart: $card" }
        val hands = state.hands.toMutableList()
        hands[seat] = hands[seat] - card
        val next = state.copy(hands = hands, pile = state.pile + card, seen = state.seen + card)
        if (!Rules.captures(card, state.top)) return advance(next)
        return next.copy(phase = Phase.CAPTURING, pendingPisti = Rules.pistiPoints(card, state.pile))
    }

    /** Alan oyuncu yığını toplar; pişti puanı yazılır, kapalı açılış kartları görünür olur. */
    fun collect(state: GameState): GameState {
        require(state.phase == Phase.CAPTURING) { "Toplanacak yığın yok" }
        val seat = state.turn
        val captured = state.captured.toMutableList()
        captured[seat] = captured[seat] + state.pile
        val pisti = state.pistiPoints.toMutableList()
        pisti[seat] += state.pendingPisti
        val pistiCount = state.pistiCount.toMutableList()
        if (state.pendingPisti > 0) pistiCount[seat] += 1
        val revealed = state.pile.take(state.hiddenInPile)
        val capture = Capture(
            seat = seat,
            cards = state.pile.size,
            points = state.pile.sumOf { it.points } + state.pendingPisti,
            pisti = state.pendingPisti,
            serial = (state.lastCapture?.serial ?: 0) + 1,
            revealed = revealed,
        )
        return advance(
            state.copy(
                phase = Phase.PLAYING,
                pile = emptyList(),
                hiddenInPile = 0,
                captured = captured,
                pistiPoints = pisti,
                pistiCount = pistiCount,
                lastCapturer = seat,
                seen = state.seen + revealed,
                lastCapture = capture,
                pendingPisti = 0,
            ),
        )
    }

    fun winnerSeat(state: GameState): Int = state.scores.indices.maxBy { state.scores[it] }

    /** Sıra geçer; iki el de bitince desteden yeniden dağıtılır, deste de bittiyse el sona erer. */
    private fun advance(state: GameState): GameState {
        val next = state.copy(turn = Rules.other(state.turn))
        if (next.hands.any { it.isNotEmpty() }) return next
        if (next.stock.isNotEmpty()) return dealHands(next)
        return finishRound(next)
    }

    private fun dealHands(state: GameState): GameState {
        val first = Rules.other(state.dealer)
        val hands = MutableList(Rules.PLAYERS) { emptyList<Card>() }
        hands[first] = state.stock.take(Rules.HAND_SIZE).sortedWith(handOrder)
        hands[state.dealer] = state.stock.drop(Rules.HAND_SIZE).take(Rules.HAND_SIZE).sortedWith(handOrder)
        return state.copy(hands = hands, stock = state.stock.drop(Rules.HAND_SIZE * Rules.PLAYERS), turn = first)
    }

    /** Yerde kalanlar son alan oyuncuya gider; kimse almadıysa dağıtana. Sonra puanlar yazılır. */
    private fun finishRound(state: GameState): GameState {
        val taker = if (state.lastCapturer == NO_SEAT) state.dealer else state.lastCapturer
        val captured = state.captured.toMutableList()
        captured[taker] = captured[taker] + state.pile
        val roundScores = scoreRound(captured, state.pistiPoints)
        val scores = state.scores.indices.map { state.scores[it] + roundScores[it].total }
        // Hedefe ulaşan varsa ve puanlar eşit değilse oyun biter; eşitlikte bir el daha oynanır.
        val gameOver = scores.max() >= state.target && scores[HUMAN_SEAT] != scores[BOT_SEAT]
        return state.copy(
            phase = if (gameOver) Phase.GAME_OVER else Phase.ROUND_OVER,
            pile = emptyList(),
            hiddenInPile = 0,
            captured = captured,
            scores = scores,
            roundScores = roundScores,
        )
    }
}
