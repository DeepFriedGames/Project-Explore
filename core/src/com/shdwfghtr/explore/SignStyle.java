package com.shdwfghtr.explore;

/** How plainly each type of planet leads the player. The plan is in docs/WORLDS.md. To give another type its signs, draw
 *  its row in atlas/Signs.png, add it to atlas/Signs.atlas, and add it here. */
enum SignStyle {
    /** Early worlds: all along the way. */
    PLAIN(true, false),
    /** Mid worlds: only where the player has a choice. */
    AT_FORKS(false, true);

    final boolean everywhere, flowers;

    SignStyle(boolean everywhere, boolean flowers) {
        this.everywhere = everywhere;
        this.flowers = flowers;
    }

    /** Null for a type that has no signs yet. */
    static SignStyle of(int index) {
        switch(index) {
            case 0: return PLAIN; //terran
            case 2: return AT_FORKS; //ringed
            default: return null;
        }
    }
}
