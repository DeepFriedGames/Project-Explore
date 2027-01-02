# Project-Explore: Midasium, Travel and the Ending

*How the player earns, spends and wins. Nothing here has been built. The planets themselves are in [WORLDS.md](WORLDS.md), and the story is in [LORE.md](LORE.md).*

**In one breath:** the player collects midasium, starting in ones and ending in billions. It buys four impossible-looking items from the Collective. The last one opens Gaseous worlds, where Galvani waits.

## Open questions

- **How do the two endings play out?** The choice itself is decided. See [the ending](#the-ending).
- **How do the settlements work?** They're human and trade upgrades for midasium. The rest is only a suggestion. See [settlements](#settlements).
- **What is the Anti-Gravity Field Generator's final name?** It's a workshop name. It replaces the Gravity Suit, a name that Super Metroid also uses.
- **What is the Bell Jar's final name?** It's a workshop name too.
- **What are the final prices?** All the numbers here are examples, until real players have been timed.

## Early, mid and late worlds

**Decided by the owner:**

| Stage | Worlds | The item that helps |
|---|---|---|
| **Early** | Terran, Living, Artificial | None needed. The player starts here |
| **Mid** | Rocky, Ringed, Barren | Anti-Gravity Field Generator for Ringed, then the Bell Jar (workshopping) for all three |
| **Late** | Aquatic, Gaseous | Nautilus, then Terra Firma |

- **The player may land on any world at any time.** The one hard lock is Gaseous: without the Terra Firma there's nothing to stand on.
- **Mid and late worlds are dangerous in themselves.** The items deal with the place: gravity, air, water and storms. The player still has to deal with what lives there: tougher creatures, harder bosses, trickier rooms and fewer refills at each stage.
- **Gaseous is the final test.**
- **For builders:** creatures are the same on every planet today, apart from their colours, so each stage needs its own strengths and mix.

**Upgrades follow the stages too, decided by the owner.** A star system hands them out when it's first visited (`StarDeal`), and `Upgrade` lists them all with their stage:

- At least four major upgrades, never two the same, and at least one on each planet. At least two are new to the player, while there are enough left.
- Bombs, and the upgrades for bombs and missiles, only turn up if what they need is owned or in the same system.
- The star map and the pause page show how many there are. One that was never found in this run is `?????`, and one already taken from that planet has a tick.
- Finding one a second time sells it for 100 midasium, times the planet type's multiplier. A place to sell things could come later.

## The Collective's four items

**Decided by the owner:** they're sold for midasium, in this order.

The game sells the first two so far, and leaves out the others until their worlds are built. For now, the way to win is to pay the Collective 5,000 midasium to retire. The Bell Jar costs 1,500 there (`Economy.java`), because planets don't yet pay the mid and late amounts below: an early one holds about 700 with its boss and a Ringed one about 2,000, so one early planet pays for the generator (#165).

| Item | Opens | Also | Example price |
|---|---|---|---|
| **Anti-Gravity Field Generator** (workshopping) | Ringed: jump as if gravity were STANDARD | Does the same on Gaseous | 500 |
| **Bell Jar** (workshopping) | Rocky and Barren: the air stops being a risk | Does the same on Ringed and Gaseous | 50 thousand |
| **Nautilus** | Aquatic: move naturally through water | Reaches the deep, where most of the gold is | 2 million |
| **Terra Firma** | Gaseous: walk on the frozen storm | | 1 billion |

**Landing without the right item** (decided):

- **Gaseous: "We did warn you".** The player gets a clear warning that they will die. If they land anyway, they fall forever, and permadeath counts. It's a dark joke, so the warning must be impossible to miss and must ask the player to confirm.
- **Aquatic: the water itself never kills.** The player is slowed down and kept in the shallows by the pressure, where they can reach only about a hundredth of the gold. The creatures there are still dangerous.

**The Bell Jar (workshopping)**

**Decided by the owner:** one item cancels what the air does, and it's separate from the generator. One deals with gravity, the other with air. The name, price and place in the order are suggestions.

- **What it cancels:** the oxygen drain on Rocky worlds, the dust storms on Barren ones, and the pressure on Ringed and Gaseous ones. The effects are in [WORLDS.md](WORLDS.md#air-for-each-planet-type).
- **What it doesn't cancel:** water. LIQUID belongs to the Nautilus, and so does the pressure that keeps explorers in the shallows. On every world but Rocky, oxygen also still runs out at the normal rate, and hits still cost oxygen everywhere.
- **It fills an old gap.** Rocky is LIGHT and Barren is STANDARD, so the generator does nothing there. Their problem was always the air.
- **The name:** a bell jar is a glass dome that keeps the air inside apart from the air outside. Scientists use them to make a vacuum, and to put things on display. The Collective would only mention the first use.

### The message screen

**Decided by the owner:** the star map gets a "Collective" button that opens a message screen on the ship. It works in every star system, so the player can always buy what they need before landing.

- **How buying works:** the player sends midasium through a tiny wormhole, and the item comes back the same way.
- **The Collective never shows its face.** There's only its emblem and cheerful, polite messages.
- **One screen does several jobs:** the shop, the "CLEARED FOR HARVEST" message, the warning before a Gaseous landing, the debt, and the call at the end of the game.
- **An idea:** the messages start out formal, and slowly become far too friendly as the player clears more worlds.

## Collecting midasium

**Decided by the owner: midasium replaces the many small upgrades scattered around the planets.**

| What the player finds today | What happens to it |
|---|---|
| `power_up`, `jump_up`, `speed_up`, `range_up` | **Replaced by midasium.** The four boosts are bought instead |
| Inventory upgrades, such as the bombs, wall jump, double jump and charge shot | Stay on the planets |
| Armor and oxygen tanks | Stay on the planets |
| Missile tanks (`M` rooms) | Assumed to stay, because they work like oxygen tanks. The owner hasn't said |
| Oxygen, missile and armor refills dropped by enemies | Stay |

**What each creature drops** is in [drops.txt](../android/assets/drops.txt): its own midasium and refills, whatever the player is short of. The planet type doesn't multiply a creature's midasium (Ringed has rows of its own); gold blocks, caches and bosses are still multiplied.

**A lucky fit:** the four boosts are already hidden in the gold-flecked blocks (`@`), which are midasium in the lore.

**For builders**

- `World.java:355` fills each `@` block with a random boost from `Item.GENERIC_ITEMS`. Give midasium instead, but still draw the same random numbers, so the rest of each planet stays the same.
- `Boss.java:122` throws out random boosts while a beaten boss explodes. Those become midasium too. The boss's two real prizes, armor and an oxygen tank, stay.
- Add a midasium total: saved, shown on screen, and erased on death. Keep it out of the inventory list, but remember which blocks were already emptied, or the player could collect the same one again and again.
- Store it as a `long`, because Java's `int` stops at about 2.1 billion. Show it short on screen, such as 1.2M or 3.4B.
- Rooms are designed for a jump with no upgrades, so removing `jump_up` from the planets shouldn't make any room impossible.
- The gravity upgrade used to be a pickup (`G` rooms). It's now the generator that the Collective sells (`Player.getGravity`), and `G` rooms hold midasium worth a boss payout instead, so other planets don't change.

## The climb: from singles to billions

**The owner's plan:** prices look impossible at first. Like an incremental game, the player earns midasium in ones, then tens, hundreds and thousands, and finally millions and billions.

**Decided by the owner:**

- **Each stage pays far more than the last.** Mid and late worlds are exponential steps up.
- **Better collecting tools** are bought like the power, range and speed boosts.
- **Boss rooms are a large payout.** Getting good at a fight, and going back to worlds that have become easy, is a real way to earn.
- **Death means starting from scratch.** This is a permadeath roguelike, not a "roguelite", so midasium and bought upgrades are lost too.

**The owner's idea:** boosts have tiered prices. Each level adds the same amount, but costs more than the one before.

**Decided: a spin jump rises as high as a standing jump** (#174, replacing #132). Without upgrades, both clear a 4-tile ledge at STANDARD gravity. `jump_up` only adds height on top.

**Kept as an idea, not chosen:** a small share from every world type marked CLEARED FOR HARVEST, paid on each jump. It's the darkest version, because the player gets rich from what the Collective does to those worlds.

### Example numbers

| Stage | A planet pays, boss included |
|---|---|
| **Early** | 500 (decided by the owner in #165; it was 100) |
| **Mid** | 100 thousand |
| **Late** | 100 million |

With these and the prices above, **a careful player who never dies needs about 16 planets to win**, counting Gaseous. In the example, each level of collecting tools adds 100%. The first costs 150, and each one after costs five times more.

**The Bell Jar isn't in these numbers yet.** At 50 thousand it costs about half of what one mid planet pays, so it should add less than one planet to a run.

What the [simulations](archive/SIMULATIONS.md) showed:

- **The steps between stages matter most.** With steps of 100 times instead of 1,000, a run takes many times longer.
- **Collecting tools matter a lot too.** Without them, a run takes over three times as many planets.
- **Keep the late stage short.** Aquatic is the only world that pays late money before the Terra Firma, so a long wait there means the same kind of world again and again.
- **Danger makes patience pay.** Careful players win more often. Brave ones have shorter runs and need fewer planets for each win. That's a fair gamble.
- **The shallows rule matters.** Without it, a player could take cheap jumps on credit until an Aquatic world appears, and win in about 3 planets.

**The odds of surviving a planet were guesses.** Trust the comparisons more than the exact numbers. Before fixing any price, time real players, count how often they die on each kind of planet, and count how much midasium a normal planet holds.

### Watch out

- **Run length.** Death wipes everything, so losing a run at planet 15 will hurt. The ideal run is 45 to 60 minutes, which is only 3 to 4 minutes per planet here. If planets take longer, lower the prices.
- **Earning from bosses needs new planets.** A beaten boss stays beaten on its own planet. That's good: it gives jumps a purpose.
- **Make boss payouts a fixed amount.** Today a dying boss throws out a random number of items, which is too much luck for the biggest payday.
- **The boosts need limits.** With billions to spend, a player could buy enough speed or jump to break the rooms. Give each one a top level.
- **Range needs a much higher price, or a smaller step.** One `range_up` makes shots last more than four times as long as at the start (0.18 seconds, plus 0.6). The other three are tiny steps.
- **Show all four prices from the start.** Seeing "1,000,000,000" while holding 12 is the joke, and the goal.

## Travelling to a new star

**Decided by the owner: a jump costs midasium, and the player can never be stranded.** If the player can't pay, the Collective pays, and the player owes it. The "New System" button is free today, so a player could keep pressing it until a good shop appears.

- **The cheap jump always works,** even with no midasium. The mid and expensive ones must be paid for, so debt stays small.
- **The debt grows with every trip.** Midasium the player finds pays it off first, and the player can't buy anything while in debt.
- **Keep it light:** debt only delays shopping. It never takes away items, health or oxygen, and never ends the run.
- **Show it clearly:** the button shows the price, and says when the trip will be on credit. The Collective is delighted to help, and keeps count.
- **Check it:** play from zero midasium, and from deep in debt, and make sure one or two planets are enough to recover. The first trip of a new game should be free.
- **To choose:** whether debt also stops the player buying from settlements. The suggestion is that it does.

### Cheap, mid and expensive jumps

**Agreed by the owner,** and still to be tuned with real players. A system has 3 to 6 planets, as it does today. One is the guaranteed planet, and each of the others is picked with these odds:

| Jump | Price | Guaranteed | Early | Mid | Late | What the player will see |
|---|---|---|---|---|---|---|
| **Cheap** | 10, on credit if needed | One early | 70% | 25% | 5% | A late planet in about 1 system in 6 |
| **Mid** | 500 | One mid | 25% | 55% | 20% | A late planet in about half |
| **Expensive** | 1 million | One late | 10% | 25% | 65% | Two or more late planets in 95% |

- **Late planets** are Aquatic or Gaseous with even odds, including the guaranteed one. It doesn't depend on what the player owns.
- **A good rule for prices:** a jump should cost about what one or two planets of the stage *before* it pay, once the player has a few collecting tools. Prices matter more than odds.
- **For builders:** `TravelScreen.createStarSystem()` picks every planet's type with even odds. These odds will change the star systems that existing seeds make.

## Settlements

**Decided by the owner: every star system has a local civilization, where the player trades midasium for upgrades. They are all human.** How it works is still open.

**Suggested first version:** a trading post that orbits with the planets on the star map. Choosing it opens a trading screen, so it needs a menu and one picture instead of a new kind of level. A town to explore could come later.

- **Each one is different, but always the same when the player comes back.** The star system's seed can pick its name, look, greeting, stock and prices.
- **The star can shape how they live.** People of a dim red star might wear pale clothes and live by lamplight. People of a harsh blue star might live only inside ships, behind thick shielding.
- **Some may have forgotten Earth,** or tell stories about it that don't quite agree. None of them know it's a Barren world.
- **What they sell:** the four boosts, and perhaps one rarer item each. Only the Collective sells the four big items.
- **The dark hint:** they trade kindly with someone who is quietly signing away the worlds beside their home. The game never says it.
- **To choose:** whether they ever refuse to trade, and whether the player's choices change how they behave.

### The contrast with the Collective

**Decided by the owner: trading with a settlement and buying from the Collective should feel like opposites.** Both are screens where midasium becomes upgrades, so the difference tells the story without a word of explanation.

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

**Keep it fair to both.** In the lore the Collective really does serve mankind's interest, so its messages should be helpful and never openly sinister. The player should like the settlements more, and take a while to work out why.

## Marking a planet type as complete

**The owner's idea:** every completed planet type is marked as safe for harvesting, so the player knows they don't need to do another of that type.

- **Suggested wording:** `UNFC 111 - CLEARED FOR HARVEST`. In the real UNFC system, 111 is the best score a resource can get ([how it works](ASTRONOMY.md#the-real-unfc-code-would-suit-the-game)). It sounds like good news, and gets darker the more the player understands. Shorter choices: `SAFE FOR HARVEST`, `HARVEST APPROVED`.
- **Where to show it:** on the planet's details in the star map, for every planet of that type, with a small mark on the planet itself.
- **It means "you've finished this", not "keep out".** Going back to worlds they've mastered is part of how players earn.
- **For builders:** the game saves each beaten boss under its own planet's name. It would also need to save the planet type. `DataService.reset()` already clears everything on death.
- **Watch out:** only Terran and Ringed have bosses today. If beating the boss completes a type, the others can't be completed until theirs are built.
- **To choose:** should new star systems favour types the player hasn't completed? Otherwise, finding the last one could take a lot of luck.

## The ending

**Decided by the owner:** there are no ship parts. The way to win is the climb. After Galvani is beaten, **the player chooses: attack the Collective, or accept a promotion.**

Ideas to consider, not decided:

- **How the choice could look:** the Collective calls to congratulate the player. They can accept the promotion, or turn their ship around.
- **The promotion is the darker one.** The player gets a desk, and signs the orders that send the next explorer out. That next explorer is the next run, so the ending loops back to the start.
- **Attacking could be a last fight or only a last scene.** A fight needs a whole new place, so a scene is much less work. Either way, what the player noticed along the way should make them want to do it.
- **The settlements fit both.** They're the people who would help an attack, and theirs are the names on the orders after a promotion.
- **Stay with the tone.** The endings can show what the Collective did, but shouldn't explain it.
