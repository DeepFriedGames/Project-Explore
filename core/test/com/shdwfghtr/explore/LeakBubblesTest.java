package com.shdwfghtr.explore;

import com.shdwfghtr.FakeGdx;
import com.shdwfghtr.asset.OptionsService;

import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class LeakBubblesTest {
    private final Air air = new Air(null); //leaking needs no planet

    @Before
    public void setUp() {
        FakeGdx.install();
        OptionsService.setParticlesEnabled(true);
    }

    /** Runs the leak and the bubbles as the game does, and returns how many bubbles came out. */
    private int play(int steps) {
        int released = 0;
        for(int i = 0; i < steps; i++) {
            boolean lost = air.leakStep();
            boolean bubble = air.bubbles.step(0, 0, 10, 30, false, 0, 0);
            assertEquals("a bubble in the step that a unit is lost, and in no other", lost && particles(), bubble);
            if(bubble) released++;
        }
        return released;
    }

    private static boolean particles() {
        return OptionsService.areParticlesEnabled();
    }

    @Test
    public void oneBubbleForEachUnitAndThenTheJetStops() {
        air.leak(18, "wasp");
        assertEquals(18, play(18 * Atmosphere.LEAK_STEPS_PER_UNIT));
        assertEquals(0, play(100));
        assertEquals(0, air.bubbles.showing()); //the last have faded
    }

    @Test
    public void aSecondHitMakesTheJetLonger() {
        air.leak(8, "crawler");
        int first = play(5);
        air.leak(2, "gnats");
        assertEquals(10, first + play(100));
    }

    @Test
    public void nothingComesOutWithParticlesOff() {
        OptionsService.setParticlesEnabled(false);
        air.leak(18, "wasp");
        assertEquals(0, play(100));
        assertEquals(0, air.bubbles.showing());
        OptionsService.setParticlesEnabled(true);
    }

    @Test
    public void thereIsRoomForAWholeJet() {
        assertTrue(LeakBubbles.MOST >= LeakBubbles.LIFE_MAX / Atmosphere.LEAK_STEPS_PER_UNIT + 1);
    }
}
