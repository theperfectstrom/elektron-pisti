"""Kart yüzü ve sırt görsellerini indirip uygulamaya WebP olarak koyar.

Setler (hepsi açık lisanslı; kaynak ve lisans Hakkında ekranında da yazar):
  byron  - Byron Knoll "Vector Playing Cards": kamu malı
           https://github.com/notpeter/Vector-Playing-Cards
  bellot - David Bellot "SVG-cards" (yüzler + renkli sırtlar): LGPL-2.1
           https://github.com/htdebeer/SVG-cards
  hera   - heratexx "Classic 4 color poker deck": CC0
           https://opengameart.org/content/classic-4-color-poker-deck-svg

Yeniden üretmek için (resvg-py ve Pillow gerekir; pip install resvg-py pillow):
    py -3 araclar/kart_gorselleri.py
İndirilen kaynaklar araclar/.kart_kaynak altında önbelleğe alınır (commit edilmez).
Çıktı: app/src/main/res/drawable-nodpi/kart_<set>_<renk><değer>.webp ve sirt_bellot_<renk>.webp
"""
import io
import re
import urllib.request
import zipfile
from pathlib import Path

import resvg_py
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
CACHE = Path(__file__).resolve().parent / ".kart_kaynak"
OUT = ROOT / "app/src/main/res/drawable-nodpi"
# Telefonda eldeki kart ~370 px genişliğe kadar çıkıyor; daha büyüğü yalnızca APK'yı şişirir.
WIDTH = 360
WEBP_QUALITY = 88

SUITS = {"s": "spade", "h": "heart", "d": "diamond", "c": "club"}
RANKS = ["2", "3", "4", "5", "6", "7", "8", "9", "10", "j", "q", "k", "a"]
BACK_COLORS = [
    "blue", "red", "green", "black", "navy", "maroon", "purple", "teal",
    "0062ff", "aqua", "fuchsia", "gray", "lime", "olive", "silver", "yellow",
]

BYRON_URL = "https://raw.githubusercontent.com/notpeter/Vector-Playing-Cards/master/cards-svg/{}.svg"
BELLOT_URL = "https://raw.githubusercontent.com/htdebeer/SVG-cards/master/png/2x/{}.png"
HERA_ZIP_URL = "https://opengameart.org/sites/default/files/4color_deck_by_heratexx.zip"


def fetch(url: str, name: str) -> bytes:
    CACHE.mkdir(exist_ok=True)
    path = CACHE / name
    if not path.exists():
        with urllib.request.urlopen(url, timeout=60) as response:
            path.write_bytes(response.read())
    return path.read_bytes()


def svg_to_image(svg: bytes) -> Image.Image:
    # resvg kök öğedeki "pt" birimli boyutu reddediyor (Byron seti); viewBox oranı aynı kalır.
    text = re.sub(r'(width|height)="([0-9.]+)pt"', r'\1="\2"', svg.decode("utf-8"), count=2)
    png = bytes(resvg_py.svg_to_bytes(svg_string=text, width=WIDTH))
    return Image.open(io.BytesIO(png))


def save(image: Image.Image, name: str) -> None:
    if image.width != WIDTH:
        height = round(image.height * WIDTH / image.width)
        image = image.resize((WIDTH, height), Image.LANCZOS)
    image.convert("RGBA").save(OUT / f"{name}.webp", "WEBP", quality=WEBP_QUALITY, method=6)


def byron_name(suit: str, rank: str) -> str:
    return f"{rank.upper()}{suit.upper()}"


def bellot_name(suit: str, rank: str) -> str:
    word = {"j": "jack", "q": "queen", "k": "king", "a": "1"}.get(rank, rank)
    return f"{SUITS[suit]}_{word}"


def hera_name(suit: str, rank: str) -> str:
    letter = "T" if rank == "10" else rank.upper()
    return f"{letter}{suit}.svg"


def main() -> None:
    OUT.mkdir(parents=True, exist_ok=True)
    hera = zipfile.ZipFile(io.BytesIO(fetch(HERA_ZIP_URL, "hera.zip")))
    for suit in SUITS:
        for rank in RANKS:
            byron = fetch(BYRON_URL.format(byron_name(suit, rank)), f"byron_{suit}{rank}.svg")
            save(svg_to_image(byron), f"kart_byron_{suit}{rank}")
            bellot = fetch(BELLOT_URL.format(bellot_name(suit, rank)), f"bellot_{suit}{rank}.png")
            save(Image.open(io.BytesIO(bellot)), f"kart_bellot_{suit}{rank}")
            save(svg_to_image(hera.read(hera_name(suit, rank))), f"kart_hera_{suit}{rank}")
    for color in BACK_COLORS:
        back = fetch(BELLOT_URL.format(f"back-{color}"), f"bellot_back_{color}.png")
        save(Image.open(io.BytesIO(back)), f"sirt_bellot_{color}")
    print(f"Yazıldı: {OUT}")


if __name__ == "__main__":
    main()
