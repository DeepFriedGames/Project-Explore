"""Draws the other sizes of midasium into Entity.png (run from the repository): one speck, a chunk of 100, and a pile
of five chunks. The pile of ten specks was drawn earlier. The atlas entries are in Entity.atlas."""
from PIL import Image

SHEET = 'android/assets/atlas/Entity.png'
COLORS = {'o': (111, 74, 10), 'd': (191, 142, 17), 'g': (255, 191, 0), 'l': (255, 226, 122), 'w': (255, 255, 255)}
SPECK = """
.oo.
olgo
ogdo
.oo."""
CHUNK = """
...ooooo...
..ollggdo..
.olwlggddo.
olwlgggdddo
ollggggdddo
oggggdgdddo
odgggddddoo
.oddddddoo.
..ooooooo.."""
PLACES = ((0, 9), (11, 9), (6, 6), (3, 2), (9, 0))  # the back of the pile first, further down is in front


def draw(rows, onto, x, y):
    for j, row in enumerate(rows.strip('\n').split('\n')):
        for i, c in enumerate(row):
            if c != '.':
                onto.putpixel((x + i, y + j), COLORS[c] + (255,))


def main():
    sheet = Image.open(SHEET).convert('RGBA')
    sheet.paste((0, 0, 0, 0), (120, 1, 160, 21))
    draw(SPECK, sheet, 120, 1)
    draw(CHUNK, sheet, 126, 1)
    for x, y in sorted(PLACES, key=lambda place: place[1]):
        draw(CHUNK, sheet, 138 + x, 1 + y)
    sheet.save(SHEET)


if __name__ == '__main__':
    main()
