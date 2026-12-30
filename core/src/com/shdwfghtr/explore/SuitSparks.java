package com.shdwfghtr.explore;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import com.shdwfghtr.entity.Player;

import java.util.Random;

/** The electricity that crackles over the suit when oxygen gets out of it: for a moment with each unit that's used
 *  up, and all the time while the suit is torn. It's only for show. Each spark remembers where it is on the
 *  player's body, not on the planet, so it goes wherever they go. Everything is counted in game steps. */
class SuitSparks {
    //what to tune. A step is a sixtieth of a second
    static final int LIFE = 8;                      //how long a spark lasts. The second half shows it breaking up
    static final int GAP_MIN = 3, GAP_MAX = 10;     //from one spark to the next
    static final int MOST = 3;                      //on the suit at once
    static final int BREATH_STEPS = 18;             //how long it crackles for a unit of oxygen
    private static final float SPREAD = 1.2f;       //how far across they can be, where 1 is the body's width
    private static final float LOW = 0.2f, HIGH = 0.85f; //how far up the body, from the feet to the head
    private static final int SHAPES = 4, SIZE = 9;  //of the pictures, from docs/art-drafts/suit_spark.py

    private static class Spark {
        float across, up; //across is from the middle, to the front of the player
        int shape, age = LIFE;
        boolean mirrored;
    }

    private final Spark[] sparks = new Spark[MOST];
    private final Random random = new Random(); //its own, so the planet's numbers stay as they are
    private int next, wait, left; //left is of a short crackle

    SuitSparks() {
        for(int i = 0; i < MOST; i++) sparks[i] = new Spark();
    }

    /** Called once for each step of play. */
    void step(boolean leaking) {
        for(Spark spark : sparks) if(spark.age < LIFE) spark.age++;
        if(left > 0) left--;
        if(!leaking && left == 0) wait = 0; //no new ones, and those showing finish
        else if(wait > 0) wait--;
        else {
            add();
            wait = GAP_MIN + random.nextInt(GAP_MAX - GAP_MIN + 1) - 1;
        }
    }

    /** A unit of oxygen has gone: a short crackle. */
    void puff() {
        left = BREATH_STEPS;
    }

    /** A new tear: two at once, so the hit is seen to do it. */
    void burst() {
        add();
        add();
        wait = GAP_MIN;
    }

    private void add() {
        Spark spark = sparks[next];
        next = (next + 1) % MOST;
        spark.across = (random.nextFloat() - 0.5f) * SPREAD;
        spark.up = LOW + random.nextFloat() * (HIGH - LOW);
        spark.shape = random.nextInt(SHAPES);
        spark.mirrored = random.nextBoolean();
        spark.age = 0;
    }

    int showing() {
        int count = 0;
        for(Spark spark : sparks) if(spark.age < LIFE) count++;
        return count;
    }

    /** Drawn over the player, where their picture is between two steps. */
    void draw(Batch batch, Player player, Array<? extends TextureRegion> pictures, float blend) {
        Vector2 lag = player.getLag().scl(1 - blend);
        //whole pixels from the corner of the player's picture, so both are rounded the same way
        float left = player.getCenterX() - player.getRegionWidth() / 2f + lag.x, bottom = player.getY() + lag.y;
        for(Spark spark : sparks) {
            if(spark.age >= LIFE) continue;
            boolean mirrored = spark.mirrored != player.left;
            float across = player.left ? -spark.across : spark.across;
            int x = player.getRegionWidth() / 2 + Math.round(across * player.getWidth()) - SIZE / 2,
                    y = Math.round(spark.up * player.getHeight()) - SIZE / 2;
            TextureRegion picture = pictures.get(spark.shape * 2 + (spark.age < LIFE / 2 ? 0 : 1));
            batch.draw(picture, left + x + (mirrored ? SIZE : 0), bottom + y, mirrored ? -SIZE : SIZE, SIZE);
        }
    }
}
