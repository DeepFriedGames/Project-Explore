# Project-Explore: Worlds

*How the planets in [LORE.md](LORE.md) should work in the game. Nothing here has been built. Midasium, shops, travel and the ending are in [ECONOMY.md](ECONOMY.md). Art and sound are in [ART_TODO.md](ART_TODO.md).*

## Open questions

- **How does the generator help on Rocky and Barren worlds?** The owner has another idea, for a separate session. See [the gap to fill](ECONOMY.md#the-collectives-three-items).
- **What is Filament's final name?** It's a workshop name, and the owner may look for another play on words.
- **How did anyone leave Earth?** Barren people never discovered midasium, and Earth is a Barren world, but humans did reach the stars. Perhaps it was found after most of Earth was already lost.
- Smaller choices are marked "To choose" below.

## Gravity for each planet type

**Decided by the owner: each type has its own gravity, as in this table.** In the game today it's still picked at random with even odds, and has nothing to do with the type. Fixed gravity gives each world its own feel, and players can learn it.

| World | Gravity | Why, from astronomy |
|---|---|---|
| **0 Terran** | STANDARD | The right size to keep air and oceans without crushing anyone. Humans came from a world like this |
| **1 Rocky** | LIGHT | Small worlds lose their heat and air. Mercury and Mars both have about 38% of Earth's gravity, and very little air |
| **2 Ringed** | HEAVY | Heavier worlds [hold on to thick air better](https://arxiv.org/html/2504.19872v2). A stronger pull also suits a world that tore its own moon apart |
| **3 Barren** | STANDARD | **A hidden clue.** Losing its air and seas barely changes a planet's gravity, so Earth would still feel like Earth |
| **4 Living** | LIGHT | Flesh weighs about a fifth as much as Earth's rock and iron. Even at three times Earth's width, a world of flesh would pull with only about 60% *(calculated)* |
| **5 Artificial** | STANDARD | Gravity here comes from spin, and people chose the speed. They'd choose what feels like home |
| **6 Aquatic** | LIGHT | Water is light too. A planet with Earth's mass that is half water would have about 65% of Earth's gravity *(calculated)* |
| **7 Gaseous** | HEAVY | Gas giants are enormous. Jupiter's pull is [about 2.5 times Earth's](https://www.universetoday.com/articles/gravity-on-other-planets) at its cloud tops. It also makes the final planet harder |

That's three LIGHT, three STANDARD and two HEAVY.

**Where the science is loose**

- **Ringed:** Venus has crushing air with only 91% of Earth's gravity, so thick air doesn't *need* a heavy world. HEAVY is likely, not certain.
- **Aquatic:** this fits a small ocean world. Large ones, around ten times Earth's mass, would be HEAVY.
- **Gaseous:** gas giants vary. Uranus pulls less than Earth does.
- **Exact numbers:** Mars is really 38%, but LIGHT is 60% in the game. The three levels are kept as they are.

**What it does to play**

- **Jumps:** about 3 tiles on HEAVY, 4.5 on STANDARD, and higher on LIGHT.
- **Aquatic:** LIGHT gravity helps make up for the slow movement under water, so the two together shouldn't feel like a punishment.
- **Anti-Gravity Field Generator:** its gravity effect only matters on HEAVY worlds, which are Ringed and Gaseous.
- **Gaseous:** some climbs are 4 tiles, which is too high on HEAVY without the generator. Everyone who gets this far will have bought it, as long as the items are sold in order.

**For builders**

- `TravelScreen.java:129` picks the gravity. Look it up from the planet type instead, but still draw the random number, so the rest of each star system stays the same.
- `Soak.java` copies the random pick, so change it there too, and run `soak-worlds`.
- Saved games will find that some planets' gravity has changed.
- **Give each type its own range of air too,** or a Terran world could be as harsh as a Barren one. It's random today, and sets how fast oxygen runs out. Only thin air is dangerous in the game, and thick air makes oxygen last *longer*, so Ringed's crushing air currently helps the player.

## World by world: notes for builders

- **Terran boss:** rename Bergamot to Gorgebloom.
- **Rocky boss, the Foreman:** the prizes wait in a stockpile room behind the boss, sealed until it's beaten. Not every boss gets a room like this. The owner decides boss by boss, and the Foreman is the only one so far. Today every boss drops its two prizes on the floor where it dies, and the planet layout has no room behind a boss. The generator would need to place one, and never make it the only way to anything else. Check it with `soak-worlds`.
- **Ringed boss, Ocullet:** rename Glibber to Ocullet. The name joins "ocular", for its eye, and "cullet", broken glass that's melted down and used again. Its body is now molten glass, and the owner is open to changing the fight to suit. For example, new bodies could rise from the floor or drip from the ceiling. Today a yellow-green bubbling effect comes from below, but the body itself appears in mid-air and drops. Rising out of a molten pool in the floor would match the lore best.
- **Barren creatures:** no ordinary enemies here, only the lost spirits. They hide from the player's light and attack only when cornered, which is new behaviour.
- **Living worlds breathe:** the drifting fog should slide slowly one way, pause, then slide back. `World.java:141` draws the `fog` texture and moves it by the running time, always in one direction. On Living worlds, pass a value that rises and falls instead, such as a slow sine wave. Later, a gentle push on the player in the same rhythm would make it a wind they can feel. Test that jumps still work before adding it.
- **Living boss, the Cor:** an idea for the fight is that it's armoured while it squeezes and open while it relaxes, so the player learns the beat. When it's beaten, the pulsing veins and the breathing fog both stop, and stay stopped on later visits.
- **Artificial worlds leak:** in rooms with no air, the player's oxygen drains faster. Today the whole planet has one atmosphere value, so this would need one per room.
- **Gaseous field:** every so often the field dips: the lights dim, the storm leans in, and then it recovers. It's only for show unless the owner decides otherwise.
- **Artificial boss, Mousir:** the predator is glimpsed all over the level, but never fights outside its own boss room, so it follows the same rule as the other bosses. The glimpses are only for show. If possible, let them lead the player toward the den.
- **Darkness and light, for Aquatic and Barren:** the game has no lighting yet. Aquatic needs to get darker with depth, with light around the player and glowing creatures. Barren's lost spirits need a player's light to hide from. The simplest way is a "light map": draw the darkness as one dark picture with soft bright circles in it, then lay it over the finished scene. That needs a `FrameBuffer`, but no custom shader. A shader could come later, for losing red first under water. Keep the boss, dangers and midasium readable in the dark, and test the speed on Android.

## Aquatic: the owner's design notes

1. **The whole planet is covered in water, so the player moves very differently.** It's more than a change of gravity.
   - **Decided:** the player doesn't swim. They walk, run and jump, but everything is slowed down, and so are the animations.
   - **Today:** the game has no water movement. `Player.java` subtracts gravity every frame, slows walking with `FRICTION`, and sets how long each animation frame lasts.
   - **To choose:** how much slower walking, rising and falling are, and whether shots, creatures and particles slow down too.
   - **Watch out:** slower jumps can change how high the player reaches, which could seal off rooms. Check with `soak-worlds`.
   - **The Anti-Gravity Field Generator doesn't help here.** It's only for gravity. In Super Metroid, a "Gravity Suit" removes the slowdown under water, so keep the two apart.
2. **An item called the Nautilus lets the player move naturally through water.**
   - The name comes from a sea animal that moves by jet, Captain Nemo's submarine, and the first nuclear submarine.
   - To choose: whether the player swims, or moves like a submarine or a fish.
3. **Bioluminescence everywhere.** Plants and creatures make their own light. This depends on the lighting work above.
4. **The boss is the chain, Filament (workshop name).** A filament is a thin thread, and the glowing wire in a light bulb. The word "lament" is hidden inside it, which could suit the boss's music. It's based on siphonophores, long chains of tiny animals that live as one.
   - The pretty lights the player follows through the level are part of it.
   - **The fight:** every shot that hits removes one creature from the chain, so it gets shorter and dimmer. The chain is its own health bar.
   - To choose: whether a shot in the middle splits it in two, how it attacks (real ones sting), and what the last creature does when it's alone.
   - **Not chosen, but kept as ideas:** a giant anglerfish whose lure looks like a huge pile of midasium, a lonely giant based on the real "52-hertz whale", and something living in a giant whale skeleton.

## Gaseous: the owner's design notes

1. **An item called the Terra Firma lets the player walk on the semi-solid ground.** It glows under their feet. The name is Latin for solid ground.
   - Landing without it is deadly ([the rule](ECONOMY.md#the-collectives-three-items)), so everyone who explores a Gaseous world has it.
   - The glow can be gold, because midasium powers it.
2. **Lightning strikes in the background layer.** Backgrounds are still pictures today, so this needs an animated bolt drawn between the background and the tiles, at random moments. Thunder can follow a second or two later.
   - Fast flashing can trigger seizures in some people. Keep bolts brief and spaced apart, avoid lighting up the whole screen, and add an option to turn flashes off.
   - An idea: a bolt could show where a new lightning tree is about to appear.
3. **The final boss is Galvani, living lightning that animates empty explorer suits.** It's a hive mind, and the suits are its neurons. It's named after Luigi Galvani, the scientist who made dead frogs' legs kick with electricity.
   - **The fight:** a battle against yourself. It may have all the skills the player has, and several lives, in the form of several suits. When one suit falls, the lightning jumps to the next.
   - It could copy the player's own list of upgrades. The fight would then grow with the player, and nobody would face skills they don't have themselves.
   - To choose: how many suits, and whether they fight one at a time or a few together.
   - An idea: if the player died by falling here in an earlier run, one of the suits is theirs. That would be a small record that survives death, but gives no advantage.
   - Metroid Fusion also has an enemy that copies the hero. Ours should stay clearly different: many suits, empty inside, with lightning jumping between them.

## Leading the player

**The owner's plan:** rooms use leading lines and strong contrast to guide the player. Tiles, background textures and world generation all help. Early worlds lead plainly to the key items and the boss. Later worlds can troll the player now and then.

### Every world has its own sign

The lore already contains most of these. A sign should look like part of the world, never like an arrow.

| World | What leads the player | How it can lie, later on |
|---|---|---|
| **Terran** | Roots and vines that grow toward the way on | A vine that belongs to Gorgebloom's kind |
| **Rocky** | Pipes and cables, all running to the Foreman | A lit "exit" lamp over a dead end |
| **Ringed** | Glowing cracks in the ground, and glass flowers that lean one way | Flowers chiming where nothing is there |
| **Barren** | Dry canals, and stone faces that look toward the way on | One face looking the wrong way |
| **Living** | Veins that grow thicker, and pulse harder, near the Cor | A vein that leads to a mouth |
| **Artificial** | Emergency lights along the floor | Mousir herds the player, as the lore says |
| **Aquatic** | Filament's soft lights | The anglerfish's gold lure |
| **Gaseous** | Lightning strikes, and the trees they leave | A bolt that strikes behind the player |

### Rules for contrast

- **Bright means "look here".** Keep the brightest colours for doors, items, dangers and signs. Ordinary walls stay darker and quieter.
- **Keep the way through clear of clutter,** so its shape reads at a glance.
- **Gold still only means midasium.** Signs use the world's highlight colour.
- **Don't rely on colour alone.** Signs also need a shape or movement, for players who can't tell some colours apart.
- **Quick test:** shrink a screenshot, or make it grey. The way on should still stand out.

### Rules for trolling

- **Teach first, then tease.** A sign only lies after it has told the truth many times.
- **Always leave a clue.** The player should be able to say "I should have noticed that".
- **Keep it cheap.** It can cost a little time or oxygen, but never the run. The one deadly joke is the Gaseous landing, which has its own warning.
- **Pay for the laugh.** A false trail can end in a little midasium.
- **At most once per planet** to begin with, and never on the only way to the boss.

### Signs at each stage

| Stage | Worlds | Signs (suggested) |
|---|---|---|
| **Early** | Terran, Living, Artificial | Plain, on the whole route to the key item and then the boss |
| **Mid** | Rocky, Ringed, Barren | Only at forks, and always true |
| **Late** | Aquatic, Gaseous | Only at forks, and now and then one lies |

What makes each stage dangerous is in [ECONOMY.md](ECONOMY.md#early-mid-and-late-worlds).

**A use for the lies on early and mid worlds:** once the player owns the Nautilus, planets they've never visited can troll them too. By then they know the signs well, and it keeps a familiar world fresh when they come back to earn.

### For builders

**Step 1: signs only. The planets stay the same.**

- When a planet is finished (after `connectCutOffRooms` in `WorldLoader`), find the shortest way from the start to the key item, and from there to the boss. Each room on it then knows its way out.
- Draw signs in a new layer of their own, between the background and the tiles. Don't add them as map characters, or they could clash with the door pieces.
- Use a separate random generator for signs, started from the planet's seed. Drawing extra numbers from `world.random` would change every planet.
- Today each planet has one background picture that repeats everywhere and moves with the camera. It can't point at anything, so background signs need pieces that belong to a room.
- Add a debug view that draws the route on the map, and have `soak-worlds` check that every sign on an early planet points the right way.

**Step 2: simpler early planets.** Shorter routes, fewer forks, and the key item before the boss. The generator puts items and the boss in random free places today, so this changes how planets are built. It belongs with the lock-and-key planning in milestone 4 of the roadmap.
