---
name: room-format
description: How Project-Explore's room text files work, what every symbol means, and a checker that finds rooms that can trap the player. Use this whenever you read, write, edit, review or design a room, hall, shaft, door piece, boss room or item room in android/assets/map, add a new map symbol, or investigate a blocked door or a room that can't be crossed - even for a one-character change, because a room that looks fine alone can be sealed by the door pieces the game adds.
---

# Room files

Rooms are text files in `android/assets/map`: one character per 16-pixel tile, **17 wide and 14 tall**, top row first. The game picks them at random, mirrors some, then places door pieces on top.

After any change, run:

```bash
python3 .claude/skills/room-format/scripts/check_rooms.py hall25          # seconds
python3 .claude/skills/room-format/scripts/check_rooms.py --show hall25   # draws layouts with no way through
python3 .claude/skills/room-format/scripts/check_rooms.py                 # every room, about 15 seconds
```

Then run the `soak-worlds` skill, which tests whole planets, and [see the room in play](#seeing-it-in-play).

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

The rules live in `Tile.java`, `Sector.java`, `WorldLoader.java` and `World.createEntities` (in `WorldLoader` on `refactor`). If you add a symbol, update the code, this table and `KNOWN` in the checker together.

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

- **Number without gaps.** The game counts up from 0 and stops at the first missing file, so `hall26` without `hall25` never appears. This doesn't apply to bosses.
- **Everything may be mirrored** left to right, so a room can't rely on the player arriving from one side.

## Making a room that works

1. **Copy the nearest existing room**, then change it.
2. **Leave space where door pieces land**, or build only steps there. Counting columns and rows from 0 at the top left, today's pieces do this:

   | Piece | Clears | Adds solid tiles |
   |---|---|---|
   | Right door | columns 14-16, rows 6-8 (`doorR0`: 12-16, and 12-13 down to row 11) | column 16 above the door; the ledge at row 9; 14-16 down to the floor for `doorR1` |
   | Floor door | columns 7-9, rows 10-13 | all of row 13 beside the gap; a breakable step in the gap at row 10; **platforms at row 8 (columns 5-11) and row 4 (columns 4-12)** |

   A left door is the same with columns counted from the other side (0-2). A ceiling door is the floor door upside down: gap in rows 0-3 with a breakable step inside, platforms at rows 5 and 9 (see `doorD0` to `doorD2`). Those platforms surprise people, because they land in the middle of the room and can cut a route in two.

   A side door looks like this, and the player walks in at row 8:

   ```
   6     !!!     cleared by the door piece
   7     !!!
   8     !!D     the door
   9     333     ledge
   ```

   If your floor is at row 13, that ledge is 4 tiles up, so put steps of 1 tile in front of it, on both sides. `doorR0` brings its own step, 3 tiles below the ledge.
3. **Fit climbs to the basic jump.** Highest measured jump, holding the button, with no upgrades:

   | Gravity | 50% | 100% | 150% | 250% |
   |---|---|---|---|---|
   | Tiles | 7.8 | 4.5 | 2.9 | 1.7 |

   Planets are LIGHT (60%), STANDARD (100%) or HEAVY (140%, about 3 tiles). **Design for STANDARD:** the owner decided that required steps can be up to 4 tiles, and that HEAVY planets may need the Anti-Gravity Field Generator, which the Collective sells (#29).
   When a planet is made, `Climbs.java` adds a ledge of `7` tiles wherever a room and its neighbours still leave a climb that's too high. Don't count on it: a room of its own should need none.
   The player is 1 tile wide and 2 tall, so 2 tiles of headroom is enough to walk but not to jump.
4. **Give the room one idea**, such as "crawlers on narrow ledges". Show it safely before it's dangerous. If it has two routes, time both: running speed never changes, so the quick route is the one with fewer stops and climbs, not the lower one.
5. **Never require an ability the player might not have** on the way through. Put `?` and bomb-only secrets around rewards instead.
6. **Check, soak, then play it** both ways round.

A person decides whether a room is fun. Present new rooms with a screenshot and say what the idea was.

### Spikes and enemies

- `^` costs about 2 oxygen, then nothing for about a second. It hurts a player moving sideways through it. Put solid ground below it, or the player falls through to the next room.
- A crawler costs about 8, and follows surfaces, so it may climb out of a pit onto your "safe" path.

## Seeing it in play

A new room may not turn up on the planet you land on. In a test copy, make every hall your room (or every shaft, for a shaft):

```bash
G=.claude/skills/run-game/scripts/game.sh; export PLAY_ROOT=/tmp/room-test
$G build --name room
for f in $PLAY_ROOT/room/android/assets/map/hall*.txt; do cp android/assets/map/hall25.txt "$f"; done
$G start --name room --seed 1
$G send --name room "land 1" "goto hall" "wait 60" "shot /absolute/path/room.png"
$G stop --name room
```

This changes only the copy, and shows the room with different doors, both ways round. `goto hall` always goes to the first one. Floor and ceiling doors are rare, so expect to try several planets before you see one.

## What the checker can't see

It proves that a path wide enough for the player exists through one room with every combination of door pieces. It doesn't know about jump height, low ceilings that stop a jump, enemies, spikes, or how two neighbouring rooms line up. `soak-worlds` covers jumps and neighbours; only playing covers the rest.

Many existing rooms fail today. `hall22` is the worst, with no way through in 91% of its door layouts; next are `hall14`, `hall19`, `shaft7` and `hall23`. They're a cause of planets that seal the player in. Compare results before and after your change so that you only answer for your own rooms.

## Why it works this way

- [Building the Level Design of a Procedurally Generated Metroidvania](https://deepnight.net/tutorial/the-level-design-of-dead-cells-a-hybrid-approach/) by Sébastien Bénard, lead designer of *Dead Cells*: people design the rooms and the rules, and the algorithm only arranges them. This game works the same way, so room quality is what players feel.
- [Spelunky Generator Lessons](https://tinysubversions.com/spelunkyGen/) by Darius Kazemi: Spelunky sorts room templates by which exits they guarantee, so any two that meet are sure to connect. The entrance rules above serve the same purpose.
