"""Replace Capacitor's default launcher icon with the app's own.

Capacitor regenerates android/ on every CI run, so this runs after `cap add`.
Densities come from Android's own table: a legacy icon is 48dp, an adaptive
foreground is 108dp, because the launcher masks it and may slide it around.
"""
import pathlib, sys
from PIL import Image, ImageDraw

RES = pathlib.Path("android/app/src/main/res")
SQUARE = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
FOREGR = {"mdpi": 108, "hdpi": 162, "xhdpi": 216, "xxhdpi": 324, "xxxhdpi": 432}

if not RES.is_dir():
    sys.exit("no android/app/src/main/res - run this after `cap add android`")


def circle(im):
    """API 25 and older draw ic_launcher_round as-is, so it has to arrive round."""
    mask = Image.new("L", im.size, 0)
    ImageDraw.Draw(mask).ellipse((0, 0, im.size[0] - 1, im.size[1] - 1), fill=255)
    out = im.copy()
    out.putalpha(mask)
    return out


def folder_for(name, density):
    """Capacitor has moved these between mipmap and drawable; follow the template."""
    for kind in ("mipmap", "drawable"):
        d = RES / (kind + "-" + density)
        if (d / (name + ".png")).exists():
            return d
    d = RES / ("mipmap-" + density)
    d.mkdir(parents=True, exist_ok=True)
    return d


def write(src, name, sizes, round_it=False):
    im = Image.open(src).convert("RGBA")
    if round_it:
        im = circle(im)
    for density, px in sizes.items():
        d = folder_for(name, density)
        im.resize((px, px), Image.LANCZOS).save(d / (name + ".png"))
        print("  %-40s %dpx" % (d / (name + ".png"), px))


write("icon-persian-512.png", "ic_launcher", SQUARE)
write("icon-persian-512.png", "ic_launcher_round", SQUARE, round_it=True)
write("icon-persian-maskable-512.png", "ic_launcher_foreground", FOREGR)

# the maskable art is opaque, so whatever colour sits behind it never shows;
# set it anyway so a launcher that ignores the foreground's alpha is not white
bg = RES / "values" / "ic_launcher_background.xml"
if bg.exists():
    bg.write_text(
        '<?xml version="1.0" encoding="utf-8"?>\n'
        "<resources>\n"
        '    <color name="ic_launcher_background">#16305B</color>\n'
        "</resources>\n",
        encoding="utf-8")
    print("  background colour set")
