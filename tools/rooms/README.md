# Rooms

Rooms are [TOML](https://toml.io) files in `android/assets/map`, with drawings made of text, **17 wide and 14 tall**. The game picks them at random, mirrors some, then places door pieces on top. To make one, start with [CONTRIBUTING.md](../../CONTRIBUTING.md). [ROOMS.md](../../docs/ROOMS.md) explains the format.

The scripts here check rooms, and need Python 3.11 or later. Run them with `--help` to see what they can do.

- `check_rooms.py` finds rooms with no way through.
- `paths.sh` maps every way through a room, with the jumps it takes.

## Symbols

[`_legend.toml`](../../android/assets/map/_legend.toml) says what every symbol means. The game and these scripts read it, so it's the only place to change one.

## Kinds of room

| File | Rules |
|---|---|
| `hallN` | Crossed left to right. Needs open tiles in both side columns. May get doors on any side |
| `shaftN` | Climbed top to bottom. Needs open tiles in the top and bottom rows. Doors on any side |
| `itemXN` | Holds reward `X`. Draw it with its way in on the **left**; the game mirrors it when needed |
| `bossN` | `N` is the planet type, 0 to 6, not a running number. Way in on the left |
| `startN` | Exactly one `S`. Way out on the left |
| `doorLN`, `doorRN`, `doorUN`, `doorDN` | Pieces for a door on the left, right, top (up) and bottom (down). Drawn as they look in the room, and never mirrored |
| `deadRN`, `deadDN` | Pieces that wall off an unused side. Drawn for the right and the bottom; mirrored for the left and top |

Numbers have no gaps: the game counts up from 0, and stops at the first missing file. This doesn't apply to bosses.

## Where doors land

Leave this space free, or build only steps there. Columns and rows count from 0 at the top left.

| Piece | `D` | Doorway |
|---|---|---|
| `doorL` | column 0, row 8 | column 0, rows 6-8 |
| `doorR` | column 16, row 8 | column 16, rows 6-8 |
| `doorU` | column 7, row 0 | columns 7-9, row 0 |
| `doorD` | column 7, row 13 | columns 7-9, row 13 |

These places never change, because the two halves of a door are in two rooms. The checker tests them. Open the door files to see what else a piece clears (`!`), and which ledges or steps it brings.
