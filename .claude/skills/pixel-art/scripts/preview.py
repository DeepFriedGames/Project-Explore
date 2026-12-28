#!/usr/bin/env python3
"""Shows a draft in the colors that different planets would give it, enlarged, without putting it in the game.

    python3 -I preview.py sprite.png planets.png                  # tiles and creatures
    python3 -I preview.py tile.png planets.png --repeat 3         # a 3 by 3 block of a tile
    python3 -I preview.py background.png planets.png --background # backgrounds

The first picture is the draft as drawn. The others turn the nine world colors by a different amount each,
the way PaletteService.generatePalette does. Items, doors, the player and bosses keep their drawn colors in
the game, so they don't need this. Needs Pillow. Run it from the top of the repository."""
import argparse, colorsys, os
from PIL import Image

def main():
    p = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    p.add_argument("sprite"); p.add_argument("picture", help="where to save, ending in .png")
    p.add_argument("--pal", default="android/assets/palette/environment.pal")
    p.add_argument("--planets", type=int, default=6, help="how many planets to show")
    p.add_argument("--repeat", type=int, default=1, help="repeat the sprite this many times each way")
    p.add_argument("--scale", type=int, default=8, help="how much to enlarge it")
    p.add_argument("--background", action="store_true", help="tint the whole picture, as the game does with backgrounds")
    a = p.parse_args()
    if min(a.planets, a.repeat, a.scale) < 1: p.error("--planets, --repeat and --scale must be 1 or more")
    if os.path.splitext(a.picture)[1].lower() != ".png": p.error("the picture must be saved as .png")
    try: img = Image.open(a.sprite).convert("RGBA")
    except OSError: raise SystemExit(f"Can't open {a.sprite} as a picture.")
    try: colors = [tuple(map(int, line.split()[:3])) for line in open(a.pal).read().split("\n")[3:] if line.strip()]
    except (OSError, ValueError): raise SystemExit(f"Can't read {a.pal} as a JASC .pal file.")

    def turn(c, seed):
        h, l, s = colorsys.rgb_to_hls(*(v / 255 for v in c))
        return tuple(round(v * 255) for v in colorsys.hls_to_rgb((h + seed) % 1, l, s))

    def planet(seed):
        out = img.copy(); px = out.load()
        new = {c: turn(c, seed) for c in colors}; tint = new[colors[1]]
        for y in range(out.height):
            for x in range(out.width):
                c = px[x, y]
                rgb = tuple(v * t // 255 for v, t in zip(c[:3], tint)) if a.background else new.get(c[:3], c[:3])
                px[x, y] = rgb + (c[3],)
        return out

    gap = 2
    w, h = img.width * a.repeat + gap, img.height * a.repeat + gap
    sheet = Image.new("RGBA", (w * (a.planets + 1) + gap, h + gap), (24, 24, 32, 255))
    for i, one in enumerate([img] + [planet((n + 0.5) / a.planets) for n in range(a.planets)]):
        for x in range(a.repeat):
            for y in range(a.repeat):
                sheet.alpha_composite(one, (gap + i * w + x * img.width, gap + y * img.height))
    try: sheet.resize((sheet.width * a.scale, sheet.height * a.scale), Image.NEAREST).save(a.picture)
    except OSError as e: raise SystemExit(f"Can't save {a.picture}: {e.strerror}")
    print(f"the draft as drawn, then on {a.planets} planets")

if __name__ == "__main__":
    main()
