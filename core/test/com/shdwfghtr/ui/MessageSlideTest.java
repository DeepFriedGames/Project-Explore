package com.shdwfghtr.ui;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class MessageSlideTest {
    /** Steps until something changes, and says how many seconds that took. */
    private static float until(MessageSlide slide, MessageSlide.Change change, int messages, int fps) {
        for(int steps = 1; steps < 10 * fps; steps++)
            if(slide.step(1f / fps, messages) == change) return steps / (float) fps;
        throw new AssertionError("no " + change);
    }

    @Test
    public void slidesAreOnTopOfTheReadingTime() {
        for(int fps : new int[] {60, 120}) {
            MessageSlide slide = new MessageSlide();
            until(slide, MessageSlide.Change.SHOW, 1, fps);
            assertEquals(0, slide.getShown(), 0);
            assertEquals(MessageSlide.SLIDE + MessageSlide.HOLD,
                    until(slide, MessageSlide.Change.DONE, 1, fps), 0.03f);
        }
    }

    @Test
    public void theNextOneTakesItsPlaceInFullViewForAsLong() {
        MessageSlide slide = new MessageSlide();
        until(slide, MessageSlide.Change.SHOW, 2, 60);
        until(slide, MessageSlide.Change.NEXT, 2, 60);
        assertEquals(1, slide.getShown(), 0);
        assertEquals(MessageSlide.HOLD, until(slide, MessageSlide.Change.DONE, 1, 60), 0.03f);
    }

    @Test
    public void oneThatArrivesWhileLeavingComesDownAfter() {
        MessageSlide slide = new MessageSlide();
        until(slide, MessageSlide.Change.SHOW, 1, 60);
        until(slide, MessageSlide.Change.DONE, 1, 60);
        assertEquals(MessageSlide.SLIDE, until(slide, MessageSlide.Change.SHOW, 1, 60), 0.05f);
    }

    @Test
    public void aFreezeDoesNotCountAsReadingTime() {
        MessageSlide slide = new MessageSlide();
        until(slide, MessageSlide.Change.SHOW, 1, 60);
        assertEquals(MessageSlide.Change.NONE, slide.step(10, 1));
        assertEquals(MessageSlide.SLIDE + MessageSlide.HOLD, until(slide, MessageSlide.Change.DONE, 1, 60), 0.1f);
    }
}
