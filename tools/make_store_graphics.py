#!/usr/bin/env python3
"""Builds the Google Play graphics in docs/store/ from the app screenshots in docs/screenshots/:
- feature-graphic.png (1024x500)
- screenshots/en/NN-name.png and screenshots/ar/NN-name.png (1080x1920, 9:16, a caption above the screen)

Needs Pillow, arabic-reshaper and python-bidi (pip install pillow arabic-reshaper python-bidi): Pillow alone does not
join Arabic letters. Fonts: IBM Plex Sans Arabic from the app (it also has Latin letters).
    python tools/make_store_graphics.py"""
import pathlib

import arabic_reshaper
from bidi.algorithm import get_display
from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = pathlib.Path(__file__).resolve().parent.parent
SHOTS = ROOT / "docs/screenshots"
OUT = ROOT / "docs/store"
FONTS = ROOT / "shared/src/commonMain/composeResources/font"
BOLD = str(FONTS / "ibm_plex_sans_arabic_bold.ttf")
SEMI = str(FONTS / "ibm_plex_sans_arabic_semibold.ttf")
ICON = ROOT / "androidApp/src/main/ic_launcher-playstore.png"

# Keep the shadda and other marks (مدرّب): the default reshaper drops them.
RESHAPER = arabic_reshaper.ArabicReshaper(configuration={"delete_harakat": False})

NAVY, PLUM, BERRY, ROSE, ORANGE, BLUSH = "#1D1A39", "#451952", "#862549", "#AE445A", "#F39F5A", "#E8BCB9"
TEXT = "#F6EFEE"

# (file name, English caption, English screenshot, Arabic caption, Arabic screenshot). None: no slide in that language
# (no screenshot of that screen in that language, and Play allows 8 per language). Sources: docs/screenshots, copied
# from the portfolio site's latest set (adham-portfolio, public/img/nixura).
SCREENS = [
    ("01-quit", "Quit with a live counter", "quit.png", "اترك العادة بعدّاد حيّ", "quit-ar.png"),
    ("02-home", "Your whole day at a glance", "home.png", "يومك كله في لمحة", "home-ar.png"),
    ("03-milestones", "See what recovery brings, day by day", "quit-milestones.png", None, None),
    ("04-build", "Build good habits with one tap", "build.png", "ابنِ عادات جيدة بلمسة", "build-ar.png"),
    ("05-coach", "A coach for the hard moments", "coach-chat.png", "مدرّب للّحظات الصعبة", "coach-ar.png"),
    ("06-events", "Count down to what matters", "events.png", "عُدّ الأيام لما يهمّك", "events-ar.png"),
    ("07-widgets", "Your progress on the home screen", "widgets.png", None, None),
    ("08-slip", "Slipped? Start again, without shame", "slip-support.png", None, None),
    ("09-arabic", None, None, "عربية كاملة من اليمين إلى اليسار", "settings-ar.png"),
]


def rgb(hex_color):
    return tuple(int(hex_color[i:i + 2], 16) for i in (1, 3, 5))


def shape(text, arabic):
    return get_display(RESHAPER.reshape(text)) if arabic else text


def backdrop(size):
    """Navy with soft berry and plum glows, like the app's background and the website."""
    w, h = size
    base = Image.new("RGB", size, rgb(NAVY))
    glow = Image.new("RGB", size, rgb(NAVY))
    d = ImageDraw.Draw(glow)
    d.ellipse((-w * 0.45, -h * 0.35, w * 0.75, h * 0.45), fill=rgb(BERRY))
    d.ellipse((w * 0.35, h * 0.55, w * 1.5, h * 1.4), fill=rgb(PLUM))
    glow = glow.filter(ImageFilter.GaussianBlur(min(w, h) * 0.22))
    return Image.blend(base, glow, 0.75)


def rounded(image, radius):
    mask = Image.new("L", image.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, *image.size), radius, fill=255)
    out = image.convert("RGBA")
    out.putalpha(mask)
    return out


def paste_with_shadow(canvas, image, xy, radius):
    shadow = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    x, y = xy
    ImageDraw.Draw(shadow).rounded_rectangle((x, y + 18, x + image.width, y + image.height + 18), radius, fill=(0, 0, 0, 150))
    canvas.alpha_composite(shadow.filter(ImageFilter.GaussianBlur(28)))
    canvas.alpha_composite(rounded(image, radius), (x, y))


def wrap(draw, text, font, max_width):
    words, lines, line = text.split(), [], ""
    for word in words:
        trial = f"{line} {word}".strip()
        if draw.textlength(trial, font=font) <= max_width:
            line = trial
        else:
            lines.append(line)
            line = word
    lines.append(line)
    return lines


def feature_graphic():
    canvas = backdrop((1024, 500)).convert("RGBA")
    icon = Image.open(ICON).convert("RGB").resize((300, 300), Image.LANCZOS)
    paste_with_shadow(canvas, icon, (90, 100), 64)
    d = ImageDraw.Draw(canvas)
    d.text((450, 112), "NixUra", font=ImageFont.truetype(BOLD, 104), fill=rgb(TEXT))
    d.text((454, 262), "Let's Nix the bad Aura", font=ImageFont.truetype(SEMI, 40), fill=rgb(ORANGE))
    d.text((454, 322), "Quit bad habits. Build good ones.", font=ImageFont.truetype(SEMI, 30), fill=rgb(BLUSH))
    canvas.convert("RGB").save(OUT / "feature-graphic.png", optimize=True)


def screenshot(name, caption, source, folder, arabic):
    canvas = backdrop((1080, 1920)).convert("RGBA")
    d = ImageDraw.Draw(canvas)
    font = ImageFont.truetype(BOLD, 76)
    lines = wrap(d, caption, font, 940)
    y = 120 if len(lines) == 1 else 80
    for line in lines:
        shown = shape(line, arabic)
        d.text(((1080 - d.textlength(shown, font=font)) / 2, y), shown, font=font, fill=rgb(TEXT))
        y += 104
    shot = Image.open(SHOTS / source).convert("RGB")
    height = 1500
    width = round(shot.width * height / shot.height)
    shot = shot.resize((width, height), Image.LANCZOS)
    paste_with_shadow(canvas, shot, ((1080 - width) // 2, 1920 - height - 60), 56)
    target = OUT / "screenshots" / folder
    target.mkdir(parents=True, exist_ok=True)
    canvas.convert("RGB").save(target / f"{name}.png", optimize=True)


OUT.mkdir(parents=True, exist_ok=True)
feature_graphic()
for name, en, en_shot, ar, ar_shot in SCREENS:
    if en:
        screenshot(name, en, en_shot, "en", arabic=False)
    if ar:
        screenshot(name, ar, ar_shot, "ar", arabic=True)
print("wrote docs/store/feature-graphic.png and the screenshots")
