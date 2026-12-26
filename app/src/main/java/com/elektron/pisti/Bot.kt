package com.elektron.pisti

import kotlin.random.Random

/**
 * Her kartın getirisi tahmin edilir: alırsa kazandığı puan ve kart, almazsa rakibe bıraktığı risk.
 * Orta bot yalnızca yerdeki üst kartı ve kendi elini bilir; zor bot çıkan kartları aklında tutar;
 * çok zor bot son dağıtımda bütün kartlar bilinince kalan eli sonuna kadar hesaplar.
 */
object Bot {
    private const val EASY_MISTAKE_CHANCE = 0.35
    /** Alınan her kart, kart çoğunluğu (3 puan) için bu kadar değerli sayılır. */
    private const val CARD_WEIGHT = 0.12
    /** Valeyi elde tutmanın değeri: ileride bir yığını alabilir. */
    private const val JACK_KEEP_VALUE = 2.5
    /** Değerli kartı (as, vale, sinek 2, karo 10) boşa atmak ayrıca cezalandırılır. */
    private const val DISCARD_VALUE_WEIGHT = 1.5

    fun chooseCard(state: GameState, difficulty: Difficulty, random: Random = Random.Default): Card {
        val hand = state.hands[state.turn]
        if (difficulty == Difficulty.EASY && random.nextDouble() < EASY_MISTAKE_CHANCE) return hand.random(random)
        if (difficulty == Difficulty.VERY_HARD) Endgame.bestMove(state)?.let { return it }
        val memory = difficulty == Difficulty.HARD || difficulty == Difficulty.VERY_HARD
        val unseen = unseenCards(state, state.turn, memory)
        return hand.maxBy { value(state, it, unseen) }
    }

    /** Oyuncunun görmediği kartlar; rakibin eli bunların içindedir. */
    fun unseenCards(state: GameState, seat: Int, memory: Boolean): List<Card> {
        val known = state.hands[seat] + if (memory) state.seen else listOfNotNull(state.top)
        return fullDeck() - known.toSet()
    }

    private fun value(state: GameState, card: Card, unseen: List<Card>): Double {
        val top = state.top
        val pileValue = state.pile.sumOf { it.points } + state.pile.size * CARD_WEIGHT
        if (Rules.captures(card, top)) {
            val pisti = Rules.pistiPoints(card, state.pile)
            val gain = pileValue + card.points + CARD_WEIGHT + pisti
            // Valeyi sıradan bir yığına harcamak, eldeki koz gibi bir kartı harcamaktır.
            val jackCost = if (card.isJack && pisti == 0) JACK_KEEP_VALUE else 0.0
            return gain - jackCost
        }
        val opponentHand = state.hands[Rules.other(state.turn)].size
        val loss = if (state.pile.isEmpty()) {
            // Boş yere atılan kart rakibe pişti fırsatı verir.
            Rules.PISTI_POINTS * chance(unseen, opponentHand) { it.rank == card.rank } + card.points
        } else {
            val exposed = pileValue + card.points + CARD_WEIGHT
            exposed * chance(unseen, opponentHand) { it.rank == card.rank || it.isJack }
        }
        val keepJack = if (card.isJack) JACK_KEEP_VALUE else 0.0
        return -loss - card.points * DISCARD_VALUE_WEIGHT - keepJack
    }

    /** Rakibin [handSize] kartlık elinde koşula uyan en az bir kart olma olasılığı (yaklaşık). */
    private fun chance(unseen: List<Card>, handSize: Int, matches: (Card) -> Boolean): Double {
        if (unseen.isEmpty() || handSize == 0) return 0.0
        val hits = unseen.count(matches)
        var noneProbability = 1.0
        repeat(minOf(handSize, unseen.size)) { drawn ->
            noneProbability *= (unseen.size - hits - drawn).coerceAtLeast(0).toDouble() / (unseen.size - drawn)
        }
        return 1.0 - noneProbability
    }
}
