package com.shdwfghtr.explore;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.shdwfghtr.asset.OptionsService;

import java.util.Random;

/** The air escaping from a hole in the suit after a hit: one bubble for each unit of oxygen, in the step it's lost.
 *  They shoot out in a narrow jet, slow down, drift up and fade. It's only for show. The hole is a place on the suit,
 *  so it goes wherever the player goes and turns round with them, and the bubbles that are out stay in the air.
 *  Everything is counted in game steps. */
class LeakBubbles {
    //what to tune. A step is a sixtieth of a second, and distances are the game's pixels
    static final int LIFE_MIN = 30, LIFE_MAX = 42;      //how long a bubble lasts, in steps
    private static final float SPEED_MIN = 2.1f, SPEED_MAX = 4.2f; //out of the hole, in pixels a step
    private static final float DRAG = 0.9f;             //how much of that is left after each step. Nearer 1 goes further
    private static final float TILT = 5, SPREAD = 11;   //degrees the jet points up, and how far each side of that
    private static final float RISE_MIN = 0.004f, RISE_MAX = 0.022f; //how much faster one floats up with each step
    private static final float RISE_MOST = 0.5f;        //the fastest they float up
    private static final float WOBBLE = 0.35f;          //how far they jiggle to each side once they've slowed down
    private static final int SPECK = 5, SMALL = 13;     //steps before a speck turns into a bubble, and a small one grows
    private static final int SPECK_SIZE = 3, SMALL_SIZE = 4, BIG_MIN = 4, BIG_MAX = 6; //how wide they're drawn
    private static final float STREAK_SPEED = 0.9f;     //faster than this, a bubble leaves a short streak
    private static final float FADE = 0.6f;             //the last part of its life, in which it fades away
    private static final float HOLE_LOW = 0.4f, HOLE_HIGH = 0.65f; //how far up the body a hit can tear the suit
    private static final float HOLE_IN = 2;             //how far in from the side of the body the hole is
    private static final Color COLOR = new Color(0.73f, 0.94f, 0.92f, 1); //the same as the oxygen when it's breathed
    static final int MOST = 48;                         //at once. The oldest goes if there are more

    private static class Bubble {
        float x, y, lastX, lastY, dx, dy, rise, lift;
        int age, life, size;
    }

    private final Bubble[] bubbles = new Bubble[MOST];
    private final Random random = new Random(); //its own, so the planet's numbers stay as they are
    private int next;
    private boolean owed; //a unit of oxygen has just gone, and its bubble hasn't
    private boolean front; //which side of the suit the hole is on
    private float height = (HOLE_LOW + HOLE_HIGH) / 2;

    LeakBubbles() {
        for(int i = 0; i < MOST; i++) bubbles[i] = new Bubble();
    }

    /** A hit tears a new hole.
     *  @param away the side to let the air out of, as -1 for left or 1 for right, or 0 if nothing says, which
     *              puts the hole in the player's back */
    void tear(float away, boolean facingLeft) {
        front = away != 0 && (away < 0) == facingLeft;
        height = HOLE_LOW + random.nextFloat() * (HOLE_HIGH - HOLE_LOW);
    }

    /** A unit of oxygen has leaked. Its bubble comes out in this step, once the player has moved. */
    void lose() {
        owed = true;
    }

    /** Called once for each step of play, after the player has moved.
     *  @param x the middle of the player, and y their feet
     *  @param movedX how far they went in this step, and movedY the same upwards
     *  @return whether a bubble came out */
    boolean step(float x, float y, float width, float tall, boolean facingLeft, float movedX, float movedY) {
        for(Bubble b : bubbles) {
            if(b.age >= b.life) continue;
            b.age++;
            b.lastX = b.x;
            b.lastY = b.y;
            b.x += b.dx;
            if(b.age >= SMALL) b.x += (random.nextFloat() * 2 - 1) * WOBBLE;
            b.y += b.dy + b.rise;
            b.dx *= DRAG;
            b.dy *= DRAG;
            b.rise = Math.min(b.rise + b.lift, RISE_MOST);
        }

        if(!owed) return false;
        owed = false;
        if(!OptionsService.areParticlesEnabled()) return false;

        float side = front != facingLeft ? 1 : -1; //1 is to the right
        float angle = TILT + (random.nextFloat() * 2 - 1) * SPREAD;
        float speed = MathUtils.lerp(SPEED_MIN, SPEED_MAX, random.nextFloat());
        Bubble b = bubbles[next];
        next = (next + 1) % MOST;
        b.x = x + side * (width / 2 - HOLE_IN);
        b.y = y + tall * height;
        //drawn between two steps, it comes out of where the player is drawn
        b.lastX = b.x - movedX;
        b.lastY = b.y - movedY;
        //someone moving the way the jet points would run into it, so it leaves that much faster
        b.dx = side * speed * MathUtils.cosDeg(angle) + (movedX * side > 0 ? movedX : 0);
        b.dy = speed * MathUtils.sinDeg(angle);
        b.rise = 0;
        b.lift = MathUtils.lerp(RISE_MIN, RISE_MAX, random.nextFloat());
        b.age = 0;
        b.life = LIFE_MIN + random.nextInt(LIFE_MAX - LIFE_MIN + 1);
        b.size = BIG_MIN + random.nextInt(BIG_MAX - BIG_MIN + 1);
        return true;
    }

    int showing() {
        int count = 0;
        for(Bubble b : bubbles) if(b.age < b.life) count++;
        return count;
    }

    void draw(Batch batch, TextureRegion speck, TextureRegion bubble, float blend) {
        float color = batch.getPackedColor();
        for(Bubble b : bubbles) {
            if(b.age >= b.life) continue;
            float x = MathUtils.lerp(b.lastX, b.x, blend), y = MathUtils.lerp(b.lastY, b.y, blend);
            float alpha = Math.min(1, (b.life - b.age) / (b.life * FADE));
            if(b.age > 0 && Math.abs(b.dx) > STREAK_SPEED) {
                //halfway back to where it was, and all the way, which joins the jet up
                batch.setColor(COLOR.r, COLOR.g, COLOR.b, alpha * 0.6f);
                draw(batch, speck, (x + b.lastX) / 2, (y + b.lastY) / 2, SPECK_SIZE);
                batch.setColor(COLOR.r, COLOR.g, COLOR.b, alpha * 0.35f);
                draw(batch, speck, b.lastX, b.lastY, SPECK_SIZE);
            }
            batch.setColor(COLOR.r, COLOR.g, COLOR.b, alpha);
            if(b.age < SPECK) draw(batch, speck, x, y, SPECK_SIZE);
            else draw(batch, bubble, x, y, b.age < SMALL ? SMALL_SIZE : b.size);
        }
        batch.setPackedColor(color);
    }

    private static void draw(Batch batch, TextureRegion picture, float x, float y, int size) {
        batch.draw(picture, x - size / 2f, y - size / 2f, size, size);
    }
}
