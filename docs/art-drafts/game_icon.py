"""Makes the game's icon from the star on the star map, in the color of a yellow star like the Sun (run from the
repository). It writes every picture in android/res, and ic_launcher-web.png. The desktop window uses them too."""
from PIL import Image

SHEET = 'android/assets/atlas/Environment.png'
FRAME = (399, 21, 451, 72)  # the second "star" in Environment.atlas, for its flares
YELLOW = (0xFF, 0xE6, 0x80)  # the picture color of YELLOW in StarType.java, multiplied in like the game does
SPACE = (0, 0, 0, 255)
SIZES = {'mdpi': 48, 'hdpi': 72, 'xhdpi': 96, 'xxhdpi': 144, 'xxxhdpi': 192}

star = Image.open(SHEET).convert('RGBA').crop(FRAME)
star = Image.merge('RGBA', [band.point([v * y // 255 for v in range(256)]) for band, y in
                            zip(star.split(), YELLOW + (255,))])


def on_space(size):
    """The star in the middle of a square of space, one pixel to a pixel, with the corners rounded in steps."""
    icon = Image.new('RGBA', (size, size), SPACE)
    icon.alpha_composite(star.crop(((star.width - size) // 2, (star.height - size) // 2,
                                    (star.width - size) // 2 + size, (star.height - size) // 2 + size)))
    for y, cut in enumerate((5, 3, 2, 1, 1)):
        for x in range(cut):
            for corner in ((x, y), (size - 1 - x, y), (x, size - 1 - y), (size - 1 - x, size - 1 - y)):
                icon.putpixel(corner, (0, 0, 0, 0))
    return icon


# Older phones and the desktop. 48 leaves out only the loosest specks, and keeps nearly every size a whole number of times
small = on_space(48)
for name, size in SIZES.items():
    icon = small.resize((size, size), Image.NEAREST) if size % 48 == 0 else \
        small.resize((size * 2, size * 2), Image.NEAREST).resize((size, size), Image.BOX)
    icon.save(f'android/res/drawable-{name}/ic_launcher.png')
on_space(64).resize((512, 512), Image.NEAREST).save('android/ic_launcher-web.png')

# Newer phones cut their own shape out of a square 108 wide, and always show the middle 66. The star fills 65 of it.
# The space behind it is ic_background_color
front = Image.new('RGBA', (432, 432))
big = star.resize((star.width * 5, star.height * 5), Image.NEAREST)
front.alpha_composite(big, ((432 - big.width) // 2, (432 - big.height) // 2))
front.save('android/res/drawable-xxxhdpi/ic_launcher_foreground.png')
