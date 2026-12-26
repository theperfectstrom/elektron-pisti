package com.elektron.pisti

// Ekrandaki cümleler. "Sen" için fiil ikinci tekil şahısla çekilir ("yaptın"), rakip için üçüncü ("yaptı");
// rakibin adı her oyunda değişir (GameState.botName) ve arkasına ek gelmeyecek biçimde kullanılır.

private fun isYou(seat: Int): Boolean = seat == HUMAN_SEAT

fun seatName(state: GameState, seat: Int): String = if (isYou(seat)) "Sen" else state.botName

/** Pişti balonu: kim, kaç puan. Pişti olmayan alımda null. */
data class Announcement(val seat: Int, val title: String, val points: Int)

fun announcement(state: GameState): Announcement? {
    val capture = state.lastCapture ?: return null
    if (capture.pisti == 0) return null
    val jack = capture.pisti == Rules.JACK_PISTI_POINTS
    val what = if (jack) "Vale ile pişti" else "Pişti"
    val title = if (isYou(capture.seat)) "$what yaptın!" else "${state.botName} $what yaptı!"
    return Announcement(capture.seat, title, capture.pisti)
}

/** İlk alımda açılan kapalı kartların balon başlığı; açılan yoksa null. */
fun revealTitle(state: GameState): String? {
    val capture = state.lastCapture ?: return null
    if (capture.revealed.isEmpty()) return null
    return if (isYou(capture.seat)) "Aldığın kapalı kartlar" else "${state.botName} kapalı kartları aldı"
}

/** El sonu penceresi: başlık, satırlar (etiket, sen, rakip). won null ise berabere. */
data class RoundResult(
    val won: Boolean?,
    val title: String,
    val rows: List<Triple<String, String, String>>,
    val score: String,
)

fun roundResult(state: GameState): RoundResult {
    val scores = requireNotNull(state.roundScores) { "El bitmedi" }
    val you = scores[HUMAN_SEAT]
    val bot = scores[BOT_SEAT]
    val name = state.botName
    val gameOver = state.phase == Phase.GAME_OVER
    val won = when {
        gameOver -> Engine.winnerSeat(state) == HUMAN_SEAT
        you.total == bot.total -> null
        else -> you.total > bot.total
    }
    val title = when {
        gameOver && won == true -> "Oyunu kazandın!"
        gameOver -> "Oyunu $name kazandı"
        won == null -> "El berabere"
        won -> "Eli kazandın!"
        else -> "Eli $name kazandı"
    }
    val rows = listOf(
        Triple("Kart sayısı", "${you.cards}", "${bot.cards}"),
        Triple("Çok kart (+3)", "${you.mostCards}", "${bot.mostCards}"),
        Triple("Aslar", "${you.aces}", "${bot.aces}"),
        Triple("Valeler", "${you.jacks}", "${bot.jacks}"),
        Triple("Sinek 2", "${you.clubTwo}", "${bot.clubTwo}"),
        Triple("Karo 10", "${you.diamondTen}", "${bot.diamondTen}"),
        Triple("Pişti", "${you.pisti}", "${bot.pisti}"),
        Triple("Bu el", "${you.total}", "${bot.total}"),
    )
    return RoundResult(won, title, rows, "${state.scores[HUMAN_SEAT]} : ${state.scores[BOT_SEAT]}")
}

fun lastCaptureText(state: GameState): String? {
    val capture = state.lastCapture ?: return null
    val who = if (isYou(capture.seat)) "Son yığını sen aldın" else "Son yığını ${state.botName} aldı"
    return "$who: ${capture.cards} kart, +${capture.points} puan"
}

val RULES = listOf(
    "52 kartla oynanır. Ortaya 4 kart açılır: ilk üçü kapalı, en üstteki açık.",
    "Herkese 4 kart dağıtılır; eller bitince deste bitene kadar 4'er kart daha dağıtılır.",
    "Attığın kart yerdeki üst kartla aynıysa ya da valeyse yerdeki bütün kartları alırsın.",
    "Yerde tek kart varken aynısını atarsan PİŞTİ: 10 puan. Vale üstüne vale 20 puan.",
    "Son eli alan, deste bitince yerde kalan kartları da alır.",
    "Puanlar: en çok kart 3, her as 1, her vale 1, sinek 2 iki puan, karo 10 üç puan, pişti 10.",
    "Hedef puana ilk ulaşan oyunu kazanır.",
)
