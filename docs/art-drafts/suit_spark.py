"""Draws the sparks of armor that crushing air damages (9 x 9, four shapes of two frames each) and puts them into Entity.png and .atlas
(run from the repository). The first frame of a shape is the strike, white hot with blue beside it, and the second is
what is left of it, broken up and blue. White and bright blue stay as they are on every planet. Running it
again repaints the same places."""
import re
from PIL import Image

SHEET = 'android/assets/atlas/Entity.png'
ATLAS = 'android/assets/atlas/Entity.atlas'
NAME, SIZE = 'suit_spark', 9
COLORS = {'w': (255, 255, 255), 'b': (0, 119, 255)}

# strike and afterwards, for each shape. The blue beside the white is what makes it show against the pale suit
FRAMES = [
    # a bolt down to the right
    ("wb.......", ".wb......", "..wb.....", "..bwwwb..", "....bbwb.", ".....wb..", "......wb.", "......bww", "........."),
    ("b........", ".b.......", ".........", "...wb....", ".......b.", ".....b...", ".........", "......b..", "........b"),
    # a forked one, up
    ("....wb...", "...wb...w", "..wb...wb", "..bwb.wb.", "...bwwb..", "...wbb...", "..wb.....", ".bwb.....", ".w......."),
    ("....b....", "........b", "..b......", ".......b.", "....wb...", ".........", "..b......", ".........", ".b......."),
    # a flat crackle
    (".........", "..w......", ".bwwb...w", ".wbbw..wb", "wb..bw.wb", "b....wwb.", ".....bb..", ".........", "........."),
    (".........", "..b......", "....b....", ".b.......", "b...wb..b", ".........", "......b..", ".........", "........."),
    # a snap with loose bits
    ("......wb.", ".w...wb..", "..b.wb...", "...wwwwb.", "...bbwbb.", "...wb....", "..wb..b..", ".bw....w.", "........."),
    ("........b", ".b.......", ".........", "....wb...", ".......b.", "..b......", ".........", ".b.....b.", "........."),
]


def picture(rows):
    assert len(rows) == SIZE and all(len(r) == SIZE for r in rows), rows
    image = Image.new('RGBA', (SIZE, SIZE))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c != '.':
                image.putpixel((x, y), COLORS[c] + (255,))
    return image


def regions(atlas):
    """Every region in the atlas: name, index and rectangle."""
    found = re.findall(r'^(\w+)\n  rotate: \w+\n  xy: (\d+), (\d+)\n  size: (\d+), (\d+)\n(?:  .*\n)*?  index: (-?\d+)',
                       atlas, re.M)
    return [(n, int(i), int(x), int(y), int(w), int(h)) for n, x, y, w, h, i in found]


def free_places(sheet, taken, count):
    """Empty places side by side, two clear pixels from everything else."""
    step = SIZE + 2
    alpha = sheet.getchannel('A')
    for y in range(2, sheet.height - step):
        for x in range(2, sheet.width - step * count):
            left, top, right, bottom = x - 2, y - 2, x + step * count, y + step
            if any(left < rx + rw and rx < right and top < ry + rh and ry < bottom for _, _, rx, ry, rw, rh in taken):
                continue
            if alpha.crop((left, top, right, bottom)).getbbox() is None:
                return [(x + i * step, y) for i in range(count)]
    raise SystemExit('no room left in the sheet: enlarge it')


if __name__ == '__main__':
    pictures = [picture(f) for f in FRAMES]
    sheet = Image.open(SHEET).convert('RGBA')
    atlas = open(ATLAS).read()
    places = [(x, y) for n, i, x, y, _, _ in sorted(regions(atlas), key=lambda r: r[1]) if n == NAME]
    if not places:
        places = free_places(sheet, regions(atlas), len(pictures))
        atlas = atlas.rstrip('\n') + '\n' + ''.join(
            f'{NAME}\n  rotate: false\n  xy: {x}, {y}\n  size: {SIZE}, {SIZE}\n  orig: {SIZE}, {SIZE}\n'
            f'  offset: 0, 0\n  index: {i}\n' for i, (x, y) in enumerate(places))
        open(ATLAS, 'w').write(atlas)
    for p, place in zip(pictures, places):
        sheet.paste(p, place)
    sheet.save(SHEET)
    print(NAME, 'at', places)
