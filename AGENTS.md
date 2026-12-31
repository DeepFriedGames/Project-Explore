# Project-Explore — Agent Rules

A small Java and libGDX Metroid-style exploration game (desktop + Android). `main` is the only active development branch.

> [!NOTE]
> This repo is currently running `.claude/` and `.agents/` **side-by-side** during migration. Keep new project-wide rules here in `AGENTS.md`, and keep shared skill scripts/assets in sync if modified during the overlap. Do **not** delete `.claude/` until the Claude Exit Strategy is triggered.

## Owner Gates & Git Safety

- **Never push, open a PR, merge, tag, publish, upload, or comment on GitHub** unless the user explicitly asks.
- **Stop and ask before** changing how the game feels (speed, jumping, damage, health, difficulty, rewards, controls), adding a library, changing save format, deleting content/files, moving/replacing owner-made art, touching signing keys/secrets, or making >~200-line changes.
- Keep **at most two open pull requests** at a time (why: `docs/README.md`, "How the work is done"). What to work on next is in the [milestones](https://github.com/DeepFriedGames/Project-Explore/milestones).
- **Every pull request that changes code explains it.** Add a section called "How the code works, and what to read first" to the description: a few short numbered steps in the order things happen, each naming the class and function to open, and then where the numbers to tune are. Write it for an owner who hasn't seen the change yet. #168 has an example.
- **One issue per branch** (e.g., `fix/N-short-name`, `art/name`, `room/name`, `build/name`). Stage only files you changed.
- Leave unrelated uncommitted changes alone; stop if they touch files you need.

## Separation of Duties

- **The agent that writes code never reviews its own work.** Hand finished changes to `reviewer`.
- **`reviewer` is strictly read-only:** never edit repo files, commit, or write to GitHub. Report findings and leave fixes to `builder`.
- Never claim something "works", "builds", or "opens" unless an agent or the owner has confirmed it (say who checked it when relaying another agent's result). Always include an honest **Not checked** section.

## Architecture Gotchas

- **Fixed timestep (60 Hz):** The game runs in fixed steps of 1/60s regardless of display refresh rate (`#5`). Count steps, not rendered frames.
- **Global state:** `World.CURRENT` and `Player.CURRENT` can be null or stale during screen transitions.
- **Object pooling:** Pooled objects (bullets, small items, effects) must be returned exactly once and fully reset (`#13`).
- **Cleanup:** Dispose textures, atlases, and stages once; stop timers, music, and helpers in `destroy()` (`#19`).
- **String-keyed assets:** Art, sound, and particle names are plain strings—typos compile cleanly and crash in play.
- **Separate playtest build:** `.agents/skills/run-game` compiles against its own `build.gradle`, so it does **not** prove the repo's Gradle build passes. Whenever touching build files or dependencies, run `./gradlew :desktop:compileJava` too.
- **Save safety:** Use a separate `user.home` when testing `./gradlew desktop:run` so player saves aren't touched.

## Agent Roster & Escalation

- **Executors (`model: flash`):** `builder` (code fixes), `artist` (pixel art drafts), `room-designer` (room drafts), `release-engineer` (builds, upgrades, release prep).
- **High-reasoning roles (`model: pro`):** `reviewer` (read-only verification), `world-engineer` (procedural generator + multi-thousand-planet soak analysis).
- **Escalation rule:** If a `flash` agent reports "Not fixed" or `reviewer` sends work back twice, re-run that single job on `pro` (or `/boost` for a hard single bug). The Claude agents in `.claude/agents` follow the same rule, with `sonnet` for `flash` and `opus` for `pro`.
- **Small changes:** for a change of a few lines, skip `builder` and have only `reviewer` check it.
- **Planning:** Keep planning in the main conversation (use `/plan` and `/grill-me`). Do not add a separate planner subagent.

## Asset & Room Conventions

- World tiles use `android/assets/palette/environment.pal`; creatures/items use `entity.pal`; UI uses `ui.pal`. Rules in `docs/ART_TODO.md` take priority.
- Save unapproved art drafts in `docs/art-drafts/`, never in `android/assets/`.
- Rooms in `android/assets/map/` are 17×14 text files with gapless numbering. Always validate with `check_rooms.py` and `soak-worlds` before handing off.
