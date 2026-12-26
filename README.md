# Pişti

Türk usulü Pişti kart oyunu, Android için. Bilgisayara karşı tek oyunculu, internetsiz oynanır; reklam ve uygulama içi satın alma yok.

## Özellikler

- 52 kartlık deste; aynı değer ya da vale yığını alır
- Pişti 10 puan, vale üstüne vale 20 puan; kart çoğunluğu, aslar, valeler, sinek 2 ve karo 10 puan getirir
- 4 zorluk seviyesi: Kolay hata yapar, Zor görülen kartları hatırlar, "Çok zor" son dağıtımı sonuna kadar hesaplar
- Okunaklı büyük kart yüzleri ve üç farklı iskambil çizimi
- Ses, titreşim ve sesli tepkiler

## Kurulum

[Releases](../../releases) sayfasından APK'yı indirip kurun (Android 5.0 ve üstü).

Uygulama yeni sürümleri `elektron-oyunlar.vercel.app` adresinden kontrol eder ve güncellemeyi size sorar. Güncelleme yalnızca aynı imzayla derlenmiş APK'ya yapılabilir.

## Derleme

JDK 17+ ile:

```sh
./gradlew :app:testDebugUnitTest :app:assembleRelease
```

Kural motoru ve bot saf Kotlin'dir (`Rules.kt`, `GameState.kt`, `Bot.kt`, `Endgame.kt`); birim testleri `PistiTest.kt`'de.

## Kaynaklar ve lisanslar

Kod [MIT](LICENSE) lisanslıdır. Oyunda kullanılan görseller ve sesler kendi lisanslarıyla gelir:

- Kart sesleri: [Kenney](https://kenney.nl) ses setleri, CC0
- Sesli tepkiler (`bitis_*`, `hahay_*`): proje için kaydedildi, MIT
- "Dört renk" kartlar: heratexx, [OpenGameArt](https://opengameart.org/content/classic-4-color-poker-deck-svg), CC0
- "Klasik" kartlar: Byron Knoll, [Vector-Playing-Cards](https://github.com/notpeter/Vector-Playing-Cards), kamu malı
- "Fransız" kartlar ve kart sırtları: David Bellot, [SVG-cards](https://github.com/htdebeer/SVG-cards), LGPL-2.1

Kart görselleri `araclar/kart_gorselleri.py` ile bu kaynaklardan üretilir.
