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

/** Creatures and bosses take on the planet's colors (#96), except the yellow-green that shows they're alive. */
public class CreatureColorsTest {
    private static final String[] SHEETS = {"bossSheet", "enemySheet"};
    private static final int[] ALIVE = {0xcfcf63ff, 0x9e9e42ff, 0xd3d268b2}; //light, dark, and Glibber's see-through body

    private static TextureAtlas atlas;
    private static Pixmap before, after;

    @BeforeClass
    public static void recolor() {
        FakeGdx.install();
        atlas = new TextureAtlas("atlas/Entity.atlas");
        Color[] old = PaletteService.getPalette("environment"), planet = old.clone();
        planet[1] = Color.valueOf("123456");
        before = new Pixmap(Gdx.files.internal("atlas/Entity.png"));
        after = PaletteService.getRecoloredPixels(old, planet, atlas, SHEETS);
    }

    @Test
    public void bothSheetsTakeOnThePlanetsColors() {
        for(String sheet : SHEETS) {
            int red = count(before, sheet, 0xb60000ff);
            assertTrue(sheet, red > 0);
            assertEquals(sheet, 0, count(after, sheet, 0xb60000ff));
            assertEquals(sheet, red, count(after, sheet, 0x123456ff));
        }
    }

    @Test
    public void livingThingsKeepTheirYellowGreen() {
        for(int color : ALIVE) {
            assertTrue(count(before, "bossSheet", color) > 0);
            for(String sheet : SHEETS)
                assertEquals(sheet, count(before, sheet, color), count(after, sheet, color));
        }
    }

    private static int count(Pixmap art, String name, int color) {
        TextureRegion region = atlas.findRegion(name);
        int count = 0;
        for(int y = 0; y < region.getRegionHeight(); y++)
            for(int x = 0; x < region.getRegionWidth(); x++)
                if(art.getPixel(region.getRegionX() + x, region.getRegionY() + y) == color) count++;
        return count;
    }
}
