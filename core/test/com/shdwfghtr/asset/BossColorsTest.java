package com.shdwfghtr.asset;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.shdwfghtr.FakeGdx;

import org.junit.BeforeClass;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** Bosses take on the planet's colors, like everything else (#96). */
public class BossColorsTest {
    @BeforeClass
    public static void install() {
        FakeGdx.install();
    }

    /** A color that isn't in the palette would look the same on every planet. Only the white of the eye may. */
    @Test
    public void bossesAreDrawnInColorsThatChange() {
        Pixmap art = new Pixmap(Gdx.files.internal("atlas/Entity.png"));
        int bosses = 0;
        for(TextureAtlas.AtlasRegion region : new TextureAtlas("atlas/Entity.atlas").getRegions()) {
            if(!region.name.startsWith("boss_") || region.name.equals("boss_glibber_eye")) continue;
            bosses++;
            for(int y = 0; y < region.getRegionHeight(); y++)
                for(int x = 0; x < region.getRegionWidth(); x++) {
                    int pixel = art.getPixel(region.getRegionX() + x, region.getRegionY() + y);
                    if((pixel & 0xff) == 0) continue;
                    assertTrue(region.name + " has the color " + Integer.toHexString(pixel) + " at " + x + "," + y,
                            isInPalette(pixel));
                }
        }
        assertTrue(bosses > 0);
        art.dispose();
    }

    @Test
    public void everySheetOfAnAtlasIsRecolored() {
        TextureAtlas atlas = new TextureAtlas("atlas/Entity.atlas");
        Color[] old = PaletteService.getPalette("environment"), planet = old.clone();
        planet[1] = Color.valueOf("123456");

        Pixmap art = PaletteService.getRecoloredPixels(old, planet, atlas, "bossSheet", "enemySheet");
        for(String sheet : new String[]{"bossSheet", "enemySheet"}) {
            assertEquals(sheet, 0, count(art, atlas.findRegion(sheet), Color.rgba8888(old[1])));
            assertTrue(sheet, count(art, atlas.findRegion(sheet), 0x123456ff) > 0);
        }
        art.dispose();
    }

    @Test
    public void seeThroughPixelsStaySeeThrough() {
        TextureAtlas atlas = new TextureAtlas("atlas/Entity.atlas");
        TextureRegion body = atlas.findRegion("boss_glibber_body");
        Color[] old = PaletteService.getPalette("environment"), planet = old.clone();
        planet[1] = Color.valueOf("123456");

        Pixmap art = new Pixmap(Gdx.files.internal("atlas/Entity.png"));
        int before = count(art, body, 0xb60000b2);
        assertTrue(before > 0);
        art.dispose();

        art = PaletteService.getRecoloredPixels(old, planet, atlas, "bossSheet");
        assertEquals(before, count(art, body, 0x123456b2));
        art.dispose();
    }

    private static int count(Pixmap art, TextureRegion region, int color) {
        int count = 0;
        for(int y = 0; y < region.getRegionHeight(); y++)
            for(int x = 0; x < region.getRegionWidth(); x++)
                if(art.getPixel(region.getRegionX() + x, region.getRegionY() + y) == color) count++;
        return count;
    }

    private static boolean isInPalette(int pixel) {
        for(Color color : PaletteService.getPalette("environment"))
            if((pixel | 0xff) == Color.rgba8888(color)) return true;
        return false;
    }
}
