package com.shdwfghtr.explore;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class ArmorSparksTest {
    @Test
    public void nothingShowsUntilArmorIsLost() {
        ArmorSparks sparks = new ArmorSparks();
        for(int i = 0; i < 100; i++) sparks.step();
        assertEquals(0, sparks.showing());
    }

    @Test
    public void theyCrackleForAMomentAndEnd() {
        ArmorSparks sparks = new ArmorSparks();
        sparks.crackle();
        assertEquals(2, sparks.showing());
        int bare = 0;
        for(int i = 0; i < ArmorSparks.CRACKLE_STEPS; i++) {
            sparks.step();
            bare = sparks.showing() == 0 ? bare + 1 : 0;
            assertTrue(bare <= ArmorSparks.GAP_MAX - ArmorSparks.LIFE);
            assertTrue(sparks.showing() <= ArmorSparks.MOST);
        }
        for(int i = 0; i < ArmorSparks.LIFE; i++) sparks.step();
        assertEquals(0, sparks.showing());
    }
}
