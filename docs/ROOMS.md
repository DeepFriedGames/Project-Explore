# Rooms: the file format, and the order of work

Rooms are drawn by hand in `android/assets/map`, and the game joins them into planets. This page explains the format, what the owner has decided about it, and what comes next. To make a room, start with [CONTRIBUTING.md](../CONTRIBUTING.md).

**The idea:** a room is drawn in text, like ASCII art. The drawing says where, and the legend says what.

## A room file

One [TOML](https://toml.io) file for each room. Copy [`_template.toml`](../android/assets/map/_template.toml), which is read-only.

| Key | What it is |
|---|---|
| `kind` | `hall`, `shaft`, `item`, `boss`, `start`, `door`, `wall` or `dead`. For all but a hall or shaft, the file name starts with what it's for |
| `worlds` | The worlds it may be on, such as `["terran", "ringed"]`. Leave it out for all of them |
| `weight` | How often it's picked, compared with the usual 1. From 0.01 to 1000 |
| `doors` | The sides where a door may go: any of `["left", "right", "up", "down"]`. Leave it out for all of them |
| `idea` | What the player does here, in one sentence |
| `tiles` | The ground, and everything in it. The only drawing that can stop the player |
| `foreground` | Only looks, in front of the player and the creatures |
| `background` | Only looks, behind everything. The game darkens it, so it never looks like ground |
| `[legend]` | Symbols of this room's own. Always last |

**Names.** A hall or shaft can have any name, such as `acid-crumble`, in small letters, numbers and `-`. It can't start with the word for another kind. The other kinds need a start that says what they're for, and anything can follow: `itemA-vault`, `doorL1`, `deadR-rubble`, `start1`. A boss room is exactly `boss` and the number of its planet type. Names that start with `_` aren't rooms.

**How the game picks.** Each room that fits a place draws a number from the planet's seed, the place and its own name, and the best one wins. So a new room only takes the places that it wins. On 60 planets with one more hall, all other rooms stayed as they were. A new name counts as a new room. Gold, creatures and switches draw their numbers from their own place too.

`worlds` and `weight` only work for halls, shafts, item rooms and start rooms, and `doors` only for halls and shafts.

**`doors`** keeps a room out of places where a door would spoil it. A hall that needs its ceiling has `doors = ["left", "right", "down"]`. Where a ceiling door is needed, the game then picks another hall.

- Give the sides as you drew them. The game mirrors the room if its doors only fit that way round.
- It's only about doors. A hall is still open to the halls beside it, and a shaft to those above and below.
- `doors = []` is for a hall that's only ever between two others, or at the end of a row.
- `tools/rooms/paths.sh` finds out which sides work. A test checks that every room works with the doors it allows.
- No room is left out of that test. If you can cross a room and the test says you can't, suspect the test: draw the jumps it tries, compare them with yours, and teach it what it's missing.

**How rare is rare?** A planet has about 40 halls and 24 shafts. For a hall that fits every world, with today's 39 halls:

| `weight` | Planets that have it |
|---|---|
| 1 | about 2 in 3 |
| 0.1 | 1 in 10 |
| 0.01 | 1 in 100 |

**Drawings** are 17 characters wide and 14 rows tall, top row first, between `'''` marks. Type the slope `\` once, like any other symbol. Many formats want `\\` instead, but not here.

**Symbols** are explained in [`_legend.toml`](../android/assets/map/_legend.toml), and nowhere else. The game and the room tools read it.

**A room's own legend** can change a symbol, or add one:

```toml
[legend]
c = { chance = 0.9 }                      # still a crawler, but likelier than half the time
k = { tile = "rock2", thing = "switch" }  # a switch that looks like rock, until the game picks it for a door
p = { tile = "plant", thing = "crawler" } # a crawler disguised as a plant
```

- `tile` is a tile's name, and `thing` a thing's name, both from `_legend.toml`.
- A switch can only look like a solid tile, and is shown as a switch once the game picks it for a door. Gold always looks like gold. Everything else needs a tile that isn't solid.
- A creature with a `tile` wears it as a disguise, and carries it along until the first hit. When the creature isn't there, an ordinary tile is. For a creature that only starts behind a plant, put the plant on `foreground`.
- `chance` only works for creatures.

**Something big** is drawn at its real size, as a full rectangle of one symbol with an odd width. Gorgebloom is 5 by 3 in `boss0.toml`. It hangs if there's solid ground above, and stands if not.

## Tiles

A tile's name is the name of its picture in `atlas/Environment.atlas`. Its symbol is only how rooms draw it. So there's no limit of ten kinds of ground.

**Each row of `Environment.png` is the design of one planet,** and its own pool of tiles. Keep every row whole, and only extend it:

- Never move or replace a tile that's there.
- A new tile is drawn for the planets that need it, in their style, in the same column of each row. `worlds` in `_legend.toml` says which ones. A test checks that the pictures are there.
- A room that uses a tile can only be on planets that have it. The game and the checker refuse it otherwise. A room with wildcards can be anywhere.
- The sheet is full on the right, so it has to be made wider first. The new part also needs the planet's colours: `World.generateTileRegions` only recolours the piece called `tileSheet`.

To add a tile once it's drawn, put its name under `[tiles]` in `_legend.toml`. A room then picks a symbol for it.

### Wildcards

Draw a shape with `*`, and the game chooses the tiles, so that the whole shape looks like one piece on any planet.

- It uses the wave function in `WaveFunction.java`, one shape at a time. `Wildcards.java` runs it last, when the planet is finished.
- **The rules are in `_legend.toml`,** under `[fill]`: how often each tile is chosen, and what it accepts above, below, left and right. Two neighbours have to accept each other.
- Every tile it can choose is plain solid ground. So it changes looks, and never where the player can go.
- To offer a new tile to wildcards, give it a line there. A new kind of rock also goes in the `rock` group under `[groups]`, or it never mixes with the others. Planets without the tile leave it out.
- At least one tile has to accept itself on every side, as rock does. The game falls back on it.

No room uses wildcards yet. Changing the looks of a room that's there is for the owner to decide.

## Decided by the owner

- **The format is TOML** (31 December 2026).
- **`!` erases.** In a door piece it clears the ground, creatures and items under it, so that the player can always get in and out. That's on purpose, and no checker should complain about what it erases.
- **Each side has its own door files:** `doorL`, `doorR`, `doorU` and `doorD`. The game never mirrors them. The owner draws them.
- **`:` is the empty place where the camera stops**, at the edge of a boss room. It used to be `!` too.
- **Names are consistent.** An item has the same letter in its room's name, on the planet's plan and inside the room.
- **Each row of the tile sheet is one planet's design.** Expand it, and keep it. A new tile doesn't have to be in every row: each planet chooses from what it has.
- **Wildcards are filled by the wave function,** with the rules in the tile data.

## Order of work

What's left is in the issues. Take them in this order, one for each branch.

| Step | State |
|---|---|
| 1. The format: TOML, one legend, consistent names | Done |
| 2. Layers, chances, switches that look like rock, big things | Done |
| 3. Rooms say which worlds they fit, and how often | Done |
| 4. Wildcards, filled by the wave function | Done |
| 5. More tiles in each planet's row | [#254](https://github.com/DeepFriedGames/Project-Explore/issues/254) |
| 6. Rooms with real names, where a new one doesn't change every planet | Done |
| 7. Water, lava and acid | [#256](https://github.com/DeepFriedGames/Project-Explore/issues/256) |
| 8. Gates that a switch opens inside a room | [#257](https://github.com/DeepFriedGames/Project-Explore/issues/257) |
| 9. A room editor: Tiled, and a quick preview | [#258](https://github.com/DeepFriedGames/Project-Explore/issues/258) |
| 10. Creatures that ambush, mimic and drop, together with step 8 | [#260](https://github.com/DeepFriedGames/Project-Explore/issues/260) |

## Rules for changing it

1. **The same seeds have to give the same planets,** unless the change is meant to alter them. If it is, raise `SAVE_VERSION` in `DataService.java`. A new or changed room also alters the places where it is, so raise it in a release that has any.
2. **Read rooms in two places only:** `RoomFile.java` for the game, and `Room` in `tools/rooms/check_rooms.py` for the tools. Change both together. `RoomFileTest` and the checker both read every room.
3. **Never list symbols in code.** Ask `Tile` or `Legend` what one does. `Letter` has the few that the code looks for.
4. Run `check_rooms.py`, `./gradlew check` and the `soak-worlds` skill, before and after.
