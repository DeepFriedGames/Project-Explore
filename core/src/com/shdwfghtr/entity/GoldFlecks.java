package com.shdwfghtr.entity;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Pool;
import com.shdwfghtr.asset.OptionsService;
import com.shdwfghtr.explore.GdxGame;

import java.util.Random;

/** Picked up midasium being sucked into the explorer. It's only for show: the midasium is already counted. */
public class GoldFlecks {
    private static final Pool<Fleck> POOL = new Pool<Fleck>() {
        @Override
        protected Fleck newObject() {
            return new Fleck();
        }
    };
    private static final Array<Fleck> ACTIVE = new Array<Fleck>();
    private static final Random RANDOM = new Random(); //its own, so the planet's numbers stay as they are

    public static final Color GOLD = new Color(1, 0.75f, 0, 1);
    //How a find looks when it's picked up, by what it's worth: under 10, under 100, under 500, and 500 or more.
    //Each has this many flecks, this wide in pixels, and LARGE of them are LARGE_PIXELS wide instead
    private static final long[] FROM = {0, 10, 100, 500};
    static final int[] COUNTS = {1, 4, 8, 14}, PIXELS = {1, 1, 2, 2}, LARGE = {0, 0, 0, 4};
    static final int LARGE_PIXELS = 3;
    private static long counted;

    private static class Fleck {
        float startX, startY, bendX, bendY, x, y, lastX, lastY, time, duration;
        int picture, pixels;
    }

    /** Which of the four sizes of find this is, from 0 to 3. */
    static int sizeOfFind(long value) {
        int size = FROM.length - 1;
        while(size > 0 && value < FROM[size]) size--;
        return size;
    }

    static void add(float x, float y, int pixels) {
        if(!OptionsService.areParticlesEnabled()) return;
        Fleck f = POOL.obtain();
        f.startX = f.x = f.lastX = x;
        f.startY = f.y = f.lastY = y;
        //they swing out to different sides on the way, which makes the paths curve
        f.bendX = x + RANDOM.nextFloat() * 48 - 24;
        f.bendY = y + RANDOM.nextFloat() * 32 - 8;
        f.time = 0;
        f.duration = 0.25f + RANDOM.nextFloat() * 0.18f;
        f.picture = RANDOM.nextInt(2);
        f.pixels = pixels;
        ACTIVE.add(f);
    }

    /** Something was just paid out. The HUD shows how much, over the player. */
    static void count(long amount) {
        counted += Math.max(0, amount);
    }

    /** What was paid out since this was last asked. */
    public static long takeCounted() {
        long amount = counted;
        counted = 0;
        return amount;
    }

    /** Moves them towards where the player is now, faster and faster. */
    public static void step() {
        for(int i = ACTIVE.size - 1; i >= 0; i--) {
            Fleck f = ACTIVE.get(i);
            f.time += GdxGame.STEP;
            if(f.time >= f.duration || Player.CURRENT == null) {
                ACTIVE.removeIndex(i);
                POOL.free(f);
                continue;
            }
            float u = f.time / f.duration;
            u *= u;
            float v = 1 - u;
            f.lastX = f.x;
            f.lastY = f.y;
            f.x = v*v * f.startX + 2*v*u * f.bendX + u*u * Player.CURRENT.getCenterX();
            f.y = v*v * f.startY + 2*v*u * f.bendY + u*u * Player.CURRENT.getCenterY();
        }
    }

    public static void draw(Batch batch, float blend, Array<? extends TextureRegion> pictures) {
        for(Fleck f : ACTIVE) {
            TextureRegion picture = pictures.get(f.picture);
            float x = MathUtils.lerp(f.lastX, f.x, blend), y = MathUtils.lerp(f.lastY, f.y, blend);
            //a short tail, halfway back to where it was
            float half = f.pixels / 2f;
            batch.draw(pictures.first(), (x + f.lastX) / 2 - half, (y + f.lastY) / 2 - half, f.pixels, f.pixels);
            batch.draw(picture, x - half, y - half, f.pixels, f.pixels);
        }
    }

    public static void clear() {
        POOL.freeAll(ACTIVE);
        ACTIVE.clear();
        counted = 0;
    }
}
