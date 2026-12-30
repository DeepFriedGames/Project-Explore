package com.shdwfghtr.explore;

import com.badlogic.gdx.math.Vector2;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class DoorCrossingTest {
    private final Vector2 view = new Vector2();

    @Test
    public void shutsThenMovesUpThenAcrossThenOpens() {
        DoorCrossing crossing = new DoorCrossing(true, 0, 0, 480, 50);
        assertEquals(1, crossing.getOpening(), 0);
        for(int i = 0; i < DoorCrossing.CLOSE_STEPS; i++) crossing.step();
        assertEquals(0, crossing.getOpening(), 0);
        assertEquals(new Vector2(0, 0), crossing.getView(view));
        for(int i = 0; i < DoorCrossing.ACROSS_STEPS; i++) crossing.step();
        assertEquals(new Vector2(0, 50), crossing.getView(view));
        for(int i = 0; i < DoorCrossing.ALONG_STEPS; i++) crossing.step();
        assertEquals(new Vector2(480, 50), crossing.getView(view));
        assertEquals(0, crossing.getOpening(), 0);
        for(int i = 0; i < DoorCrossing.OPEN_STEPS; i++) crossing.step();
        assertEquals(1, crossing.getOpening(), 0);
        assertTrue(crossing.isDone());
    }

    @Test
    public void upAndDownMovesSidewaysFirst() {
        DoorCrossing crossing = new DoorCrossing(false, 0, 0, 100, 270);
        for(int i = 0; i < DoorCrossing.CLOSE_STEPS + DoorCrossing.ACROSS_STEPS; i++) crossing.step();
        assertEquals(new Vector2(100, 0), crossing.getView(view));
    }

    @Test
    public void takesAboutHalfASecondAndLessIfTheViewIsAlreadyLevel() {
        DoorCrossing bent = new DoorCrossing(true, 0, 0, 480, 50), level = new DoorCrossing(true, 0, 0, 480, 0);
        assertTrue(bent.getSteps() <= 36);
        assertEquals(bent.getSteps() - DoorCrossing.ACROSS_STEPS, level.getSteps());
    }
}
