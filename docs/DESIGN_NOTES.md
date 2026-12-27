# Project-Explore: Design Notes

*Started 27 December 2026. How the ideas in [LORE.md](LORE.md) should work in the game, and what's still undecided. Nothing here has been built. Art and sound are in [ART_TODO.md](ART_TODO.md).*

## Open questions

| Question | Where it stands |
|---|---|
| **How does the final choice work?** | Decided: the player chooses to attack the Collective or be promoted. How each one plays out is open. See "The ending" |
| **Final name for Filament** | Workshop name. Saved for a later session. See "Names to revisit" |
| **Final name for the Anti-Gravity Field Generator** | Workshop name. Saved for a later session. It replaces the Gravity Suit. See "Names to revisit" |
| **How does the generator help on Rocky and Barren worlds?** | The owner has another idea, for a separate session. Until then, a bubble of air is only a suggestion. See "The climb: from singles to billions" |
| **How do the local civilizations work?** | They're all human, and trade upgrades for midasium. The rest is a suggestion so far. See "Local civilizations" |
| **How did anyone leave Earth?** | Barren people never discovered midasium, and Earth is a Barren world, but humans did reach the stars. Perhaps it was found after most of Earth was already lost |

## The ending

**Decided by the owner: there are no ship parts. The way to win is the climb.** The player earns a seemingly impossible amount of midasium, and buys three items from the Collective, one after another. The last one opens Gaseous worlds, where Galvani waits.

1. **Anti-Gravity Field Generator** (workshop name), which opens up the mid worlds: Rocky, Ringed and Barren.
2. **Nautilus**, for Aquatic worlds. It also makes the mid worlds' harsh conditions trivial.
3. **Terra Firma**, for Gaseous worlds.
4. **Beat Galvani,** and the ending plays.

**Decided by the owner: after Galvani is beaten, the player chooses.** They can attack the Collective, or accept a promotion.

Ideas to consider, not decided:

- **How the choice could look:** the Collective calls to congratulate the player. They can accept the promotion, or turn their ship around.
- **The promotion is the darker one.** The player gets a desk, and signs the orders that send the next explorer out. That next explorer is the next run, so the ending loops back to the start.
- **Attacking could be a last fight or only a last scene.** A fight needs a whole new place, so a scene is much less work. Either way, what the player noticed along the way should make them want to do it.
- **Stay with the tone.** The endings can show what the Collective did, but shouldn't explain it.

## Marking a planet type as complete

**The owner's idea:** every completed planet type is marked as safe for harvesting, so the player knows they don't need to do another of that type.

- **Suggested wording:** `UNFC 111 - CLEARED FOR HARVEST`. In the real UNFC system, 111 is the best score a resource can get (see ASTRONOMY.md, section 5). It sounds like good news, and gets darker the more the player understands. Shorter choices: `SAFE FOR HARVEST`, `HARVEST APPROVED`.
- **Where to show it:** on the planet's details in the star map, for every planet of that type, with a small mark on the planet itself.
- **Today:** a star system has 3 to 6 planets, and each type is picked at random, so types repeat. The game saves each beaten boss under its own planet's name. It would also need to save the planet type, and lose it when the player dies. `DataService.reset()` already clears everything then.
- **Watch out:** only Terran and Ringed have bosses in the game today. If beating the boss is what completes a type, the other types can't be completed until theirs are built.
- **Follows from the climb:** the player can land on completed types again. Going back to worlds they've mastered is part of how they earn, so the mark means "you've finished this", not "keep out". Owning the Terra Firma is enough to land on a Gaseous world.
- **To choose:**
  - Should new star systems favour types the player hasn't completed? Otherwise, finding the last one could take a lot of luck.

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
- **Anti-Gravity Field Generator:** its gravity effect only matters on HEAVY worlds, which are Ringed and Gaseous. It replaces the Gravity Suit, and is bought from the Collective instead of found on a planet.
- **Gaseous:** some climbs are 4 tiles, which is too high on HEAVY without the generator. Everyone who gets this far will have bought it, as long as the items are sold in order.

**For builders**

- `TravelScreen.java:129` picks the gravity. Look it up from the planet type instead, but still draw the random number, so the rest of each star system stays the same.
- `Soak.java` copies the random pick, so change it there too, and run `soak-worlds`.
- Saved games will find that some planets' gravity has changed.
- Air could be tied to planet types in the same way. It's random today too, and it sets how fast oxygen runs out.

## World by world: notes for builders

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
   - **The Anti-Gravity Field Generator doesn't help here.** It's only for gravity. In Super Metroid, a "Gravity Suit" removes the slowdown under water, so keep the two apart.
2. **An item called the Nautilus lets the player move naturally through water.** It's bought from the Collective with midasium (see "Buying from the Collective" below).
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
   - Landing without it is deadly (see "Buying from the Collective" below), so everyone who explores a Gaseous world has it.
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

### Early, mid and late worlds

**Decided by the owner:**

| Stage | Worlds | The item that helps | Signs (suggested) |
|---|---|---|---|
| **Early** | Terran, Living, Artificial | None needed. The player starts here | Plain, on the whole route to the key item and then the boss |
| **Mid** | Rocky, Ringed, Barren | The Anti-Gravity Field Generator | Only at forks, and always true |
| **Late** | Aquatic, Gaseous | The Nautilus, then the Terra Firma | Only at forks, and now and then one lies |

**Decided by the owner: mid and late worlds are dangerous in themselves, not just locked behind items.** The player can land anywhere, and the items make a world fairer, not harmless.

- **The items deal with the place:** gravity, air, water and storms.
- **The player still has to deal with what lives there:** tougher creatures, harder bosses, trickier rooms and fewer refills at each stage.
- **The one hard lock is Gaseous.** Without the Terra Firma there's nothing to stand on.
- **For builders:** creatures are the same on every planet today, apart from their colours, so each stage needs its own strengths and mix.

**Gaseous is the final test.**

**A use for the lies on early and mid worlds:** once the player owns the Nautilus, planets they've never visited can troll them too. By then they know the signs well, and it keeps a familiar world fresh when they come back to earn.

**For builders:** air is random today. Give each type its own range of air, or a Terran world could be as harsh as a Barren one. Harsh also has to mean too thick as well as too thin. The game only makes thin air dangerous, and thick air makes oxygen last *longer*, so Ringed's crushing air currently helps the player.

### For builders

**Step 1: signs only. The planets stay the same.**

- When a planet is finished (after `connectCutOffRooms` in `WorldLoader`), find the shortest way from the start to the key item, and from there to the boss. Each room on it then knows its way out.
- Draw signs in a new layer of their own, between the background and the tiles. Don't add them as map characters, or they could clash with the door pieces.
- Use a separate random generator for signs, started from the planet's seed. Drawing extra numbers from `world.random` would change every planet.
- Today each planet has one background picture that repeats everywhere and moves with the camera. It can't point at anything, so background signs need pieces that belong to a room.
- Add a debug view that draws the route on the map, and have `soak-worlds` check that every sign on an early planet points the right way.

**Step 2: simpler early planets.** Shorter routes, fewer forks, and the key item before the boss. The generator puts items and the boss in random free places today, so this changes how planets are built. It belongs with the lock-and-key planning in milestone 4 of the roadmap.

## The climb: from singles to billions

**The owner's plan:** prices look impossible at first. Like an incremental game, the player starts by earning midasium in ones, then tens, hundreds and thousands, and finally millions and billions. It will take a lot of balancing.

### What each item does

| Item | Prepares the player for | Also |
|---|---|---|
| **Anti-Gravity Field Generator** | Rocky, Ringed, Barren | |
| **Nautilus** | Aquatic | The harsh conditions on mid worlds stop being a risk. Their creatures don't |
| **Terra Firma** | Gaseous | |

**A gap to fill:** Rocky is LIGHT and Barren is STANDARD, so cancelling gravity does nothing there. Their problem is thin air.

- **Suggestion:** the generator also holds a bubble of air around the player. This is good science, because gravity is what holds a planet's air in place. It then helps on all three mid worlds.
- **The Nautilus finishes the job.** A real nautilus lives in a shell of sealed chambers, so the suit could be sealed too: oxygen stops running out on mid worlds. Creatures and spikes still hurt.

### What the player earns

**Decided by the owner:**

- **Better collecting tools,** bought like the power, range and speed boosts.
- **Each stage pays far more than the last.** Mid and late worlds are exponential steps up.
- **Boss rooms are a large payout.** Getting good at a fight, and going back to worlds that have become easy, is a real way to earn.

**Kept as an idea, not chosen:** a small share from every world type marked CLEARED FOR HARVEST, paid on each jump. It's the darkest version, because the player gets rich from what the Collective does to those worlds.

### What the player spends

**The owner's ideas:**

- **Boosts have tiered prices.** Each level adds the same amount, but costs more than the one before.
- **Jumps to new stars.** See "Cheap, mid and expensive jumps".

### An example that works

These are example numbers, run through a small simulation. A real planet has never been timed.

| Stage | A planet pays | To save for | Planets needed |
|---|---|---|---|
| **Early** | 100 | Generator, 500 | 5 |
| **Mid** | 100 thousand | Nautilus, 2 million | 5 |
| **Late** | 100 million | Terra Firma, 1 billion | 2 |

**That's 12 planets, then Gaseous, if the right planet is always there.** With real star systems it's closer to 16 in total. See "What the simulations showed". It assumes a boss's payout is part of what a planet pays, every jump costs a tenth of that, and the player buys only collecting tools. Each tool level adds the same 100%. The first costs 150, and each one after costs five times more. Money spent on other boosts makes the run longer.

**What the simulation showed:**

- **The steps between stages matter most.** With steps of 100 times instead of 1,000, the same prices take 167 planets.
- **Tools matter a lot too.** Without them, the run takes 41 planets instead of 12.
- **Keep the late stage short.** Aquatic is the only world that pays late money before the Terra Firma, so a long wait there means the same kind of world again and again.

### Watch out

- **Skipping ahead. Decided by the owner: the player may land on any world.** One mid planet pays as much as 1,000 early ones, so a brave player can raid one and buy the generator straight away. That's a fair gamble as long as those worlds are dangerous without the item, and Aquatic worlds hold back most of their gold until the player owns the Nautilus.
- **Run length.** Death wipes everything, so losing a run at planet 15 will hurt. Time a real planet first, then set the numbers. The plan's ideal run is 45 to 60 minutes, which would be only 3 to 4 minutes per planet here. If planets take longer, lower the prices.
- **Earning from bosses needs new planets.** A beaten boss stays beaten on its own planet, so the player finds another planet of that type. That's good: it gives jumps a purpose, and stops anyone fighting one boss forever.
- **Make boss payouts a fixed amount.** Today a dying boss throws out a random number of items, which is too much luck for the biggest payday.
- **The boosts need limits.** With billions to spend, a player could buy enough speed or jump to break the rooms. Give each one a top level.
- **Big numbers.** Java's `int` stops at about 2.1 billion, so store midasium as a `long`. Show it short on screen, such as 1.2M or 3.4B.
- **Show all three prices from the start.** Seeing "1,000,000,000" while holding 12 is the joke, and the goal.

**For builders:** the gravity upgrade is a pickup today (`G` rooms, `World.java:424`). It already makes HEAVY planets feel STANDARD (`Player.java:138`), which covers the gravity half of what the generator does. It leaves the planets when the Collective starts selling it. Something else should take its place in the random pick, so other planets don't change.

## Collecting midasium

**Decided by the owner: the many small upgrades scattered around the planets are replaced by midasium.** The player collects it, then trades it for upgrades.

| What the player finds today | What happens to it |
|---|---|
| `power_up`, `jump_up`, `speed_up`, `range_up` | **Replaced by midasium.** The four boosts are bought instead |
| Inventory upgrades, such as the bombs, wall jump, double jump and charge shot | Stay on the planets |
| Armor and oxygen tanks | Stay on the planets |
| Missile tanks (`M` rooms) | Assumed to stay, because they work like oxygen tanks. The owner hasn't said |
| Oxygen, missile and armor refills dropped by enemies | Stay |

**A lucky fit:** the four boosts are already hidden in the gold-flecked blocks (`@`), which are midasium in the lore. So the block that looks like midasium would finally hold midasium.

**For builders**

- `World.java:355` fills each `@` block with a random boost from `Item.GENERIC_ITEMS`. Give midasium instead, but still draw the same random numbers, so the rest of each planet stays the same.
- `Boss.java:122` throws out random boosts while a beaten boss explodes. Those become midasium too. The boss's two real prizes, armor and an oxygen tank, stay.
- Add a midasium total: saved, shown on screen, and erased on death. Keep it out of the inventory list, but remember which blocks were already emptied, or the player could collect the same one again and again.
- **Prices:** one `range_up` makes shots last more than four times as long as at the start (0.18 seconds, plus 0.6). The other three are tiny steps. So range needs a much higher price, or a smaller step.
- Count how much midasium a normal planet holds before setting any price. One good run must be able to earn enough for all three of the Collective's items.
- Rooms are designed for a jump with no upgrades, so removing `jump_up` from the planets shouldn't make any room impossible.

## Local civilizations

**Decided by the owner: every star system has a local civilization, where the player trades midasium for upgrades.** **They are all human.** How it works is still open.

**Suggested first version:** a trading post that orbits with the planets on the star map. Choosing it opens a trading screen, not a place to walk around, so it needs a menu and one picture instead of a new kind of level. A town to explore could come later.

- **Each one is different, but always the same when the player comes back.** The star system's seed can pick its name, look, greeting, stock and prices.
- **The star can shape how they live.** They're all human, but settled long ago and far apart. People of a dim red star might wear pale clothes and live by lamplight. People of a harsh blue star might live only inside ships, behind thick shielding.
- **Some may have forgotten Earth,** or tell stories about it that don't quite agree. None of them know it's a Barren world.
- **What they sell:** the four boosts, and perhaps one rarer item each.
- **The dark hint:** they live beside the worlds the player is clearing for harvest. They trade kindly with someone who is quietly signing their home away. The game never says it.
- **They fit the endings.** If the player attacks the Collective, these are the people who would help. If the player is promoted, theirs are the names on the orders.

**Who sells what:** locals sell the everyday upgrades. The Collective sells the Anti-Gravity Field Generator, the Nautilus and the Terra Firma. That suits the Terra Firma best, because the "we did warn you" joke needs them to be the ones who sold, or didn't sell, the way to survive.

**To choose:** whether they ever refuse to trade, and whether the player's choices change how they behave.

## Travelling to a new star

**Decided by the owner: a jump to a new star costs midasium, and the player can never be stranded.** The button always works. If the player can't pay, the Collective pays, and the player owes it.

**Why it costs anything:** the "New System" button is free today, so a player could keep pressing it until a good shop appears. A price fixes that, and fits the lore, where midasium powers the ships.

- **Never stranded:** no amount of midasium, even zero, stops the player leaving.
- **No free shopping around:** the debt grows with every trip. Midasium the player finds pays it off first, and the player can't buy anything while in debt.
- **It suits the Collective:** they're delighted to help, and they keep count.
- **Keep it light:** debt only delays shopping. It never takes away items, health or oxygen, and never ends the run.
- **Show it clearly:** the button shows the price, and says when the trip will be on credit.
- **Check it:** play from zero midasium, and from deep in debt, and make sure one or two planets are enough to recover. The first trip of a new game should be free.
- **To choose:** the price of a jump, and whether debt also stops the player buying from settlements. The suggestion is that it does.

### Cheap, mid and expensive jumps

**Decided by the owner:** there are three kinds of star system, each with its own odds, and the player may land on any world at any time.

- **Cheap:** early planets are likely, with some mid planets, and rarely a late one.
- **Mid:** mid planets are likely, with one guaranteed, and some late planets.
- **Expensive:** late planets are likely, with one guaranteed.

**Odds and prices, agreed by the owner** and chosen from the simulations below. They'll need tuning with real players. A system has 3 to 6 planets, as it does today. One is the guaranteed planet, and each of the others is picked with these odds:

| Jump | Price | Guaranteed | Early | Mid | Late |
|---|---|---|---|---|---|
| **Cheap** | 10, on credit if needed | One early | 70% | 25% | 5% |
| **Mid** | 500 | One mid | 25% | 55% | 20% |
| **Expensive** | 1 million | One late | 10% | 25% | 65% |

**What the player will see:**

| Jump | Chance the system has... |
|---|---|
| **Cheap** | at least one mid planet: 62%. At least one late planet: 16%, about 1 system in 6 |
| **Mid** | two or more mid planets: 91%. At least one late planet: 53% |
| **Expensive** | two or more late planets: 95% |

- **Late planets** are Aquatic or Gaseous with even odds, and that includes the guaranteed one. It doesn't depend on what the player owns. About 1 expensive system in 7 has no Aquatic world, and 1 in 7 has no Gaseous one.
- **Cheap systems always have an early planet,** because about 1 in 100 would otherwise have none.
- **Still never stranded:** the cheap jump always works, even on credit. The other two must be paid for, so debt stays small.
- **For builders:** `TravelScreen.createStarSystem()` picks every planet's type with even odds. These odds will change the star systems that existing seeds make.

### What the simulations showed

Each result comes from 20,000 pretend runs, using the example prices in "The climb: from singles to billions". **The odds of surviving a planet are guesses,** because no real player has been measured. Trust the comparisons more than the exact numbers.

**1. Prices matter more than odds.** An earlier version of these notes priced each jump at a tenth of what its planets pay. That was a mistake: a player who had just bought the generator couldn't afford a mid jump, and got stuck hopping between cheap systems.

| Prices for cheap, mid, expensive | Jumps per win | Systems with nothing useful |
|---|---|---|
| A tenth: 10, 10 thousand, 10 million | 7.6 | 24% |
| **Chosen: 10, 500, 1 million** | **5.8** | **6%** |

A good rule: a jump should cost about what one or two planets of the stage *before* it pay, once the player has a few collecting tools.

**2. Small changes to the odds don't matter much** once the prices are right. So the odds can be chosen for how they feel.

**3. A full win takes about 16 planets,** counting Gaseous, for a careful player who never dies. That's more than the 12 worked out earlier, which assumed the right planet was always there and that everyone could afford to jump.

**4. There's a shortcut that breaks the game.** One Aquatic planet pays more than the generator and the Nautilus cost together. A player can make cheap jumps on credit until one appears, then win in about 3 planets. Making late planets rarer only means more jumping.

**The fix, agreed by the owner:** without the Nautilus, the pressure keeps the player in the shallows, where they can reach only about a hundredth of the gold. That's still a wonderful find early on.

**5. Danger makes patience pay.** These runs treat mid and late worlds as dangerous even with the right item:

| Player | Chance to win | Planets played per run | Planets played per win |
|---|---|---|---|
| Careful: only lands where they have the right item | 33% | 11 | 35 |
| Brave: lands on any mid or Aquatic world they find | 22% | 6 | 27 |
| Hunts for an Aquatic world, no fix | 34% | 2 | 7 |
| Hunts for an Aquatic world, with the fix | 20% | 4 | 18 |

| Guessed chance to survive a planet | Early | Mid | Aquatic | Gaseous |
|---|---|---|---|---|
| With the right item | 97% | 93% | 90% | 85% |
| Without it | | 60% | 50% | None |

*An unready player is assumed to collect a tenth of the gold on a mid world.*

- **Careful players win more often,** and brave ones have much shorter runs and need fewer planets for each win. That's a fair gamble.
- **Why a hundredth:** with only a thousandth of the gold in the shallows, brave players won 18% of runs and needed 35 planets per win, the same as careful ones. All that risk bought them nothing.
- **Weaker and stronger players** follow the same pattern. Careful play wins 10% of runs for the weaker group and 62% for the stronger one.

**Before fixing any of these numbers,** time real players, and count how often they die on each kind of planet.

## Buying from the Collective

The Collective sells the Anti-Gravity Field Generator, the Nautilus and the Terra Firma for midasium, in that order. This fits LORE.md, where the Collective trades technology for resources.

- **Decided: death means starting from scratch.** This is a permadeath roguelike, not a "roguelite", so midasium and bought upgrades are lost too.
- **Decided: "We did warn you".** Landing on a Gaseous world without the Terra Firma shows a clear warning that the player will die. If they land anyway, they fall forever, and permadeath counts. It's meant as a dark joke, so the warning must be impossible to miss, and must ask the player to confirm.
- **Decided: the water itself never kills.** Without the Nautilus, the player is slowed down and kept in the shallows, away from the deep gold. The creatures there are still dangerous.
- **Decided: Gaseous is something like the final planet.**
- **To choose:** the prices.

**Decided by the owner: the player buys through a message screen on the ship.** The star map gets a "Collective" button that opens it. There's nowhere to travel to, so it works in every star system, and the player can always buy what they need before landing.

- **How buying works:** the player sends midasium through a tiny wormhole, and the item comes back the same way.
- **The Collective never shows its face.** There's only its emblem and cheerful, polite messages.
- **One screen can do several jobs:**
  - the shop, with its three items
  - the "CLEARED FOR HARVEST" message when a planet type is completed
  - the warning before a Gaseous landing
  - the debt, if there is one
  - the call at the end of the game, with the promotion
- **An idea:** the messages change slightly as the player clears more worlds. They start out formal, and slowly become far too friendly.

## Settlements and the Collective: the contrast

**Decided by the owner: trading with a settlement and buying from the Collective should feel like opposites.** Both are screens where midasium becomes upgrades, so the difference between them tells the story without a word of explanation.

| | Settlements | The Collective |
|---|---|---|
| **Who you see** | A person, with a face and a name | An emblem |
| **How they talk** | Plainly, about their home and their day | Cheerful, polite, and the same to everyone |
| **Where they are** | One star system each. You have to go there | Everywhere, all the time |
| **How it looks** | Warm, worn and handmade, coloured by their star | Clean, cold and perfect |
| **How it sounds** | Voices, tools, a bit of music | One soft chime |
| **What they call you** | By your name, once they know you | Explorer, and a number |
| **What it costs you** | Midasium | Midasium, and a debt if you're short |

The first two rows are the heart of it. The rest are suggestions for whoever draws and writes the screens.

**Keep it fair to both.** In LORE.md the Collective really does serve mankind's interest, so its messages should be helpful and never openly sinister. The player should like the settlements more, and take a while to work out why.

## Names to revisit

- **Anti-Gravity Field Generator:** used for now, in place of the Gravity Suit, whose name is also used by a suit in Super Metroid.
- **Filament:** used for now. The owner may look for another play on words.
