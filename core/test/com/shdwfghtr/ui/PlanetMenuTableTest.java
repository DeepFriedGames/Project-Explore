package com.shdwfghtr.ui;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** Where the pause menu puts the map, so that a tip fits under it: 6 over the tip and 6 under it. */
public class PlanetMenuTableTest {
    /** The map is from 160 to 360, and may reach 420. */
    private static float lift(float textTop, float lift) {
        return PlanetMenuTable.liftForTip(160, 360, textTop, 420, 15, lift);
    }

    @Test
    public void mapStaysWhereThereIsRoom() {
        assertEquals(0, lift(100, 0), 0);
        assertEquals(0, lift(133, 0), 0); //just enough
    }

    @Test
    public void mapMovesUpNoFurtherThanNeeded() {
        assertEquals(7, lift(140, 0), 0);
        assertEquals(60, lift(193, 0), 0); //up to the title
    }

    @Test
    public void liftForTheListIsKept() {
        assertEquals(20, lift(140, 20), 0);
    }

    @Test
    public void noTipWithoutRoom() {
        assertEquals(-1, lift(194, 0), 0);
    }
}
