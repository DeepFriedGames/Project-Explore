# Project-Explore: Art To-Do List

*Started 26 December 2026. A running list, filled in as each world in [LORE.md](LORE.md) is written. Nothing here has been drawn yet. For how things should work, see [WORLDS.md](WORLDS.md) and [ECONOMY.md](ECONOMY.md).*

## Rules for new art

- Tiles are 16 by 16 pixels, in `android/assets/atlas/Environment.png`. Each planet type has one row, which is one design: extend it, and [never split it](ROOMS.md#tiles). Backgrounds are in `BG.png`.
- **Use only the nine colours in `palette/environment.pal`.** The game swaps the first seven for each planet's own colours, from `palette/planet/`. The two golds, and any other colour, stay the same on every planet.
- **Yellow-green means "this is alive".** The two shades, 207 207 99 and 158 158 66, look the same on every planet on purpose. Put some on every living creature and boss, and none on machines, rocks or nests. The one exception is a turret's bullet, so that it's easy to see. The rest of a creature takes on the planet's colours.
- Gold means midasium, and nothing else. The one exception is the anglerfish on Aquatic worlds, whose lure is meant to fool the player.
- Hint at the dark side of the story. Never spell it out.
- Draw everything from scratch. Take ideas from other games, never pictures.

## By world

### 0. Terran
*Now: roots, vines, moss and mushrooms match the lore well.*
- [ ] Show midasium tangled in roots, instead of in plain dirt.

### 1. Rocky
*Now: pipes, gears, cracked metal and rusty cables tell the mining story well.*
- [ ] Turn the strands hanging from the background pipes into icicles.
- [ ] Add frost to a few tiles.
- [ ] Add cracks in the background with stars showing through.
- [ ] **Boss, the Foreman:** a mining control unit. Keep it clearly a machine, not a brain in a tank like Mother Brain in Metroid.
- [ ] The stockpile room behind it: neat stacks of ore and midasium.

### 2. Ringed
*Now: glass bubbles match the lore. Tiles not reviewed yet.*
- [ ] Show the ring as a bright arch in a hazy orange sky, with burning pieces falling.
- [ ] Add glass flowers.
- [ ] **Boss, Ocullet:** make its body look like molten glass, with new artwork if needed.

### 3. Barren
*Now: takes over the brick ruins and carved faces from Gaseous. Tiles not reviewed yet. Inspired by the old stories of a lost civilization on Mars.*
- [ ] Add dry canals, in the background or as hallways the player walks through.
- [ ] Add white salt plains and a pale, dusty sky.
- [ ] Add petrified trees, based on Terran's but so broken and worn that they're hardly recognizable. Most players should take them for rocks at first.
- [ ] Lost spirits: pale, nearly blind figures that stand upright.
- [ ] **Boss, the Visage:** a ghostly figure that looks like the giant carved face behind it. The stone never comes alive. Give it the carving's calm, human face, with two eyes, to keep it unlike Phantoon, the one-eyed ghost head in Super Metroid.
- [ ] The Collective's emblem, and a worn, early version of it stamped on the walls of the oldest mines.

### 4. Living
*Now: teeth, flesh and bone. Tiles not reviewed yet.*
- [ ] **Tint this world violet, not red,** because its blood carries oxidized midasium. Only pure midasium, where it can be harvested, shines gold.
- [ ] Add rippling cilia, finger-like villi on the walls, and pulsing veins. Hair only near the surface.
- [ ] The deeper the player goes, the more it should look like the inside of a body.
- [ ] Redraw the midasium tile with the gold set in violet flesh. Today it sits in pale bone, where it stands out less.
- [ ] Creatures that remind players of red blood cells, white blood cells and antibodies, without being exact copies.
- [ ] **Boss, the Cor** (Latin for heart, and it sounds like "core"): it must not look like a human heart. Heavily imply it instead, with the steady beat and every vein in the room leading into it. The game never calls it a heart.
- [ ] The owner will revisit the bone piles. They may belong on Barren, or in the predator's den on Artificial worlds.

### 5. Artificial
*Now: metal panels and machines. No background.*
- [ ] Draw a background.
- [ ] Add runaway crops spilling through the halls, old grow lights, and mold on the metal.
- [ ] Creatures descended from pets, lab animals, rats and cockroaches.
- [ ] **Boss, Mousir:** a huge predator descended from the ship's cats. A "mouser" is a ship's cat, and the ending is a nod to the space station Mir.
- [ ] Its den: the old cold storage, with gnawed bones and a tiny old collar. The tag looks like it says "MIR", with the other letters of "MOUSIR" faintly scratched in between. It could be around the predator's wrist instead.
- [ ] The glimpses of it: eyes in a vent, and a passing shadow.

### 6. Aquatic
*Now: starfish, shells and coral. No background.*
- [ ] Draw a background.
- [ ] Bioluminescence is the look of this world, for plants and creatures alike.
- [ ] Add floating seaweed mats, and glowing coral, each kind in its own color.
- [ ] An anglerfish-like hunter whose lure is the exact gold of midasium.
- [ ] Giant isopods, drawn from photos of the real animal, a deep-sea relative of the pill bug, and not from Super Metroid's version.
- [ ] **Boss, Filament:** a long, glowing chain of tiny creatures, drawn as separate links.

### 7. Gaseous
*Now: nothing, once Barren takes its tiles.*
- [ ] Draw the background: the storm beyond the field, in cream, rust and tan (not gold), with lightning.
- [ ] Draw a full set of tiles. The ground is frozen storm: gas squeezed semi-solid, in bands like Jupiter's.
- [ ] Add trees of petrified lightning that flicker inside, in blue-white, not gold.
- [ ] Carl Sagan's three creatures: giant floaters for the background, gliding hunters that attack, and tiny sinkers that fall like snow. Draw them from his description, not from pictures in his books or shows.
- [ ] **Final boss, Galvani:** empty explorer suits moved by living lightning.

## Not tied to one world

- **Signs that lead the player:** each world needs a few pieces that can point any way: straight, corner, fork and end. They're made from the world itself, such as roots, pipes or veins. Terran and Ringed have simple ones to paint over, in `android/assets/atlas/Signs.png`. See [leading the player](WORLDS.md#leading-the-player).
- **Background pieces for single rooms:** larger, darker shapes that lead the eye the same way, such as a row of pillars or a long canal.
- **Contrast:** when drawing any tile, keep the brightest colours for doors, items, dangers and signs.
- **Midasium pickup:** a small gold piece that comes out of the gold-flecked blocks, and a matching symbol for the total on screen. Until it's drawn, the game makes a plain gold nugget in code (`TextureAtlasService.getMidasiumRegion`), and picking it up plays the `item` sound.
- **What the air does:** gas escaping from a torn suit (after a hit, on any planet; a thin jet of pixels, made in code, serves for now), a wall of blowing dust (Barren), and armor creaking and cracking under pressure (Ringed, Gaseous). See [the kinds of air](WORLDS.md#air-for-each-planet-type).
- **The Collective's four items:** a picture of each for the shop, including the Bell Jar (workshopping): a clear dome around the explorer, faint enough to see through.
- **Local civilizations:** a trading post for the star map, a trading screen, and the traders themselves. They are all human.
- **The Collective's message screen:** until it's drawn, the emblem is a white ring around a small planet, made in code (`TextureAtlasService.getEmblemRegion`). Wanted: its emblem and a clean, official look, with no faces. It should feel like the opposite of a settlement's trading screen, which is warm, worn and full of people. See [the contrast](ECONOMY.md#the-contrast-with-the-collective).

## For sound

- **Rocky:** softer footsteps and sparse music, because there's hardly any air to carry sound. A hiss while the suit leaks.
- **Barren:** wind that rises before a dust storm arrives, as a warning.
- **Ringed:** armor groans when the pressure takes a point of it. Glass flowers chime softly when the player or a creature brushes past, so creatures can be heard before they're seen.
- **Artificial:** work the hum of the old vents into the music. An idea to go with it: the hum fades out in rooms with no air, which warns the player.
