package com.shdwfghtr.explore;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class SuitSparksTest {
    @Test
    public void nothingShowsWhileNoOxygenGetsOut() {
        SuitSparks sparks = new SuitSparks();
        for(int i = 0; i < 100; i++) sparks.step(false);
        assertEquals(0, sparks.showing());
    }

    @Test
    public void aLeakNeverLeavesTheSuitBareForLong() {
        SuitSparks sparks = new SuitSparks();
        sparks.burst();
        int bare = 0, longest = 0;
        for(int i = 0; i < 600; i++) {
            sparks.step(true);
            bare = sparks.showing() == 0 ? bare + 1 : 0;
            longest = Math.max(longest, bare);
            assertTrue(sparks.showing() <= SuitSparks.MOST);
        }
        assertTrue(longest <= SuitSparks.GAP_MAX - SuitSparks.LIFE);
    }

    @Test
    public void theyEndWithTheLeak() {
        SuitSparks sparks = new SuitSparks();
        sparks.burst();
        for(int i = 0; i < 100; i++) sparks.step(true);
        for(int i = 0; i < SuitSparks.LIFE; i++) sparks.step(false);
        assertEquals(0, sparks.showing());
    }

    @Test
    public void aUnitOfOxygenMakesAShortCrackle() {
        SuitSparks sparks = new SuitSparks();
        sparks.puff();
        sparks.step(false);
        assertTrue(sparks.showing() > 0);
        for(int i = 0; i < SuitSparks.BREATH_STEPS + SuitSparks.LIFE; i++) sparks.step(false);
        assertEquals(0, sparks.showing());
    }
}
