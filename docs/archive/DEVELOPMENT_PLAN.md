# Project-Explore: Development Plan

> **Archived 27 December 2026. Don't follow this as instructions.** Replaced by the [milestones](https://github.com/DeepFriedGames/Project-Explore/milestones) and [ECONOMY.md](../ECONOMY.md). Its trial of `refactor` was dropped, and `main` was chosen.

*Version 2, December 2026. **Approved by the project owner.** Revised after an [independent critique](PLAN_CRITIQUE.md); see [what changed](#5-what-changed-in-version-2). For order and timing, see the [roadmap](ROADMAP.md).*

## Where the game stands

Project-Explore is a Metroid-style platformer. You choose a planet from a star system, explore a map generated mostly from hand-made rooms, collect upgrades, and try to survive with permadeath. That core works on `main`: the generator built 200 planets with no crashes, hangs or disconnected rooms, and I could play through several rooms.

It can't be finished yet, though. Both existing bosses crash the game, five of seven planet types have no boss, there is no ending, and a fresh download won't build.

**The strategy:** make a small game that can be won, then make it bigger.

### Release 1

A desktop game with **two planet types, two bosses and the existing rooms**, where you can win, lose, understand why, and start again.

**Not in release 1:** Android, new rooms, a tutorial planet, new bosses, and the wave function generator.

### How this was checked

I played desktop builds of `main` and `refactor` with scripted input, and read the core game code on `main`. **Not tested:** audio, gamepads, touch, Android, or the repo's own Gradle build. Bugs are filed as issues [#1 to #25](https://github.com/DeepFriedGames/Project-Explore/issues), each saying how it was verified.

| `main`: playable, with HUD | `refactor`: no HUD ([#6](https://github.com/DeepFriedGames/Project-Explore/issues/6)) |
|---|---|
| ![main](../images/main-gameplay.png) | ![refactor](../images/refactor-no-hud.png) |

### Which branch to build on

| Branch | Strength | Problem |
|---|---|---|
| `main` | Most playable | One large `Asset` class does nearly everything |
| `refactor` | Cleaner services and UI; each planet has its own seeded generator | Most doors never open (#22), crashes on two planet types (#3), no HUD (#6), oxygen never drains (#7) |
| `waveFunction` | Same game code as `refactor`, plus a new map generator | Generator isn't connected and leaves gaps in 35 of 60 runs (#21) |

**Decision:** give `refactor` a fixed trial of about 20 hours of your time. It becomes the new `main` only if it passes this test:

1. Land on all seven planet types without a crash.
2. Open and walk through ten doors.
3. See the HUD and pause menu, and watch oxygen drain.
4. Defeat both bosses.

If it fails, build on `main` and copy over the best parts of `refactor`.

---

## 1. Missing Content

Items 1.1 to 1.4 make up release 1. The rest come later.

### 1.1 A way to win *(release 1)*

- **What's missing:** An ending. You can only die or keep travelling.
- **Gap it fills:** Purpose. Permadeath needs something to lose *and* something to win.
- **MVP:** Collect midasium on Terran worlds, buy the Anti-Gravity Field Generator (workshop name) from the Collective, then beat the boss of a HEAVY Ringed world to reach a victory screen. Every star system has at least one planet of each boss type, and defeats are saved (#25). *Changed 27 December 2026: this replaces ship parts.*
- **Done when:** someone who didn't build the game finishes a run without help.
- **Ideal:** A 45 to 60 minute run across several systems, a final planet, several endings, and a story told through the places you find. The full climb is three items from the Collective, then Galvani. See [the design notes](../ECONOMY.md#the-ending).

Guaranteeing both planets matters: with random planets, only about 22% of systems would contain both.

### 1.2 Bosses that work *(release 1)*

- **What's missing:** Five of seven bosses. In 200 generated planets, 129 had a boss door leading to nothing (#4).
- **Gap it fills:** A climax for each planet, and a reason to use new gear.
- **MVP:** Fix Bergamot (#1) and Glibber (#2). Use only their two planet types, Terran and Ringed.
- **Done when:** both can be beaten ten times in a row without a crash.
- **Ideal:** Seven bosses, each testing a different ability, with clear attack warnings and their own music. Glibber currently borrows Bergamot's.

### 1.3 Rewards and rooms you can trust *(release 1)*

- **What's missing:** Some rewards do nothing or can't be found (#10, #11). High gravity may make some rooms impossible to climb (#24).
- **Gap it fills:** Trust. Dying is fair only if winning was possible.
- **MVP:** Remove broken rewards from the pool. Limit gravity to a safe range. Let double jump and wall jump work together (#12), with one extra jump per leap.
- **Done when:** an automatic test confirms that both boss rooms can be reached on 1,000 planets.
- **Ideal:** Abilities open new paths. The generator plans locks and keys first, then builds rooms around them, with loops and shortcuts instead of dead ends.

### 1.4 A useful death *(release 1)*

- **What's missing:** The game-over moment gives no explanation or summary.
- **Gap it fills:** "One more run" depends on understanding what went wrong.
- **MVP:** Cause of death, time, planets visited, seed, and a restart button. Add a controls and oxygen hint at the start.
- **Done when:** new players can say why they died.
- **Ideal:** Run history, a daily shared seed, and unlocks that add variety rather than raw power.

### 1.5 Comfortable controls and accessibility

- **What's missing:** Forgiving jumps, dependable gamepad support (#17), and sensible defaults (#16).
- **Gap it fills:** Players forgive simple art, but not a jump that feels unfair.
- **MVP:** Allow a jump slightly after leaving a ledge or slightly before landing. Working gamepad. Separate music and effects volume. Screen shake can be turned off.
- **Ideal:** Full remapping everywhere, larger text, cues that don't rely on colour, and assist options such as slower oxygen loss.

### 1.6 Planets that feel different

- **What's missing:** Beyond gravity and atmosphere, planets play alike. All types share the same 25 halls and 11 shafts.
- **Gap it fills:** A meaningful choice on the star map, and replay value.
- **MVP:** One new planet type with one special rule (such as darkness), its own enemy mix, and 8 new rooms. Repeat only if players enjoy it.
- **Ideal:** Seven types with their own rooms, hazards, enemies, music and secrets.

### 1.7 A first planet that teaches

- **What's missing:** Any teaching beyond the release 1 hint.
- **Gap it fills:** New players quit when they feel lost.
- **MVP:** A fixed first planet that teaches move, jump, shoot and oxygen through its layout.
- **Ideal:** Teaching that needs almost no text, with prompts that match your keyboard, gamepad or touch controls.

### 1.8 Trade, travel and the Collective *(partly release 1)*

*Added 27 December 2026 at the owner's request. Details are in the [design notes](../ECONOMY.md).*

- **What's missing:** Midasium has no use, and moving to a new star system is free.
- **Gap it fills:** A reason to explore each planet fully, and a story told through who the player deals with.
- **Settlements:** Every star system has one. The player trades midasium for upgrades with people who have faces and names.
- **The Collective's message screen:** Opened from the ship on the star map, anywhere. It sells the Anti-Gravity Field Generator, the Nautilus and the Terra Firma, in that order, at prices that climb from thousands to billions. It only ever shows an emblem and cheerful messages.
- **The contrast is the point:** Settlements should feel warm, worn and personal. The Collective should feel clean, polite and faceless. The game never explains why.
- **Three stages:** Early worlds (Terran, Living, Artificial) need nothing. The generator opens mid worlds (Rocky, Ringed, Barren). The Nautilus and then the Terra Firma open late worlds (Aquatic, Gaseous). Each stage pays far more than the last. The player may land on any world at any time, but mid and late worlds are dangerous even with the right item.
- **Three kinds of jump:** cheap, mid and expensive star systems, each with [its own odds](../ECONOMY.md#cheap-mid-and-expensive-jumps) for the planets there.
- **Prices and payouts:** see [the climb](../ECONOMY.md#the-climb-from-singles-to-billions).
- **Jump debt:** A jump to a new star costs midasium. If the player can't pay, the Collective covers it and the player owes them. Midasium found later pays the debt first, and the player can't buy anything until it's paid. Nobody can ever be stranded.
- **MVP for release 1:** Collect and save midasium, and a message screen that sells the first item.
- **Later:** Settlements, jumps with debt, and the other two items.
- **Done when:** a player with no midasium can still leave any star system and recover within a planet or two.

---

## 2. TODO

### 2.1 What needs improvement?

| When | Work | Issues |
|---|---|---|
| **1. Make it build** | Clean download builds, automatic checks | #23 |
| **2. Make it play** | Doors, landing crash, HUD, oxygen, bosses, frame rate | #1, #2, #3, #5, #6, #7, #22 |
| **3. Make it winnable** | Boss rooms, rewards, gravity, saves, pools, seeds | #4, #8 to #13, #15, #24, #25 |
| **4. Make it feel good** | Doors' artwork, defaults, gamepad, memory, log errors | #14, #16, #17, #19, #20 |
| **Later or delete** | Touch gestures, wave function generator | #18, #21 |

Fix #5 (game speed) **before** tuning jumps, enemies or bosses. Otherwise that tuning has to be redone.

### 2.2 What could be better written?

These apply to `refactor`. If the trial fails, `main` also needs its `Asset` class split up.

- **Global state.** Code reaches directly into `GdxGame`, `Player.CURRENT` and `World.CURRENT`, so little can be tested alone. Pass in what a class needs, starting with the generator.
- **Generation mixed with graphics.** World building should run without a window, so thousands of planets can be tested quickly.
- **Names as plain text.** #1, #2 and #3 all come from asset names that don't match a file. Check at startup that every name exists.
- **Hidden errors.** On `main`, `Entity.draw` catches every exception, so one fight logged 829 errors unnoticed (#20). Fail loudly in development.
- **Saves.** Items are saved by position, so moving a room's contents can break old saves. Add a save version, and start fresh when it changes.
- **Rules inside big methods.** Move item, enemy and planet values into data files so they can be changed without touching code. Do this as each area is worked on, not all at once.

### 2.3 What is out of date?

| Now | Move to | Why | When |
|---|---|---|---|
| 1,370 generated files of 1,608 on `main` (about 2,050 on `refactor`) | Source files only | Makes reviews and merges very hard | First |
| No tests or CI | JUnit plus GitHub Actions | Nothing catches a broken build | First |
| LWJGL 2 desktop | LWJGL 3 | libGDX's default since 1.11 | Release 1 |
| Java 7 language level | Java 8 for `core`, JDK 17 to build | LWJGL 3 backend needs Java 8 or later | Release 1 |
| libGDX 1.10.0 | Current 1.14.x release | Years of fixes. Upgrade one version at a time | Release 1 |
| Gradle 7.3.1, Android plugin 7.0.4 | Versions that support Android 16 | Needed for the next row | With Android |
| Android target 30, minimum 16 | Target 36, minimum 21 | Google Play requires 36 for new apps; newer libGDX needs 21 | With Android |

**Not recommended:** switching engine, or rewriting everything as an entity-component system. Neither fixes a problem players have.

---

## 3. Dream Team

### 3.1 People

- **Creative director (you):** what the game is, what's fun, what gets cut.
- **Playtesters:** five new players per round, watched without help.
- **Pixel artist and composer (contract):** only after release 1 shows the game is fun.

### 3.2 Subagents

**Start with two.**

| Agent | Job | Must not |
|---|---|---|
| [**Builder**](../../.claude/agents/builder.md) | Fix one issue at a time, with a test or a recorded play check | Change game feel without approval |
| [**Reviewer**](../../.claude/agents/reviewer.md) (read-only) | Look for crashes, pool misuse and missing cleanup; run the checks | Edit files |

**Use one of these only when the same kind of work keeps coming back:**

- [**World engineer**](../../.claude/agents/world-engineer.md): generator, locks and keys, large-scale planet tests.
- [**Room designer**](../../.claude/agents/room-designer.md): drafts rooms that pass the room checker. A person approves them.
- [**Release engineer**](../../.claude/agents/release-engineer.md): library upgrades, Android and store builds.

**Models.** Each agent has its own fixed model, so it no longer copies the main conversation's. All run at medium effort.

| Agent | Model | Why |
|---|---|---|
| Builder, room designer, release engineer | Sonnet | Narrow jobs that get checked afterwards. Costs half as much per token as Opus |
| Reviewer | Opus | The last check before you, so a missed bug costs the most here |
| World engineer | Opus | Generator faults are subtle, and one mistake affects every planet |

If a Sonnet agent reports "Not fixed", or the reviewer sends its work back twice, run that one job again on Opus. For a change of a few lines, skip the builder and have only the reviewer check it.

The reviewer's guard against edits only runs once you've opened this project in Claude Code and accepted the prompt to trust the folder.

### 3.3 Skills

A skill is a short instruction file in `.claude/skills/`, with scripts where useful.

| Skill | What it gives an agent | When |
|---|---|---|
| [`run-game`](../../.claude/skills/run-game/SKILL.md) | Start the game, send input, take a screenshot | Now |
| [`soak-worlds`](../../.claude/skills/soak-worlds/SKILL.md) | Generate many planets and report failures | Now |
| [`room-format`](../../.claude/skills/room-format/SKILL.md) | What every room symbol means, plus a checker | Before new rooms |
| [`add-boss`](../../.claude/skills/add-boss/SKILL.md) | Steps, asset names and required tests | Before a third boss |
| [`release-check`](../../.claude/skills/release-check/SKILL.md) | Steps before a build goes out | Before release 1 |

### 3.4 Working rules

1. One issue, one branch, one small pull request.
2. Every bug fix comes with a failing test first, or a scripted play check where the code can't be tested alone yet.
3. The agent that wrote the code doesn't review it.
4. A person plays any change to game feel before it merges.

### 3.5 Decisions and risks for you

| Topic | What to know | Suggested default |
|---|---|---|
| **Licence** | The repo is GPLv3, so anyone who gets the game may share and sell it under the same terms | Decide before release 1, and get legal advice if you plan to sell it |
| **Art and audio** | There's no credits file saying where assets came from | List every source; replace anything you can't confirm |
| **Budget** | Contract art and music have no limit set | Spend nothing until release 1 is tested |
| **Lost momentum** | The biggest risk: earlier work came in bursts, months or years apart | Small milestones, each ending in something playable |
| **Scope growth** | Seven bosses and planets is a lot for one person | Add one at a time, only if players want more |
| **Agent mistakes** | Agents can produce code faster than you can check it | At most two open pull requests |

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
- [Building the Level Design of a Procedurally Generated Metroidvania](https://deepnight.net/tutorial/the-level-design-of-dead-cells-a-hybrid-approach/) by Sébastien Bénard. Hand-made rooms, with a designed plan guiding the generator. → *1.3 and 1.6.*
- [Spelunky Generator Lessons](https://tinysubversions.com/spelunkyGen/) by Darius Kazemi. Builds a guaranteed route first. → *The reachability test in 1.3.*
- [Lock and Key Dungeons](https://www.boristhebrave.com/2021/02/27/lock-and-key-dungeons) and [Dungeon Generation in Unexplored](https://www.boristhebrave.com/2021/04/10/dungeon-generation-in-unexplored/) by Boris the Brave. → *Ideal version of 1.3.*
- [Celeste game-feel thread](https://threadreaderapp.com/thread/1238338574220546049.html) from the Celeste developers. → *Forgiving jumps in 1.5.*
- [Game Accessibility Guidelines, basic level](https://gameaccessibilityguidelines.com/basic/). → *1.5.*

### Games

- **Super Metroid:** abilities as keys, and the game's clearest ancestor.
- **[A Robot Named Fight](https://store.steampowered.com/app/603530):** the closest comparison, a Metroid-style roguelike by a solo developer. One review warned that some runs don't give enough upgrades to beat a boss, which is why 1.3 is about trust.
- **Spelunky:** short runs, and deaths you can learn from.
- **Dead Cells:** generated maps that still feel designed.
- **Celeste:** forgiving controls and assist options.
- **FTL:** a star map where choosing the next stop matters.

---

## 5. What Changed in Version 2

I checked the critique's main claims before using them. All nine recommendations were accepted.

| Critique | Result |
|---|---|
| Doors broken on `refactor` | Confirmed: 15 of 17 doors on one planet couldn't be opened. Filed as #22, and `refactor` now gets a trial with a pass/fail test |
| Build doesn't start | Confirmed. Filed as #23 and moved to first |
| Win condition unreliable | Confirmed. Both boss planets are now guaranteed; #25 filed |
| Gravity overlooked | Jump heights confirmed by measurement: 7.8 tiles at 50% gravity, 1.7 at 250%. Filed as #24. No one has been seen getting stuck yet |
| Scope too big | Release 1 cut to desktop, two planet types and existing rooms |
| Two competing priority lists | Replaced with one order, used by the roadmap |
| Code advice described `main` | Section 2.2 rewritten for `refactor` |
| Agent team too big | Cut from six agents to two, and eight skills to two at the start |
| Licence, budget and risks missing | Added in 3.5 |

**Errors corrected:** there are 11 shafts, not 12. Some dead-end rooms are generated, not hand-made. The claim that shared randomness changes planets was removed. Issues #10 and #14 had the wrong cause or fix and were edited.
