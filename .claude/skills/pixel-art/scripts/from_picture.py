#!/usr/bin/env python3
"""Turns an enlarged pixel art picture (such as one from Gemini) into a true-size sprite.

    python3 -I from_picture.py picture.jpg sprite.png --pal android/assets/palette/entity.pal

It finds the size and position of the drawn pixels, removes the magenta background and can snap the colors
to a palette. Always look at the result, and check the size it prints: simple shapes fit more than one grid.
Needs Pillow."""
import argparse, cmath, math, os
from collections import Counter
from PIL import Image

GOLDS = [(255, 191, 0), (191, 142, 17)]  # midasium, and nothing else
MAGENTA = (255, 0, 255)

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

def load(path):
    """The picture, with anything see-through turned into magenta background."""
    try: img = Image.open(path).convert("RGBA")
    except OSError: raise SystemExit(f"Can't open {path} as a picture.")
    solid = img.getchannel("A").point(lambda alpha: 255 if alpha >= 128 else 0)
    out = Image.new("RGB", img.size, MAGENTA)
    out.paste(img.convert("RGB"), (0, 0), solid)
    return out

def edges(img, across):
    """How often the color changes sharply at each place along the width (across) or the height."""
    if not across: img = img.transpose(Image.TRANSPOSE)
    px = img.load(); found = Counter()
    for y in range(0, img.height, 3):
        last = -9
        for x in range(1, img.width):
            if x - last > 2 and distance(px[x, y], px[x - 1, y]) > 40:
                found[x] += 1; last = x
    return found

def fit(found, size):
    """For this cell size: where the grid starts, how many changes land on it, and how tightly they sit."""
    if not found: return 0.0, 0, 0.0
    turn = 2j * math.pi / size
    pull = sum(n * cmath.exp(turn * e) for e, n in found.items())
    start = cmath.phase(pull) * size / (2 * math.pi)
    near = max(min(1.5, size * 0.2), size * 0.08)
    landed = sum(n for e, n in found.items() if abs((e - start + size / 2) % size - size / 2) <= near)
    return start, landed, abs(pull)

def find_grid(img, columns):
    """The cell size, and where the grid starts across and down."""
    found = [edges(img, True), edges(img, False)]
    total = sum(sum(f.values()) for f in found)
    if not total:
        if columns: return img.width / columns, 0.0, 0.0
        raise SystemExit("No color changes found: is the picture blank?")

    def landed(size): return sum(fit(f, size)[1] for f in found)
    def tightness(size): return sum(fit(f, size)[2] for f in found)
    def finish(sizes):
        size = max(sizes, key=tightness)
        return size, fit(found[0], size)[0], fit(found[1], size)[0]

    longest = max(img.size)
    if columns:  # a cropped picture's cells aren't exactly width / columns, so look close by too
        guess = img.width / columns
        step = guess * guess * 0.04 / longest
        reach = int(guess * 0.05 / step)
        return finish([guess + i * step for i in range(-reach, reach + 1)])
    size = img.width / 4
    while size >= 4:  # the largest cell that fits wins
        if landed(size) >= 0.95 * total:  # the first to fit is a little too large
            return finish([size * (1 - i / 2000) for i in range(161)])
        size -= max(0.002, size * size * 0.04 / longest)
    raise SystemExit("No regular pixel grid found (each drawn pixel must be at least 4 wide). "
                     "Give --columns, or ask for a new picture.")

def cells(length, size, start):
    """Where the first cell begins, and how many there are. Slivers cut off at the sides are left out."""
    start = (start + size * 0.3) % size - size * 0.3
    if start > size * 0.3: start -= size
    return start, max(1, int((length - start) / size + 0.7))

def background_color(img):
    """The most common color round the edge if it's a kind of magenta, or else plain magenta."""
    w, h = img.size
    rim = Counter(img.getpixel(p) for x in range(w) for p in ((x, 0), (x, h - 1)))
    rim.update(img.getpixel(p) for y in range(h) for p in ((0, y), (w - 1, y)))
    c = rim.most_common(1)[0][0]
    return c if c[0] > 180 and c[1] < 100 and c[2] > 180 else MAGENTA

def main():
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    p.add_argument("picture"); p.add_argument("sprite", help="where to save, ending in .png")
    p.add_argument("--pal", help="snap every color to the nearest one in this JASC .pal file")
    p.add_argument("--gold", action="store_true", help="also snap to the two midasium golds, for art that shows midasium")
    p.add_argument("--columns", type=int, help="drawn pixels across the whole picture, border included, if the guess is wrong")
    p.add_argument("--keep-canvas", action="store_true", help="don't trim the empty border, e.g. to line up frames")
    a = p.parse_args()
    if os.path.splitext(a.sprite)[1].lower() != ".png": p.error("the sprite must be saved as .png")
    img = load(a.picture)
    if a.columns is not None and not 1 <= a.columns <= img.width: p.error(f"--columns must be from 1 to {img.width}")
    palette = read_palette(a.pal, a.gold) if a.pal else None
    size, left, top = find_grid(img, a.columns)
    left, columns = cells(img.width, size, left)
    top, rows = cells(img.height, size, top)
    background = background_color(img)

    def sample(x, y):
        return img.getpixel((min(max(int(left + x * size), 0), img.width - 1),
                             min(max(int(top + y * size), 0), img.height - 1)))

    out = Image.new("RGBA", (columns, rows), (0, 0, 0, 0)); mixed = removed = golds = 0
    for x in range(columns):
        for y in range(rows):
            samples = [sample(x + i, y + j) for i in (.3, .5, .7) for j in (.3, .5, .7)]
            c = tuple(sorted(s[n] for s in samples)[4] for n in range(3))
            mixed += any(distance(s, c) > 40 for s in samples)
            if distance(c, background) <= 60: removed += 1; continue
            if palette:
                golds += any(distance(c, g) <= 30 for g in GOLDS)
                c = min(palette, key=lambda q: sum((q[n] - c[n]) ** 2 for n in range(3)))
            out.putpixel((x, y), c + (255,))
    if removed == columns * rows: raise SystemExit("Nothing but background found, so nothing was saved.")
    if not a.keep_canvas: out = out.crop(out.getbbox())
    try: out.save(a.sprite)
    except OSError as e: raise SystemExit(f"Can't save {a.sprite}: {e.strerror}")
    colors = len({c[:3] for _, c in out.getcolors(columns * rows) if c[3]})
    print(f"grid {columns}x{rows} ({size:.1f} picture pixels each), sprite {out.width}x{out.height}, "
          f"{colors} colors, {mixed} unclear cells")
    print("Check that size: a simple shape fits a coarser grid just as well. If it's wrong, give --columns.")
    if not removed: print("WARNING: no magenta background found, so nothing was made clear.")
    if golds and not a.gold: print(f"WARNING: {golds} midasium gold pixels were changed. Give --gold to keep them.")

if __name__ == "__main__":
    main()
