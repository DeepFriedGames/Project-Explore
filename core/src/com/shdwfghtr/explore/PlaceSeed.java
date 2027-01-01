package com.shdwfghtr.explore;

/** Numbers that only depend on a planet's seed and a place on it. When each place has its own, a change in one place
 *  doesn't change what is chosen in all the others. They're the same on every device. */
final class PlaceSeed {
    private PlaceSeed() { }

    /** A seed for what's at this place, counted in whatever fits: rooms or tiles. */
    static long at(long seed, int x, int y) {
        return mix(mix(mix(seed) + x) + y);
    }

    /** One seed for each name at the same place. */
    static long of(long seed, String name) {
        long mixed = mix(seed);
        for(int i = 0; i < name.length(); i++) mixed = mix(mixed + name.charAt(i));
        return mixed;
    }

    /** From 0 to 1, without the ends. */
    static double toChance(long seed) {
        return ((seed >>> 11) + 0.5) / (1L << 53);
    }

    /** Numbers that are close together come out far apart. From SplitMix64, by Guy Steele, Doug Lea and Christine Flood. */
    private static long mix(long z) {
        z += 0x9e3779b97f4a7c15L;
        z = (z ^ (z >>> 30)) * 0xbf58476d1ce4e5b9L;
        z = (z ^ (z >>> 27)) * 0x94d049bb133111ebL;
        return z ^ (z >>> 31);
    }
}
