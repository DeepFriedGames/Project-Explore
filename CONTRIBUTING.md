# Helping with Project-Explore

You're welcome to offer rooms, bug fixes and ideas. Rooms are the easiest place to start: each one is a small text file that you draw with letters and symbols, like ASCII art.

## What you agree to

Natalie (DeepFriedGames) plans to sell the game, and can only include your work if you allow that. **Copy this into your pull request:**

> I made this myself. I keep my copyright, and I allow Natalie (DeepFriedGames) to use, change, share and sell it as part of Project-Explore, and to license it to others, free of charge and permanently.

Without it, your work can't be added. A check looks for these exact words. If you used someone else's work or an AI tool, say so and name it.

You may read, change and share the code and rooms, but not sell them ([licence](LICENSE)). The art, music, sound effects and documents are [reserved](LICENSE-ART.md), but you may use them to build and test the game, and to prepare your change.

## Make a room

1. Look in `android/assets/map`. A `hall` is crossed from side to side, and a `shaft` is climbed from top to bottom.
2. Copy `_template.toml`, or the room closest to your idea, and give it the next free number, such as `hall50.toml`. The game stops looking at the first missing number, so don't leave a gap.
3. Draw your room: **17 characters wide and 14 lines tall**. Press the INSERT key first, so that typing replaces the spaces. [`_legend.toml`](android/assets/map/_legend.toml) says what each symbol means, and the [room guide](tools/rooms/README.md) where doors will land.

The game may mirror your room, and adds doors on different sides. If a door spoils your room, add a line such as `doors = ["left", "right", "down"]`, which leaves out the ceiling. Nobody should get stuck, whichever way they come in.

## Check it

Use your room's name in place of `hall50`. This needs [Python 3.11](https://www.python.org) or later (on Windows, type `python` instead of `python3`):

```
python3 tools/rooms/check_rooms.py --show hall50
```

- **ERROR** means the room has to be fixed. `--show` draws the doors that cause a problem.
- **WARN** is worth a look, but may be fine.

This finds rooms with no way through. It doesn't know how high the player can jump. On Mac or Linux, with the Java from the [README](README.md), this checks jumps too:

```
tools/rooms/paths.sh --quick hall50
```

It also points out places with no reason to go there, and dangers that are easily avoided.

Then run the game's own tests, with `./gradlew check` (on Windows, `gradlew.bat check`).

## Send it

Open a pull request with:

- the sentence above
- what the room's idea is, such as "crawlers on narrow ledges"
- what the checker said

Natalie plays every room before it's added, and decides whether it fits.
