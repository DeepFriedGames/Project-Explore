# Critique of the Development Plan

> **Archived 27 December 2026. Don't follow this as instructions.** It reviews the first version of the development plan, and its advice was taken.

## Verdict

**Right strategy, not ready to start.** Making a small winnable game first is correct, and most bug reports hold up. But the plan misses a blocker on the branch it recommends, and its "minimum" is too big for one person.

Most important: fix the doors on `refactor`, make the project build on any computer, and cut the first release to one small desktop game.

## Recommendations, in priority order

### 1. Fix the doors on `refactor`

- **Problem:** The plan says fixing #3, #6 and #7 makes `refactor` ready. It doesn't.
- **Evidence:** Across 10 generated planets, only 9 of 162 doors opened. On `main`, 239 of 251 did, across 15. `DataService` treats unsaved doors as locked. No issue covers this.
- **Change:** File it as P0. Give `refactor` a time limit and an exit test: land on all seven planet types, cross ten doors, beat both bosses. If it fails, build on `main`.

### 2. Make the build work first

- **Problem:** The plan never tested the Gradle build or scheduled fixing it.
- **Evidence:** `gradle-wrapper.jar` is missing, so `gradlew` can't start. `gradle.properties` also points to a Java folder on one Windows PC.
- **Change:** Task one is a clean download that builds and starts, checked by GitHub Actions. Then remove the generated files.

### 3. Make the win condition work

- **Problem:** The win needs two bosses, but planets are random.
- **Evidence:** Only about 22% of star systems contain both boss planet types. Boss defeats aren't saved, so one boss could be beaten twice.
- **Change:** Guarantee one Terran and one Ringed planet in the first system. Save each boss defeat.

### 4. Account for gravity

- **Problem:** Planets already have random gravity (50% to 250%), which the plan overlooks. It may make some rooms impossible.
- **Evidence:** By my calculation, a basic jump reaches 9 tiles at 50% gravity but 1.7 at 250%. `shaft9` and `shaft10` need a 4-tile climb, which fails on about two-thirds of planets. I haven't confirmed this in play.
- **Change:** Narrow the range now, and test that a player can get through, not just that rooms connect.

### 5. Shrink the first release

- **Problem:** Seven MVPs together aren't minimal.
- **Evidence:** 1.4 alone asks for 24 to 30 new rooms; the game has 36 halls and shafts today.
- **Change:** Release 1 is desktop only: two planet types, two bosses, existing rooms, victory and death screens, and a controls hint. New rooms, the tutorial planet and Android come later.

### 6. Replace the lists with one roadmap

- **Problem:** Section 1 and the P0 to P3 table give different orders, with no finish lines.
- **Change:** Use three milestones, each with a stop date:
  1. **It builds and plays:** the exit test above passes.
  2. **It can be won:** someone finishes a run without help.
  3. **It's fun:** five new players try it, and at least three choose a second run.

### 7. Update the code advice for the chosen branch

- **Problem:** Section 2.2 mostly describes `main`, not `refactor`.
- **Evidence:** `refactor` already replaced `Asset` with services and gave each planet its own seeded generator. It has about 2,050 generated files, not 1,370.
- **Change:** Rewrite 2.2 for `refactor` and remove finished work.

### 8. Start with a smaller agent team

- **Problem:** Six agents and eight skills is too much upkeep for one person.
- **Change:** Start with one builder, one separate reviewer, `run-game` and `soak-worlds`. Add more when a task repeats.
- **Also:** Allow scripted play checks in place of "a failing test first" until the code is easier to test.

### 9. Add the missing business basics

- **Licence:** The repo is GPLv3, so others may copy and sell it under the same terms. Decide if that suits you.
- **Assets:** There's no credits file. List where all art, fonts and audio came from before release.
- **Budget:** Contract art and music have no cost listed. Set a limit.
- **Saves:** Items are saved by position, so changing rooms can break saves. Add a version number.
- **Risks:** None are listed. Start with lost momentum, given the project's long gaps.

## Fact-check

**Confirmed**
- Seven planet types, two boss rooms, 25 halls, and rooms shared by all planets.
- Version numbers, 1,608 files on `main`, and about 1,370 generated.
- libGDX and Google Play requirements.
- Causes of #1, #2, #4, #5, #7, #8, #9, #11, #12, #13 and #15, by reading the code.
- #21: I got 32 failures in 60 runs; the plan got 35.

**Wrong or incomplete**
- **Shafts:** there are 11, not 12.
- **Rooms:** not all are hand-made. Some dead ends are generated from noise.
- **Randomness:** I found nothing else using the shared generator during loading on `main`.
- **#10:** no room contains mach boots, so players can't get them. The suggested fix also misses that `>` isn't solid.
- **#12:** correct, but double jump also has no limit in mid-air, so it's a poor "key".
- **#14:** the suggested swap won't fix it. All 12 locked doors I checked on `main` showed unlocked art because that code never ran.

**Not checked**
- The 200-planet test, the 829 errors, frame-rate measurements, and most linked articles.

## What the plan does well

- It puts a winnable game ahead of more content.
- It fixes game speed (#5) before tuning.
- It rejects a full rewrite.
- It says what wasn't tested.
- It keeps creative decisions and game feel with a person.
