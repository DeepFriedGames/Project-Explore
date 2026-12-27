package com.shdwfghtr.explore;

/** How much midasium everything pays. Change the numbers here; docs/ECONOMY.md has the plan behind them.
 *  A normal planet holds about 34 gold blocks (from 11 to 70), so an early one pays about 100 with its boss. */
public class Economy {
    /** From one gold block, before the planet type multiplies it. */
    public static final long BLOCK_MIDASIUM = 2;
    /** From a beaten boss, before the planet type multiplies it. It's always exactly this much. */
    public static final long BOSS_MIDASIUM = 30;
    /** A dying boss throws out its payment in pieces of this size. What isn't caught is paid when it's gone. */
    public static final long BOSS_PIECES = 10;
    public static final long EARLY = 1, MID = 3, LATE = 3;

    //what the Collective charges. None of it is paid back
    public static final long GENERATOR_PRICE = 500;
    /** The plan's 50 thousand is for the full game, where mid planets pay 100 thousand. Here early planets pay about
     *  100 and Ringed ones about 300, so this is what suits those. */
    public static final long BELL_JAR_PRICE = 1500;
    /** Shown in the shop from the start, though they can't be bought yet. */
    public static final long NAUTILUS_PRICE = 2000000L, TERRA_FIRMA_PRICE = 1000000000L;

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

    public static long getBossPayment(World world) {
        return BOSS_MIDASIUM * getMultiplier(world.index);
    }
}
