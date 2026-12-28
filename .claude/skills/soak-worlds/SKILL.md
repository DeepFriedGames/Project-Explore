---
name: soak-worlds
description: Generate hundreds or thousands of Project-Explore planets automatically and report which ones are broken - sealed starts, unreachable bosses or items, missing boss rooms, crashes, hangs, and seeds that don't repeat. Use this whenever world generation, room files, doors, planet types, seeds or anything in WorldLoader, World or Sector changes, before merging such a change, or when someone reports being stuck, trapped, or facing an empty or unreachable room on a planet - even if they don't mention testing.
---

# Soak-test the planets

One good planet says nothing about the next thousand. This skill generates many inside the real game, checks each, and gives you seeds so any failure can be repeated.

```bash
S=.claude/skills/soak-worlds/scripts/soak.sh
$S                                       # 200 planets, your working files, seconds
$S --count 1000                          # before merging, a few minutes
$S --ref origin/refactor                 # another branch, without switching
$S --count 1 --seed 1067                 # one planet in detail: the start area drawn, and the whole map
```

It uses the `run-game` skill to build and run the game, so both folders must be present.

## Reading the report

Each line is `SOAK problem NAME planets=HOW_MANY example_seeds=[...]`. A planet can have several.

| Problem | Meaning for a player |
|---|---|
| `start_ledge_too_high_for_gravity` | Gravity is above 215% and the start room needs a climb of more than one tile, so the player can't jump out. No planet is that heavy since #29. Only the start room is checked |
| `sealed_in_first_3_rooms` | Walled in right at the start |
| `sealed_in_a_quarter_of_the_map` | Walled into less than a quarter of the rooms |
| `walled_in_boss`, `walled_in_item_X` | No way in, even through one-tile gaps |
| `boss_too_high_to_jump_to` | Not even perfect jumps lead to the boss without upgrades |
| `boss_needs_perfect_jumps` | Only jumps to the last pixel and moment do |
| `boss_behind_a_lock` | The boss could be reached, but the switches that open the doors on the way can't be shot |
| `no_way_back_out` | The player can get into a place, other than an item room, with no way on to the boss or back to the start |
| `behind_one_tile_gap_...` | Needs the compression orb. Fine if the orb is found first; a boss here isn't |
| `boss_file_missing` | The planet type has no boss room (#4). Expected for every type that isn't in `World.BOSS_TYPES`, and never for those that are |
| `landing_crash ...` | Landing there crashes; shows the file and line |
| `generator_crash`, `hang` | Planet can't be built, or took over 5 seconds |
| `room_cut_off`, `no_boss_room`, `start_rooms` | The planet's layout itself is wrong |
| `same_seed_differs` | The same seed made two different planets, so saves and shared seeds break. Checked on every fifth planet only. One cause is that the generator keeps leftover numbers from the previous planet. The soak clears them, so its own seeds do repeat |
| `signs_...`, `cracks_...`, `flowers_...`, `fork_without_a_sign` | A sign that leads the player ([the plan](../../../docs/WORLDS.md#leading-the-player)) points the wrong way, has a gap, or is missing. No planet should ever show one of these |
| `checker_error` | A fault in this tool or its limits, not proof of a game bug |

Item letters are listed in the `room-format` skill.

For each planet type, a line says how many bosses can be reached by jumping:

- **At least:** with easy jumps, up to 4 tiles high, a foot well on the ground, and time between key presses.
- **At most:** with perfect ones. Whatever isn't reached this way is impossible.

Both are for a player without upgrades, and without the few extra moments the game allows for a late or early jump. HEAVY planets are checked as they feel with the Anti-Gravity Field Generator, which the player is meant to buy first. One more line says how many of their bosses can be reached without it.

The lines starting with `SOAK signs` count the signs. `SignCheck.java` follows them from room to room and finds out for itself, from the tiles, whether they tell the truth. On each planet it then turns the signs of one room round, and counts how often it notices, so `turned round on purpose` and `noticed` should be nearly the same. The few it doesn't notice, listed after them, are on planets with a loop, where the other way round leads to the goal as well. `where_the_line_breaks` counts room changes where two pieces don't meet, and should be 0. `goals left out` are planets where nobody could get to the key item or the boss, so there are no signs to it. `legs_with_a_climb_too_high` is a guess at how many of the ways need a higher jump than the player has.

## What it can't tell you

**`clean` doesn't mean "fun" or "fair".** `Jumps.java` tries every jump from every place on foot, with the numbers of `Player.java`, which were compared with real key presses in the running game. It ignores enemies, oxygen, the harm that spikes do, and creatures that can be ridden. It also counts a block as either there or shot for a whole jump. For those, play the planet.

The 215% limit for a two-tile climb was measured on `main`. If you change jumping or gravity, measure it again and update `Soak.java` and `Jumps.java`, and `JumpMap.java` in the game, which adds the missing ledges. Planet types and their gravity come from the game itself (`pickType` and `getGravity` in `World.java`), so the soak follows when those change. Only on older code does it pick gravity at random.

It makes planets of types 0 to 6, the ones the star map has. Only Terran and Ringed have bosses and signs, so `boss_file_missing` on the other five is normal, and `clean` counts fewer planets. Each planet stands alone, so it doesn't check that every star system has a Terran and a Ringed one; `PlanetTypeTest` does.

## Working with it

1. **Get a baseline first.** Run it on the unchanged code with the same `--count` and `--seed`. Some problems already exist, so only the difference is yours.
2. **Find the cause.** The last line of the report lists the room files found most often where a sealed area ends. Draw one bad planet with `--count 1`: `~` marks where the player can go. Then test your suspicion: in a scratch copy, replace that room file with a plain one, and rerun the same seeds. If the number drops, you've found it.
3. **Look before you trust.** See one failure with your own eyes before reporting or fixing it:

   ```bash
   G=.claude/skills/run-game/scripts/game.sh
   $G build --name look --extra .claude/skills/soak-worlds/scripts
   $G start --name look --fresh
   $G send --name look "run Soak land 1067" god "auto Left 600" "auto Right 600" world "shot /absolute/path/stuck.png"
   $G stop --name look
   ```

   `Soak land` works only from the star map, so restart the game before each one. The autopilot getting stuck proves nothing by itself, so compare with the drawing.

4. **Fix the cause, then rerun the same seeds.** Adding one planet's fix to the generator, or removing a failing seed from the range, hides the problem.
5. **Finish with different seeds** (`--seed 500000`), so you know the fix isn't only good for the ones you studied.

Report it like this: *"1,000 planets, seeds 1000 to 1999: planets sealed in went from 53 to 0, nothing else got worse."*

If you add a check to `Soak.java`, first confirm that it catches a known bad planet and passes a good one.

## Why it works this way

- [Spelunky Generator Lessons](https://tinysubversions.com/spelunkyGen/) by Darius Kazemi: Spelunky builds a guaranteed route from entrance to exit first, then fills in the rest. This game places rooms first and hopes that the doors line up, which is why reachability has to be checked. Building the route first would be the lasting fix.
- [Rooms and Mazes](https://journal.stuffwithstuff.com/2014/12/21/rooms-and-mazes/) by Robert Nystrom, author of *Game Programming Patterns*: fills a dungeon with separate regions, then deliberately stitches them into one connected whole. Useful when repairing connections between rooms.
- [Fix Your Timestep!](https://gafferongames.com/post/fix_your_timestep/) by Glenn Fiedler: on why exact repeatability from the same inputs is worth protecting. `same_seed_differs` guards the same idea here.
