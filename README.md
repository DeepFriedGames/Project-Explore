# Project-Explore

A side-view exploring game in the style of Metroid. You're sent to beautiful worlds to find what they're worth. Fly between the planets of a star system, land, explore the caves, watch your oxygen, and try to stay alive: death is permanent.

Pay the Collective 5,000 midasium to retire, and you win. It's still being made, so expect rough edges.

![The explorer in a cave, with oxygen at the top left and a small map at the top right](docs/images/main-gameplay.png)

## Play it

Get it from [Releases](https://github.com/DeepFriedGames/Project-Explore/releases), for Windows, Linux or Android. You don't need to install anything else. While the page is empty, or on a Mac, build it yourself.

### Build it yourself

It takes a few minutes the first time, and needs the internet then.

1. Install Java. You need the **JDK** (not just the "JRE"), version 17 or 21, for example from [Adoptium](https://adoptium.net). Versions 11 to 25 should also work.
2. Download the game: on the GitHub page, press **Code**, then **Download ZIP**, and unzip it.
3. Open a terminal in the unzipped folder (the one that holds `gradlew`). On Windows, open the folder, type `cmd` in the address bar and press Enter.
4. Start the game.

| Your computer | Command |
|---|---|
| Windows | `gradlew.bat desktop:run` |
| Mac or Linux | `./gradlew desktop:run` |

Only Linux has been tested so far.

### Make a file you can double-click

```
gradlew.bat desktop:dist      (Windows)
./gradlew desktop:dist        (Mac or Linux)
```

This makes `desktop/build/libs/desktop-0.0.0.jar`. A computer with Java opens it with a double-click, or with `java -jar desktop-0.0.0.jar`.

## Play it on an Android phone

The easiest way is with [Android Studio](https://developer.android.com/studio), which brings its own Java and the Android tools.

1. In Android Studio, choose **Open** and pick the game's folder. Wait while it downloads what it needs, and accept the licences if it asks.
2. On the phone, turn on **Developer options**, then **USB debugging**, and connect it with a cable.
3. Choose your phone at the top of Android Studio, and press the green **Run** button.

To make a file you can copy to the phone instead, run this in the Terminal inside Android Studio:

```
gradlew.bat :android:assembleDebug      (Windows)
./gradlew :android:assembleDebug        (Mac or Linux)
```

The file is `android/build/outputs/apk/debug/android-debug.apk`. The command needs Java 17 or later, and works once Android Studio has opened the folder.

**To update the game already on your phone, build it on the same computer as before.** Android only accepts an update signed with the same key, and each computer has its own. Uninstalling the old game first erases its save.

### Build it from your phone

1. On github.com, signed in, open **Actions**, then **Build**, then **Run workflow**. Choose a branch and run it.
2. When the run has finished, open it and download **project-explore-android** under **Artifacts**.
3. Unzip it, and tap the `.apk` to install it.

Updates install over the old game only if the repository has the `ANDROID_KEYSTORE_BASE64` secret: a keystore in base64, with the alias `androiddebugkey` and the password `android`.

## Make a release

1. On github.com, open **Actions**, then **Release**, then **Run workflow**, on `main`. Say how much is new: after `0.1.0`, a small step is `0.1.1`, a medium one `0.2.0` and a big one `1.0.0`. GitHub works out the number, and the first release is always `0.1.0`. Everything below `1.0.0` is marked as a beta, and a big step from there makes the finished game's `1.0.0`.
2. Wait while it tests the game, makes the downloads, and opens each one to see that it starts and keeps moving. It doesn't play the game.
3. Open **Releases**. The draft there is only visible to you. Try its downloads, and write what's new.
4. Press **Publish**. Now anyone can download it. To start over instead, delete the draft: its number will be used again.

Players see the version in Options. A game you build yourself says `0.0.0`.

The Android download needs the `ANDROID_KEYSTORE_BASE64` secret described above. **Keep a copy of that key somewhere safe:** without it, nobody can update the game on their phone.

## Controls

Menus and the star map work with a mouse, touch, keyboard or gamepad. On a keyboard, the arrow keys choose, Enter or jump picks, and Escape goes back. On a gamepad, the D-pad or left stick chooses, A or Start picks, and B, Back or Select goes back. The gamepad's menu buttons always stay the same, even if you change its buttons for play.

These are the usual keys and gamepad buttons, and you can change them in the game's options.

| To do this | Keyboard | Gamepad |
|---|---|---|
| Move and aim | Arrow keys | Left stick or D-pad |
| Jump | Z | A |
| Shoot | X | B |
| Dash (once you've found the boots) | Left Ctrl | X |
| Switch to missiles (once you have some) | Left Alt | Y |
| Pause | Enter | Start |
| Leave the planet | Escape | Back or Select |

## Documents

- [Where to find what](docs/README.md)
- [Milestones](https://github.com/DeepFriedGames/Project-Explore/milestones): what's being worked on next
- [Lore](docs/LORE.md): the story and the worlds
- [Helping with the game](CONTRIBUTING.md): how to make a room, check it and send it in

## Credits

Made by Natalie (DeepFriedGames), with code and art by Claude, an AI model by Anthropic. [credits.txt](android/assets/credits.txt) says who made each picture, sound and piece of music, and under which licence.

## Licence

- **Code and rooms:** [PolyForm Noncommercial 1.0.0](LICENSE). In short: you may read, change and share them, but not sell them or use them commercially. The licence itself is what counts.
- **Art, music, sound effects and everything in `docs`:** [all rights reserved](LICENSE-ART.md), but you may read them, and use them to build, play and test the game yourself.
- **Other people's work keeps its own licence.** [credits.txt](android/assets/credits.txt) lists the art. The code libraries, including those in `android/libs`, keep theirs too.
- **Earlier copies stay under the GPL.** Any version from before this change was released under the GNU General Public License, version 3, and whoever has one may keep using it under those terms.
