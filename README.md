# Project-Explore

A side-view exploring game in the style of Metroid. You're sent to beautiful worlds to find what they're worth. Fly between the planets of a star system, land, explore the caves, watch your oxygen, and try to stay alive: death is permanent.

It's still being made. Expect rough edges, and there's no way to win yet.

![The explorer in a cave, with oxygen at the top left and a small map at the top right](docs/images/main-gameplay.png)

## Play it

There's no ready-made download yet, so you build it yourself. It takes a few minutes the first time, and needs the internet then.

1. Install Java. You need the **JDK** (not just the "JRE"), version 17 or 21, for example from [Adoptium](https://adoptium.net). Versions 11 to 25 should also work.
2. Download the game: on the GitHub page, press **Code**, then **Download ZIP**, and unzip it.
3. Open a terminal in the unzipped folder (the one that holds `gradlew`). On Windows, open the folder, type `cmd` in the address bar and press Enter.
4. Start the game.

| Your computer | Command |
|---|---|
| Windows | `gradlew.bat desktop:run` |
| Mac or Linux | `./gradlew desktop:run` |

Only Linux has been tested so far. On Linux, the game also needs the `xrandr` program. A Mac with an Apple chip will probably need the Intel version of Java.

### Make a file you can double-click

```
gradlew.bat desktop:dist      (Windows)
./gradlew desktop:dist        (Mac or Linux)
```

This makes `desktop/build/libs/desktop-1.0.jar`. A computer with Java opens it with a double-click, or with `java -jar desktop-1.0.jar`.

## Controls

Use the mouse in menus and on the star map. These are the usual keys and gamepad buttons, and you can change them in the game's options.

| To do this | Keyboard | Gamepad |
|---|---|---|
| Move and aim | Arrow keys | Left stick or D-pad |
| Jump | Z | A |
| Shoot | X | B |
| Dash (once you've found the boots) | Left Ctrl | X |
| Switch to missiles (once you have some) | Left Alt | Y |
| Pause | Enter | Start |
| Leave the planet | Escape | Back |

## Documents

- [Where to find what](docs/README.md)
- [Roadmap](docs/ROADMAP.md): what's being worked on next
- [Lore](docs/LORE.md): the story and the worlds

The Android version isn't built at the moment. Its code is in `android/`.

## Licence

[GNU General Public License, version 3](LICENSE).
