package com.elektron.pisti

enum class Difficulty(val label: String, val hint: String) {
    EASY("Kolay", "Rakip sık sık rastgele kart atar"),
    NORMAL("Orta", "Rakip alabildiğini alır, valeyi boşa harcamaz"),
    HARD("Zor", "Rakip çıkan kartları aklında tutar, sana pişti fırsatı vermemeye çalışır"),
    VERY_HARD("Çok zor", "Zor rakip gibi oynar; son dağıtımda kalan eli sonuna kadar hesaplar"),
}

enum class BotSpeed(val label: String, val moveDelayMs: Long, val trickPauseMs: Long) {
    SLOW("Yavaş", moveDelayMs = 1700L, trickPauseMs = 2600L),
    NORMAL("Normal", moveDelayMs = 1100L, trickPauseMs = 1800L),
    FAST("Hızlı", moveDelayMs = 500L, trickPauseMs = 900L),
    // Toplama beklemesi Hızlı ile aynı: daha kısası yerdeki kartları görmeden götürüyordu.
    VERY_FAST("Çok hızlı", moveDelayMs = 250L, trickPauseMs = 900L),
}

/** Kaç puana oynanacağı; Pişti'de yaygın olan 101 ve 151'dir. */
enum class GameLength(val label: String, val target: Int) {
    SHORT("51 puan", 51),
    MEDIUM("101 puan", 101),
    LONG("151 puan", 151),
}

/**
 * Eldeki kartların boyu. Sıralı düzende sıradaki kart sayısını (normalde tek sıra, orta ve büyükte iki sıra),
 * yelpazede kart genişliğinin ekran genişliğine oranını belirler. En küçük yazı boyu (sp) de büyür.
 */
enum class CardSize(val label: String, val cardsPerRow: Int, val fanWidthRatio: Float, val minTextSp: Int) {
    NORMAL("Normal", cardsPerRow = 4, fanWidthRatio = 0.3f, minTextSp = 28),
    MEDIUM("Orta", cardsPerRow = 4, fanWidthRatio = 0.34f, minTextSp = 32),
    LARGE("Büyük", cardsPerRow = 2, fanWidthRatio = 0.38f, minTextSp = 36),
}

/** Yelpaze: kartlar üst üste, gerçek eldeki gibi. Sıralı: her kart tam görünür, aralarında boşluk. */
enum class HandLayout(val label: String) {
    FAN("Yelpaze"),
    ROWS("Sıralı"),
}

/** Yerdeki kartların boyu: masada sığabilecek en büyük boyun bu oranı (ekrana göre ölçeklenir). */
enum class TableCardSize(val label: String, val scale: Float) {
    NORMAL("Normal", 0.7f),
    LARGE("Büyük", 0.85f),
    EXTRA_LARGE("Çok büyük", 1f),
    HUGE("En büyük", 1.2f),
}

/** Kartlardaki harf, rakam ve simgenin büyütme oranı; kartın dışına taşmayacak kadar sınırlanır. */
enum class CardTextSize(val label: String, val scale: Float) {
    NORMAL("Normal", 1f),
    LARGE("Büyük", 1.2f),
    EXTRA_LARGE("Çok büyük", 1.4f),
}

/** Masa zemini; hepsi koyu: beyaz kartlar ve sarı yazılar her renkte belirgin kalsın. */
enum class TableTheme(val label: String, val argb: Long) {
    GREEN("Yeşil", 0xFF0B5D3B),
    NAVY("Lacivert", 0xFF15294D),
    BURGUNDY("Bordo", 0xFF5C1622),
    WOOD("Ahşap", 0xFF5A3819),
}

/** Kapalı kartların (rakibin eli, deste) sırtı: David Bellot setinin renkleri (bkz. araclar/kart_gorselleri.py). */
enum class CardBack(val label: String, val resourceSuffix: String) {
    BLUE("Mavi", "blue"),
    RED("Kırmızı", "red"),
    GREEN("Yeşil", "green"),
    BLACK("Siyah", "black"),
    NAVY("Lacivert", "navy"),
    MAROON("Bordo", "maroon"),
    PURPLE("Mor", "purple"),
    TEAL("Petrol", "teal"),
    BRIGHT_BLUE("Açık mavi", "0062ff"),
    AQUA("Turkuaz", "aqua"),
    FUCHSIA("Pembe", "fuchsia"),
    GRAY("Gri", "gray"),
    LIME("Fıstık", "lime"),
    OLIVE("Zeytin", "olive"),
    SILVER("Gümüş", "silver"),
    YELLOW("Sarı", "yellow"),
}

/**
 * Büyük: sol üstte kocaman değer ve simge, ortada büyük simge; uzaktan en kolay okunan, varsayılan.
 * Diğerleri açık lisanslı gerçek iskambil çizimleri: Dört renk (heratexx, CC0), Klasik (Byron Knoll,
 * kamu malı), Fransız (David Bellot, LGPL).
 */
enum class CardFaceStyle(val label: String, val resourceSet: String?) {
    BIG("Büyük", null),
    FOUR_COLOR("Dört renk", "hera"),
    ENGLISH("Klasik", "byron"),
    FRENCH("Fransız", "bellot"),
}

/** Kartın köşesindeki değerin boyu (kart genişliğine oranı). */
enum class CornerSize(val label: String, val ratio: Float) {
    NORMAL("Normal", 0.17f),
    LARGE("Büyük", 0.22f),
    HUGE("Çok büyük", 0.27f),
}

/** Masadaki duyuru balonlarının (evlilik, kapatma…) ekranda kalma süresi, saniye. */
const val MIN_MESSAGE_SECONDS = 1
const val MAX_MESSAGE_SECONDS = 8
const val DEFAULT_MESSAGE_SECONDS = 4

data class GameSettings(
    // Varsayılanlar, kullanıcının ana telefonda seçtiği ayarlardır (19.12.2026).
    val difficulty: Difficulty = Difficulty.VERY_HARD,
    val speed: BotSpeed = BotSpeed.FAST,
    val length: GameLength = GameLength.SHORT,
    val cardSize: CardSize = CardSize.MEDIUM,
    val handLayout: HandLayout = HandLayout.FAN,
    val tableCardSize: TableCardSize = TableCardSize.EXTRA_LARGE,
    val cardTextSize: CardTextSize = CardTextSize.EXTRA_LARGE,
    val tableTheme: TableTheme = TableTheme.GREEN,
    val cardBack: CardBack = CardBack.RED,
    val cardFace: CardFaceStyle = CardFaceStyle.ENGLISH,
    val messageSeconds: Int = DEFAULT_MESSAGE_SECONDS,
    /** Kapalıysa skor yalnızca menüde görünür; masada kartlara yer kalır. */
    val showScoreOnTable: Boolean = true,
    /** Resimli setlerde köşedeki değerin boyu; büyüdükçe ortadaki simgeler küçülür. */
    val cornerSize: CornerSize = CornerSize.LARGE,
    /** Rakip ilk alımda kapalı kartları alınca onlar da gösterilir. */
    val showOpponentRevealed: Boolean = true,
    /** Sesli tepkiler: pişti yapılınca "Hahay pişti!", oyun sonunda kazananın sesi; kapalıysa zil ve müzik. */
    val pistiVoiceOn: Boolean = true,
    /** Kart atma, el toplama ve kart çekme hareketleri; kapalıysa kartlar anında yer değiştirir. */
    val animationsOn: Boolean = true,
    /** Kapalıysa klasik iki renk (karo kırmızı, sinek siyah). */
    val fourColorDeck: Boolean = true,
    val soundOn: Boolean = true,
    /** Sıra oyuncuya gelince kısa titreşim. */
    val vibrationOn: Boolean = true,
)

/** Saklanan değerlerden ayar üretir; bilinmeyen ya da eksik değer varsayılana döner. */
fun parseSettings(
    difficultyName: String?,
    speedName: String?,
    lengthName: String?,
    cardSizeName: String?,
    fourColorDeck: Boolean?,
    soundOn: Boolean? = null,
    vibrationOn: Boolean? = null,
    tableCardSizeName: String? = null,
    cardTextSizeName: String? = null,
    tableThemeName: String? = null,
    cardBackName: String? = null,
    cardFaceName: String? = null,
    handLayoutName: String? = null,
    animationsOn: Boolean? = null,
    messageSeconds: Int? = null,
    showScoreOnTable: Boolean? = null,
    cornerSizeName: String? = null,
    showOpponentRevealed: Boolean? = null,
    pistiVoiceOn: Boolean? = null,
): GameSettings {
    val defaults = GameSettings()
    return GameSettings(
        difficulty = enumOrDefault(difficultyName, defaults.difficulty),
        speed = enumOrDefault(speedName, defaults.speed),
        length = enumOrDefault(lengthName, defaults.length),
        cardSize = enumOrDefault(cardSizeName, defaults.cardSize),
        handLayout = enumOrDefault(handLayoutName, defaults.handLayout),
        tableCardSize = enumOrDefault(tableCardSizeName, defaults.tableCardSize),
        cardTextSize = enumOrDefault(cardTextSizeName, defaults.cardTextSize),
        tableTheme = enumOrDefault(tableThemeName, defaults.tableTheme),
        cardBack = enumOrDefault(cardBackName, defaults.cardBack),
        cardFace = enumOrDefault(cardFaceName, defaults.cardFace),
        animationsOn = animationsOn ?: defaults.animationsOn,
        messageSeconds = messageSeconds
            ?.takeIf { it in MIN_MESSAGE_SECONDS..MAX_MESSAGE_SECONDS }
            ?: defaults.messageSeconds,
        showScoreOnTable = showScoreOnTable ?: defaults.showScoreOnTable,
        cornerSize = enumOrDefault(cornerSizeName, defaults.cornerSize),
        showOpponentRevealed = showOpponentRevealed ?: defaults.showOpponentRevealed,
        pistiVoiceOn = pistiVoiceOn ?: defaults.pistiVoiceOn,
        fourColorDeck = fourColorDeck ?: defaults.fourColorDeck,
        soundOn = soundOn ?: defaults.soundOn,
        vibrationOn = vibrationOn ?: defaults.vibrationOn,
    )
}

private inline fun <reified T : Enum<T>> enumOrDefault(name: String?, default: T): T =
    enumValues<T>().firstOrNull { it.name == name } ?: default
