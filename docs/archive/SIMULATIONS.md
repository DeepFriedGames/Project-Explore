# Project-Explore: Economy Simulations

*Archived 27 December 2026. The full working behind the numbers in [ECONOMY.md](../ECONOMY.md), which wins wherever the two differ. The first estimate of 12 planets was replaced by the later one of about 16.*

## First estimate: an example that works

These are example numbers, run through a small simulation. A real planet has never been timed.

| Stage | A planet pays | To save for | Planets needed |
|---|---|---|---|
| **Early** | 100 | Generator, 500 | 5 |
| **Mid** | 100 thousand | Nautilus, 2 million | 5 |
| **Late** | 100 million | Terra Firma, 1 billion | 2 |

**That's 12 planets, then Gaseous, if the right planet is always there.** With real star systems it's closer to 16 in total. See the second estimate below. It assumes a boss's payout is part of what a planet pays, every jump costs a tenth of that, and the player buys only collecting tools. Each tool level adds the same 100%. The first costs 150, and each one after costs five times more. Money spent on other boosts makes the run longer.

**What the simulation showed:**

- **The steps between stages matter most.** With steps of 100 times instead of 1,000, the same prices take 167 planets.
- **Tools matter a lot too.** Without them, the run takes 41 planets instead of 12.
- **Keep the late stage short.** Aquatic is the only world that pays late money before the Terra Firma, so a long wait there means the same kind of world again and again.

## Second estimate: with real star systems

Each result comes from 20,000 pretend runs, using the example prices in the first estimate. **The odds of surviving a planet are guesses,** because no real player has been measured. Trust the comparisons more than the exact numbers.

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
