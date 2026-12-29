"""Draws Gorgebloom's thorns and puts them into Entity.png, below the boss pictures (run from the repository).
The same place is written every time, so it can be run again after a change. The atlas entries are in Entity.atlas."""
from PIL import Image

SHEET = 'android/assets/atlas/Entity.png'
# entity.pal. The browns and the red take the planet's colors; the yellow-green shows that it's alive
OUT, DARK, BARK = (0, 0, 0), (77, 43, 26), (126, 69, 42)
VEIN, VEIN_LIGHT, TIP = (158, 158, 66), (207, 207, 99), (182, 0, 0)
LENGTH, THICK = 48, 16
BARBS = ((12, -1), (19, 1), (28, -1), (35, 1), (43, -1))  # (distance from the tip, side)


def thorn(spread, lying=False):
    """A thorn standing up, its stubby crown in the top row. spread 0 to 2 is how far the barbs have come out.
    One that will lie out of a wall has its left edge straight, as that's the side stood on."""
    cells = {}
    def edges(y):
        wide = 8 + y * 6 // (LENGTH - 1)  # a steady taper, thicker toward the root
        if y in (44, 45, 46, 47):
            wide = 14 + (y - 44) // 2 * 2
        left = 0 if lying else (THICK - wide) // 2
        return left, left + wide
    for y in range(1, LENGTH):
        left, right = edges(y)
        ridge = left + (right - left) * 2 // 3
        for x in range(left, right):
            cells[x, y] = BARK if x < ridge else DARK
        cells[left, y] = VEIN
        if (y + 2) % 9 < 4:  # slanting ridges, as on the vine
            for k in range(right - left - 3):
                if k // 2 == (y + 2) % 9 % 4:
                    cells[left + 1 + k, y] = VEIN
                    cells[left + 2 + k, y] = DARK
        cells[right - 1, y] = OUT if y > 3 else DARK
    # three blunt points, close enough together to stand on
    left, right = edges(1)
    for x in range(left, right):
        cells[x, 1] = VEIN_LIGHT if x < 8 else VEIN
        if (x - left) % 3 != 2:
            cells[x, 0] = VEIN_LIGHT if x < 8 else VEIN
    for y, side in BARBS:
        if lying:
            side = 1
        edge = edges(y)[0] if side < 0 else edges(y)[1] - 1
        reach = spread + 2
        for i in range(0, reach + 1):
            x = edge + side * i
            if not 0 <= x < THICK:
                continue
            high = y - i  # it hooks toward the tip
            thick = max(1, (reach - i) + 1)
            for j in range(thick):
                cells[x, high + j] = (TIP if i >= reach - (spread > 0) else
                                      VEIN if j == 0 else BARK if j < thick - 1 else OUT)
    picture = Image.new('RGBA', (THICK, LENGTH), (0, 0, 0, 0))
    for (x, y), color in cells.items():
        picture.putpixel((x, y), color + (255,))
    return picture


def main():
    sheet = Image.open(SHEET).convert('RGBA')
    for i in range(3):
        sheet.paste(thorn(i), (2 + i * 18, 252))
        # turned to point right, which puts its left edge on top
        sheet.paste(thorn(i, lying=True).transpose(Image.ROTATE_270), (56, 252 + i * 18))
    sheet.save(SHEET)


if __name__ == '__main__':
    main()
