package com.shdwfghtr.explore;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.shdwfghtr.FakeGdx;
import com.shdwfghtr.asset.OptionsService;

import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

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
    public void eachParticleIsDrawnOnceAsOneOpaquePixel() {
        air.leak(8, "crawler");
        play(8 * Atmosphere.LEAK_STEPS_PER_UNIT);
        final List<Object[]> drawn = new ArrayList<Object[]>();
        final float[] alpha = new float[1];
        air.bubbles.draw((Batch) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{Batch.class},
                new InvocationHandler() {
            @Override
            public Object invoke(Object proxy, Method method, Object[] args) {
                if(method.getName().equals("setColor") && args.length == 4) alpha[0] = (Float) args[3];
                if(method.getName().equals("draw")) {
                    assertEquals(1, alpha[0], 0);
                    drawn.add(args);
                }
                return method.getReturnType() == float.class ? 0f : null;
            }
        }), null, 1);
        assertEquals(8, drawn.size());
        for(Object[] call : drawn) {
            assertEquals(1, (Float) call[3], 0); //wide
            assertEquals(1, (Float) call[4], 0); //high
        }
    }

    @Test
    public void thereIsRoomForAWholeJet() {
        assertTrue(LeakBubbles.MOST >= LeakBubbles.LIFE_MAX / Atmosphere.LEAK_STEPS_PER_UNIT + 1);
    }
}
