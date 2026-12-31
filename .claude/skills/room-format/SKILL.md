---
name: room-format
description: How Project-Explore's room text files work, what every symbol means, a checker that finds rooms that can trap the player, and a map of every way through a room that finds platforms with no purpose and dangers that are easily avoided. Use this whenever you read, write, edit, review or design a room, hall, shaft, door piece, boss room or item room in android/assets/map, add a new map symbol, or investigate a blocked door or a room that can't be crossed - even for a one-character change, because a room that looks fine alone can be sealed by the door pieces the game adds.
---

# Room files

Rooms are text files in `android/assets/map`: one character per 16-pixel tile, **17 wide and 14 tall**, top row first. The game picks them at random, mirrors some, then places door pieces on top.

After any change, run:

```bash
python3 .claude/skills/room-format/scripts/check_rooms.py hall25          # seconds
python3 .claude/skills/room-format/scripts/check_rooms.py --show hall25   # draws layouts with no way through
python3 .claude/skills/room-format/scripts/check_rooms.py                 # every room, about 15 seconds
.claude/skills/room-format/scripts/paths.sh --quick hall25                # maps the ways through; seconds
.claude/skills/room-format/scripts/paths.sh hall25                        # the same with floor and ceiling doors too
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
6. **Map the paths and give each one a reason**, as described [below](#a-reason-for-every-path).
7. **Check, soak, then play it** both ways round.

A person decides whether a room is fun. Present new rooms with a screenshot and say what the idea was.

### A reason for every path

These are the owner's rules, from [playing the first generated rooms](https://github.com/DeepFriedGames/Project-Explore/issues/206).

1. **Map every path a player could take**, from each side. `paths.sh` lists each place to stand as `route` (on a shortest way across) or `detour`, and what is there.
2. **A dead end, an optional platform or a trickier path needs a reward.** Use midasium (`@`) or a switch (`+`). `paths.sh` says `NO REASON to go to` for those without one.
   - **Midasium is set in rock**, with only one side open to shoot, and only 1 or 2 blocks at a time. Never put it where the player has to stand on it. One block is enough for most rooms, above all shafts.
   - **A switch only matters if the game picks it** to unlock a door. Otherwise it's only there to look at, so mix rooms with switches and rooms with midasium. Put it where a shot reaches it.
   - An early planet should hold about 500 midasium. The soak's `midasium without the boss` line shows it.
3. **Too easy? Add a critter** (`c` `h` `d` `s` `w` `g`), on the path the player really takes. See [what each one does](#enemies-make-a-room-interesting).
4. **Crumbling blocks (`?`) need something treacherous under them**: spikes, a critter or a pit. Over plain ground they're only decoration.
5. **A danger that's easily avoided might as well not be there.** `paths.sh` says `EASILY AVOIDED`. Block the safe way, or put a reward on the dangerous one.
6. **Use variety in the blocks.** Mix `1` `2` `3` in rock, and make some platforms of pipe (`7--7`) or `4`, with `\` and `/` to round off what hangs. `check_rooms.py` warns about `little variety`, and about midasium that breaks rule 2. A few hand-made rooms get these warnings too, and they're fine.

`paths.sh` only knows jumps and distances. It counts a reward as near when it's within 3 columns and 5 rows, and can't tell whether a path is fun.

### Enemies make a room interesting

An enemy can be where a room begins: pick one, and build around it. It can also be the last touch, when a room is nearly done and a dropper would make it more interesting. Both are good, and not every room needs an enemy. Either way, ask:

1. **How can the player interact with it?** Shoot it, ride it, bait it, trap it, leave it alone.
2. **How can the player dodge it?** Then make sure that the room has the space, the ledge or the moment that this needs.

What they do today, from the code. Shots are plain ones, without upgrades, and fly about 4 tiles:

| | Behaviour | Interact | Dodge | Suits |
|---|---|---|---|---|
| `c` crawler | Crawls round and round the surface it's on, at a quarter of the player's speed. Costs 8 | 1 shot | Jump over, or wait until it's on the other side | A floating block that the player has to land on |
| `h` hopper | Hops about at random, up to 4 tiles high on STANDARD. Costs 4 | 3 shots. Walls 4 tiles high hold it on STANDARD, but not on LIGHT | Stay above it, or run under a high hop. A low ceiling flattens its hops | A pit to cross, or a narrow gap |
| `d` dropper | Crawls on the ceiling. Falls when the player is below and within 3 tiles, then throws 3 rocks up. Costs 5, a rock 6 | 4 shots. **Can be ridden** | Bait it: step close, step back, and pass once it has landed | A place where stopping is hard, or a ledge with room to step back |
| `s` snail | Harmless and very slow. Leaves slime on up to 6 tiles, which makes the player slide | 2 shots, but only at its soft side. **Can be ridden** | Jump the slime, or stop well before an edge | Short ledges above spikes |
| `w` wasp nest | While the player is below it, sends one wasp at a time. It sinks to the player's height, then charges sideways a bit faster than they run. Costs 18. Walls don't stop it | Nest 4 shots, wasp 1 | Change height once it charges, or get above the nest | A choice between a high and a low road |
| `g` gnats | Within 5 tiles they chase, a little slower than the player runs. Cost 2 again and again | 1 shot, but small | Keep moving | Anything that makes the player stop, such as a breakable gate |
| `t` turret | Fires only when the player fires. Costs 1 | 4 shots | Don't shoot | Beside breakable blocks. No room uses it yet, so try it in the game first |

Each appears only about half the time, so the room has to work without it, and no way across may depend on a ride.

### Shafts meet every other shaft

Any shaft can be above or below any other, also mirrored, and the player must be able to go up and down.

- **Keep solid platforms in the top and bottom rows narrow**, up to 3 tiles beside the wall. The room above or below may have a ledge in the same place, and two wide ones shut the way.
- **Use breakable blocks (`#`) for anything wider** in those rows.
- **Check with `paths.sh --pairs shaft11`**, which puts the shaft above and below each hand-made one. The hand-made ones can't be climbed in 0 to 16% of pairs. Stay in that range, and aim for 0.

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

It proves that a path wide enough for the player exists through one room with every combination of door pieces. It doesn't know about jump height, low ceilings that stop a jump, enemies, spikes, or how two neighbouring rooms line up. `paths.sh` covers normal jumps, low ceilings, spikes and pairs of shafts, for one room at a time. `soak-worlds` covers whole planets; only playing covers the rest.

Many existing rooms fail today. `hall22` is the worst, with no way through in 91% of its door layouts; next are `hall14`, `hall19`, `shaft7` and `hall23`. They're a cause of planets that seal the player in. Compare results before and after your change so that you only answer for your own rooms.

## Why it works this way

- [Building the Level Design of a Procedurally Generated Metroidvania](https://deepnight.net/tutorial/the-level-design-of-dead-cells-a-hybrid-approach/) by Sébastien Bénard, lead designer of *Dead Cells*: people design the rooms and the rules, and the algorithm only arranges them. This game works the same way, so room quality is what players feel.
- [Spelunky Generator Lessons](https://tinysubversions.com/spelunkyGen/) by Darius Kazemi: Spelunky sorts room templates by which exits they guarantee, so any two that meet are sure to connect. The entrance rules above serve the same purpose.
