---
name: release-check
description: Decide whether a Project-Explore build is ready to give to players, by checking the source, playing the committed version automatically, and inspecting the finished download. Use this before any release, playtest build, upload to itch.io or a store, or version tag, and whenever someone asks "is it ready?", "can I send this to a friend?" or "what's left before we ship?" - even for a small informal test, since a build that won't open wastes a tester's first impression.
---

# Is it ready to release?

Check the exact thing players will get, not the working files on your computer. Finish with a clear **ready** or **not ready**, and the shortest list of what's left.

**First, settle what's being released.** The user may say "main" while another branch is checked out. Fetch it, and pass the same `--ref` to every command:

```bash
git fetch origin main
R=.claude/skills/release-check/scripts/release_check.py; REF=origin/main
python3 $R source --ref $REF                                  # files, licence, credits, open bugs: seconds
python3 $R play --ref $REF --types 0,2 --runs 10              # automatic crash test: about 2 minutes, more on a busy computer
.claude/skills/soak-worlds/scripts/soak.sh --ref $REF --count 1000
python3 $R package game.zip --ref $REF --start game/play.sh   # the finished download, once there is one
```

`play` prints each run as it finishes; run it in the background. Set `--types` to the planet types in this release. Types: 0 terran, 1 rocky, 2 ringed, 3 gaseous, 4 living, 5 station, 6 aquatic.

**A zip of the repo isn't a game.** It holds the source code, and there's nothing in it for a friend to open. "Zip it up and send it" means building the game first (steps 3 and 4).

| Word | Meaning |
|---|---|
| `FAIL` | Fix it, or have the user knowingly accept it |
| `WARN` | Worth a look |
| `INFO` | For your information, such as a bug on another branch |
| `PERSON` | A script can't answer this. Ask the user, and never mark it done for them |

## How strict to be

| | Friends or first testers | Public release 1 | Version 1.0 |
|---|---|---|---|
| Opens on a computer without Java | Yes | Yes | Yes |
| Crashes in a normal run | None you know of | None you know of | Ten full playthroughs in a row |
| Other bugs that end a run or damage a save | Tell them | None known | None known |
| Planets sealed near the start (1,000-planet soak) | Tell them | None | None |
| Licence and credits | Tell the user what's unconfirmed (`--friends`) | Confirmed | Confirmed |
| Version tag, and notes on what's new | Helpful | Yes | Yes |

If the user hasn't said which it is, assume friends or first testers, and say so.

**Bug numbers need judgement.** The script lists open issues that can end a run, and sets aside those on other branches. An open issue may already be fixed in this commit, or not matter yet: #4 matters only if the release includes a planet type without a boss. Say which ones you set aside, and why.

## Steps

1. **Freeze.** Choose one commit. Any fix after this means a new commit and running the checks again. A late "tiny" fix is a common way to break a release.
2. **Run `source`, `play` and the soak test**, together if you like.
3. **Build the download from a fresh copy** of that commit, not from your working folder. `source` checks for the three known obstacles (#23). If they're still there, the answer is "not ready", and fixing them is the next step: restore the wrapper jar, remove the Java path, and leave Android out when its tools aren't installed. Build with JDK 17, as the automatic build does (Gradle 8.14.9). To confirm, unpack `git archive` into an empty folder and try the build. Include Java with the game. libGDX recommends this, and lists Construo as the modern way to do it.
4. **Run `package`** on the finished zip. `--start` opens it on a Linux computer with an empty home folder and no Java. Windows and Mac versions need a person with that computer.
5. **Ask the person** to answer the `PERSON` lines, play from a fresh download, and try sound, a gamepad, and quitting and coming back.
6. **Give the verdict**, using the layout below.
7. **Only when the user says go**, tag the commit and help them upload.

Tagging, uploading and publishing put things in front of other people, and the store account is the user's. Prepare the commands, and let them decide. On itch.io it looks like this, with a channel for each system:

```bash
butler push windows.zip THEIR-NAME/THEIR-GAME:windows --userversion 0.1.0
```

## The verdict

Keep it short enough to read on a phone:

```markdown
**Not ready** for [audience]. Checked commit [short id] on [date].

**Must fix**
1. [What a player would experience] (#number)

**You need to decide**
- [Question only the user can answer]

**Passed:** [one line]
**Not checked:** [one line, for example Windows, Mac, sound]
```

Describe problems as the player would meet them: "the game crashes when you beat the boss", not "NullPointerException in Entity.java". Always include **Not checked**. A gap that's written down can be handled, and a hidden one can't.

## Licence and credits

The code, rooms and documents are under PolyForm Noncommercial 1.0.0: people may read, change and share them, but not sell them. The art, music and sound effects are all rights reserved (`LICENSE-ART.md`). Whoever receives it must also get the licence text or its web address, and the `Required Notice` lines at the top of `LICENSE`. The owner may sell it. Copies from before the change stay under GPLv3. If someone else's work was added, check that their pull request has the agreement from `CONTRIBUTING.md`. Suggest legal advice before the game goes on sale.

`android/assets/credits.txt` lists each picture, sound and font by file name, with who made it, where it came from and its licence. It ships inside the game. Don't guess: write `unknown` and let the script fail until the user confirms it.

## Why it works this way

- [Deploying your application](https://libgdx.com/wiki/deployment/deploying-your-application) and [Bundling a JRE](https://libgdx.com/wiki/deployment/bundling-a-jre), from the official libGDX guide: including Java is its recommended way to distribute a desktop game, because players may have no Java or the wrong version.
- [8 Tips for a Smooth Launch to Your Indie Game](https://www.gamedeveloper.com/programming/8-tips-for-a-smooth-launch-to-your-indie-game), on Game Developer: recommends automating the build and running automatic tests regularly, so release day holds fewer surprises.
- [Pushing builds with butler](https://itch.io/docs/butler/pushing), itch.io's own guide: how to upload builds, name channels and number versions.
