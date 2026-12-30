package com.shdwfghtr.explore;

/** How much midasium everything pays. Change the numbers here; docs/ECONOMY.md has the plan behind them.
 *  Every planet holds at least GOLD_BLOCKS of them, so an early one pays 500 without having to find them all (#165). */
public class Economy {
    /** From one gold block, before the planet type multiplies it. */
    public static final long BLOCK_MIDASIUM = 10;
    /** From a beaten boss, before the planet type multiplies it. It's always exactly this much. */
    public static final long BOSS_MIDASIUM = 200;
    /** For an upgrade that the player has already, before the planet type multiplies it. It's sold as it's found. */
    public static final long DUPLICATE_MIDASIUM = 100;
    /** A dying boss throws out its payment in this many pieces, which stay until they're picked up. */
    public static final int BOSS_PIECES = 20;
    //what a beaten creature drops is in assets/drops.txt, and the planet type doesn't multiply it
    /** Blocks are added where the player can get to until a planet has this many, and always at least MORE_BLOCKS. */
    static final int GOLD_BLOCKS = 50, MORE_BLOCKS = 15;
    /** So many of these are at the end of each branch that has no upgrade the player can carry out (#153). */
    static final int BRANCH_BLOCKS = 8;
    public static final long EARLY = 1, MID = 3, LATE = 3;

    //what the Collective charges. None of it is paid back
    public static final long GENERATOR_PRICE = 500;
    /** The plan's 50 thousand is for the full game, where mid planets pay 100 thousand. Here early planets pay about
     *  700 and Ringed ones about 2,000. */
    public static final long BELL_JAR_PRICE = 1500;
    /** Paying this wins the game. */
    public static final long RETIRE_PRICE = 5000;
    //LATER: the Nautilus (2,000,000) comes with Aquatic worlds, and the Terra Firma (1,000,000,000) with Gaseous ones.
    //Until those are built, neither would do anything, so the shop leaves them out. See docs/ROADMAP.md, milestone 4

    /** How much more a planet of this type pays. */
    public static long getMultiplier(int planetType) {
        String type = World.getType(planetType);
        if(type.equals("planet_rocky") || type.equals("planet_ringed") || type.equals("planet_barren")) return MID;
        if(type.equals("planet_gaseous") || type.equals("planet_aquatic")) return LATE;
        return EARLY;
    }

    public static long getBlockValue(World world) {
        return BLOCK_MIDASIUM * getMultiplier(world.index);
    }

    /** The midasium that lies where a planet used to keep a gravity suit: as much as its boss would pay. */
    public static long getCacheValue(World world) {
        return getBossPayment(world);
    }

    public static long getDuplicateValue(World world) {
        return DUPLICATE_MIDASIUM * getMultiplier(world.index);
    }

    /** Which upgrades a planet of this type gets. */
    public static Upgrade.Stage getStage(int planetType) {
        return getMultiplier(planetType) == EARLY ? Upgrade.Stage.EARLY : Upgrade.Stage.MID;
    }

    public static long getBossPayment(World world) {
        return BOSS_MIDASIUM * getMultiplier(world.index);
    }
}
