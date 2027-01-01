package com.shdwfghtr.ui;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.shdwfghtr.asset.InventoryService;
import com.shdwfghtr.explore.GdxGame;
import com.shdwfghtr.explore.Upgrade;
import com.shdwfghtr.explore.World;
import com.shdwfghtr.asset.Text;

/** The upgrades of a planet, one on each line. One that the player has never found in this run is a row of question
 *  marks. One they've taken from this planet has a tick instead of a bullet, and is darker. */
public class UpgradeList extends Widget {
    private static final float INDENT = 12, DARK = 0.5f;
    private static final int[][] TICK = {{0, 3}, {1, 2}, {2, 1}, {3, 2}, {4, 3}, {5, 4}, {6, 5}}; //pixels, each two tall

    private final World world;
    private final boolean titled;
    private boolean[] known, gone; //for each line

    /** @param world with its upgrades. An older star system doesn't say what they are, so its list is empty */
    public UpgradeList(World world, boolean titled) {
        this.world = world;
        this.titled = titled;
        refresh();
        setTouchable(Touchable.disabled);
        setSize(getPrefWidth(), getPrefHeight());
    }

    /** Looks up again what the player has found. That's too slow for every frame. */
    public void refresh() {
        if(world.upgrades == null) return;
        known = new boolean[world.upgrades.length];
        gone = new boolean[world.upgrades.length];
        for(int i = 0; i < known.length; i++) {
            Upgrade upgrade = world.upgrades[i];
            int before = 0; //of the same kind, higher up
            for(int j = 0; j < i; j++) if(world.upgrades[j] == upgrade) before++;
            gone[i] = InventoryService.countTaken(world, upgrade) > before;
            known[i] = gone[i] || InventoryService.knows(upgrade);
        }
    }

    private static BitmapFont getFont() {
        return GdxGame.getUiService().getBodyFont();
    }

    @Override
    public float getPrefWidth() {
        if(world.upgrades == null) return 0;
        float width = new GlyphLayout(getFont(), Text.get("planet.upgrades")).width;
        for(Upgrade upgrade : world.upgrades)
            width = Math.max(width, INDENT + new GlyphLayout(getFont(), upgrade.getTitle()).width);
        return width;
    }

    @Override
    public float getPrefHeight() {
        return world.upgrades == null ? 0 : getFont().getLineHeight() * (world.upgrades.length + (titled ? 1 : 0));
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        if(world.upgrades == null) return;
        BitmapFont font = getFont();
        float line = font.getLineHeight(), x = Math.round(getX()), y = Math.round(getY() + getHeight());
        font.setColor(1, 1, 1, parentAlpha);
        if(titled) font.draw(batch, Text.get("planet.upgrades"), x, y);
        else y += line;
        for(int i = 0; i < known.length; i++) {
            y -= line;
            float light = gone[i] ? DARK : 1;
            font.setColor(light, light, light, parentAlpha);
            if(gone[i]) drawTick(batch, x, y - font.getCapHeight(), parentAlpha);
            else font.draw(batch, "\u2022", x, y);
            font.draw(batch, known[i] ? world.upgrades[i].getTitle() : Text.get("planet.upgrade_unknown"), x + INDENT, y);
        }
        font.setColor(1, 1, 1, 1);
    }

    private static void drawTick(Batch batch, float x, float y, float alpha) {
        Texture pixel = GdxGame.getUiService().getPixel();
        float before = batch.getPackedColor();
        batch.setColor(1, 0.75f, 0, alpha); //the gold of midasium
        for(int[] at : TICK) batch.draw(pixel, x + at[0], y + at[1], 1, 2);
        batch.setPackedColor(before);
    }
}
