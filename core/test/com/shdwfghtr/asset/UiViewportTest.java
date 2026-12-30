package com.shdwfghtr.asset;

import com.badlogic.gdx.utils.viewport.Viewport;
import com.shdwfghtr.FakeGdx;
import org.junit.BeforeClass;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class UiViewportTest {
    @BeforeClass
    public static void install() {
        FakeGdx.install();
    }

    /** How many screen pixels one unit of the interface covers. */
    private static float scale(int width, int height) {
        Viewport viewport = new UserInterfaceService.UiViewport();
        viewport.update(width, height, false);
        return viewport.getScreenWidth() / viewport.getWorldWidth();
    }

    @Test
    public void neverShrinksTheInterface() {
        int[][] screens = {{640, 480}, {800, 480}, {800, 600}, {1280, 400}, {480, 800}};
        for(int[] screen : screens)
            assertEquals(screen[0] + "x" + screen[1], 1, scale(screen[0], screen[1]), 0.001f);
    }

    @Test
    public void stillGrowsOnLargerScreens() {
        assertEquals(1, scale(816, 510), 0.001f);
        assertTrue(scale(960, 540) > 1.05f);
        assertEquals(2, scale(1632, 1020), 0.001f);
    }

    /** A window that was small and grows again gets the usual layout back. */
    @Test
    public void growsBackAfterBeingSmall() {
        Viewport viewport = new UserInterfaceService.UiViewport();
        viewport.update(640, 480, false);
        assertEquals(640, viewport.getWorldWidth(), 0.001f);
        viewport.update(1632, 1020, false);
        assertEquals(816, viewport.getWorldWidth(), 0.001f);
        assertEquals(510, viewport.getWorldHeight(), 0.001f);
    }
}
