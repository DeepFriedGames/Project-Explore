# Project-Explore: Issue Resolution Plan

> **Archived 27 December 2026. Don't follow this as instructions.** Every round is finished. GitHub has the issues that are still open.

*25 December 2026. Covers every open issue, including the owner's comments. The order follows the [roadmap](../ROADMAP.md).*

> **Update, later the same day:** all rounds are merged, the last in #99. The tables below are how the work was planned, not how it stands now. GitHub has the issues that are still open, and [BRANCH_PLAN.md](BRANCH_PLAN.md) has what comes next.

## At a glance

- **35 issues are open.** All of them have a place below.
- **#1 and #2 are already fixed on `main`.** They stay open for the `refactor` branch.
- **#23 waits for your desktop:** the fix is ready in [#34](https://github.com/DeepFriedGames/Project-Explore/pull/34).
- **Gravity is unblocked** by your design note on #29.

## Priorities

| Priority | Meaning | Issues |
|---|---|---|
| **P1. Play is broken** | You hit it while testing, or it can ruin a run | #62, #63, #54, #39, #14, #8 |
| **P2. A run can be won fairly** | Roadmap milestone 2 | #24, #29, #37, #28, #25, #4, #26, #9, #10, #11, #12, #13, #15 |
| **P3. It feels good** | Roadmap milestones 1 and 3 | #5, #16, #17, #19, #52, #56, #61 |
| **Waiting for you** | The fix is ready to test | #23 |
| **P4. Other branches, or unused code** | Doesn't affect the game you're playing | #1, #2, #3, #6, #7, #22 (`refactor`), #21 (`waveFunction`), #18 |

**Where this differs from the roadmap:**
- **`main` comes first.** All your testing and merged fixes are on `main`, so the `refactor` repairs (milestone 1) move to the last round. The roadmap's choice between the two branches is still yours.
- **More than two pull requests will be open.** The roadmap's limit is two. You asked for all issues in one go, so each round ends with one combined test version and a suggested merge order.

## Rounds

Each package goes to one builder, who fixes its issues one after another, with one branch and one pull request per issue.

| Round | Package | Issues | Files it owns during the round |
|---|---|---|---|
| **1** | Player | #62, #12, #52 | `Player` |
| | Camera and menus | #63, #54 (shake), #8 | `GameCamera`, `Asset`, `OptionsMenu`, `Menu`, `GameOverScreen` |
| | Doors and bosses | #14, #39, #25, #28 | `Door`, `Boss`, `Bergamot`, `Glibber`, `World` |
| **2** | Gravity | #24, #29, #37 together, then #11 | `TravelScreen`, `GameScreen`, `World`, `WorldLoader`, `Player`, `Item`, item rooms |
| | Missiles and pools | #54 (direction), #9, #13 | `Bullet`, `Wasp`, `WaspNest`, `Bergamot` |
| **3** | Rooms and rewards | #4, #26, #10 | `WorldLoader`, `World`, `Item`, hall and shaft rooms |
| | Seeds and memory | #15, #16, #19 | `Asset`, `OptionsMenu`, `TravelScreen`, `Cursors` |
| | Gamepad and gestures | #17, #18 | `GamepadHandler`, `SwipeHandler` |
| | Slime | #61 | `Slick`, `Snail`, `Glibber`, `Player` |
| **4** | Game speed | #5 | `GdxGame`, `GameScreen`, `World`, `GameCamera` and everything in `entity/` |
| | Controls per device | #56 | `Asset`, `ControlsMenu`, `TouchHandler` |
| **5** | `refactor` repairs | #22, #3, #1, #2, #6, #7 | That branch only |
| | Map generator | #21 | `mapgeneration/` on `waveFunction` only |

### Rules for the rounds

1. **No two agents touch the same file at the same time.** A builder who needs a file it doesn't own stops and reports that.
2. **At most five agents at once.** Normally two to four, to save usage.
3. **Usage is checked before each round.** At the first warning, no new agents start until the limit resets. The exact percentage isn't visible to the agents.
4. **The author doesn't review.** One reviewer checks each round.
5. **Nothing merges without you.**

## Decisions already made

| Issue | Decision | From |
|---|---|---|
| #29, #24, #37 | Three gravity levels: HEAVY 150%, STANDARD 100%, LIGHT 60%, picked at random, shown as words. A gravity upgrade cancels gravity's effect on the player. Rooms are designed for STANDARD | Your comment on #29 (values may change) |
| #16 | Volume starts at 70% (done) | Your comment on #16 |
| #54 | Weaker screen shake | Your issue |
| #63 | The camera shows the full height of a room | Your issue |

## Choices I made for you to check

Each one is easy to change. Play these before merging.

| Issue | What will be built | Other option |
|---|---|---|
| #54 | Shake much weaker, plus a switch in Options | Remove it |
| #28 | Prizes drop to the floor below the boss | Leave them high as a challenge |
| #4 | No boss room on planets that have no boss yet | Only Terran and Ringed planets, as in the roadmap for release 1 |
| #11 | The grapple shot's place goes to the gravity upgrade, and the empty `T` room is dropped | Build the grapple shot |
| #10 | Mach boots stay out of the rewards until they are finished | Finish them now |
| #16 | Particles start switched on | Off |
| #61 | Slime makes the player slide a little | Looks only |

## Not covered

- Designing the five missing bosses (the long-term part of #4) is roadmap milestone 4.
- A real phone, a real gamepad and your desktop can't be tested by agents. Each pull request says what to try.

## Progress

| Round | State |
|---|---|
| 1 | Starting |
| 2 to 5 | Waiting |
