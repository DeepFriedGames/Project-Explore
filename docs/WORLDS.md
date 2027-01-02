# Project-Explore: Worlds

*How the planets in [LORE.md](LORE.md) should work in the game. Only the gravity for each type has been built. Midasium, shops, travel and the ending are in [ECONOMY.md](ECONOMY.md). Art and sound are in [ART_TODO.md](ART_TODO.md).*

## Open questions

- **What is Filament's final name?** It's a workshop name, and the owner may look for another play on words.
- **How did anyone leave Earth?** Barren people never discovered midasium, and Earth is a Barren world, but humans did reach the stars. Perhaps it was found after most of Earth was already lost.
- Smaller choices are marked "To choose" below.

## Gravity for each planet type

**Decided by the owner: each type has its own gravity, as in this table.** It's in the game: `getGravity` in `World.java`. Fixed gravity gives each world its own feel, and players can learn it.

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
- **Anti-Gravity Field Generator:** its gravity effect only matters on HEAVY worlds, which are Ringed and Gaseous. The other mid worlds, Rocky and Barren, are hard because of [their air](#air-for-each-planet-type).
- **Gaseous:** some climbs are 4 tiles, which is too high on HEAVY without the generator. Everyone who gets this far will have bought it, as long as the items are sold in order.

**For builders**

- `TravelScreen` still draws the random number that used to pick the gravity, so the rest of each star system stays the same.
- The code numbers some types differently from this table: 3 is Gaseous and 7 is Barren.
- Saved games will find that some planets' gravity has changed.

## Air for each planet type

*Design, 27 December 2026. It replaces the atmosphere percentage. The categories, the effects and the names are a proposal, except where it says decided.*

**Built (#126):** all five kinds and their labels, the dust storms, the pressure, the oxygen drain and the Bell Jar's protection. **Not built:** the slow movement in LIQUID, which belongs to the Aquatic work. Until then the game only says "The whole world is water".

**Decided by the owner:** air comes in categories, like gravity. Each has one effect of its own. Early worlds have STANDARD air, which does nothing special. Nothing drains there: the air can be breathed, so only hits cost oxygen ([#193](https://github.com/DeepFriedGames/Project-Explore/issues/193)). Elsewhere, both the air and the armor decide how fast it drains.

| Air | Worlds | What it does | Real density, kg per m³ |
|---|---|---|---|
| **NONE** | 1 Rocky | **Fastest drain.** With nothing outside, oxygen is sucked out of the suit | Close to 0, like the Moon |
| **THIN** | 3 Barren | **Dust storms.** Every so often, dust hides most of the view for a while | About 0.02, like Mars |
| **STANDARD** | 0 Terran, 4 Living, 5 Artificial | Nothing. The air can be breathed, so only hits cost oxygen. The world to learn on | 1.2, like Earth |
| **CRUSHING** | 2 Ringed, 7 Gaseous | **Pressure.** Armor slowly gives way, one point at a time. Armor refills bring it back | About 65, like Venus |
| **LIQUID** | 6 Aquatic | **Slow movement.** The owner's rule for [walking under water](#aquatic-the-owners-design-notes) | About 1,000, water |

**Why these five:** they're steps on one real scale. Mars, Venus and Earth sit about 50 times apart: Earth's air is roughly 60 times denser than Mars's, and Venus's is roughly 50 times denser than Earth's. Water is about 15 times denser again. So the player crosses the whole range that real worlds have.

**The science behind each effect**

- **NONE:** a suit holds its air at [about 4.3 psi](https://nasa.gov/wp-content/uploads/2023/03/gernhardt-eva-ops-chp-5.4-2013.pdf). With nothing outside to push back, any hole lets it out. Real suits carry spare oxygen to feed a small leak for at least 30 minutes.
- **THIN:** there's just enough air on Mars to lift dust, and too little to breathe. In 2018 a storm there [blotted out the sunlight](https://www.jpl.nasa.gov/news/opportunity-hunkers-down-during-dust-storm/) that kept the Opportunity rover running. With no air at all, dust drops straight back down.
- **CRUSHING:** Venus's air presses with [92 times Earth's pressure](https://nssdc.gsfc.nasa.gov/planetary/factsheet/venusfact.html). The Venera 13 lander was built to last [32 minutes there, and was still working after 127](https://en.wikipedia.org/wiki/Venera_13).

**Where the science is loose:** Mars's air is so thin that a torn suit would leak there almost as fast as on the Moon. THIN drains more slowly so that each kind of air stays easy to recognise. The Mars density is given as 0.016 to 0.020, depending on the source.

**Oxygen and armor** ([#193](https://github.com/DeepFriedGames/Project-Explore/issues/193))

- **The air drains oxygen all the time**, one unit every so many seconds: NONE and LIQUID 0.6, THIN and CRUSHING 1.5. STANDARD never does.
- **Every hit is a suit leak.** What it costs leaks out at one unit every 30 milliseconds. New hits add to what's still leaking, and the air's drain carries on at the same time. A thin jet shows it, one pixel for each unit, out of a hole at the shoulder, up at 45 degrees and away from what hit.
- **Armor lowers both.** Armor ÷ (armor + 3) of the oxygen is saved: half of it with 3 points, never quite all. A plate on the screen is two points. Gnats ignore armor.
- **Hits also take armor,** a fixed amount for each creature, after the armor has done its work.
- With no armor, a full tank of 99 lasts about two and a half minutes in CRUSHING air, and one minute in NONE. With two plates, it's nearly six minutes, and over two.

**What the Collective's items change**

- **Bell Jar (workshopping):** no drain where there is no air, no dust in the way, and no pressure, on any world except Aquatic. See [ECONOMY.md](ECONOMY.md#the-collectives-four-items).
- **Nautilus:** undoes the slow movement in LIQUID. The Bell Jar doesn't help there.
- **Anti-Gravity Field Generator:** only gravity, never air.
- **Nothing they sell stops oxygen from running out** where it does. Only armor slows it down.

**Starting numbers, to tune by playing** (the air is in `Atmosphere.java`, what each creature does is in `Damage.java`, and what armor saves is in `Armor.java`; the words are in `text.properties`)

| Number | Start with |
|---|---|
| Leak from a hit | 1 oxygen every 30 milliseconds |
| Dust storm | The last 12 seconds of every 60 on the planet, so the first comes after 48. It takes 2 seconds to fade in and 2 to fade out. It's clear within 2 tiles of the player and thickest from 5.5 |
| Pressure | 1 point of armor every 30 seconds. The time only counts while the player has armor |

The game says "PRESSURE! ARMOR -1" the first time on each visit. The death screen names what made the last hit, not the leak.

**For builders**

- `World.getAtmosphere()` looks the air up from the planet type, so it can never disagree with the planet. `Air.java` does the rest, counted in game steps, and starts afresh on every landing.
- `TravelScreen.createStarSystem` still draws the random numbers that made the percentage, or every star system would change.
- Fog strength, from 0 to 1: NONE 0, THIN 0.08, STANDARD 0.25 (what 100% used to be), CRUSHING 0.45, LIQUID 0.25.
- **Artificial worlds leak in places** (lore): later, single rooms can count as NONE. That needs no new rule.
- Only STANDARD and CRUSHING can be met until more planet types are added.
- Barren has no tiles or background of its own yet, so a forced Barren planet looks wrong apart from its storms.

## World by world: notes for builders

- **Terran boss:** rename Bergamot to Gorgebloom.
- **Rocky boss, the Foreman:** the prizes wait in a stockpile room behind the boss, sealed until it's beaten. Not every boss gets a room like this. The owner decides boss by boss, and the Foreman is the only one so far. Today every boss drops its two prizes on the floor where it dies, and the planet layout has no room behind a boss. The generator would need to place one, and never make it the only way to anything else. Check it with `soak-worlds`.
- **Ringed boss, Ocullet:** rename Glibber to Ocullet. The name joins "ocular", for its eye, and "cullet", broken glass that's melted down and used again. Its body is now molten glass, and the owner is open to changing the fight to suit. For example, new bodies could rise from the floor or drip from the ceiling. Today a yellow-green bubbling effect comes from below, but the body itself appears in mid-air and drops. Rising out of a molten pool in the floor would match the lore best.
- **Barren dust storms:** the storm hides the view, so the spirits should stay fair in it: a sound or a glow should give them away.
- **Barren creatures:** no ordinary enemies here, only the lost spirits. They hide from the player's light and attack only when cornered, which is new behaviour.
- **Living worlds breathe:** the drifting fog should slide slowly one way, pause, then slide back. `World.java:141` draws the `fog` texture and moves it by the running time, always in one direction. On Living worlds, pass a value that rises and falls instead, such as a slow sine wave. Later, a gentle push on the player in the same rhythm would make it a wind they can feel. Test that jumps still work before adding it.
- **Living boss, the Cor:** an idea for the fight is that it's armoured while it squeezes and open while it relaxes, so the player learns the beat. When it's beaten, the pulsing veins and the breathing fog both stop, and stay stopped on later visits.
- **Artificial worlds leak:** in rooms with no air, oxygen runs out all the time. That's [NONE air](#air-for-each-planet-type) in single rooms. A hit tears the suit there as it does everywhere. Today the whole planet has one kind of air, so this would need one per room.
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
   - Landing without it is deadly ([the rule](ECONOMY.md#the-collectives-four-items)), so everyone who explores a Gaseous world has it.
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

## Dead ends

A way that leads nowhere should be short and pay (#153). `Branches.java` sees to that before any room is chosen, on the plan of the planet:

1. It cuts off every room that isn't on some way from the start to the boss. If too few rooms are left, another plan is drawn.
2. It adds one branch for each upgrade, and more until there are 3 (`COUNT`). Each is 2 or 3 rooms long (`LONGEST`), and the upgrade's room, or a hall, is at its end. So upgrades aren't on the way to the boss.
3. A branch without an upgrade that a new player can carry out gets 8 gold blocks (`Economy.BRANCH_BLOCKS`) instead. `Climbs.addGold` puts them at its end, or in the room before that if there's no space. They count towards the planet's usual gold.

## Leading the player

**The owner's plan:** rooms use leading lines and strong contrast to guide the player. Tiles, background textures and world generation all help. Early worlds lead plainly to the key items and the boss. Later worlds can troll the player now and then.

### Every world has its own sign

The lore already contains most of these. A sign should look like part of the world, never like an arrow.

| World | What leads the player | How it can lie, later on |
|---|---|---|
| **Terran** | Brown roots with round green leaves, that grow toward the way on | A vine that belongs to Gorgebloom's kind |
| **Rocky** | Pipes and cables, all running to the Foreman | A lit "exit" lamp over a dead end |
| **Ringed** | Glowing cracks along the floors and walls, and glass flowers that lean one way | Flowers chiming where nothing is there |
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
- **Only on late worlds.** There the signs don't promise anything, not even on the way to the boss (#138).

### Signs at each stage

**Decided by the owner (#138):** signs *hint at* the path, instead of *being* the path.

| Stage | Worlds | Signs |
|---|---|---|
| **Early** | Terran, Living, Artificial | They wind and weave about the way, with side shoots a few tiles long, and gaps now and then of up to 8 tiles. They can always be followed to the goal |
| **Mid** | Rocky, Ringed, Barren | Larger gaps, and they stray further from the way. Still always true |
| **Late** | Aquatic, Gaseous | Like mid worlds, but they may lead nowhere good |

The stage depends only on the type of planet, not on how far the player has come.

What makes each stage dangerous is in [ECONOMY.md](ECONOMY.md#early-mid-and-late-worlds).

**A use for the lies on early and mid worlds:** once the player owns the Nautilus, planets they've never visited can troll them too. By then they know the signs well, and it keeps a familiar world fresh when they come back to earn.

### For builders

**Step 1: signs only. The planets stay the same.** *Built for Terran and Ringed worlds (#125, #138), with art to be redrawn.*

- When a planet is finished (after `connectCutOffRooms` in `WorldLoader`), find the shortest way from the start to the key item, and from there to the boss. Each room on it then knows its way out.
- Draw signs in a new layer of their own, between the background and the tiles. Don't add them as map characters, or they could clash with the door pieces.
- Use a separate random generator for signs, started from the planet's seed. Drawing extra numbers from `world.random` would change every planet.
- Today each planet has one background picture that repeats everywhere and moves with the camera. It can't point at anything, so background signs need pieces that belong to a room.
- Add a debug view that draws the route on the map, and have `soak-worlds` check that every sign on an early planet points the right way.

**How step 1 works now:**

- `Signs` plans the way once, when the planet has its doors and switches: first to the key item, then to the boss, with the switch of each locked door on the way. If a goal can't be reached at all, there are no signs to it.
- **The signs never change after that:** not when a switch is shot, a door opens or a goal is reached, nor on a later visit. The whole trail shows from the start. It counts on a player without upgrades, so anybody can follow it. Artificial worlds may become an exception once they have Mousir, who herds the player.
- `TrailPlanter` draws a line through each room that keeps near the player's way but winds: random hills and valleys cost it extra, and for 5 to 9 tiles at a time it has to keep off the way itself. Then it leaves out the gaps. The line is always shown where a leg starts and ends, and around a room with a choice. The numbers for each stage are in `SignStyle`.
- Where two legs share a stretch, they share the line, so the way back from a switch has no second one.
- **Late worlds:** each goal has an even chance of being swapped for some other place on the planet. No late world can be landed on yet, and they still need their pictures.
- **Terran's roots** grow along walls and floors where they can, and otherwise across the wall behind the room. Their leaves are round and lean the way they lead, so nobody takes them for thorns. A tip in a straight stretch is a rolled-up fern: open, green, and unlike any pick-up.
- On Ringed worlds, every room with more than one way on has a sign. The rest have them here and there.
- **Ringed's cracks** never hang in the air. They run along floors, walls and the undersides of ledges, up to three tiles from the line, and change sides now and then. In a room with a choice that's nearly empty, they can be further off. Each one is brightest at the end that leads on, where it flows into a round drop of glass. Where the way crosses open space, glass flowers on the nearest ledges lean to the side of the way out.
- **To redraw the pieces,** paint over `android/assets/atlas/Signs.png`. Each planet type has a row, as in `Environment.png`: type 0 (Terran) is the top row, type 2 (Ringed) is the third. The columns are straight, corner, fork, end, flower, and the flower's second picture. Terran has no flowers, so its fifth column is the thin start of a root after a gap. Each piece is 16 by 16 pixels with a gap of 2, and uses the colours of `palette/environment.pal`. Draw them growing to the **right**, joining the next piece in the middle of the left and right edges; the corner turns **up**. Ringed has no corner, and its cracks lie along the **bottom** edge, on something solid, with a black line below so they stand out from ground of the same colour. The game turns and mirrors them all.
- **To give another type its signs,** draw its row, list the pieces in `Signs.atlas`, and add the type to `SignStyle`.
- **To see the route,** use a test build: pause, open Cheats, switch on "Show route".

**Step 2: simpler early planets.** Shorter routes, fewer forks, and the key item before the boss. The generator puts items and the boss in random free places today, so this changes how planets are built. It belongs with the lock-and-key planning ([#220](https://github.com/DeepFriedGames/Project-Explore/issues/220)).
