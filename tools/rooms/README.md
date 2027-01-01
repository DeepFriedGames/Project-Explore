# Rooms

Rooms are [TOML](https://toml.io) files in `android/assets/map`, with drawings made of text, **17 wide and 14 tall**. The game picks them at random, mirrors some, then places door pieces on top. To make one, start with [CONTRIBUTING.md](../../CONTRIBUTING.md). [ROOMS.md](../../docs/ROOMS.md) explains the format.

The scripts here check rooms, and need Python 3.11 or later. Run them with `--help` to see what they can do.

- `check_rooms.py` finds rooms with no way through.
- `paths.sh` maps every way through a room, with the jumps it takes.

## Symbols

[`_legend.toml`](../../android/assets/map/_legend.toml) says what every symbol means. The game and these scripts read it, so it's the only place to change one.

## Kinds of room

| Kind | Rules |
|---|---|
| `kind = "hall"` | Crossed left to right. Needs open tiles in both side columns. May get doors on any side |
| `kind = "shaft"` | Climbed top to bottom. Needs open tiles in the top and bottom rows. Doors on any side |
| `kind = "item"` | Exactly one item letter, for what it holds. Draw it with its way in on the **left**; the game mirrors it when needed |
| `kind = "boss"` | Exactly one `$`. `worlds` says which planets it's for. Way in on the left |
| `kind = "start"` | Exactly one `S`. Way out on the left |
| `kind = "door"` | A piece for a door on the side where its `D` is. Drawn as they look in the room, and never mirrored |
| `kind = "wall"` | A piece that walls off an unused side. Drawn for the right and the bottom; mirrored for the left and top |

Any room can have any name. [ROOMS.md](../../docs/ROOMS.md#a-room-file) has the rules for names.

## Where doors land

Leave this space free, or build only steps there. Columns and rows count from 0 at the top left.

| Door | `D` | Doorway |
|---|---|---|
| Left | column 0, row 8 | column 0, rows 6-8 |
| Right | column 16, row 8 | column 16, rows 6-8 |
| Top | column 7, row 0 | columns 7-9, row 0 |
| Bottom | column 7, row 13 | columns 7-9, row 13 |

These places never change, because the two halves of a door are in two rooms. The checker tests them. Open the door files to see what else a piece clears (`!`), and which ledges or steps it brings.
