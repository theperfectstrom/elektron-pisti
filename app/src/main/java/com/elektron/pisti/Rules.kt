package com.elektron.pisti

/** Türk usulü Pişti kuralları (iki kişilik, 52 kart). */
object Rules {
    const val PLAYERS = 2
    const val HAND_SIZE = 4
    /** Ortaya açılan kartlar: ilk üçü kapalı, en üstteki açık. */
    const val OPENING_PILE = 4
    const val PISTI_POINTS = 10
    const val JACK_PISTI_POINTS = 20
    const val MOST_CARDS_POINTS = 3

    fun other(seat: Int): Int = (seat + 1) % PLAYERS

    /** Atılan kart yerdeki üst kartla aynı değerdeyse ya da valeyse yığını alır. */
    fun captures(card: Card, top: Card?): Boolean =
        top != null && (card.rank == top.rank || card.isJack)

    /**
     * Yerde tek kart varken aynı değerle almak pişti: 10 puan; vale üstüne vale 20 puan.
     * Tek karta valeyle (farklı değer) almak pişti sayılmaz.
     */
    fun pistiPoints(card: Card, pile: List<Card>): Int = when {
        pile.size != 1 || card.rank != pile.single().rank -> 0
        card.isJack -> JACK_PISTI_POINTS
        else -> PISTI_POINTS
    }
}

/** Bir oyuncunun el sonu puan dökümü. */
data class RoundScore(
    val cards: Int,
    val mostCards: Int,
    val aces: Int,
    val jacks: Int,
    val clubTwo: Int,
    val diamondTen: Int,
    val pisti: Int,
) {
    val total: Int
        get() = mostCards + aces + jacks + clubTwo + diamondTen + pisti
}

/** Kim kaç kart aldıysa ve kaç pişti puanı topladıysa el sonu puanları; kart çoğunluğu eşitse kimse 3 almaz. */
fun scoreRound(captured: List<List<Card>>, pistiPoints: List<Int>): List<RoundScore> {
    val counts = captured.map { it.size }
    return captured.indices.map { seat ->
        val cards = captured[seat]
        val most = counts[seat] > counts[Rules.other(seat)]
        RoundScore(
            cards = cards.size,
            mostCards = if (most) Rules.MOST_CARDS_POINTS else 0,
            aces = cards.count { it.rank == RANK_ACE },
            jacks = cards.count { it.isJack },
            clubTwo = if (Card(Suit.CLUBS, RANK_TWO) in cards) Card(Suit.CLUBS, RANK_TWO).points else 0,
            diamondTen = if (Card(Suit.DIAMONDS, RANK_TEN) in cards) Card(Suit.DIAMONDS, RANK_TEN).points else 0,
            pisti = pistiPoints[seat],
        )
    }
}
