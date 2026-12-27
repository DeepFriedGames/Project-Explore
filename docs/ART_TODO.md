# Project-Explore: Art To-Do List

*Started 26 December 2026. A running list, filled in as each world in [LORE.md](LORE.md) is written. Nothing here has been drawn yet.*

## Rules for new art

- Tiles are 16 by 16 pixels, in `android/assets/atlas/Environment.png`. Each planet type has one row. Backgrounds are in `BG.png`.
- **Use only the nine colours in `palette/environment.pal`.** The game swaps them for each planet's own colours. Any other colour stays the same on every planet.
- Gold means midasium, and nothing else. The one exception is the anglerfish on Aquatic worlds, whose lure is meant to fool the player.
- Hint at the dark side of the story. Never spell it out.
- Draw everything from scratch. Take ideas from other games, never pictures.

## By world

| World | What's there now | To do |
|---|---|---|
| **0 Terran** | Roots, vines, moss and mushrooms match the lore well | Show midasium tangled in roots, instead of in plain dirt |
| **1 Rocky** | Pipes, gears, cracked metal and rusty cables tell the mining story well | Turn the strands hanging from the background pipes into icicles. Add frost to a few tiles. Add cracks in the background with stars showing through. Design the boss, the Foreman: a mining control unit. Keep it clearly a machine, not a brain in a tank like Mother Brain in Metroid. Design the stockpile room behind it: neat stacks of ore and midasium |
| **2 Ringed** | Glass bubbles match the lore | Show the ring as a bright arch in a hazy orange sky, with burning pieces falling. Add glass flowers. Make Ocullet's body look like molten glass, with new artwork if needed. *Tiles not reviewed yet* |
| **3 Barren** | Takes over the brick ruins and carved faces from Gaseous | Inspired by the old stories of a lost civilization on Mars. Add dry canals, white salt plains and a pale, dusty sky. The canals could be in the background, or be hallways the player walks through. Add petrified trees, based on Terran's trees but so broken and worn that they're hardly recognizable. Most players should take them for rocks at first. Design the lost spirits: pale, nearly blind figures that stand upright. Design the boss, the Visage: a ghostly figure that looks like the giant carved face behind it. The stone never comes alive. Keep it unlike Phantoon, the one-eyed ghost head in Super Metroid: give it the carving's calm, human face, with two eyes. Design the Collective's emblem, and a worn, early version of it stamped on the walls of the oldest mines. *Tiles not reviewed yet* |
| **4 Living** | Teeth, flesh and bone | Add rippling cilia, finger-like villi on the walls, and pulsing veins. Hair only near the surface. **Tint this world violet, not red,** because its blood carries oxidized midasium. Only pure midasium, where it can be harvested, shines gold. Redraw the midasium tile with the gold set in violet flesh. Today it sits in pale bone, where it stands out less. The bone piles may belong in a different tile set, possibly Barren or the predator's den on Artificial worlds. The owner will revisit this. Design creatures that remind players of red blood cells, white blood cells and antibodies, without being exact copies of them. Design the boss, the Cor (Latin for heart, and it sounds like "core"): it must not look like a human heart. Heavily imply it instead, with the steady beat and with every vein in the room leading into it. The game never calls it a heart. The deeper the player goes, the more it should look like the inside of a body. *Tiles not reviewed yet* |
| **5 Artificial** | Metal panels and machines | Needs a background. Add runaway crops spilling through the halls, old grow lights, and mold on the metal. Design creatures descended from pets, lab animals, rats and cockroaches. Design the boss, Mousir (a "mouser" is a ship's cat, and the ending is a nod to the space station Mir): a huge predator descended from the ship's cats, its den in the old cold storage with gnawed bones and a tiny old collar whose tag looks like it says "MIR", with the other letters of "MOUSIR" faintly scratched in between (it could be around the predator's wrist instead), and the glimpses of it: eyes in a vent and a passing shadow |
| **6 Aquatic** | Starfish, shells and coral | Needs a background. Add floating seaweed mats and glowing coral, each kind in its own color. Bioluminescence is the look of this world, for plants and creatures alike. Design an anglerfish-like hunter whose lure is the exact gold of midasium. Design giant isopods from photos of the real animal, a deep-sea relative of the pill bug, and not from Super Metroid's version. Design the boss, Filament: a long, glowing chain of tiny creatures, drawn as separate links |
| **7 Gaseous** | Nothing, once Barren takes its tiles | Needs a full set of tiles and a background. The background is the storm beyond the field, in cream, rust and tan (not gold), with lightning. The ground is frozen storm: gas squeezed semi-solid, in bands like Jupiter's. Add trees of petrified lightning that flicker inside, in blue-white, not gold. Design Carl Sagan's three creatures: giant floaters for the background, gliding hunters that attack, and tiny sinkers that fall like snow. Draw them from his description, not from pictures in his books or shows. Design the final boss: empty explorer suits moved by living lightning |

## For sound

- **Rocky:** softer footsteps and sparse music, because the thin air barely carries sound.
- **Ringed:** glass flowers chime softly when the player or a creature brushes past, so creatures can be heard before they're seen.
- **Artificial:** work the hum of the old vents into the music. An idea to go with it: the hum fades out in rooms with no air, which warns the player.

## For builders

- **Rocky:** the lore says there's almost no air, but the game picks every planet's atmosphere at random, so a Rocky world can have thick air today.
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
   - **The Gravity Suit doesn't help here.** It's only for gravity. In Super Metroid, a suit with the same name removes the slowdown under water, so keep the two apart.
2. **An item called the Nautilus lets the player move naturally through water.** It's bought from the Collective with midasium (see "Buying upgrades" below).
   - The name comes from a sea animal that moves by jet, Captain Nemo's submarine, and the first nuclear submarine.
   - To choose: whether the player swims, or moves like a submarine or a fish.
3. **Bioluminescence everywhere.** Plants and creatures make their own light. This depends on the lighting work above.
4. **The boss is the chain, Filament (workshop name).** A filament is a thin thread, and the glowing wire in a light bulb. The word "lament" is hidden inside it, which could suit the boss's music. It's based on siphonophores, long chains of tiny animals that live as one.
   - The pretty lights the player follows through the level are part of it.
   - **The fight:** every shot that hits removes one creature from the chain, so it gets shorter and dimmer. The chain is its own health bar.
   - To choose: whether a shot in the middle splits it in two, how it attacks (real ones sting), and what the last creature does when it's alone.
   - **Not chosen, but kept as ideas:** a giant anglerfish whose lure looks like a huge pile of midasium, a lonely giant based on the real "52-hertz whale", and something living in a giant whale skeleton.

## Gaseous: the owner's design notes

1. **An item called the Terra Firma lets the player walk on the semi-solid ground.** It glows under their feet. The name is Latin for solid ground. It's also bought from the Collective with midasium.
   - Landing without it is deadly (see "Buying upgrades" below), so everyone who explores a Gaseous world has it.
   - The glow can be gold, because midasium powers it.
2. **Lightning strikes in the background layer.** Backgrounds are still pictures today, so this needs an animated bolt drawn between the background and the tiles, at random moments. Thunder can follow a second or two later.
   - Fast flashing can trigger seizures in some people. Keep bolts brief and spaced apart, avoid lighting up the whole screen, and add an option to turn flashes off.
   - An idea: a bolt could show where a new lightning tree is about to appear.
3. **The final boss is living lightning that animates empty explorer suits.** It's a hive mind, and the suits are its neurons.
   - **The fight:** a battle against yourself. It may have all the skills the player has, and several lives, in the form of several suits. When one suit falls, the lightning jumps to the next.
   - It could copy the player's own list of upgrades. The fight would then grow with the player, and nobody would face skills they don't have themselves.
   - To choose: how many suits, and whether they fight one at a time or a few together.
   - An idea: if the player died by falling here in an earlier run, one of the suits is theirs. That would be a small record that survives death, but gives no advantage.
   - Metroid Fusion also has an enemy that copies the hero. Ours should stay clearly different: many suits, empty inside, with lightning jumping between them.

## Buying upgrades

The Collective sells the Nautilus and the Terra Firma for midasium. This fits LORE.md, where the Collective trades technology for resources.

- **Today:** the game has no money and no shop. Midasium is only seen in tiles and effects, and isn't counted.
- **Needed:** midasium the player can collect, a running total that is saved, prices, and a place to buy.
- **Decided: death means starting from scratch.** This is a permadeath roguelike, not a "roguelite", so midasium and bought upgrades are lost too. One good run must be able to earn enough to buy both.
- **Decided: "We did warn you".** Landing on a Gaseous world without the Terra Firma shows a clear warning that the player will die. If they land anyway, they fall forever, and permadeath counts. It's meant as a dark joke, so the warning must be impossible to miss, and must ask the player to confirm.
- **Decided: Aquatic worlds aren't deadly.** Without the Nautilus, the player is only slowed down.
- **Decided: Gaseous is something like the final planet.**
- **To choose:** where the shop is, the prices, and what happens after the final planet.

## Names to revisit

- **Gravity Suit:** the owner is thinking of calling it the Anti-Gravity Suit.
- **The final boss:** Galvani, or a wordplay on it, after the scientist who made dead frogs' legs kick with electricity. Ideas: Galvanima, Galvanitas, Galvanity.
- **Filament:** used for now. The owner may look for another play on words.
