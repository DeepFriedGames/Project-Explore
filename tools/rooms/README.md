# Rooms

Rooms are text files in `android/assets/map`, with one character for each tile: **17 wide and 14 tall**, top row first. The game picks them at random, mirrors some, then places door pieces on top. To make one, start with [CONTRIBUTING.md](../../CONTRIBUTING.md).

The scripts here check rooms. Run them with `--help` to see what they can do.

- `check_rooms.py` finds rooms with no way through.
- `paths.sh` maps every way through a room, with the jumps it takes.

## Symbols

| Symbol | Meaning |
|---|---|
| space | Empty. On a door piece: "leave what's underneath" |
| `!` | Forced empty. On a door piece, clears what's underneath |
| `0`-`9` | Solid ground in different looks; `1` `2` `3` are general fill |
| `\|` `-` `/` `\` | Solid pipes, walls and slopes. Slopes are solid blocks, not ramps |
| `#` | Breaks when shot or bombed, and comes back after a few seconds |
| `@` | Gold block. Breaks when shot, holds midasium, and stays broken for good, so the player must never need it to stand on |
| `I` | Breakable block hiding an optional item |
| `?` | Solid until the player lands on it, then crumbles for a while |
| `+` | Solid; may become the switch for a locked door |
| `^` | Spikes: not solid, hurts |
| `%` | Background decoration, not solid |
| `D` | Door. Only works in the right-hand column or the top row of the finished room |
| `S` | Player start |
| `$` | Boss |

**Enemies** (each appears about half the time): `c` crawler, `h` hopper, `d` dropper, `s` snail, `w` wasp nest, `g` gnats, `t` turret.

**Items:** `W` wall jump, `C` compression orb, `B` bomb, `J` double jump, `P` phase shot, `O` oxygen tank, `M` missiles, `H` armor. `G` is a large piece of midasium, worth a boss payout (it was the gravity suit).

**Don't use yet:** `T` (#11), `A`, `>` (#10) and `*` do nothing useful today.

The rules live in `Tile.java`, `Sector.java`, `WorldLoader.java` and `World.createEntities`. If you add a symbol, update the code, this table and `KNOWN` in `check_rooms.py` together.

## Kinds of room

| File | Rules |
|---|---|
| `hallN` | Crossed left to right. Needs open tiles in both side columns. May get doors on any side |
| `shaftN` | Climbed top to bottom. Needs open tiles in the top and bottom rows. Doors on any side |
| `itemXN` | Holds reward `X`. Draw it with its way in on the **left**; the game mirrors it when needed |
| `bossN` | `N` is the planet type, 0 to 6, not a running number. Way in on the left |
| `startN` | Exactly one `S`. Way out on the left |
| `doorR`, `doorD` | Pieces for the right side and bottom; mirrored for the left and top |
| `deadR`, `deadD` | Pieces that wall off an unused side |

Numbers have no gaps: the game counts up from 0, and stops at the first missing file. This doesn't apply to bosses.

## Where doors land

Leave this space free, or build only steps there. Columns and rows count from 0 at the top left.

| Piece | Clears | Adds solid tiles |
|---|---|---|
| Right door | columns 14-16, rows 6-8 (`doorR0`: 12-16, and 12-13 down to row 11) | column 16 above the door; the ledge at row 9; 14-16 down to the floor for `doorR1` |
| Floor door | columns 7-9, rows 10-13 | all of row 13 beside the gap; a breakable step in the gap at row 10; **platforms at row 8 (columns 5-11) and row 4 (columns 4-12)** |

A left door is the same with columns counted from the other side (0-2). A ceiling door is the floor door upside down: gap in rows 0-3 with a breakable step inside, platforms at rows 5 and 9 (see `doorD0` to `doorD2`). Those platforms can cut a route in two.
