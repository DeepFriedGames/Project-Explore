package com.shdwfghtr.explore;

/** How plainly each type of planet leads the player, which depends on the type's stage in docs/ECONOMY.md and
 *  docs/WORLDS.md. All lengths are in tiles. To give another type its signs, draw its row in atlas/Signs.png, add it to
 *  atlas/Signs.atlas, and add it here. */
enum SignStyle {
    /** Early worlds: a line that winds about the way, with side shoots, and gaps now and then. */
    EARLY(true, false, 24, 10, 24, 2, 8),
    /** Mid worlds: pieces along the surfaces about the way, which strays further from it, with long gaps. */
    MID(false, false, 48, 4, 9, 10, 20),
    /** Late worlds: like mid worlds, but the way may lead nowhere good. */
    LATE(false, true, 48, 4, 9, 10, 20);

    final boolean joined, mayLie;
    final int wander; //the most that a tile can cost extra. The higher it is, the further the line strays
    final int minRun, maxRun, minGap, maxGap;

    SignStyle(boolean joined, boolean mayLie, int wander, int minRun, int maxRun, int minGap, int maxGap) {
        this.joined = joined;
        this.mayLie = mayLie;
        this.wander = wander;
        this.minRun = minRun;
        this.maxRun = maxRun;
        this.minGap = minGap;
        this.maxGap = maxGap;
    }

    /** Null for a type that has no signs yet. The late worlds, gaseous (3) and aquatic (6), get LATE once they have
     *  their pictures. */
    static SignStyle of(int index) {
        switch(index) {
            case 0: return EARLY; //terran
            case 2: return MID; //ringed
            default: return null;
        }
    }
}
