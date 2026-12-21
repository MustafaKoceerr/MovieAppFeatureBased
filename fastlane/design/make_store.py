"""Store graphics for Google Play, from the raw emulator screenshots in raw/<device>/.

    uv run --no-project --with pillow python -I fastlane/design/make_store.py

Writes into fastlane/metadata/android/en-US/images/: featureGraphic.png (1024x500) and six
screenshots each for phoneScreenshots (1080x1920), sevenInchScreenshots (1200x1920) and
tenInchScreenshots (1600x2560). Play wants every side between 320 and 3840 px and the long side
at most twice the short one; main() checks that.
"""
import math
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parents[2]
RAW = ROOT / "fastlane" / "design" / "raw"
OUT = ROOT / "fastlane" / "metadata" / "android" / "en-US" / "images"
FONT = ROOT / "core-ui" / "src" / "main" / "res" / "font" / "onest.ttf"

# The app's palette (core-ui/.../ui/theme/Color.kt and fastlane/design/make_icon.py).
NIGHT, NIGHT_TOP, SURFACE, OUTLINE = (13, 16, 36), (30, 35, 84), (24, 28, 56), (57, 64, 127)
INK, MUTED, CORAL, CORAL_LIGHT = (238, 240, 250), (160, 166, 198), (255, 107, 94), (255, 156, 146)

# file, headline (two lines; the second is the promise and is set in coral), the hook under it.
SHOTS = [
    ("1-discover.png", ("Find what to", "watch next"), "Free · No ads · No sign-up"),
    ("2-details.png", ("Trailers and", "where to watch"), "See which service streams it"),
    ("3-mylist.png", ("Your watchlist,", "always with you"), "Moves with you to a new phone"),
    ("4-episodes.png", ("Know which", "episode is next"), "Tick off episodes as you go"),
    ("5-search.png", ("Search every", "movie and show"), "In 7 languages"),
    ("6-upcoming.png", ("Never miss", "a new episode"), "A reminder on the day it is out"),
]
DEVICES = [  # raw folder, output folder, canvas, share of the width the device takes
    ("phone", "phoneScreenshots", (1080, 1920), 0.78),
    ("7in", "sevenInchScreenshots", (1200, 1920), 0.80),
    ("10in", "tenInchScreenshots", (1600, 2560), 0.80),
]
AA = 3  # shapes are drawn this many times larger and scaled down, for smooth edges


def font(size: float, weight: int) -> ImageFont.FreeTypeFont:
    f = ImageFont.truetype(str(FONT), round(size))
    f.set_variation_by_axes([weight])
    return f


def ground(w: int, h: int) -> Image.Image:
    """Night indigo, a little lighter at the top, with a faint compass rose behind the headline."""
    column = Image.new("RGB", (1, h))
    for y in range(h):
        t = min(1, y / (h * 0.55))
        column.putpixel((0, y), tuple(round(a + (b - a) * t) for a, b in zip(NIGHT_TOP, NIGHT)))
    img = column.resize((w, h))
    rose(img, (round(w * 0.86), round(h * 0.10)), w * 0.42, faint=True)
    return img


def rose(img: Image.Image, centre: tuple[int, int], reach: float, faint: bool = False) -> None:
    """The mark of the icon; `reach` is the length of a long point."""
    size = round(reach * 2 * AA) + 4
    layer = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    c, u = size / 2, reach * AA / 150  # the icon's long point is 150 units

    def poly(points, angle, color):
        a = math.radians(angle)
        d.polygon([(c + (x * math.cos(a) - y * math.sin(a)) * u, c + (x * math.sin(a) + y * math.cos(a)) * u)
                   for x, y in points], fill=color)

    if faint:
        tone, tone2, minor = (255, 255, 255, 14), (255, 255, 255, 8), (255, 255, 255, 6)
    else:
        tone, tone2, minor = CORAL + (255,), CORAL_LIGHT + (255,), OUTLINE + (255,)
    for angle in (45, 135, 225, 315):
        poly([(0, 0), (-20, -20), (0, -90), (20, -20)], angle, minor)
    for angle in (0, 90, 180, 270):
        poly([(0, -150), (0, 0), (-38, -38)], angle, tone)
        poly([(0, -150), (0, 0), (38, -38)], angle, tone2)
    layer = layer.resize((size // AA, size // AA), Image.LANCZOS)
    img.paste(layer, (centre[0] - layer.width // 2, centre[1] - layer.height // 2), layer)


def rounded_mask(size: tuple[int, int], radius: float) -> Image.Image:
    big = Image.new("L", (size[0] * AA, size[1] * AA), 0)
    ImageDraw.Draw(big).rounded_rectangle((0, 0, big.width - 1, big.height - 1), radius * AA, fill=255)
    return big.resize(size, Image.LANCZOS)


def device(shot: Image.Image, width: int) -> Image.Image:
    """The screenshot in a plain dark frame with a soft shadow, as an RGBA layer."""
    screen = shot.convert("RGB").resize((width, round(shot.height * width / shot.width)), Image.LANCZOS)
    bezel, radius = round(width * 0.022), width * 0.075
    frame = (screen.width + 2 * bezel, screen.height + 2 * bezel)
    pad = round(width * 0.12)
    layer = Image.new("RGBA", (frame[0] + 2 * pad, frame[1] + 2 * pad), (0, 0, 0, 0))
    shadow = Image.new("RGBA", layer.size, (0, 0, 0, 0))
    shadow.paste((0, 0, 0, 150), (pad, pad + bezel * 2), rounded_mask(frame, radius + bezel))
    layer = Image.alpha_composite(layer, shadow.filter(ImageFilter.GaussianBlur(pad / 3)))
    layer.paste(OUTLINE + (255,), (pad - 2, pad - 2), rounded_mask((frame[0] + 4, frame[1] + 4), radius + bezel + 2))
    layer.paste((5, 6, 15, 255), (pad, pad), rounded_mask(frame, radius + bezel))
    layer.paste(screen, (pad + bezel, pad + bezel), rounded_mask(screen.size, radius))
    return layer


def hook(img: Image.Image, text: str, x: int, y: int, size: float) -> int:
    """A pill with the small mark and the thing that makes this screen worth installing for."""
    d = ImageDraw.Draw(img)
    f = font(size, 600)
    pad, mark = size * 0.62, size * 0.62
    w = round(pad * 2 + mark * 2 + size * 0.45 + d.textlength(text, font=f))
    h = round(size * 2.05)
    pill = Image.new("RGB", (w, h), SURFACE)
    img.paste(pill, (x, y), rounded_mask((w, h), h / 2))
    edge = Image.new("L", (w, h), 0)
    edge.paste(rounded_mask((w, h), h / 2))
    inner = rounded_mask((w - 4, h - 4), h / 2 - 2)
    ring = Image.new("L", (w, h), 0)
    ring.paste(inner, (2, 2))
    img.paste(CORAL, (x, y), Image.composite(Image.new("L", (w, h), 0), edge, ring))
    rose(img, (round(x + pad + mark), y + h // 2), mark)
    ImageDraw.Draw(img).text((x + pad + mark * 2 + size * 0.45, y + h / 2), text, font=f, fill=INK, anchor="lm")
    return h


def screenshot(raw: Path, lines: tuple[str, str], hook_text: str, canvas: tuple[int, int], share: float) -> Image.Image:
    w, h = canvas
    s = w / 1080
    img = ground(w, h)
    d = ImageDraw.Draw(img)
    x, y = round(72 * s), round(120 * s)
    head = font(104 * s, 700)
    for line, color in zip(lines, (INK, CORAL)):
        d.text((x, y), line, font=head, fill=color)
        y += round(118 * s)
    y += round(34 * s)
    y += hook(img, hook_text, x, y, 38 * s) + round(64 * s)
    layer = device(Image.open(raw), round(w * share))
    pad = round(w * share * 0.12)
    rgba = img.convert("RGBA")
    rgba.alpha_composite(layer, ((w - layer.width) // 2, y - pad))
    return rgba.convert("RGB")


def feature_graphic() -> Image.Image:
    w, h = 1024, 500
    img = ground(w, h).convert("RGBA")
    for name, x, top, angle, width in (("2-details.png", 835, 70, 7, 230), ("1-discover.png", 640, 40, -6, 250)):
        layer = device(Image.open(RAW / "phone" / name), width).rotate(angle, Image.BICUBIC, expand=True)
        img.alpha_composite(layer, (x - layer.width // 2 + 60, top - 40))
    img = img.convert("RGB")
    d = ImageDraw.Draw(img)
    rose(img, (104, 150), 46)
    d.text((166, 150), "MovieCompass", font=font(40, 700), fill=INK, anchor="lm")
    d.text((58, 226), "Find what to", font=font(60, 700), fill=INK)
    d.text((58, 294), "watch next", font=font(60, 700), fill=CORAL)
    d.text((60, 392), "Free · No ads · No sign-up", font=font(25, 600), fill=MUTED)
    return img


def main() -> None:
    made = []
    for raw_dir, out_dir, canvas, share in DEVICES:
        (OUT / out_dir).mkdir(parents=True, exist_ok=True)
        for i, (name, lines, hook_text) in enumerate(SHOTS, start=1):
            path = OUT / out_dir / f"{i}.png"
            screenshot(RAW / raw_dir / name, lines, hook_text, canvas, share).save(path, optimize=True)
            made.append(path)
    feature_graphic().save(OUT / "featureGraphic.png", optimize=True)
    for path in made:
        w, h = Image.open(path).size
        assert 320 <= min(w, h) and max(w, h) <= 3840 and max(w, h) <= 2 * min(w, h), (path, w, h)
    assert Image.open(OUT / "featureGraphic.png").size == (1024, 500)
    print(f"{len(made)} screenshots and the feature graphic written to {OUT.relative_to(ROOT)}")


main()
