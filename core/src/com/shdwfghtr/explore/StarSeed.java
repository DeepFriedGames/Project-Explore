package com.shdwfghtr.explore;

/** Each run has one seed, and every star that it visits gets a seed of its own from that. So the same run seed always
 *  leads to the same stars, in the same order. */
public final class StarSeed {
    private StarSeed() { }

    /** @param star how many stars came before it. The first has the run's own seed. */
    public static long of(long runSeed, int star) {
        return star == 0 ? runSeed : PlaceSeed.at(runSeed, star, 0);
    }
}
