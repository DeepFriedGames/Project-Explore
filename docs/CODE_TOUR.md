# A tour of the code

What happens from landing on a planet to leaving it, which class does what, and where the numbers are. All paths start at `core/src/com/shdwfghtr/`.

## Five ideas that explain most of it

1. **Everything moves in steps of 1/60 second.** `GdxGame.play()` works out how many steps are due and calls `GameScreen.step()` for each. Drawing is separate, and never changes the game.
2. **A planet is made from its seed.** The same number always makes the same planet, so planets aren't saved, only what the player changed on them. Drawing one more random number while a planet is made changes the rest of that planet.
3. **A planet is a grid of rooms, and a room is a text file.** In the code a room is a `Sector`: 17 by 14 tiles, each one character. The files are in `android/assets/map/`.
4. **Everything that isn't a tile is an `Entity`:** the player, creatures, items, doors, shots and gold.
5. **Two things can be reached from everywhere:** `World.CURRENT` (the planet) and `Player.CURRENT`.

## From landing to leaving

### 1. The star map: `screens/TravelScreen`

- `createStarSystem()` makes 3 to 6 planets from the star system's seed. At this point each has only a seed, a size, a type and colors. Its rooms and items don't exist yet.
- Choosing **Travel** starts that planet's `WorldLoader` in the background.

### 2. The planet is made: `explore/WorldLoader.run()`

In this order:

1. `generateCharacterMap()` draws the plan, with one character per room: shafts, halls, the start (`S`), one key item, 1 to 3 smaller upgrades and the boss (`$`).
2. `generateSectorName()` picks a room file for each place on the plan.
3. `generateSectors()` adds the doors. `connectCutOffRooms()` and `openWayToBoss()` repair what can't be reached.
4. `Climbs` adds ledges where a jump is too high, finds places for switches, and adds gold blocks.

### 3. Landing: `screens/GameScreen.show()`

- `World.createEntities()` reads every tile. A letter becomes an item or a creature, `$` the boss, `@` gold, and `D` a door. Things already taken are left out.
- `Signs.plan()` works out the way to the key item and the boss, for the plants or cracks that lead there.
- The player is loaded from the save, and the HUD, the pause page and the controls are set up.

### 4. Playing: `GameScreen.step()`, 60 times a second

| Order | What happens | Where |
|---|---|---|
| 1 | Timers run out, such as a door closing or a block coming back | `asset/TimeService` |
| 2 | Oxygen drains, and the planet's air does what it does | `explore/Air` |
| 3 | The camera follows | `explore/GameCamera` |
| 4 | Every entity near the camera moves, then `collideWith()` is called for those that touch | `World.update()` |
| 5 | If the oxygen is gone, the run ends and the save is erased | `screens/GameOverScreen.endRun()` |

Buttons arrive through `input/InputHandler`, with one subclass each for keyboard, gamepad and touch. It sets what the player wants to do, and `Player.update()` does it.

### 5. What the player finds

- **A key item or upgrade:** `Player.addToInventory()` saves it in `asset/InventoryService`. Its effect is wherever the code asks `itemActive("double_jump")`, mostly in `Player`.
- **Midasium:** `entity/Midasium` is the kind that lies in a place, and `entity/LooseMidasium` the kind that drops. Both add to the total in `asset/DataService`.
- **The boss:** `entity/Boss` has what all bosses share. `Bergamot` is Gorgebloom, and `Glibber` is Ocullet.

### 6. Leaving: `ui/LeavePlanetDialog`

- **Back** saves the player and asks. **Yes** goes to a new `TravelScreen`.
- `GameScreen.dispose()` writes the save and throws the planet away. Landing again makes it anew from the seed, and leaves out what was taken.

## Where the numbers are

| To change | Open | Look for |
|---|---|---|
| Midasium, prices, how much retiring costs | `explore/Economy` | All of it |
| Running and jumping | `entity/Player`, at the top | `JUMP_SPEED`, `WALK_ACCEL`, `COYOTE_STEPS` |
| Gravity | `explore/World`, at the top | `GRAVITY`, `HEAVY_GRAVITY`, `LIGHT_GRAVITY` |
| Oxygen, and what each kind of air does | `explore/Atmosphere` | `DRAIN_STEPS`, `STORM_EVERY` |
| The size of planets | `explore/World`, at the top | `AVG_AREA`, `DENSITY`, `MIN_WIDTH` |
| Which planet types appear | `explore/World` | `TYPES` |
| Which items a planet gets | `explore/WorldLoader.generateCharacterMap()` | `main_items`, `num_main_items`, `opt_items` |
| A creature | Its own class, such as `entity/Hopper` | `health`, `power` (the damage it does), `speed` |
| What a beaten creature drops | `entity/Enemy.dropItem()` | The four `prob` lines |
| A boss | `entity/Bergamot` with `entity/Thorn`, or `entity/Glibber` | `HEALTH`, `WARN_STEPS`, `BODY_HEALTH` |
| What the player reads | `explore/Messages`, `RunText`, `LoreNames` | All of them |

**Two to be careful with:**

- **Jumping and gravity:** `explore/JumpMap` has its own copy of the jump numbers. It decides whether a planet can be climbed, so change both together.
- **Planet size and items:** these change every planet, including ones players have already visited.

## If you only read three files

1. `GameScreen.step()`: one step of the game, on one page.
2. `World.createEntities()`: how letters become things.
3. `Economy`: short, and all numbers.
