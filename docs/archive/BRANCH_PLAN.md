# Project-Explore: Bringing `refactor` and `waveFunction` into `main`

> **Archived 27 December 2026. Don't follow this as instructions.** Its steps are finished. See the [milestones](https://github.com/DeepFriedGames/Project-Explore/milestones) for what comes next.

*25 December 2026. Add-on to the [roadmap](ROADMAP.md) and the [issue plan](ISSUE_PLAN.md).*

## At a glance

- **Move the good parts over in small steps. Don't merge the branches whole.** 17 code files clash with today's `main`, before counting the pull requests still waiting.
- **Don't pause `main`.** First finish the fixes that are waiting there, because they touch the same files. After that, only one kind of step needs a short quiet period (step 4).
- **Nothing is lost.** Both branches stay on GitHub, get a permanent marker (still to do), and you stay the credited author of code that moves.
- **The map generator can move first.** It already compiles and runs on `main` without the rest of `refactor`.

## What is worth moving

| Your work | Branch | Verdict |
|---|---|---|
| Map generator (`mapgeneration/`) | `waveFunction` | **Move as it is**, with the repairs from [#92](https://github.com/DeepFriedGames/Project-Explore/pull/92) |
| Star map: title, labelled buttons, softer star | `refactor` | **Move the look** |
| Fades between screens (replaces the "curtain") | `refactor` | **Move** |
| `Asset` split into 12 parts | `refactor` | **Move the design**, one part at a time |
| HUD, messages, pause menu and dialogs as separate classes | `refactor` | **Move the structure**, and keep the look `main` has now |
| Each planet has its own random generator | `refactor` | **Move the idea.** #86 fixes the visible problem on `main`; this makes it harder to break again |
| Drawing layers (what is in front of what) | `refactor` | **Move the idea** when drawing code is next changed |
| Pause menu's look | `refactor` | Leave: plainer than `main`'s, and unfinished |
| Camera, start room, boss music handling | `refactor` | Leave: `main` has newer versions or fixes |
| Creatures, items and player | `refactor` | Nothing to move: I found only rewiring to the new parts, no new behaviour |

![The star map on main (left) and refactor (right)](../images/star-map-main-and-refactor.png)

*Star map: `main` on the left, `refactor` on the right. In this window shape, `refactor` cuts planets off at the right edge; fix that during the move. Moving background stars exist on both; new installs of `main` hide them until #81 is merged.*

The structure matters because it makes later work easier: `GameScreen` is 654 lines on `main` with all fixes, and 196 on `refactor`.

## Steps

**Finished, 26 December 2026:** steps 1 to 7 are all merged into `main`. Two small things are left: the permanent markers from step 0, and your verdict on the generated rooms, which stay off unless switched on in a test build.

Each step is one or more small pull requests into `main`, and the game stays playable after each.

| Step | What | Pull requests | What you do |
|---|---|---|---|
| **0. Protect** | Put a permanent marker (a Git tag) on each branch: `archive/refactor`, `archive/refactor-repairs`, `archive/waveFunction` | None | Approved. GitHub didn't let Claude create tags, so this is still open; the branches themselves are safe |
| **1. Empty the queue** | Merge the fixes waiting for `main` | The combined one | Play and merge |
| **2. Generator** | Add `mapgeneration/` with #92's repairs. Not connected to the game yet | [#98](https://github.com/DeepFriedGames/Project-Explore/pull/98) | Merged |
| **3. Star map** | Title, labelled buttons, softer star, and fades between screens | [#100](https://github.com/DeepFriedGames/Project-Explore/pull/100) | Merged |
| **4. Split `Asset`** | One part at a time, simplest first: conversion, palettes, options, saves, inventory, timers, particles, sound, controls, pictures, interface | [#101](https://github.com/DeepFriedGames/Project-Explore/pull/101) | Merged |
| **5. Split `GameScreen`** | HUD, messages, pause menu, planet map and dialogs are their own classes | [#103](https://github.com/DeepFriedGames/Project-Explore/pull/103) | Merged |
| **6. Planet generator** | Each planet uses its own random generator | [#104](https://github.com/DeepFriedGames/Project-Explore/pull/104) | Merged |
| **7. Connect the map generator** | 20 rooms to try, off by default. See below | [#108](https://github.com/DeepFriedGames/Project-Explore/pull/108) | Merged. Still to decide: are its rooms fun? |

**Order:** step 1 comes before 3 to 6. Step 2 can happen at any time.

### Rules for steps 4 to 6

These steps should change nothing a player can see, so each one must prove it:

1. Same planets as before for a fixed list of seeds.
2. Both bosses can still be beaten by the scripted player.
3. Old saves still load.
4. No design changes in the same pull request.

## Should `main` pause?

**No.** Pausing would hold up fixes you've already tested, and players would gain nothing from it.

- **Steps 0 and 2** touch nothing you're working on.
- **Step 3** only blocks other star map work.
- **Step 4 needs quiet, but briefly.** 42 files on `main` use `Asset`. While one part is being moved, nobody should have other game code open. Between parts, normal work goes on.

New work should start from `main` only. Nothing new goes into `refactor` or `waveFunction`.

## How your work is kept

- **The branches stay.** Nothing is deleted, and the tags will keep every commit reachable even if a branch is removed later.
- **You stay the author.** Code that moves unchanged is committed under your name. Code that has to be adapted names you as co-author and links the original commit.
- **Each pull request lists what was left behind** and why, so you can object.

## Connecting the map generator (step 7)

The generator fills one room of 17 by 14 tiles from rules about which tiles may touch. With #92's repairs it has no gaps, and the same seed gives the same room.

**The experiment is merged in [#108](https://github.com/DeepFriedGames/Project-Explore/pull/108).** All four points below are done: 14 halls and 6 shafts, each crossed in both directions by the scripted player. The halls look close to the simpler hand-made ones. The shafts are plainer, and no room has a clear idea of its own.

![The 20 generated rooms](../images/generated-rooms.png)

**Before the experiment it couldn't build playable rooms.** Of 1,000 maps, a path led from one side to the other in 84, before counting gravity and jump height. No map had a path two tiles high.

What it needed, in order:

1. **Fixed entrances:** doors and openings set before the rest is filled in.
2. **A guaranteed path** the player can walk and jump at standard gravity.
3. **Bigger building blocks:** learn from pieces of your hand-made rooms instead of single tiles, so results look designed.
4. **A trial:** 20 generated rooms for you to play, mixed with hand-made ones.

If the trial isn't fun, the generator can still decorate hand-made rooms or suggest rooms for you to finish.

## Pull requests and issues

| Item | What happened, 25 December |
|---|---|
| #76 (repairs to `refactor`) | Closed without merging. Its commits stay on `refactor-repairs` and are the version to copy from, because they work |
| #92 (generator repairs) | Closed. Replaced by #98 |
| #1, #2, #3, #6, #7, #22 | Closed: #1 and #2 are fixed on `main`, and the others only affected `refactor` |
| #21 | Closes when #98 is merged |

This also settles the roadmap's milestone 1 decision: **`main` is the branch to build on.**

## Choices for you

1. **Star colour:** both tint the star to match its first planet. `main` uses the full colour, `refactor` a paler one. *Suggested: the paler one, so the planets stand out.*
2. **"O2" or "Energy" in the HUD:** `refactor` renamed it. *Suggested: keep "O2", since oxygen is what runs out.*

## How this was checked

- Compared the code of both branches with `main` from before they split and `main` today.
- Ran `main` and the repaired `refactor` side by side: star map, landing and pause menu.
- Copied the repaired generator onto today's `main`, where it compiled and made a map.
- The generator's own Gradle build passes on `main`.
- **Not checked:** the desktop and Android builds with the generator added, and `refactor` on a phone.
