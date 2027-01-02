package com.shdwfghtr.explore;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.MathUtils;
import com.shdwfghtr.asset.OptionsService;

import java.util.Random;

/** The air escaping from a hole in the suit after a hit: one particle of a single pixel for each unit of oxygen, in
 *  the step it's lost. They shoot out in a thin jet, slow down, drift up, turn darker and are gone. It's only for
 *  show. The hole is a place on the suit, so it goes wherever the player goes and turns round with them.
 *
 *  The particles that are out go up and down with the player, and to the side only with movement that the player
 *  isn't steering, such as a throw. So a hit that throws them doesn't bend the jet, and walking leaves a trail in the
 *  air. Everything is counted in game steps. */
class LeakBubbles {
    //what to tune. A step is a sixtieth of a second, and distances are the game's pixels
    static final int LIFE_MIN = 22, LIFE_MAX = 34;      //how long a particle lasts, in steps
    private static final float SPEED_MIN = 1.8f, SPEED_MAX = 2.4f; //out of the hole, in pixels a step
    private static final float DRAG = 0.92f;            //how much of that is left after each step. Nearer 1 goes further
    private static final float TILT = 45, SPREAD = 5;   //degrees up from straight out, and how far each side of that
    private static final float RISE_MIN = 0.001f, RISE_MAX = 0.008f; //how much faster one floats up with each step
    private static final float RISE_MOST = 0.2f;        //the fastest they float up
    private static final int SHOULDER_DOWN = 11;        //from the top of the player's picture to the shoulder
    private static final int BALL_TALL = 16, BALL_UP = 10; //pictures no taller are the morph ball, torn near its top
    private static final float HOLE_IN = 3;             //how far in from the side of the body the hole is
    private static final int SIZE = 1;                  //how wide and high a particle is
    //the light blue of the oxygen when it's breathed, and how bright the sprite's other pixels make it
    private static final Color COLOR = new Color(0.73f, 0.94f, 0.92f, 1);
    private static final float[] SHADES = {1, 0.86f, 0.72f}; //each particle gets one of these
    private static final float END = 0.25f;             //the last part of its life, in which it's darker
    private static final float END_SHADE = 0.65f;
    static final int MOST = 48;                         //at once. The oldest goes if there are more

    private static class Bubble {
        float x, y, lastX, lastY, dx, dy, rise, lift;
        int age, life;
        float shade;
    }

    private final Bubble[] bubbles = new Bubble[MOST];
    final Random random = new Random(); //its own, so the planet's numbers stay as they are
    private int next;
    private boolean owed; //a unit of oxygen has just gone, and its bubble hasn't
    private boolean front; //which side of the suit the hole is on

    LeakBubbles() {
        for(int i = 0; i < MOST; i++) bubbles[i] = new Bubble();
    }

    /** A hit tears a new hole.
     *  @param away the side to let the air out of, as -1 for left or 1 for right, or 0 if nothing says, which
     *              puts the hole in the player's back */
    void tear(float away, boolean facingLeft) {
        front = away != 0 && (away < 0) == facingLeft;
    }

    /** A unit of oxygen has leaked. Its bubble comes out in this step, once the player has moved. */
    void lose() {
        owed = true;
    }

    /** Called once for each step of play, after the player has moved.
     *  @param x the middle of the player, and y their feet
     *  @param tall the height of their picture
     *  @param movedX how far they went in this step, and movedY the same upwards
     *  @param steering whether the movement to the side is the player's own walking or jumping
     *  @return whether a bubble came out */
    boolean step(float x, float y, float width, float tall, boolean facingLeft, float movedX, float movedY,
                 boolean steering) {
        float alongX = steering ? 0 : movedX; //how far the particles that are out go with the player
        for(Bubble b : bubbles) {
            if(b.age >= b.life) continue;
            b.age++;
            b.lastX = b.x;
            b.lastY = b.y;
            b.x += b.dx + alongX;
            b.y += b.dy + b.rise + movedY;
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
        b.y = y + holeUp(tall);
        //drawn between two steps, it comes out of where the player is drawn
        b.lastX = b.x - movedX;
        b.lastY = b.y - movedY;
        //it leaves at this angle from the player however they're moving, so it starts with any speed of theirs that
        //it won't be carried along by
        b.dx = side * speed * MathUtils.cosDeg(angle) + movedX - alongX;
        b.dy = speed * MathUtils.sinDeg(angle);
        b.rise = 0;
        b.lift = MathUtils.lerp(RISE_MIN, RISE_MAX, random.nextFloat());
        b.age = 0;
        b.life = LIFE_MIN + random.nextInt(LIFE_MAX - LIFE_MIN + 1);
        b.shade = SHADES[random.nextInt(SHADES.length)];
        return true;
    }

    /** How far above their feet the hole is, for a player whose picture is this tall. */
    static float holeUp(float tall) {
        return tall > BALL_TALL ? tall - SHOULDER_DOWN : BALL_UP;
    }

    int showing() {
        int count = 0;
        for(Bubble b : bubbles) if(b.age < b.life) count++;
        return count;
    }

    /** @param pixel a white picture, which is drawn in each particle's color */
    void draw(Batch batch, Texture pixel, float blend) {
        float color = batch.getPackedColor();
        for(Bubble b : bubbles) {
            if(b.age >= b.life) continue;
            float shade = b.life - b.age > b.life * END ? b.shade : b.shade * END_SHADE;
            batch.setColor(COLOR.r * shade, COLOR.g * shade, COLOR.b * shade, 1);
            //on whole pixels of the planet, like everything else that's drawn there
            batch.draw(pixel, MathUtils.floor(MathUtils.lerp(b.lastX, b.x, blend)),
                    MathUtils.floor(MathUtils.lerp(b.lastY, b.y, blend)), SIZE, SIZE);
        }
        batch.setPackedColor(color);
    }
}
