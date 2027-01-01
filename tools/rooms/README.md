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
| `kind = "hall"` | Crossed left to right. Needs open tiles in both side columns. May get doors on any side |
| `kind = "shaft"` | Climbed top to bottom. Needs open tiles in the top and bottom rows. Doors on any side |
| `itemX…` | Holds reward `X`. Draw it with its way in on the **left**; the game mirrors it when needed |
| `bossN` | `N` is the planet type, 0 to 6. Way in on the left |
| `start…` | Exactly one `S`. Way out on the left |
| `doorL…`, `doorR…`, `doorU…`, `doorD…` | Pieces for a door on the left, right, top (up) and bottom (down). Drawn as they look in the room, and never mirrored |
| `deadR…`, `deadD…` | Pieces that wall off an unused side. Drawn for the right and the bottom; mirrored for the left and top |

A hall or shaft can have any name, and `…` is any ending. `dead0` has to stay, because the map shows it for rooms that haven't been explored. [ROOMS.md](../../docs/ROOMS.md#a-room-file) has the rules for names.

## Where doors land

Leave this space free, or build only steps there. Columns and rows count from 0 at the top left.

| Piece | `D` | Doorway |
|---|---|---|
| `doorL` | column 0, row 8 | column 0, rows 6-8 |
| `doorR` | column 16, row 8 | column 16, rows 6-8 |
| `doorU` | column 7, row 0 | columns 7-9, row 0 |
| `doorD` | column 7, row 13 | columns 7-9, row 13 |

These places never change, because the two halves of a door are in two rooms. The checker tests them. Open the door files to see what else a piece clears (`!`), and which ledges or steps it brings.
