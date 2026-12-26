package com.elektron.pisti

// U+FE0E metin biçimini zorlar; yoksa Android sembolü renkli emoji çizer ve renk ayarı işlemez.
private const val TEXT_STYLE = "︎"

enum class Suit(val symbol: String) {
    SPADES("♠$TEXT_STYLE"),
    HEARTS("♥$TEXT_STYLE"),
    DIAMONDS("♦$TEXT_STYLE"),
    CLUBS("♣$TEXT_STYLE"),
}

const val RANK_TWO = 2
const val RANK_TEN = 10
const val RANK_JACK = 11
const val RANK_QUEEN = 12
const val RANK_KING = 13
const val RANK_ACE = 14

/** Pişti destesi: her renkten 2..10, J, Q, K, A (52 kart). */
private val RANKS = (RANK_TWO..RANK_ACE).toList()

data class Card(val suit: Suit, val rank: Int) {
    val label: String
        get() = when (rank) {
            RANK_JACK -> "J"
            RANK_QUEEN -> "Q"
            RANK_KING -> "K"
            RANK_ACE -> "A"
            else -> rank.toString()
        }

    /** El sonunda saydığı puan: as ve vale 1, sinek 2 iki, karo 10 üç; diğerleri 0. */
    val points: Int
        get() = when {
            rank == RANK_ACE || rank == RANK_JACK -> 1
            suit == Suit.CLUBS && rank == RANK_TWO -> 2
            suit == Suit.DIAMONDS && rank == RANK_TEN -> 3
            else -> 0
        }

    val isJack: Boolean
        get() = rank == RANK_JACK
}

fun fullDeck(): List<Card> =
    Suit.entries.flatMap { suit -> RANKS.map { rank -> Card(suit, rank) } }

/** Elde renge, sonra değere göre sıra; aynı renkler yan yana durur. */
val handOrder: Comparator<Card> =
    compareBy<Card> { it.suit.ordinal }.thenBy { it.rank }
