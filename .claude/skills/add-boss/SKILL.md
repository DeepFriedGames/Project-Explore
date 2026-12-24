---
name: add-boss
description: How to design, build, fix and check a boss fight in Project-Explore, with a tested starter boss to copy and a checker for the mistakes that have already crashed this game. Use this whenever you add, change, debug or review a boss or its room, music, art, rewards or saved defeat, touch Boss.java, Bergamot.java or Glibber.java, or are asked for "something big to fight" or an ending for a planet type - even for a small tweak, because most boss mistakes here only crash at the moment the player wins.
---

# Add or change a boss

There are two bosses today: Bergamot (planet type 0) and Glibber (type 2). A boss passes through many files, and most mistakes stay hidden until the player wins. This skill gives you a boss that already works, a checker, and a way to see the whole fight.

```bash
C=.claude/skills/add-boss/scripts/check_boss.py
python3 $C              # every boss, about a second; run it first
python3 $C MyBoss       # only yours and the shared code
python3 $C --art        # pictures you could use, with sizes
```

## 1. Repair the shared code first

Every boss uses `Boss.java`. If the checker prints an `ERROR Boss.java` line, **winning any boss fight crashes the game**, so a new boss can't work until that's fixed (#1):

- `new Entity("explosion", ...)`: no such picture. Use `getName()`, the boss's own.
- `new Item("armor_up")` and `"oxygen_tank"`: need `item_` in front.
- `new PooledItem(Item.GENERIC_ITEMS...)`: needs `"item_" +` in front.
- The oxygen tank is placed at `getRight()`, which can be inside a wall. Use `getRight() - 18`, the width of an item.
- `fadeIn(3)` comes before `setMusic(...)`, which cancels it and leaves the planet silent. Swap them.
- The dying boss is drawn at its original picture size. Pass `getWidth(), getHeight()` to `batch.draw`, or a scaled-up boss shrinks.

If you're committing, make this its own commit, separate from the new boss. If the user asked only for a new boss, tell them why you had to touch this.

## 2. Agree the idea before the code

A boss is a test of what the player has learned, so start with the lesson:

- **What skill does it test?** Name something the player has been doing on this planet type.
- **What is the warning before each attack?** Something visible, long enough to react to.
- **When is it safe to hit back?**
- **What changes at half health?** The same idea, harder, rather than a new game.
- **How does the player know they've won, and what do they get?**

Write these as five short lines for the user. How a fight should feel is their decision, so show them the idea early. If they aren't available, pick the simplest version and say what you chose.

The player may arrive with no upgrades and on high gravity (#24), so make the fight winnable with the basic shot and a jump of about 2 tiles.

## 3. Build it

Copy `assets/StarterBoss.java` to `core/src/com/shdwfghtr/entity/` and rename it. Copy `assets/boss-room.txt` to `android/assets/map/bossN.txt`. The starter is written for `main`, and it's a complete fight: it shuts the door, follows the player from above, shakes as a warning, drops, then rests on the floor where it can be shot. It speeds up at half health. Dodging needs only walking, so it's fair at any gravity. Beaten with the basic gun, it takes 15 shots.

It borrows the Dropper enemy at three times its size. Scaling up a normal enemy is a quick way to get a boss when there's no new art, and players already know how it behaves.

| Step | Where | Watch out for |
|---|---|---|
| Behaviour | Your new class | One `State` at a time. Add a state rather than another true/false flag |
| Pictures | `atlas/Entity.atlas`, `Entity.png` | The name must exist, and the picture must not be blank. `atlas/Charger-Sheet.png` has an unused four-picture creature, which you could copy into empty space in `Entity.png` |
| Room | `map/bossN.txt`, N = planet type | One `$`, door on the left. Keep the floor level with the bottom of the door, because a player at 250% gravity can jump only 1.7 tiles. The camera shows about 19 by 11 tiles, so keep the fight low. Use the `room-format` skill |
| Spawn | At `'$'` in `createEntities`: `World.java`, or `WorldLoader.java` on `refactor` | Check the planet type, and skip it if already defeated |
| Music | Load it in `Asset.java` | Using a file that wasn't loaded crashes. Reusing Bergamot's is fine for now; say so |
| Effects | `particle/NAME.p` | The name must match the file exactly: `glibber`, not `boss_glibber` (#2) |

The spawn line:

```java
else if(index == 1 && !StarterBoss.isDefeated(this))
    addEntity(new StarterBoss(this, worldX - 8, worldY));
```

**Traps to avoid.** The starter handles all of these, except quitting mid-fight, which also needs a change in `createEntities`:

- **Don't declare a `door` field.** `Boss` has one. A second hides it, and winning crashes. This is Bergamot's bug (#1).
- **Don't start until a door is loaded and the player is inside.** Otherwise the game crashes, or locks the player out.
- **Save the defeat under the planet's name**, not with `getSaveString`, which includes the position, and bosses move (#25).
- **Quitting mid-fight leaves the door locked**, because the lock is saved. If the door has a switch, the player can press it again. Some doors never get one, so in `createEntities`, call `door.setLocked(false)` for any door left without a switch. The starter also saves a "fighting" note and tries to unlock the door, but that only works once the boss is loaded, which may not happen while the player is outside. Don't rely on it alone.
- **Leave the rewards within reach.** They appear where the boss dies. The starter crashes to the floor first.
- **`Enemy.draw` turns the picture to face the direction of travel**, so a boss that moves up or down lies on its side. Write your own `draw`, as the starter does.
- **Remove your timers and helpers in `destroy()`**, or they carry on after the fight.

On `refactor`, `Asset.get...` calls become `GdxGame.audioService`, `particleService` and `uiService`, and timers come from `TimeService`. Port from that branch's `Glibber.java`. `audioService.setMusic("Name", loop)` adds `audio/` and `.ogg` itself. Landing on types 0 and 2 crashes there today (#3).

## 4. See the whole fight

```bash
G=.claude/skills/run-game/scripts/game.sh
$G build --name boss --extra .claude/skills/add-boss/scripts && $G start --name boss --seed 1
$G send --name boss "land 0 1" "goto boss" "run Fight 40" "wait 100" "shot /absolute/path/fight.png"
$G send --name boss --timeout 50 "wait 1500" entities doors "shot /absolute/path/won.png"
$G stop --name boss
$G start --name boss                    # same saved game: the boss should be gone
$G send --name boss "land 0 1" "goto boss" "wait 60" entities
$G stop --name boss
```

The second number in `land 0 1` is the planet type. `run Fight` plays with real key presses and no cheats, and reports how long it took and how much oxygen it cost. It reacts to the starter's states, so if you change those, use a copy with its two marked lines changed. `goto` places the player just inside, so also walk in through the real door once. `god` and `kill-boss` are there for a quick look at the ending. It's done when all of these are true:

- [ ] The checker shows no error for your boss or for `Boss.java`
- [ ] You **looked** at the screenshots and can see the boss. `entities` lists invisible ones too
- [ ] The door shuts at the start and opens after winning
- [ ] Winning doesn't crash, and you walked the player into both rewards. Appearing in `entities` isn't enough
- [ ] It's gone after a restart
- [ ] `run Fight` beats it without `god` or `kill-boss`
- [ ] The `soak-worlds` skill shows no new problems. `walled_in_boss` goes up when a planet type gets its first boss room: those planets were already sealed, and the missing room hid it. To be sure, compare with a copy of `boss2.txt` in its place

A script winning shows that the fight works, not that it's fun. Ask a person to play it, and to say how many tries it took and what killed them.

## Known problems with today's bosses

- **Glibber's eye is a blank picture**, so its weak point is invisible. It needs new art.
- **One of Bergamot's four body pictures is blank**, so it blinks out during its animation.
- **Neither notes a fight in progress**, so quitting halfway can leave the door locked.
- Glibber plays Bergamot's music.

## Why it works this way

- [Boss Battle Design and Structure](https://www.gamedeveloper.com/design/boss-battle-design-and-structure) by Mike Stout, a designer who worked on *Ratchet & Clank* and *Resistance*: treats a boss as both a test of mastery and a small story, moving through build-up, introduction, rising difficulty, a turning point and a clear victory. Section 2 is a short version for a small game.
- [State](https://gameprogrammingpatterns.com/state.html), from *Game Programming Patterns* by Robert Nystrom: shows how a pile of true/false flags breeds bugs, and how a single list of states prevents them. The starter boss uses his simple "enum and switch" form.
