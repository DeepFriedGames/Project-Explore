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

    public static long getBossPayment(World world) {
        return BOSS_MIDASIUM * getMultiplier(world.index);
    }
}
