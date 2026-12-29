package com.shdwfghtr.entity;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Pool;
import com.shdwfghtr.asset.DataService;
import com.shdwfghtr.asset.OptionsService;
import com.shdwfghtr.asset.UserInterfaceService;
import com.shdwfghtr.explore.GdxGame;
import com.shdwfghtr.explore.ShortNumber;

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
    private static final float COUNT_TIME = 1.2f; //in seconds
    private static long counted;
    private static float countTime;

    private static class Fleck {
        float startX, startY, bendX, bendY, x, y, lastX, lastY, time, duration;
        int picture;
    }

    static void add(float x, float y) {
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
        ACTIVE.add(f);
    }

    /** Shows over the player how much they just got. What comes soon after is added to it. */
    static void count(long amount) {
        if(amount <= 0) return;
        counted = countTime > 0 ? counted + amount : amount;
        countTime = COUNT_TIME;
    }

    private static void drawCount(Batch batch) {
        if(countTime <= 0 || Player.CURRENT == null) return;
        BitmapFont font = GdxGame.getUiService().getBodyFont();
        float y = Math.round(Player.CURRENT.getTop() + 16 + 4 * (1 - countTime / COUNT_TIME));
        write(batch, font, "+" + ShortNumber.format(counted), y + font.getLineHeight());
        write(batch, font, "TOTAL " + ShortNumber.format(DataService.getMidasium()), y);
    }

    private static void write(Batch batch, BitmapFont font, String text, float y) {
        UserInterfaceService.GLYPH.setText(font, text);
        Color old = new Color(font.getColor());
        float x = Math.round(Player.CURRENT.getCenterX() - UserInterfaceService.GLYPH.width / 2);
        font.setColor(0, 0, 0, 1);
        font.draw(batch, text, x + 1, y - 1);
        font.setColor(GOLD);
        font.draw(batch, text, x, y);
        font.setColor(old);
    }

    /** Moves them towards where the player is now, faster and faster. */
    public static void step() {
        if(countTime > 0) countTime -= GdxGame.STEP;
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
        drawCount(batch);
        for(Fleck f : ACTIVE) {
            TextureRegion picture = pictures.get(f.picture);
            float x = MathUtils.lerp(f.lastX, f.x, blend), y = MathUtils.lerp(f.lastY, f.y, blend);
            //a short tail, halfway back to where it was
            batch.draw(pictures.first(), (x + f.lastX) / 2 - 1, (y + f.lastY) / 2 - 1);
            batch.draw(picture, x - 1, y - 1);
        }
    }

    public static void clear() {
        POOL.freeAll(ACTIVE);
        ACTIVE.clear();
        countTime = 0;
    }
}
