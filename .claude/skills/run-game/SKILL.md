---
name: run-game
description: Build, launch and play Project-Explore without a human, on any branch, using scripted commands and screenshots. Use this whenever you need to see the game actually running - to reproduce a bug, prove a fix, check that a change plays correctly, take a screenshot, compare branches, visit a boss, or measure speed, jumps or oxygen - even if the user only says "try it", "does it work?" or "play the game". Use it before claiming any gameplay change works.
---

# Run the game

`scripts/game.sh` compiles the game outside the repo, runs it on an invisible screen, and takes commands. The game's own Gradle build is not used, so this proves nothing about that build.

Needs Java 11 or later and Gradle, plus Xvfb on Linux. Only Linux has been tested; on macOS or Windows (Git Bash) add `--show`.

## Quick start

```bash
G=.claude/skills/run-game/scripts/game.sh
$G build                                   # your working files, or: --ref origin/refactor
$G start --seed 1                          # new game with the same planets every time
$G send planets "land 0 1" state "shot /absolute/path/one.png"
$G send "auto Right 600" state doors
$G stop
```

`send` runs its commands in order, waits for them to finish, and prints the replies. It exits with an error and the stack trace if the game crashes. **Look at screenshots with the Read tool**: a clean log doesn't prove that the screen looks right.

**Starting:** `--seed N` begins a new game with a repeatable star system, and `--fresh` a new game with a random one. With neither, the last game continues. Only this test copy's saves are ever touched.

**Comparing branches:** give each copy a `--name`, and repeat it on *every* command. They can run at the same time.

```bash
$G build --name before --ref origin/main;     $G start --name before --seed 1
$G build --name after;                        $G start --name after  --seed 1
for n in before after; do $G send --name $n "land 0 1" "auto Right 600" state "shot /absolute/path/$n.png"; $G stop --name $n; done
```

A seed gives the same planets again on the same code. `main` and `refactor` use it differently, so between those two only the planet *type* can be matched.

## Commands

| Command | What it does |
|---|---|
| `planets` | List the star map: number, type, gravity |
| `land N [TYPE]` | Land on planet N, optionally forcing type 0 to 6, with that type's gravity and colours |
| `hold KEYS FRAMES` | Hold keys, e.g. `hold Right,Z 30`. 60 frames is one second |
| `wait FRAMES` | Let the game run |
| `auto Left\|Right FRAMES` | Simple autopilot; prints each room it enters. Good for passing time, but it gets stuck on hard climbs |
| `state` | Position, speed, oxygen, planet, room, frame rate |
| `map` / `world` | Tiles around the player / the whole planet |
| `ui` | On-screen text, buttons and panels, with where to click, and whether they are off screen |
| `entities` / `doors` | What is active nearby / how many doors are locked |
| `goto PREFIX` | Jump into the first room whose name starts with this, e.g. `goto boss`, `goto itemB` |
| `kill-boss` | Deal lethal damage to the active boss |
| `god`, `oxygen N`, `gravity PERCENT` | Set up a situation |
| `shot FILE` | Save a PNG (absolute path) |
| `click X Y` | Click a menu or planet. Get the position from `ui` |
| `run CLASS ARGS` | Call your own probe; see below |

Default keys: `Left Right Up Down` move and aim, `Z` jump, `X` shoot, `Enter` pause, `Escape` back.
Planet types: 0 terran, 1 rocky, 2 ringed, 3 gaseous, 4 living, 5 station, 6 aquatic. The star map has all seven, and always at least one each of 0 and 2, which have the bosses (`World.BOSS_TYPES`). Rocky, living and aquatic are LIGHT, terran and station STANDARD, ringed and gaseous HEAVY. To try another gravity, use `gravity` after landing.
In `world`: `P` you, `S` start, `=` hall, `|` shaft, `$` boss, a letter for an item room, `.` empty.

## Getting a trustworthy answer

1. **Reproduce first.** Run the unfixed code and see the bug. Otherwise a passing check proves nothing.
2. **Change one thing.** Same planet, same commands, same frame rate, before and after.
3. **Check the picture and the numbers.**
4. **Test at two frame rates** (`start --fps 60`, then `--fps 120`) for anything that moves. The game runs in fixed steps of a sixtieth of a second, so both must give the same speed *per second*. If they don't, something is counting drawn frames (issue #5).
5. **Say what you didn't test.** Sound is off, and there is no gamepad or touch input. A computer drawing the screen in software also says nothing about real-world performance.

To land the way a player does: `ui`, `click` the planet, `ui` again, `click` "Travel", then `wait 200`. `land` with a type, `goto`, `god` and `kill-boss` skip normal play. They're good for reaching a bug quickly, but a fix to something a player does should also be checked with real key presses.

Older branches such as `refactor` still have crashes that `main` has fixed: #1 (killing Bergamot, type 0), #2 (approaching Glibber, type 2), #3 (landing on type 0 or 2).

## Looking inside the running game

To test a theory about a cause, write a class with `public static void run(String[] args)` in a folder of your own, then `build --extra THAT_FOLDER` and `send "run YourClass args"`. Print with `GameDriver.say("ENTITY ...")`: `send` shows lines starting with its own command words in full and shortens everything else. `GameDriver.get(object, "fieldName")` reads private fields. The `soak-worlds` skill is built this way.

## When something goes wrong

- **`already playing`, `audio/World5.ogg not loaded` or `World6`, lone letters, and `enemy_gnats not added to world`:** normal chatter from the game today, not from your change.
- **A dark screenshot:** the screen was still fading in. `wait 90` first.
- **Someone else is using the same name:** pick another `--name`, or set `PLAY_ROOT` to your own folder.

- **Won't build:** the full output is in the `build.log` path it prints. If a new library was added to the game, add it to `scripts/build.gradle` too.
- **`unknown command` or a reflection error after a refactor:** `scripts/GameDriver.java` looks up a few private fields by name. Update them there.
- **Timed out:** the default is 60 seconds; use `send --timeout 180` for long runs.
- **Always `stop` when finished**, so no games are left running.

## Why it works this way

- [Fix Your Timestep!](https://gafferongames.com/post/fix_your_timestep/) by Glenn Fiedler, a standard reference on game loops. It shows that running physics once per rendered frame makes a game "run faster or slower than you intended", and that a fixed step gives the same result from the same inputs. That's why commands here count frames, and why step 4 exists. Read it before working on issue #5.
- [Game Loop](https://gameprogrammingpatterns.com/game-loop.html), from *Game Programming Patterns* by Robert Nystrom, explains the same problem with more background on separating updating from drawing.
