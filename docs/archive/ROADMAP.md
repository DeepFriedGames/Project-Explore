# Project-Explore: Roadmap

> **Archived 30 December 2026. Don't follow this as instructions.** Replaced by the [milestones on GitHub](https://github.com/DeepFriedGames/Project-Explore/milestones) and their issues. How the work is done is in the [documents index](../README.md#how-the-work-is-done).

*December 2026. **Approved by the project owner.** The order of work, from today to a finished game. On 27 December 2026 it took in what was still current from the [development plan](DEVELOPMENT_PLAN.md), now archived. Progress was last checked against GitHub and the code on 29 December 2026. GitHub always has the latest [open issues](https://github.com/DeepFriedGames/Project-Explore/issues).*

**The strategy:** make a small game that can be won, then make it bigger.

## At a glance

| Milestone | You'll have | Your time | State |
|---|---|---|---|
| **[0. It builds](#milestone-0-it-builds)** | A clean project anyone can build | 5 to 10 hours | Done |
| **[1. It plays](#milestone-1-it-plays)** | One solid branch, no known crashes | 15 to 25 hours | Done, except one decision for you |
| **[2. It can be won](#milestone-2-it-can-be-won)** | A full run with a victory and a defeat | 20 to 35 hours | Nearly all built. Needs your text, the licence and a test win |
| **[3. It's fun](#milestone-3-its-fun-release-1)** | Release 1, tested by new players | 25 to 40 hours | Mostly built. Needs balance and new players |
| **[4. It's bigger](#milestone-4-its-bigger)** | More planets, bosses and paths | 80 to 150 hours | |
| **[5. It shines](#milestone-5-it-shines)** | The same game, looking and sounding its best | Not estimated yet | |
| **[6. It's finished](#milestone-6-its-finished)** | Version 1.0 on sale or free to download | 30 to 50 hours | |

Each is also a [milestone on GitHub](https://github.com/DeepFriedGames/Project-Explore/milestones), for attaching issues to.

The first estimate, at five steady hours a week, was 3 to 5 months to release 1 and 9 to 14 months to version 1.0. **Both are too short now.** They came before the midasium economy, the water and lighting work, and the polish milestone. Estimate again after milestone 1.

These count **your** time: deciding, playing, reviewing and approving. Agents do most of the coding, so your review time sets the pace.

**Release 1** is a desktop game with two planet types, two bosses, the hand-made rooms and [20 generated ones](../images/generated-rooms-2.png), where you can win, lose, understand why, and start again. It leaves out Android, more rooms, a tutorial planet and new bosses.

## Next steps

**For you to decide or try:**

1. Write the text for the Collective's message screen and the victory screen.
2. Choose the timing of forgiving jumps ([#124](https://github.com/DeepFriedGames/Project-Explore/issues/124)). Both kinds are now set to a tenth of a second.
3. Try the gamepad, and up and down on your phone, then close [#17](https://github.com/DeepFriedGames/Project-Explore/issues/17).
4. Decide the licence, and list where all art and audio came from.

**For agents to build:**

1. Make the leading vines more varied and natural ([#138](https://github.com/DeepFriedGames/Project-Explore/issues/138)).
2. Give planets sensible names ([#142](https://github.com/DeepFriedGames/Project-Explore/issues/142)), and match other names to [LORE.md](../LORE.md) ([#144](https://github.com/DeepFriedGames/Project-Explore/issues/144)).
3. Offer options for enemy and oxygen balance.

## How each week works

1. **You** pick one to three issues from the current milestone.
2. **Builder agent** fixes one issue per branch and shows proof: a failing test first, or a scripted play check where the code can't be tested alone.
3. **Reviewer agent** checks it and lists problems. The agent that wrote the code never reviews it.
4. **You** play it, then approve or send it back. Changes to game feel are always played by a person.
5. Finish with a build that runs, even if little changed.

Keep at most two pull requests open. If you've been away for a month, start by playing the latest build, then pick the smallest open issue.

---

## Milestone 0: It builds

**Goal:** a fresh download builds and starts on any computer.

| | Task | Who |
|---|---|---|
| ✅ | Fix the build wrapper and remove the computer-specific Java folder (#34) | Builder |
| ✅ | Create the `run-game` and `soak-worlds` skills | Builder |
| ✅ | Ignore generated files (#112) | Builder |
| ✅ | Remove `local.properties`, which names one computer's Android folder | Builder |
| ✅ | Add a README and an automatic build on GitHub | Builder |
| ✅ | Confirm the build works on your own computer (#23) | You |

**Done when:** GitHub builds `main` automatically, and you can start the game from a fresh download.

## Milestone 1: It plays

**Goal:** choose one branch and remove every known crash.

**Decided: `main` is the branch to build on.** The best of `refactor` and `waveFunction` has moved over ([how](BRANCH_PLAN.md)). New work starts from `main` only.

| | Task | Who |
|---|---|---|
| ✅ | Choose the branch, and move the best parts over | Builder |
| ✅ | Fix both boss crashes (#1, #2) | Builder |
| ✅ | Same speed at every frame rate (#5) | Builder |
| ✅ | A scripted 10-minute session without a crash | Reviewer |
| ✅ | Decide whether the first 20 [generated rooms](../images/generated-rooms.png) are fun. They stay off by default, and [20 better ones](../images/generated-rooms-2.png) are in the game (#206) | You |

**Done when:** the 10-minute session runs without a crash.

## Milestone 2: It can be won

**Goal:** a complete run, from first landing to an ending.

**The run:** explore Terran worlds, collect midasium, buy the Anti-Gravity Field Generator, and beat the boss of a HEAVY Ringed world. It's a small version of the whole game's [climb](../ECONOMY.md#the-climb-from-singles-to-billions).

| | Task | Who |
|---|---|---|
| ✅ | Limit gravity to three levels (#24) | Builder |
| ✅ | Save boss defeats (#25), and a reliable permadeath save (#8) | Builder |
| ✅ | Fix or remove broken rewards (#9, #11 to #13), and working seeds (#15) | Builder |
| ✅ | Use only Terran and Ringed planets, with both in every system (#4) | Builder |
| ✅ | Give each planet type [its own gravity](../WORLDS.md#gravity-for-each-planet-type) | World engineer |
| ✅ | Give each planet type [its own air](../WORLDS.md#air-for-each-planet-type), and drain oxygen by armor alone | Builder |
| ✅ | Collect midasium instead of the four small boosts, and save the total | Builder |
| ◐ | The Collective's message screen, selling the generator and the [Bell Jar](../ECONOMY.md#the-collectives-four-items) (workshopping): built, with draft text | You write the text |
| ◐ | **The victory:** the Collective offers "Retire" for 5,000 midasium, which leads to a victory screen like the death screen, but happier. It replaces the one after both bosses, which is now a short message. Built, with draft text | You write the text |
| ✅ | Death screen with cause, time, planets visited, seed and a restart button | Builder |
| ✅ | Test 1,000 planets for reachable bosses | World engineer |
| ✅ | Save version number: start fresh when it changes, because items are saved by position | Builder |
| ✅ | Move to newer libraries, [one step at a time](#library-upgrades): libGDX 1.14.2 is done (#122) | Builder |
| ☐ | Decide the licence, and list where all art and audio came from | You |

**Done when:** someone who didn't build the game wins a run without help, both bosses can be beaten ten times in a row without a crash, and the 1,000-planet test passes.

## Milestone 3: It's fun (release 1)

**Goal:** find out whether strangers want to play again.

| | Task | Who |
|---|---|---|
| ✅ | Default volume (#16), door artwork (#14), memory leaks (#19), log errors (#20) | Builder |
| ✅ | Screen shake (#54) | Builder |
| ◐ | Gamepad (#17): fixed, waiting for you to try it | You |
| ◐ | Forgiving jumps: just after leaving a ledge, or just before landing: built, waiting for you to choose the timing (#124) | You |
| ☐ | Enemy and oxygen balance | Builder makes options; you choose |
| ✅ | Separate music and effects volume | Builder |
| ✅ | Controls and oxygen hint at the start | Builder |
| ◐ | [Signs that lead the player](../WORLDS.md#leading-the-player), on Terran and Ringed worlds: built (#125), with simple pieces until your art is ready. They hint at the path instead of drawing it (#138) | World engineer; you check the look |
| ☐ | Sensible planet names (#142), and names that match [LORE.md](../LORE.md) (#144) | Builder; you approve the names |
| ☐ | Watch five new players, without helping them | You |
| ☐ | Free test release on a site such as itch.io | You publish; Release engineer prepares |

**Done when:** at least three of five new players choose to start a second run, and they can say why they died.

**Decision for you:**

- **They play again:** go on to milestone 4.
- **They don't:** change the core game and test again. Don't add content yet.
- **You've had enough:** stop here with a small, finished game. That's a good result.

## Milestone 4: It's bigger

**Goal:** add variety in small pieces, each one released and tested.

Repeat this cycle, which should take about 25 to 45 hours of your time:

1. One new planet type with one special rule, and its own sign for leading the player.
2. Eight new rooms that pass the room checker.
3. One new boss, with its own music.
4. One ability that opens a new kind of path.
5. A short playtest.

**Aim for three cycles**, giving five planet types and five bosses. The ending needs four of them: Terran (early), Ringed (mid), Aquatic and Gaseous (late). **Suggested order:** Rocky, Aquatic, then Gaseous with Galvani and the ending. The other three are a bonus, not a requirement. During the first cycle, also build a fixed first planet that teaches move, jump, shoot and oxygen through its layout.

**Oxygen and armor changes** ([#193](https://github.com/DeepFriedGames/Project-Explore/issues/193)) are also in this milestone. Armor blocks a share of oxygen damage, each hit's oxygen damage drains away quickly as a suit leak, and the air drains at new rates. This replaces the [rule in WORLDS.md](../WORLDS.md#air-for-each-planet-type) that how fast oxygen drains depends on armor, not on the planet: the planet's air will matter too, and in STANDARD air oxygen will no longer run down by itself. The owner has decided these rules, but not yet most of the damage numbers. Tune each planet type's air as it's built.

**Also in this milestone,** from [ECONOMY.md](../ECONOMY.md), and not yet in the time estimates:

- **Upgrades become keys.** In milestone 2 they're rewards (decided by the owner): nothing major needs one, apart from the Bombs, which need the Ball. Here, Mid planets get places that only an upgrade opens.
- Settlements, where midasium is traded for upgrades, including the four small boosts.
- **Put back what was taken out of the Collective's shop**, once the worlds that need it are ready:
  - The Nautilus (2 million), with Aquatic worlds, and the Terra Firma (1 billion), with Gaseous ones.
  - The part of the Bell Jar's text about leaks (Rocky) and dust storms (Barren). It already stops both.
  - The old words and the places for them are marked `LATER` in `Economy.java`, `Messages.java` and `CollectiveScreen.java`.
- Early, mid and late worlds, each paying far more than the last, and large payouts from bosses.
- Collecting tools and boosts with tiered prices.
- Jumps that cost midasium, with a debt to the Collective when the player can't pay.

| Role | Work |
|---|---|
| You | Theme, rules, final say on rooms and difficulty |
| Artist and composer | Planet looks, bosses, music, within the budget you set |
| Builder and Reviewer | Code, tests, tools |
| World engineer | Lock-and-key planning: decide locks and keys first, then build rooms around them |
| Room designer | Room drafts for you to approve |

**Done when:** three cycles are complete, or players say the game has enough variety.

## Milestone 5: It shines

**Goal:** make what's already there look, sound and feel its best. No new planets, bosses or items.

| Task | Who |
|---|---|
| Contrast in every room: the way on, doors, items and dangers stand out | Room designer drafts; you approve |
| Room-sized background pieces that lead the eye | Artist; World engineer places them |
| Late worlds that troll the player now and then, following the [rules](../WORLDS.md#rules-for-trolling) | World engineer; you judge whether it's funny |
| Lighting, fog, lightning, and small animations | Builder and Artist |
| Midasium that glimmers, and gets sucked in when collected (#139) | Artist and Builder |
| Added ledges that look like the hand-made rooms (#135) | World engineer |
| Sound for every action, and music that suits each world | Composer |
| Menus, the message screen and settlements look finished | Builder and Artist |
| Balance the climb from singles to billions | You; Builder makes it easy to adjust |

**Done when:** new players find their way to an early boss without help, and you'd be proud to show any screenshot.

## Milestone 6: It's finished

**Goal:** version 1.0. No new features.

| Task | Who |
|---|---|
| Final balance, ending and credits | You |
| Accessibility: remapping, text size, colour cues, assist options | Builder; you test |
| Fix every crash and every bug that can end a run | Builder and Reviewer |
| Test on several computers | You and playtesters |
| Store page, trailer and price, if you're selling it | You |

**Done when:**

- Ten full playthroughs in a row finish without a crash.
- No known bug can end a run or damage a save.
- Every asset has a confirmed source and licence.

**Android comes after 1.0.** Touch controls, new Google Play requirements and testing on real phones make it a separate project. A few planets may also take too long to make on a cheap phone (#133).

---

## Decisions and risks for you

| Topic | What to know | Suggested default |
|---|---|---|
| **Licence** | The repo is GPLv3, so anyone who gets the game may share and sell it under the same terms | Decide before release 1, and get legal advice if you plan to sell it |
| **Art and audio** | There's no credits file saying where assets came from | List every source; replace anything you can't confirm |
| **Budget** | Contract art and music have no limit set | Spend nothing until release 1 is tested |
| **Lost momentum** | The biggest risk: earlier work came in bursts, months or years apart | Small milestones. After a month without progress, do one small issue |
| **Scope growth** | Eight worlds and bosses is a lot for one person | Write new ideas down for milestone 4. If a milestone takes twice as long as planned, cut scope |
| **Agent mistakes** | Agents can produce code faster than you can check it | At most two open pull requests. Pause the agents until you've caught up |
| **Fixes that break other things** | A sign that an area has too few tests | Stop and add tests there first |

## For builders

### Library upgrades

| Now | Move to | Why | When |
|---|---|---|---|
| Android target 30, minimum 21 | Target 36 | Google Play requires 36 for new apps. **Decided by the owner:** anything below Android 11 (30) can be dropped, so the minimum never has to hold up an upgrade | With Android |

**Already done:** JUnit tests and an automatic build on GitHub, the LWJGL 3 desktop, libGDX 1.14.2 (one version at a time), Java 8 language level with JDK 17 to build, Gradle 8.14.9 and Android plugin 8.9.3.

**Not recommended:** switching engine, or rewriting everything as an entity-component system. Neither fixes a problem players have.

### Code to improve as you go

- **Global state.** 36 files reach into `Player.CURRENT` or `World.CURRENT`, so little can be tested alone. Pass in what a class needs, starting with the generator.
- **Hidden errors.** `Entity.draw` catches every exception and carries on. Fail loudly in development.
- **Names as plain text.** Several crashes came from asset names that don't match a file. Check at startup that every name exists.
- **Rules inside big methods.** Move item, enemy and planet values into data files, one area at a time.

### Agents

The six [agents](../../.claude/agents) each have a fixed model. If one of the cheaper ones reports "Not fixed", or the reviewer sends its work back twice, run that one job again on Opus. For a change of a few lines, skip the builder and have only the reviewer check it.
