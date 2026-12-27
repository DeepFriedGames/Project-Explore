#!/usr/bin/env python3
"""Shrinks a large drawing to sprite size, keeping flat colors.

    python3 -I shrink.py large.png sprite.png --size 16x16 --pal android/assets/palette/environment.pal

Every pixel is snapped to the palette first. Then each square of the large picture becomes one pixel,
of whichever color fills most of it, so nothing gets blended into a muddy in-between color.
Draw the large picture at a whole multiple of the sprite's size, on a clear or magenta background."""
import argparse
from collections import Counter
from PIL import Image

def main():
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    p.add_argument("picture"); p.add_argument("sprite")
    p.add_argument("--size", required=True, help="sprite size, such as 32x16")
    p.add_argument("--pal", required=True, help="a JASC .pal file")
    p.add_argument("--dx", type=int, default=0, help="slide the drawing this many large pixels right first")
    p.add_argument("--dy", type=int, default=0, help="slide it this many large pixels down first")
    a = p.parse_args()
    width, height = map(int, a.size.lower().split("x"))
    img = Image.open(a.picture).convert("RGBA")
    if img.width % width or img.height % height or img.width // width != img.height // height:
        raise SystemExit(f"{img.width}x{img.height} is not a whole multiple of {a.size}.")
    scale = img.width // width
    moved = Image.new("RGBA", img.size, (0, 0, 0, 0)); moved.paste(img, (a.dx, a.dy))
    palette = [tuple(map(int, line.split())) for line in open(a.pal).read().split("\n")[3:] if line.strip()]
    nearest = {}

    def snap(c):
        r, g, b, alpha = c
        if alpha < 128 or (r > 180 and g < 100 and b > 180): return None
        if c not in nearest: nearest[c] = min(palette, key=lambda q: (q[0]-r)**2 + (q[1]-g)**2 + (q[2]-b)**2)
        return nearest[c]

    out = Image.new("RGBA", (width, height), (0, 0, 0, 0))
    for x in range(width):
        for y in range(height):
            cell = moved.crop((x*scale, y*scale, (x+1)*scale, (y+1)*scale))
            best = Counter(snap(c) for c in cell.get_flattened_data()).most_common(1)[0][0]
            if best: out.putpixel((x, y), best + (255,))
    out.save(a.sprite)
    used = {c[:3] for c in out.get_flattened_data() if c[3]}
    print(f"sprite {width}x{height}, {len(used)} colors")

if __name__ == "__main__":
    main()
