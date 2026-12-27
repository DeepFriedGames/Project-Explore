# Project-Explore: Art To-Do List

*Started 26 December 2026. A running list, filled in as each world in [LORE.md](LORE.md) is written. Nothing here has been drawn yet. For how things should work, see [DESIGN_NOTES.md](DESIGN_NOTES.md).*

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
| **7 Gaseous** | Nothing, once Barren takes its tiles | Needs a full set of tiles and a background. The background is the storm beyond the field, in cream, rust and tan (not gold), with lightning. The ground is frozen storm: gas squeezed semi-solid, in bands like Jupiter's. Add trees of petrified lightning that flicker inside, in blue-white, not gold. Design Carl Sagan's three creatures: giant floaters for the background, gliding hunters that attack, and tiny sinkers that fall like snow. Draw them from his description, not from pictures in his books or shows. Design the final boss, Galvani: empty explorer suits moved by living lightning |

## Not tied to one world

- **Signs that lead the player:** each world needs a few pieces that can point any way: straight, corner, fork and end. They're made from the world itself, such as roots, pipes or veins. See "Leading the player" in the design notes.
- **Background pieces for single rooms:** larger, darker shapes that lead the eye the same way, such as a row of pillars or a long canal.
- **Contrast:** when drawing any tile, keep the brightest colours for doors, items, dangers and signs.
- **Midasium pickup:** a small gold piece that comes out of the gold-flecked blocks, and a matching symbol for the total on screen.
- **Local civilizations:** a trading post for the star map, a trading screen, and the traders themselves. They are all human.
- **The Collective's message screen:** its emblem and a clean, official look, with no faces. It should feel like the opposite of a settlement's trading screen, which is warm, worn and full of people. See "Settlements and the Collective" in the design notes.

## For sound

- **Rocky:** softer footsteps and sparse music, because the thin air barely carries sound.
- **Ringed:** glass flowers chime softly when the player or a creature brushes past, so creatures can be heard before they're seen.
- **Artificial:** work the hum of the old vents into the music. An idea to go with it: the hum fades out in rooms with no air, which warns the player.
