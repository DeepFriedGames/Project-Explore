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

    /** One that gives the same jet every time. */
    private static LeakBubbles seeded() {
        LeakBubbles bubbles = new LeakBubbles();
        bubbles.random.setSeed(1);
        return bubbles;
    }

    @Before
    public void setUp() {
        FakeGdx.install();
        OptionsService.setParticlesEnabled(true);
        air.bubbles.random.setSeed(1);
    }

    /** Runs the leak and the bubbles as the game does, and returns how many bubbles came out. */
    private int play(int steps) {
        int released = 0;
        for(int i = 0; i < steps; i++) {
            boolean lost = air.leakStep();
            boolean bubble = air.bubbles.step(0, 0, 10, 30, false, 0, 0, false);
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
        List<float[]> drawn = draw();
        assertEquals(8, drawn.size());
        for(float[] pixel : drawn) {
            assertEquals(1, pixel[2], 0); //wide
            assertEquals(1, pixel[3], 0); //high
        }
    }

    @Test
    public void theHoleIsAtTheShoulderAndTheJetGoesUpAndAway() {
        for(boolean left : new boolean[]{false, true}) {
            for(int away = -1; away <= 1; away += 2) {
                LeakBubbles bubbles = seeded();
                bubbles.tear(away, left);
                bubbles.lose();
                bubbles.step(100, 50, 10, 32, left, 0, 0, false);
                float[] start = draw(bubbles).get(0);
                assertEquals(100 + 2 * away, start[0], 0); //3 pixels in from the side of a body 10 wide
                assertEquals(50 + 21, start[1], 0);
                for(int i = 0; i < 6; i++) bubbles.step(100, 50, 10, 32, left, 0, 0, false);
                float[] later = draw(bubbles).get(0);
                float out = (later[0] - start[0]) * away, up = later[1] - start[1];
                assertTrue(out > 4);
                assertEquals(1, up / out, 0.4f); //45 degrees, give or take the spread and the pixel grid
            }
        }
    }

    @Test
    public void aThrowDoesNotBendTheJet() {
        for(int away = -1; away <= 1; away += 2) {
            LeakBubbles bubbles = seeded();
            bubbles.tear(away, false);
            bubbles.lose();
            float x = 100, y = 50;
            bubbles.step(x, y, 10, 32, false, 0, 0, false);
            for(int step = 1; step <= 20; step++) { //up and back down, as a crawler throws them
                float movedX = away * 1.1f, movedY = 1.9f - 0.19f * step;
                x += movedX;
                y += movedY;
                bubbles.step(x, y, 10, 32, false, movedX, movedY, false);
                if(step < 5) continue; //too close to the hole for whole pixels to have an angle
                float[] pixel = draw(bubbles).get(0);
                double angle = Math.toDegrees(Math.atan2(pixel[1] - (y + 21), (pixel[0] - x) * away));
                assertEquals("after " + step + " steps", 45, angle, 10);
            }
        }
    }

    @Test
    public void walkingLeavesThePixelsInTheAir() {
        LeakBubbles walked = seeded(), stood = seeded(); //the same random numbers
        walked.lose();
        stood.lose();
        walked.step(100, 50, 10, 32, false, 0, 0, true);
        stood.step(100, 50, 10, 32, false, 0, 0, false);
        for(int step = 1; step <= 10; step++) {
            walked.step(100 + step, 50, 10, 32, false, 1, 0, true);
            stood.step(100, 50, 10, 32, false, 0, 0, false);
        }
        assertEquals(draw(stood).get(0)[0], draw(walked).get(0)[0], 0);
    }

    @Test
    public void theMorphBallLeaksNearItsTop() {
        LeakBubbles bubbles = seeded();
        bubbles.lose();
        bubbles.step(100, 50, 10, 16, false, 0, 0, false);
        assertEquals(50 + 10, draw(bubbles).get(0)[1], 0);
    }

    private List<float[]> draw() {
        return draw(air.bubbles);
    }

    /** Where each particle is drawn, and how large. Fails if one isn't opaque. */
    private List<float[]> draw(LeakBubbles bubbles) {
        final List<float[]> drawn = new ArrayList<float[]>();
        final float[] alpha = new float[1];
        bubbles.draw((Batch) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{Batch.class},
                new InvocationHandler() {
            @Override
            public Object invoke(Object proxy, Method method, Object[] args) {
                if(method.getName().equals("setColor") && args.length == 4) alpha[0] = (Float) args[3];
                if(method.getName().equals("draw")) {
                    assertEquals(1, alpha[0], 0);
                    drawn.add(new float[]{(Float) args[1], (Float) args[2], (Float) args[3], (Float) args[4]});
                }
                return method.getReturnType() == float.class ? 0f : null;
            }
        }), null, 1);
        return drawn;
    }

    @Test
    public void thereIsRoomForAWholeJet() {
        assertTrue(LeakBubbles.MOST >= LeakBubbles.LIFE_MAX / Atmosphere.LEAK_STEPS_PER_UNIT + 1);
    }
}
