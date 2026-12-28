#!/usr/bin/env python3
"""Shrinks a large drawing to sprite size, keeping flat colors.

    python3 -I shrink.py large.png sprite.png --size 16x16 --pal android/assets/palette/environment.pal

Every pixel is snapped to the palette first. Then each square of the large picture becomes one pixel. It's
clear if more than half of the square is, and otherwise takes the color that fills most of the rest, so
nothing gets blended into a muddy in-between color.
Draw the large picture at a whole multiple of the sprite's size, on a clear or magenta background.
Needs Pillow."""
import argparse, os, re
from collections import Counter
from PIL import Image

GOLDS = [(255, 191, 0), (191, 142, 17)]  # midasium, and nothing else

def distance(a, b):
    return max(abs(i - j) for i, j in zip(a, b))

def read_palette(path, gold):
    """The colors in a JASC .pal file, with the midasium golds only if asked for."""
    try:
        lines = open(path).read().split("\n")
        if lines[0].strip() != "JASC-PAL": raise ValueError
        colors = [tuple(map(int, line.split()[:3])) for line in lines[3:] if line.strip()]
    except (OSError, ValueError, UnicodeDecodeError):
        raise SystemExit(f"Can't read {path} as a JASC .pal file.")
    return [c for c in colors if c not in GOLDS] + (GOLDS if gold else [])

def main():
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    p.add_argument("picture"); p.add_argument("sprite", help="where to save, ending in .png")
    p.add_argument("--size", required=True, help="sprite size, such as 32x16")
    p.add_argument("--pal", required=True, help="a JASC .pal file")
    p.add_argument("--gold", action="store_true", help="also snap to the two midasium golds, for art that shows midasium")
    p.add_argument("--dx", type=int, default=0, help="slide the drawing this many large pixels right first")
    p.add_argument("--dy", type=int, default=0, help="slide it this many large pixels down first")
    a = p.parse_args()
    if not re.fullmatch(r"[1-9]\d*[xX][1-9]\d*", a.size): p.error("--size must look like 32x16")
    if os.path.splitext(a.sprite)[1].lower() != ".png": p.error("the sprite must be saved as .png")
    width, height = map(int, a.size.lower().split("x"))
    try: img = Image.open(a.picture).convert("RGBA")
    except OSError: raise SystemExit(f"Can't open {a.picture} as a picture.")
    if img.width % width or img.height % height or img.width // width != img.height // height:
        raise SystemExit(f"{img.width}x{img.height} is not a whole multiple of {a.size}.")
    scale = img.width // width
    moved = Image.new("RGBA", img.size, (0, 0, 0, 0)); moved.paste(img, (a.dx, a.dy))
    palette = read_palette(a.pal, a.gold)
    nearest = {}

    def snap(c):
        if c[3] < 128 or distance(c[:3], (255, 0, 255)) <= 60: return None
        if c not in nearest: nearest[c] = min(palette, key=lambda q: sum((q[n] - c[n]) ** 2 for n in range(3)))
        return nearest[c]

    out = Image.new("RGBA", (width, height), (0, 0, 0, 0))
    for x in range(width):
        for y in range(height):
            cell = moved.crop((x*scale, y*scale, (x+1)*scale, (y+1)*scale))
            count = Counter()
            for n, c in cell.getcolors(scale * scale): count[snap(c)] += n
            if count.pop(None, 0) * 2 > scale * scale: continue
            out.putpixel((x, y), count.most_common(1)[0][0] + (255,))
    if not out.getbbox(): raise SystemExit("The sprite would be empty, so nothing was saved. Check --dx, --dy and the background.")
    try: out.save(a.sprite)
    except OSError as e: raise SystemExit(f"Can't save {a.sprite}: {e.strerror}")
    used = {c[:3] for _, c in out.getcolors(width * height) if c[3]}
    print(f"sprite {width}x{height}, {len(used)} colors")
    if not a.gold and any(distance(c[:3], g) <= 30 for c in nearest for g in GOLDS):
        print("WARNING: midasium gold was changed to other colors. Give --gold to keep it.")

if __name__ == "__main__":
    main()
