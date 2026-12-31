# Project-Explore: Documents

**The game:** a Metroid-style explorer with permadeath. You're sent to beautiful worlds to find what they're worth. The people who send you are always polite about it.

Read only what the job needs.

| If you want to... | Read | Length |
|---|---|---|
| Know the story, worlds, creatures and tone | [LORE.md](LORE.md) | 13 minutes |
| See what to work on next | [Milestones on GitHub](https://github.com/DeepFriedGames/Project-Explore/milestones) | 5 minutes |
| Build a planet type, a boss, gravity, air, or signs that lead the player | [WORLDS.md](WORLDS.md) | 13 minutes |
| Build midasium, shops, travel, prices or the ending | [ECONOMY.md](ECONOMY.md) | 14 minutes |
| Make rooms, or change their file format or tiles | [ROOMS.md](ROOMS.md) | 5 minutes |
| Draw something, or add a sound | [ART_TODO.md](ART_TODO.md) | 6 minutes |
| Look up the real science | [ASTRONOMY.md](ASTRONOMY.md) | 17 minutes |

## Which one is right?

- **LORE.md wins** on anything about the story or the worlds. Where the game or another document disagrees, they're what should change.
- **"Decided by the owner" is settled.** Suggestions, ideas and "To choose" are not.
- **Each fact has one home.** Link to it instead of repeating it.
- **GitHub has the plan.** Milestones say what each stage is for and when it's done, and issues hold the work. Documents only describe the design.

## How the work is done

**The strategy:** make a small game that can be won, then make it bigger.

1. **The owner** picks one to three issues from the current milestone.
2. **The builder agent** fixes one issue per branch and shows proof: a failing test first, or a scripted play check where the code can't be tested alone.
3. **The reviewer agent** checks it and lists problems. The agent that wrote the code never reviews it.
4. **The owner** plays it, then approves it or sends it back. Changes to game feel are always played by a person.
5. Finish with a build that runs, even if little changed.

**To keep it manageable:**

- Keep at most two pull requests open. If agents work faster than you can check, pause them until you've caught up.
- The agents and their skills are in a private repository, `Project-Explore-agents`. Its README says how to link them to the game.
- After a month away, play the latest build, then pick the smallest open issue.
- Write new ideas down for milestone 4. If a milestone takes twice as long as planned, cut its scope.
- When fixes keep breaking other things, stop and add tests there first.
- Spend nothing on art or music until release 1 is tested.
- Don't switch engine or rewrite everything as an entity-component system. Neither fixes a problem players have.
- If a cheaper agent reports "Not fixed", or the reviewer sends its work back twice, run that one job again on Opus. For a change of a few lines, skip the builder and have only the reviewer check it.

## Archive

Finished or replaced, and kept for the history. **Don't follow these as instructions.**

- [DEVELOPMENT_PLAN.md](archive/DEVELOPMENT_PLAN.md): the first plan, with its reading list and comparisons to other games. Later part of the roadmap.
- [ROADMAP.md](archive/ROADMAP.md): the order of work until 30 December 2026, now replaced by the [milestones](https://github.com/DeepFriedGames/Project-Explore/milestones).
- [PLAN_CRITIQUE.md](archive/PLAN_CRITIQUE.md): the independent review of that plan.
- [ISSUE_PLAN.md](archive/ISSUE_PLAN.md): how the first 35 issues were divided up.
- [BRANCH_PLAN.md](archive/BRANCH_PLAN.md): how `refactor` and `waveFunction` were moved into `main`.
- [SIMULATIONS.md](archive/SIMULATIONS.md): the working behind the economy's numbers.
- [STAR_TINT_PLAN.md](archive/STAR_TINT_PLAN.md): the palettes for each planet type, and the light of each star.
