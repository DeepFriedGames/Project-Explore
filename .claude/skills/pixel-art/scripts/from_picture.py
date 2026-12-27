#!/usr/bin/env python3
"""Turns an enlarged pixel art picture (such as one from Gemini) into a true-size sprite.

    python3 -I from_picture.py picture.jpg sprite.png --pal android/assets/palette/entity.pal

It finds the size of the drawn pixels, removes the magenta background and can snap the colors to a palette.
Always look at the result: a picture that isn't drawn on a regular grid can't be converted cleanly."""
import argparse
from PIL import Image

def edges(img, across):
    """Where the color changes sharply, along the width (across) or the height."""
    if not across: img = img.transpose(Image.TRANSPOSE)
    px = img.load(); found = []
    for y in range(0, img.height, 3):
        last = -9
        for x in range(1, img.width):
            if x - last > 2 and max(abs(a - b) for a, b in zip(px[x, y], px[x - 1, y])) > 40:
                found.append(x); last = x
    return found

def cell_size(img):
    """The largest square cell whose grid lines hold nearly all the color changes."""
    found = [(e, True) for e in edges(img, True)] + [(e, False) for e in edges(img, False)]
    if not found: raise SystemExit("No color changes found: is the picture blank?")
    for columns in range(4, img.width // 4 + 1):
        size = img.width / columns
        on_grid = sum(abs(e - round(e / size) * size) <= max(1.5, size * 0.08) for e, _ in found)
        if on_grid >= 0.95 * len(found): return size
    raise SystemExit("No regular pixel grid found. Ask for a new picture, or give --columns.")

def is_background(c):
    return c[0] > 180 and c[1] < 100 and c[2] > 180

def main():
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    p.add_argument("picture"); p.add_argument("sprite")
    p.add_argument("--pal", help="snap every color to the nearest one in this JASC .pal file")
    p.add_argument("--columns", type=int, help="drawn pixels across the whole picture, if the guess is wrong")
    p.add_argument("--keep-canvas", action="store_true", help="don't trim the empty border, e.g. to line up frames")
    a = p.parse_args()
    img = Image.open(a.picture).convert("RGB")
    size = img.width / a.columns if a.columns else cell_size(img)
    columns, rows = round(img.width / size), round(img.height / size)
    palette = None
    if a.pal:
        palette = [tuple(map(int, line.split())) for line in open(a.pal).read().split("\n")[3:] if line.strip()]
    out = Image.new("RGBA", (columns, rows), (0, 0, 0, 0)); mixed = 0
    for x in range(columns):
        for y in range(rows):
            samples = [img.getpixel((int((x + i) * img.width / columns), int((y + j) * img.height / rows)))
                       for i in (.3, .5, .7) for j in (.3, .5, .7)]
            c = tuple(sorted(s[n] for s in samples)[4] for n in range(3))
            mixed += any(max(abs(s[n] - c[n]) for n in range(3)) > 40 for s in samples)
            if is_background(c): continue
            if palette: c = min(palette, key=lambda q: sum((q[n] - c[n]) ** 2 for n in range(3)))
            out.putpixel((x, y), c + (255,))
    if not a.keep_canvas and out.getbbox(): out = out.crop(out.getbbox())
    out.save(a.sprite)
    colors = len({px[:3] for _, px in out.getcolors(columns * rows) if px[3]})
    print(f"grid {columns}x{rows}, sprite {out.width}x{out.height}, {colors} colors, {mixed} unclear cells")

if __name__ == "__main__":
    main()
