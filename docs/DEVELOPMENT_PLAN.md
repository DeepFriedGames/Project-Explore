# Project-Explore: Development Plan

*Version 1. December 2026.*

## Where the game stands

Project-Explore is a Metroid-style platformer. You choose a planet from a star system, explore a map generated from hand-made rooms, collect upgrades, and try to survive with permadeath. That core works: in testing, the generator built 200 planets with no crashes, hangs or disconnected rooms, and the game was playable across several rooms.

It can't be finished yet, though. Both existing bosses crash the game, five of seven planet types have no boss, and there is no ending.

**The strategy in one line:** make a small game that can be won, then make it bigger.

### How this was checked

I played desktop builds of `main` and `refactor` with scripted input, and read the core game code on `main`. **Not tested:** audio, gamepads, touch, Android, or the repo's own Gradle build. Bugs are filed as issues [#1 to #21](https://github.com/DeepFriedGames/Project-Explore/issues), each marked as reproduced or found by reading.

| `main`: playable, with HUD | `refactor`: no HUD ([#6](https://github.com/DeepFriedGames/Project-Explore/issues/6)) |
|---|---|
| ![main](images/main-gameplay.png) | ![refactor](images/refactor-no-hud.png) |

### Which branch to build on

| Branch | Strength | Problem |
|---|---|---|
| `main` | Most playable | One large `Asset` class does nearly everything |
| `refactor` | Cleaner services and UI | Crashes on two planet types (#3), no HUD (#6), oxygen never drains (#7) |
| `waveFunction` | Same game code as `refactor`, plus a new map generator | Generator isn't connected and leaves gaps in 35 of 60 runs (#21) |

**Decision:** fix #3, #6 and #7 on `refactor`, then make it the new `main`. Keep `waveFunction` as an experiment.

---

## 1. Missing Content

Ordered by how much each one blocks a finished game.

### 1.1 A way to win

- **What's missing:** An ending. You can only die or keep travelling.
- **Gap it fills:** Purpose. Permadeath needs something to lose *and* something to win.
- **MVP:** Beating a boss gives a ship part. Collect two parts, one from each existing boss, then launch to reach a victory screen showing time, planets visited and seed.
- **Ideal:** A run of 45 to 60 minutes across several systems, a final planet, several endings, and a story told through the places you find.

### 1.2 Bosses for every planet

- **What's missing:** Five of seven bosses. In 200 generated planets, 129 had a boss door leading to nothing (#4).
- **Gap it fills:** A climax for each planet, and a reason to use new gear.
- **MVP:** Fix Bergamot (#1) and Glibber (#2). Stop placing boss rooms on planets without a boss.
- **Ideal:** Seven bosses, each testing a different ability, with clear attack warnings and their own music. Glibber currently borrows Bergamot's.

### 1.3 Upgrades that open new paths

- **What's missing:** Reliable links between items and obstacles. The grapple shot does nothing, the `T` item room is empty (#11), mach boots can't do their job (#10), and double jump turns off wall jump (#12).
- **Gap it fills:** The main pleasure of the genre: "now I can get past that."
- **MVP:** Remove the broken rewards from the pool. Make bombs, double jump, wall jump and phase shot each open one kind of obstacle. Add an automatic check that every required item can be reached.
- **Ideal:** The generator plans locks and keys first, then builds rooms around them, with loops and shortcuts instead of dead ends.

### 1.4 Planets that feel different

- **What's missing:** Rules that vary by planet. Planets draw on the same shared set of 25 halls and 12 shafts.
- **Gap it fills:** A meaningful choice on the star map, and replay value.
- **MVP:** Three planet types, each with one special rule (for example low gravity, darkness, or fast oxygen loss), its own enemy mix, and 8 to 10 rooms of its own.
- **Ideal:** Seven types with their own rooms, hazards, enemies, music and secrets.

### 1.5 A first five minutes

- **What's missing:** Any teaching. The game doesn't explain oxygen, controls or permadeath.
- **Gap it fills:** New players quit when they don't know why they died.
- **MVP:** A fixed first planet that teaches move, jump, shoot and oxygen through its layout, with short on-screen hints.
- **Ideal:** Teaching that needs almost no text, and hints that match your keyboard, gamepad or touch controls.

### 1.6 A satisfying death

- **What's missing:** The game-over moment gives no explanation or summary.
- **Gap it fills:** "One more run" depends on understanding what went wrong.
- **MVP:** A screen with cause of death, time, planets visited, items found and seed, plus a restart button.
- **Ideal:** Run history, a daily shared seed, and unlocks that add variety rather than raw power.

### 1.7 Comfortable controls and accessibility

- **What's missing:** Forgiving jumps, dependable gamepad support (#17), and sensible defaults (#16).
- **Gap it fills:** Players forgive simple art, but not a jump that feels unfair.
- **MVP:** Allow a jump slightly after leaving a ledge or slightly before landing. Working gamepad. Separate music and effects volume. Screen shake can be turned off.
- **Ideal:** Full remapping everywhere, larger text, colour-independent cues, and assist options such as slower oxygen loss.

---

## 2. TODO

### 2.1 What needs improvement?

| Priority | Work | Issues |
|---|---|---|
| **P0: can't ship** | Boss crashes, crash on landing, missing HUD and oxygen, empty boss rooms | #1, #2, #3, #4, #6, #7 |
| **P0: affects all tuning** | Same speed at every frame rate | #5 |
| **P1: breaks trust** | Permadeath save, homing missiles, item abilities, object pools, seeds | #8 to #13, #15 |
| **P2: polish** | Doors, defaults, gamepad, memory leaks, log errors | #14, #16, #17, #19, #20 |
| **P3: unused code** | Touch gestures, wave function generator | #18, #21 |

Fix #5 **before** tuning jumps, enemies or bosses. Otherwise that tuning has to be redone.

### 2.2 What could be better written?

- **Global state.** `Asset`, `Player.CURRENT` and `World.CURRENT` are reachable from everywhere, so little can be tested alone. Pass in what a class needs, starting with the generator.
- **Generation mixed with graphics.** World building should be plain data and logic that runs without a window. Then thousands of planets can be tested quickly.
- **Randomness.** Loading runs on a background thread but shares one random generator with the game, so the same seed may not always give the same planet. Give each planet its own seeded generator.
- **Names as plain text.** #1 and #2 both come from a mistyped name returning nothing. Use constants, and check at startup that every referenced asset exists.
- **Hidden errors.** `Entity.draw` catches every exception, which is how one fight logged 829 errors unnoticed (#20). Fail loudly in development.
- **Rules inside big methods.** Move item, enemy and planet values into data files so designers can change them without touching code.

### 2.3 What is out of date?

| Now | Move to | Why |
|---|---|---|
| libGDX 1.10.0 | Current 1.14.x release | Years of fixes. Upgrade one version at a time |
| LWJGL 2 desktop | LWJGL 3 | libGDX's default since 1.11 |
| Java 7 language level | Java 8 for `core`, JDK 17 to build | LWJGL 3 backend needs Java 8 or later |
| Gradle 7.3.1, Android plugin 7.0.4 | Versions that support Android 16 | Needed for the next row |
| Android target 30, minimum 16 | Target 36, minimum 21 | Google Play requires 36 for new apps; newer libGDX needs 21 |
| No tests or CI | JUnit plus GitHub Actions | Nothing currently catches a broken build |
| ~1,370 generated files in Git, of 1,608 on `main` | Source files only | Makes every review and merge harder |

**Not recommended:** switching engine, or rewriting everything as an entity-component system. Neither fixes a problem players have.

---

## 3. Dream Team

### 3.1 People

Agents can do much of the coding and testing. These decisions stay human:

- **Creative director (you):** what the game is, what's fun, what gets cut.
- **Pixel artist and composer (part-time or contract):** five bosses, planet looks, music.
- **Playtesters (5 to 10):** new players, watched without help.

### 3.2 Subagents

Start with the first three. Add others only when their work begins.

| Agent | Job | Must not |
|---|---|---|
| **Gameplay engineer** | Player, enemies, bosses, items | Change tuning without approval |
| **Test engineer** | Reproduce bugs, write tests, play builds with scripted input | Fix the bug it is testing |
| **Code reviewer** (read-only) | Look for crashes, pool misuse, missing cleanup | Edit files |
| **Build engineer** | Gradle, libGDX upgrades, Android, CI | Touch gameplay |
| **World generation engineer** | Generator, locks and keys, large-scale planet tests | Hand-edit rooms |
| **Room designer** | Draft room files that pass the room checker | Approve its own rooms |

### 3.3 Skills

Each is a short instruction file in `.claude/skills/`, with scripts where useful.

| Skill | What it gives an agent |
|---|---|
| `run-game` | Start the game, send input, take a screenshot |
| `soak-worlds` | Generate many planets and report failures |
| `room-format` | What every room symbol means, plus a checker |
| `add-enemy`, `add-boss` | Steps, asset names and required tests |
| `game-feel` | Agreed jump, speed and timing values |
| `libgdx-rules` | Pooling, disposing, and threading rules for this project |
| `release-check` | Steps before a desktop or Android build goes out |

`run-game` comes first. The tool used for this plan's testing was temporary, so it needs to be rebuilt properly in the repo.

### 3.4 Working rules

1. One issue, one branch, one small pull request.
2. Every bug fix comes with a test that failed before the fix.
3. The agent that wrote the code doesn't review it.
4. A person plays any change to game feel before it merges.

---

## 4. References

Some sites were blocked from the environment where this was written, so each source says how much was read.

### Articles and documentation

**Read directly**
- [Wave Function Collapse, project README](https://github.com/mxgmn/WaveFunctionCollapse) by Maxim Gumin. Explains that the method can reach contradictions it can't continue from. → *Keep it as an experiment (#21).*
- [DeBroglie README](https://github.com/BorisTheBrave/DeBroglie) by Boris the Brave. A version with backtracking and extra constraints. → *What ours would need.*
- [libGDX change log](https://github.com/libgdx/libgdx/blob/master/CHANGES). → *LWJGL 3, Java 8 and Android minimum versions in 2.3.*
- [Google Play target API requirements](https://developer.android.com/google/play/requirements/target-sdk). → *Android 16 (API 36).*
- Claude Code docs on [subagents](https://code.claude.com/docs/en/sub-agents) and [skills](https://code.claude.com/docs/en/skills) (read in part). → *Section 3.*

**Known only through search excerpts; read these in full before relying on them**
- [Fix Your Timestep!](https://gafferongames.com/post/fix_your_timestep/) by Glenn Fiedler. → *Fix for #5.*
- [Building the Level Design of a Procedurally Generated Metroidvania](https://deepnight.net/tutorial/the-level-design-of-dead-cells-a-hybrid-approach/) by Sébastien Bénard. Hand-made rooms, with a designed plan guiding the generator. → *1.3 and 1.4.*
- [Spelunky Generator Lessons](https://tinysubversions.com/spelunkyGen/) by Darius Kazemi. Builds a guaranteed route first. → *The reachability check in 1.3.*
- [Lock and Key Dungeons](https://www.boristhebrave.com/2021/02/27/lock-and-key-dungeons) and [Dungeon Generation in Unexplored](https://www.boristhebrave.com/2021/04/10/dungeon-generation-in-unexplored/) by Boris the Brave. → *Ideal version of 1.3.*
- [Celeste game-feel thread](https://threadreaderapp.com/thread/1238338574220546049.html) from the Celeste developers. → *Forgiving jumps in 1.7.*
- [Game Accessibility Guidelines, basic level](https://gameaccessibilityguidelines.com/basic/). → *1.7.*

### Games

- **Super Metroid:** abilities as keys, and the game's clearest ancestor.
- **[A Robot Named Fight](https://store.steampowered.com/app/603530):** the closest comparison, a Metroid-style roguelike by a solo developer. Reviewers noted that some runs don't give enough upgrades, which is why 1.3 includes a check.
- **Spelunky:** short runs, and deaths you can learn from.
- **Dead Cells:** generated maps that still feel designed.
- **Celeste:** forgiving controls and assist options.
- **FTL:** a star map where choosing the next stop matters.
