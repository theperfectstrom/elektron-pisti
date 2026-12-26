package com.elektron.pisti

/**
 * Son dağıtımda deste biter; kapalı açılış kartları da açılmışsa rakibin eli kesin bilinir.
 * O zaman kalan (en çok 8) hamle alfa-beta ile sonuna kadar aranır; değer el sonu puan farkıdır.
 */
object Endgame {
    private const val INFINITY = Int.MAX_VALUE

    /** Hesap yapılabiliyorsa en iyi kart, yoksa null (çağıran sezgisel bota döner). */
    fun bestMove(state: GameState): Card? {
        if (!solvable(state)) return null
        val seat = state.turn
        var best: Card? = null
        var bestValue = -INFINITY
        for (card in state.hands[seat].distinct()) {
            val value = value(Engine.playCard(state, card), seat, bestValue, INFINITY)
            if (value > bestValue) {
                bestValue = value
                best = card
            }
        }
        return best
    }

    /** Deste bitti ve görülmemiş kartlar tam olarak rakibin eli. */
    fun solvable(state: GameState): Boolean {
        if (state.phase != Phase.PLAYING || state.stock.isNotEmpty() || state.hiddenInPile > 0) return false
        val opponent = Rules.other(state.turn)
        return Bot.unseenCards(state, state.turn, memory = true).toSet() == state.hands[opponent].toSet()
    }

    private fun value(state: GameState, seat: Int, alphaIn: Int, betaIn: Int): Int = when (state.phase) {
        Phase.CAPTURING -> value(Engine.collect(state), seat, alphaIn, betaIn)
        Phase.ROUND_OVER, Phase.GAME_OVER -> {
            val scores = requireNotNull(state.roundScores)
            scores[seat].total - scores[Rules.other(seat)].total
        }
        Phase.PLAYING -> {
            val maximizing = state.turn == seat
            var alpha = alphaIn
            var beta = betaIn
            var best = if (maximizing) -INFINITY else INFINITY
            for (card in state.hands[state.turn].distinct()) {
                val v = value(Engine.playCard(state, card), seat, alpha, beta)
                if (maximizing) {
                    best = maxOf(best, v)
                    alpha = maxOf(alpha, best)
                } else {
                    best = minOf(best, v)
                    beta = minOf(beta, best)
                }
                if (alpha >= beta) break
            }
            best
        }
    }
}
