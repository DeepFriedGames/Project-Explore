# Project-Explore: Roadmap

*December 2026. **Approved by the project owner.** This turns the [development plan](DEVELOPMENT_PLAN.md) into an order of work, from today to a finished game. **Updated 27 December 2026** at the owner's request: a new way to win, and a polish milestone.*

## At a glance

| Milestone | You'll have | Your time | At 5 hours a week |
|---|---|---|---|
| **0. It builds** | A clean project anyone can build | 5 to 10 hours | 1 to 2 weeks |
| **1. It plays** | One solid branch, no known crashes | 15 to 25 hours | 3 to 5 weeks |
| **2. It can be won** | A full run with a victory and a defeat | 20 to 35 hours | 4 to 7 weeks |
| **3. It's fun** | Release 1, tested by new players | 25 to 40 hours | 5 to 8 weeks |
| **4. It's bigger** | More planets, bosses and paths | 80 to 150 hours | 4 to 7 months |
| **5. It shines** | The same game, looking and sounding its best | Not estimated yet | |
| **6. It's finished** | Version 1.0 on sale or free to download | 30 to 50 hours | 6 to 10 weeks |

**Release 1 is about 3 to 5 months away, and version 1.0 about 9 to 14 months**, at five steady hours a week. **Both are now too short.** They were worked out before the midasium economy, the water and lighting work, and the polish milestone were added. Estimate again after milestone 1.

These are rough estimates, not measurements. They count **your** time: deciding, playing, reviewing and approving. Agents do most of the coding, so your review time sets the pace. Contract art and music would add waiting time in milestone 4. After milestone 1, compare the estimate with what it really took and adjust the rest.

## How each week works

1. **You** pick one to three issues from the current milestone.
2. **Builder agent** fixes one issue per branch and shows proof: a test, or a recorded play check.
3. **Reviewer agent** checks it and lists problems.
4. **You** play it, then approve or send it back.
5. Finish with a build that runs, even if little changed.

Keep at most two pull requests open. If you've been away for a month, start by playing the latest build, then pick the smallest open issue.

---

## Milestone 0: It builds

**Goal:** a fresh download builds and starts on any computer.

| Task | Who |
|---|---|
| Fix the build wrapper and remove computer-specific settings (#23) | Builder |
| Remove generated files from Git, and update `.gitignore` | Builder; you approve the list first |
| Add a README and an automatic build on GitHub | Builder |
| Create the `run-game` and `soak-worlds` skills | Builder |
| Confirm the build works on your own computer | You |

Clean up `main` and `refactor` separately, before any merge.

**Done when:** GitHub builds both branches automatically, and you can start the game from a fresh download.

## Milestone 1: It plays

**Goal:** choose one branch and remove every known crash.

| Task | Who |
|---|---|
| Repair `refactor`: doors (#22), landing (#3), HUD (#6), oxygen (#7) | Builder |
| Fix both bosses (#1, #2) | Builder |
| Same speed at every frame rate (#5) | Builder; you check the feel |
| Run the four-part branch test in the plan | Reviewer, then you |

**Update, 25 December:** the suggestion is now to build on `main` and move the best of `refactor` over in steps. See the [branch plan](BRANCH_PLAN.md).

**Done when:** the chosen branch passes the test, becomes `main`, and a scripted 10-minute session runs without a crash.

## Milestone 2: It can be won

**Goal:** a complete run, from first landing to an ending.

**The run:** explore Terran worlds, collect midasium, buy the Anti-Gravity Field Generator, and beat the boss of a HEAVY Ringed world. It's a small version of the whole game's climb.

| Task | Who |
|---|---|
| Use only Terran and Ringed planets, with both in every system (#4) | Builder |
| Each planet type gets its own gravity: Terran STANDARD, Ringed HEAVY | World engineer |
| Collect midasium instead of the four small boosts, and save the total | Builder |
| The Collective's message screen, selling the Anti-Gravity Field Generator (workshop name) | Builder; you write the text |
| Victory screen after both bosses, and saved boss defeats (#25) | Builder; you write the text |
| Death screen with cause, time and seed; a reliable permadeath save (#8) | Builder |
| Remove broken rewards and fix the rest (#9 to #13) | Builder |
| Limit gravity, and test 1,000 planets for reachable bosses (#24) | Builder |
| Working seeds (#15) and a save version number | Builder |
| Move to LWJGL 3 and current libGDX, one step at a time | Builder |
| Decide the licence, and list where all art and audio came from | You |

**Done when:** someone who didn't build the game wins a run without help, and the 1,000-planet test passes.

## Milestone 3: It's fun (release 1)

**Goal:** find out whether strangers want to play again.

| Task | Who |
|---|---|
| Forgiving jumps, enemy balance, oxygen balance | Builder makes options; you choose |
| Gamepad, volume, screen shake and defaults (#16, #17) | Builder; you test a real gamepad |
| Door artwork, memory leaks and log errors (#14, #19, #20) | Builder |
| Controls and oxygen hint | Builder |
| Signs that lead the player, on Terran and Ringed worlds ([design notes](DESIGN_NOTES.md#leading-the-player)) | World engineer; you check the look |
| Watch five new players, without helping them | You |
| Free test release on a site such as itch.io | You publish; Builder prepares |

**Done when:** at least three of five new players choose to start a second run.

**Decision for you:**

- **They play again:** go on to milestone 4.
- **They don't:** change the core game and test again. Don't add content yet.
- **You've had enough:** stop here with a small, finished game. That's a good result.

## Milestone 4: It's bigger

**Goal:** add variety in small pieces, each one released and tested.

Repeat this cycle, which should take about 25 to 45 hours of your time:

1. One new planet type with one special rule.
2. Eight new rooms that pass the room checker.
3. One new boss, with its own music.
4. One ability that opens a new kind of path.
5. A short playtest.

Each new planet type also arrives with its own sign for leading the player.

**Written down for this milestone** (27 December 2026, not yet in the time estimates):

- Settlements, where midasium is traded for upgrades, including the four small boosts.
- The Nautilus and the Terra Firma on the Collective's message screen, with prices that climb into the billions.
- Early, mid and late worlds, each paying far more than the last, and large payouts from bosses.
- Collecting tools and boosts with tiered prices.
- Jumps that cost midasium, with a debt to the Collective when the player can't pay.

Settlements and the Collective should feel like opposites: warm people on one side, a cheerful emblem on the other. See [section 1.8 of the plan](DEVELOPMENT_PLAN.md#18-trade-travel-and-the-collective-partly-release-1).

**Aim for three cycles**, giving five planet types and five bosses. The ending needs four of them: Terran (early), Ringed (mid), Aquatic and Gaseous (late). **Suggested order:** Rocky, Aquatic, then Gaseous with Galvani and the ending. The other three are a bonus, not a requirement. Build the teaching planet during the first cycle.

| Role | Work |
|---|---|
| You | Theme, rules, final say on rooms and difficulty |
| Artist and composer | Planet looks, bosses, music, within the budget you set |
| Builder and Reviewer | Code, tests, tools |
| World engineer (new) | Lock-and-key planning in the generator |
| Room designer (new) | Room drafts for you to approve |

**Done when:** three cycles are complete, or players say the game has enough variety.

## Milestone 5: It shines

**Goal:** make what's already there look, sound and feel its best. No new planets, bosses or items.

| Task | Who |
|---|---|
| Contrast in every room: the way on, doors, items and dangers stand out | Room designer drafts; you approve |
| Room-sized background pieces that lead the eye | Artist; World engineer places them |
| Late worlds that troll the player now and then, following the [rules](DESIGN_NOTES.md#leading-the-player) | World engineer; you judge whether it's funny |
| Star-tinted colours ([plan](STAR_TINT_PLAN.md)), if not done earlier | Builder |
| Lighting, fog, lightning, and small animations | Builder and Artist |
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

**Android comes after 1.0.** Touch controls, new Google Play requirements and testing on real phones make it a separate project.

---

## What could go wrong

| Warning sign | What to do |
|---|---|
| No progress for a month | Do one small issue. Don't start something new |
| Pull requests are piling up | Pause the agents until you've caught up |
| A milestone takes twice as long as planned | Cut scope; don't extend it |
| You want to add something new | Write it down for milestone 4 |
| Fixing one thing keeps breaking another | Stop and add tests for that area first |

## Start here

1. Decide whether you agree with **release 1**: desktop, two planet types, two bosses.
2. Ask an agent to fix **#23**, so the project builds.
3. Check that it starts on your computer.
