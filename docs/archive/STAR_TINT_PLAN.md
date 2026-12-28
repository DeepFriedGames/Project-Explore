# Project-Explore: Star-Tinted Palettes, Implementation Plan

> **Archived 27 December 2026. Don't follow this as instructions.** Steps 1 to 3 are built (#123). Step 4, coloured fog, is optional and not built. The palettes now live in `android/assets/palette/planet/`, and the code is the record of how they're used.

*26 December 2026. The science behind it is in the [astronomy notes](../ASTRONOMY.md).*

## At a glance

- **Each planet type gets its own realistic palettes**, instead of one random hue turn.
- **Each system gets a star**, and its light gently tints every planet around it.
- **The explorer, pickups, doors and midasium never change colour**, so they always read clearly.
- **No shaders.** The game already swaps palettes when a planet loads. This only changes which colours it swaps in.
- **It probably fixes [#109](https://github.com/DeepFriedGames/Project-Explore/issues/109)**, the highlights that vanish against black.
- **Four small pull requests.** A throwaway prototype of steps 1 to 3 ran, so the code below compiles and works.

![The same two systems before and after](../images/star-tint-before-after.png)

*The same planets and rooms, today and in the prototype. Top: a red star. Bottom: an orange star.*

## Decisions for the project owner

**Approved, 26 December 2026, from the pictures in this plan:** the starting palettes, the 50% tint, and the bold stars on the star map.

**Changed afterwards at the owner's request:** Ringed worlds now use smoky and amber glass. Later, smoky glass got a blue highlight instead of orange, so the two are easy to tell apart. A pale one was tried first, but it looked too much like the player. The first versions, purple-grey and green, risked looking like the bubble rooms in Super Metroid. **Keep Ringed away from purple and green.**

**Living worlds are violet.** Their blood carries midasium, which turns violet when it takes on oxygen. Pure midasium stays gold, and violet makes it stand out. This replaced a red palette called Flesh. The purple one was already approved.

**Still open.** Neither one holds up the work:

| Question | Suggestion |
|---|---|
| How often should each star appear? | The mix in step 2. Real space is about three quarters red dwarfs, which would get dull |
| Should bosses match the planet? ([#96](https://github.com/DeepFriedGames/Project-Explore/issues/96)) | Your call. This plan works either way and doesn't settle it |

**Worth watching:** an orange planet crossing a red star is harder to see than it is today, because today's star is pale. If it bothers players, make `picture` paler in `StarType`.

## How colours work today

Pictures are drawn with nine fixed colours, listed in `palette/environment.pal`. When a planet loads, each is replaced by the same colour with its hue turned by one random amount (`PaletteService.generatePalette`).

| Slot | Original | Used for | Also used by the code for |
|---|---|---|---|
| 0 | Black | Outlines | |
| 1 | Red | Highlights: leaves, flesh, lights | Background tint, explored rooms on the map |
| 2, 3 | Browns | Ground, light and dark | Slot 2: dust, footsteps, breaking blocks, gnats |
| 4, 5, 6 | Blue-greys | Metal, ice, bone | |
| 7, 8 | Golds | Midasium | **Slot 7: the star, and the slow glow behind the screen.** Slot 8: enemy explosions |

What gets recoloured: planet pictures, tiles, and enemies. Players, items and doors are on other sheets that aren't touched, which is what we want. Bosses are recoloured, but the result is lost (#96).

## The rules

1. **Palettes are chosen by type name**, such as `terran_0.pal`, never by number. Barren and Gaseous are swapping numbers, and names keep working when numbers change.
2. **Slots 7 and 8 are the same gold everywhere,** and never tinted.
3. **Tint by multiplying, then restore the brightness.** Simply mixing in the star's colour turns shadows grey: at 20%, the darkest ground colours stood out about 50% more from black. Multiplying kept every colour as visible as before.
4. **The planets themselves must not change.** Same seed, same rooms, types and gravity as before.

## Steps

Each is one pull request into `main`, and the game stays playable after each.

### 1. Make palette swapping safe

**Where:** `PaletteService.recolorPixmap` and `recolorTextureRegion`.

Today the colours are swapped one after another on the same picture. If a new colour happens to equal an old colour further down the list, it gets swapped a second time. Hand-picked colours make that more likely. Change each pixel once instead ([code](#1-swap-each-pixel-once)).

**Done when:** the game looks exactly the same as before.

### 2. Give every system a star

**Where:** a new `StarType` in `explore`, and `TravelScreen.createStarSystem`.

- Add `StarType` ([code](#2-startypejava)).
- Pick it once, at the top of `createStarSystem`: `StarType.of(DataService.getSeed())`.
- Use `starType.picture` for the star's colour and for `GdxGame.fadeColor`, replacing both uses of `loaders[0].world.palette[7]`.

**Done when:** the same seed always shows the same star, and no star is green, pink or purple.

*This has to come before step 3. Once slot 7 is always gold, the old code would make every star gold.*

### 3. Use the new palettes and the tint

**Where:** `PaletteService`, `TravelScreen.createStarSystem`, and 16 new files in `android/assets/palette/planet/`.

- Add the [palette files](#palettes).
- Replace `generatePalette` with `planetPalette` and `tint` ([code](#3-palettes-and-tint)).
- In `createStarSystem`, call `PaletteService.planetPalette(World.getType(world.index), RANDOM.nextFloat(), starType)`. **Keep that single `nextFloat()`**; see the traps below.
- Delete `HSL.java`, which nothing will use any more.

**Done when:** the [checks](#how-to-check-it) pass, and the owner has seen screenshots of every planet type in the running game.

### 4. Optional: colour the fog

**Where:** `World.draw`.

The fog is always white. How thick it is comes from [the kind of air](../WORLDS.md#air-for-each-planet-type), and Rocky worlds have none. Giving it the star's light would show the atmosphere better. The prototype didn't include this, so try it and take screenshots first.

## Palettes

![Every palette, untinted and under each star](../images/star-tint-palettes.png)

*Tinted at 50%. Made before Barren took over the brick ruins, which are shown here in Gaseous colours. Gaseous will get new tiles. White and yellow stars look almost alike, as they should: sunlight is nearly white.*

Two per type to start with. More can be added later by raising `VARIANTS`, as long as every type has the same number.

| File | Material | 1 Highlight | 2 Ground | 3 Shadow | 4 Bright | 5 Middle | 6 Dark |
|---|---|---|---|---|---|---|---|
| `terran_0.pal` | Loam | `#5DB83E` | `#84603A` | `#4A3420` | `#A6D0EC` | `#84909A` | `#58626C` |
| `terran_1.pal` | Red clay | `#8FB53A` | `#9A5438` | `#562E20` | `#D2DCD4` | `#8C9290` | `#5E6462` |
| `rocky_0.pal` | Rust | `#CF5B34` | `#857C78` | `#484244` | `#CBE4EE` | `#8D979E` | `#5C656C` |
| `rocky_1.pal` | Basalt and olivine | `#8FA83C` | `#6C747C` | `#3A4048` | `#D6E0E4` | `#8D979E` | `#5C656C` |
| `ringed_0.pal` | Smoky glass | `#5A94CC` | `#75655C` | `#362B28` | `#F0DCC0` | `#A39184` | `#6B5D54` |
| `ringed_1.pal` | Amber glass | `#FF7038` | `#9A5A2C` | `#4C2A16` | `#FFE4BC` | `#B4957A` | `#78604C` |
| `gaseous_0.pal` | Ammonia bands | `#E0603C` | `#A67C4E` | `#5A3F2A` | `#EEDDBE` | `#B09C80` | `#75654F` |
| `gaseous_1.pal` | Methane blue | `#58C8D8` | `#4C7C9C` | `#283F58` | `#D8F0F0` | `#88A8B0` | `#566E7A` |
| `barren_0.pal` | Dust | `#BA6A48` | `#A08E76` | `#564A3E` | `#DDD6C6` | `#928A80` | `#645E56` |
| `barren_1.pal` | Salt flats | `#D07868` | `#A8A098` | `#5A5450` | `#F2EEE6` | `#9C9690` | `#6A6662` |
| `living_0.pal` | Violet flesh | `#F07CC8` | `#92508C` | `#4C2850` | `#EADDBA` | `#AB9A84` | `#746454` |
| `living_1.pal` | Purple mat | `#C85AD0` | `#74589C` | `#3C2C58` | `#E6DCC8` | `#A29AA0` | `#6A6470` |
| `station_0.pal` | Steel | `#E84A34` | `#7C7468` | `#443F38` | `#C4DCE4` | `#87929A` | `#5A636B` |
| `station_1.pal` | Old bronze | `#F08A28` | `#86704E` | `#483A28` | `#E2D8BC` | `#989080` | `#686254` |
| `aquatic_0.pal` | Open water | `#35E0C4` | `#35789A` | `#1A3E58` | `#B4E4F4` | `#6C98AC` | `#446678` |
| `aquatic_1.pal` | Ammonia sea | `#F08C78` | `#5C7E8C` | `#30444E` | `#E4F0EC` | `#92A8AC` | `#60747A` |

Every file also has slot 0 as `0 0 0`, slot 7 as `255 191 0` and slot 8 as `191 142 17`. The format is the one `environment.pal` uses: `JASC-PAL`, `0100`, `9`, then nine lines of red, green and blue from 0 to 255.

**Readability, across all 16 palettes and 5 stars:** highlights have at least 4.9:1 contrast against black, where today's can fall to 1.7:1. Slots 2, 4, 5 and 6 stay above 3:1. Slot 3 is shadow, and is meant to be dark.

## Code from the prototype

The project's code is set to Java 7, so avoid newer features such as lambdas.

### 1. Swap each pixel once

In `recolorTextureRegion`, replace the loop with `recolorPixmap(pixmap, region, oldPalette, newPalette, length);`.

```java
    private static void recolorPixmap(Pixmap pixmap, TextureRegion region, Color[] oldPalette, Color[] newPalette, int length) {
        //each pixel changes once, so a new color that happens to be another old color isn't changed again
        int y1 = region.getRegionY() - 1, x1 = region.getRegionX() - 1;
        int y2 = y1 + region.getRegionHeight() + 2, x2 = x1 + region.getRegionWidth() + 2;
        for (int y = y1; y < y2; y++)
            for (int x = x1; x < x2; x++) {
                int pixel = pixmap.getPixel(x, y);
                for(int i = 0; i < length; i++)
                    if(pixel == Color.rgba8888(oldPalette[i])) {
                        pixmap.drawPixel(x, y, Color.rgba8888(newPalette[i]));
                        break;
                    }
            }
    }
```

### 2. StarType.java

`light` is the calculated colour of the star's light. `picture` is a bolder version for the star map.

```java
package com.shdwfghtr.explore;

import com.badlogic.gdx.graphics.Color;

import java.util.Random;

/** The kinds of star that a system can have. Its light tints everything on the planets around it. */
public enum StarType {
    //        how often  its light   its picture on the star map
    BLUE     (10,        0xABC2FFFF, 0x8FAEFFFF),
    WHITE    (15,        0xFBF7FFFF, 0xF4F6FFFF),
    YELLOW   (25,        0xFFF1EAFF, 0xFFE680FF),
    ORANGE   (25,        0xFFDEBCFF, 0xFFB347FF),
    RED      (25,        0xFFBF7AFF, 0xFF6A3CFF);

    private static final long SALT = 0x57A2C0105L; //any number, but changing it gives every saved system another star

    private final int weight;
    public final Color light, picture;

    StarType(int weight, int light, int picture) {
        this.weight = weight;
        this.light = new Color(light);
        this.picture = new Color(picture);
    }

    /** The star of a system. It has its own random numbers, so that the planets stay the same. */
    public static StarType of(long systemSeed) {
        int total = 0;
        for(StarType type : values()) total += type.weight;
        int roll = new Random(systemSeed ^ SALT).nextInt(total);
        for(StarType type : values()) {
            roll -= type.weight;
            if(roll < 0) return type;
        }
        return YELLOW;
    }
}
```

### 3. Palettes and tint

```java
    private static final int VARIANTS = 2; //palette files for each type of planet
    private static final int TINTED = 7; //the colors from here on are midasium, which always looks the same
    private static final float TINT = 0.5f; //0 is no starlight, 1 is all of it

    /** The colors of a planet: one of the palettes for its type, in the light of its star. */
    public static Color[] planetPalette(String type, float random, StarType star) {
        int variant = Math.min((int) (random * VARIANTS), VARIANTS - 1);
        String name = type.replace("planet_", "") + "_" + variant;
        Color[] palette = paletteFromPal(Gdx.files.internal("palette/planet/" + name + ".pal"));
        for(int i = 1; i < TINTED; i++)
            palette[i] = tint(palette[i], star.light);
        return palette;
    }

    /** Takes away what the star doesn't shine, then makes the color as bright as it was, so it's as easy to see. */
    static Color tint(Color color, Color light) {
        float r = color.r * (1 - TINT + TINT * light.r),
                g = color.g * (1 - TINT + TINT * light.g),
                b = color.b * (1 - TINT + TINT * light.b);
        float before = brightness(color.r, color.g, color.b), after = brightness(r, g, b);
        float scale = after == 0 ? 1 : before / after;
        return new Color(r * scale, g * scale, b * scale, color.a); //Color keeps each part between 0 and 1
    }

    private static float brightness(float r, float g, float b) {
        return 0.2126f * r + 0.7152f * g + 0.0722f * b;
    }
```

## Traps

- **Don't add or remove random numbers in `createStarSystem`.** They're drawn in a fixed order, so one extra would change every planet in every saved system. That's why the star has its own random numbers.
- **Saved games will change colour** the first time they're opened. Nothing else about them should change.
- **`land N TYPE` in the `run-game` skill shows the wrong colours.** It forces the type after the palette was chosen. Use `planets` to find a seed that really has the type you want.
- **Small seeds in a row give a pattern of stars** (white, red, orange, yellow, white...). That comes from how Java starts its random numbers. Real games use large random seeds, and don't show it.
- **"Artificial" worlds are called `station` in the code.** If that's renamed to match [LORE.md](../LORE.md), rename the palette files too.

## How to check it

Use the `run-game` skill, with one copy built from `main` and one with the change.

1. **Same planets:** for several seeds, `planets`, `state` and `world` must match in both copies.
2. **Looks:** take screenshots of all seven types that appear in the game, and of all five stars. Seeds 2 (red), 3 (orange), 4 (yellow), 5 (white) and 17 (blue) cover the stars.
3. **Gold:** a midasium block is the same gold on every planet.
4. **Readability:** compare against the picture in #109, on the darkest planets.
5. **Memory:** visit several planets in a row. Palette textures have leaked before (#19).

**What the prototype showed:** on seeds 1 to 3, the planets, gravity, starting place and room layout were identical before and after. Over 100,000 seeds, the stars came up as often as intended.

**What it didn't cover:** bosses, Android, long sessions, and most of the 16 palettes inside the running game. The palette picture above was drawn separately, from the same colours and formula.

## Not part of this plan

- **Shaders.** Worth learning later for effects that change as you play, such as light fading with depth under water, or glowing midasium.
- **Renumbering the planet types**, and new Gaseous art. Those are separate jobs.
- **Matching planet types to stars**, such as no Living worlds around blue stars. It's a good idea, but it would change existing systems.
