package com.shdwfghtr.explore;

import com.badlogic.gdx.math.Vector2;

/** The short freeze as the player goes through a door into the next room: the door shuts, the view moves over, first
 *  across the way they're going and then along it, and the door opens again. It only works out the timing, in steps of
 *  the game, of which there are 60 in a second. */
public class DoorCrossing {
    static final int CLOSE_STEPS = 6,  //the door shutting
            ACROSS_STEPS = 8,  //the view moving across the way the player is going. Left out if it doesn't need to
            ALONG_STEPS = 12,  //the view moving the way they're going
            OPEN_STEPS = 6;    //the door opening

    private final float fromX, fromY, toX, toY;
    private final boolean sideways;  //whether the player is going left or right, and not up or down
    private final int acrossSteps;
    private int step;

    public DoorCrossing(boolean sideways, float fromX, float fromY, float toX, float toY) {
        this.sideways = sideways;
        this.fromX = fromX;
        this.fromY = fromY;
        this.toX = toX;
        this.toY = toY;
        acrossSteps = Math.abs(sideways ? toY - fromY : toX - fromX) < 1 ? 0 : ACROSS_STEPS;
    }

    public void step() {
        if(!isDone()) step++;
    }

    public boolean isDone() {
        return step >= getSteps();
    }

    public int getSteps() {
        return CLOSE_STEPS + acrossSteps + ALONG_STEPS + OPEN_STEPS;
    }

    /** Where the middle of the view belongs now. */
    public Vector2 getView(Vector2 view) {
        float across = ease(step - CLOSE_STEPS, acrossSteps), along = ease(step - CLOSE_STEPS - acrossSteps, ALONG_STEPS);
        float x = sideways ? along : across, y = sideways ? across : along;
        return view.set(fromX + (toX - fromX) * x, fromY + (toY - fromY) * y);
    }

    /** How far the door is open, from 0 for shut to 1. */
    public float getOpening() {
        if(step < CLOSE_STEPS) return 1 - (float) step / CLOSE_STEPS;
        return Math.max(0, step - (getSteps() - OPEN_STEPS)) / (float) OPEN_STEPS;
    }

    /** Whether the door starts to open in this step, for its sound. */
    public boolean isOpening() {
        return step == getSteps() - OPEN_STEPS + 1;
    }

    /** From 0 to 1, starting and stopping gently. */
    private static float ease(int step, int steps) {
        if(steps == 0) return 1;
        float t = Math.max(0, Math.min(1, (float) step / steps));
        return t * t * (3 - 2 * t);
    }
}
