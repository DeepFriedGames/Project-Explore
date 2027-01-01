package com.shdwfghtr.entity;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;
import com.shdwfghtr.asset.DataService;
import com.shdwfghtr.explore.GameCamera;
import com.shdwfghtr.explore.GdxGame;
import com.shdwfghtr.explore.World;
import com.shdwfghtr.asset.Text;

/** A piece of gold to pick up. It's counted, and never becomes an item in the inventory. */
public class Midasium extends Item {
    /** Where the specks are in its picture, from the bottom left. */
    private static final int[][] SPECKS = {{9,10},{4,9},{11,8},{7,7},{2,6},{10,5},{3,4},{11,3},{7,2},{1,2},{13,1},{3,0}};

    private static final float REACH = 44; //the player only has to come this near, which also gets it out of a wall

    private Array<TextureAtlas.AtlasRegion> glints;
    private TextureRegion picture; //of the other sizes. Null for the pile of specks
    final long value;

    public Midasium(long value, float x, float y) {
        //the picture it borrows here is replaced by loadAnimation
        super("item_midasium", "item_ammo", x, y);
        this.value = value;
    }

    @Override
    public void loadAnimation(World world) {
        setAnimation(new Animation<TextureRegion>(0.2f, world.entityAtlas.findRegions("midasium_specks")));
        String size = value < 10 ? "speck" : value < 100 ? null : value < 500 ? "chunk" : "chunks";
        picture = size == null ? null : world.entityAtlas.findRegion("midasium_" + size);
        glints = world.entityAtlas.findRegions("midasium_glint");
    }

    @Override
    public Rectangle getBox() {
        return new Rectangle(getCenterX() - REACH / 2, getCenterY() - REACH / 2, REACH, REACH);
    }

    /** From its middle to its lowest pixel. */
    float getHalfHeight() {
        return picture == null ? 8 : picture.getRegionHeight() / 2f;
    }

    /** The specks, and here and there one that catches the light. Drawing it changes nothing. */
    @Override
    public void draw(Batch batch) {
        if(picture != null) {
            drawPicture(batch);
            return;
        }
        super.draw(batch);
        Rectangle box = getBoundingRectangle();
        int piece = mix((int) box.x * 31 + (int) box.y);

        //two twinkles, each at its own uneven pace
        for(int i = 0; i < 2; i++) {
            float period = 0.6f + (mix(piece + i) & 1023) / 1023f;
            float time = stateTime + (mix(piece + i + 7) & 1023) / 512f;
            int turn = (int) (time / period);
            int random = mix(piece + turn * 13 + i);
            float since = time - turn * period - (random >>> 20 & 255) / 255f * (period - 0.24f);
            if(since < 0 || since >= 0.24f) continue;
            //small, then large, then small again
            glint(batch, box, random % SPECKS.length, since < 0.08f || since >= 0.16f ? 0 : 1);
        }

        //and some flash as the view moves past them
        int view = (int) Math.floor((GameCamera.CURRENT.getX() + GameCamera.CURRENT.getY()) / 3);
        for(int i = 0; i < SPECKS.length; i++)
            if(((view + mix(piece + i * 101)) & 31) == 0) glint(batch, box, i, 0);
    }

    /** One solid piece, with a twinkle that wanders over it. */
    private void drawPicture(Batch batch) {
        int width = picture.getRegionWidth(), height = picture.getRegionHeight();
        float x = Math.round(getCenterX() - width / 2f), y = Math.round(getCenterY() - height / 2f);
        batch.draw(picture, x, y);
        int turn = (int) (stateTime / 0.5f), random = mix(turn * 31 + (int) value);
        float since = stateTime - turn * 0.5f;
        if(width > 5 && since < 0.24f)
            batch.draw(glints.get(since < 0.08f || since >= 0.16f ? 0 : 1),
                    x + width / 4 + random % (width / 2) - 2, y + height / 4 + (random >> 8) % (height / 2) - 2);
    }

    private void glint(Batch batch, Rectangle box, int speck, int size) {
        batch.draw(glints.get(size), box.x + SPECKS[Math.abs(speck)][0] - 2, box.y + SPECKS[Math.abs(speck)][1] - 2);
    }

    private static int mix(int n) {
        n *= 0x9E3779B9;
        return (n ^ n >>> 15) >>> 1;
    }

    void collect(World world) {
        if(isDead()) return;
        boolean first = DataService.getMidasium() == 0;
        long before = DataService.getMidasium();
        pay(world);
        GoldFlecks.count(DataService.getMidasium() - before);
        GdxGame.getAudioService().playSound("item", 0.6f);
        if(first) GdxGame.getUiService().addMessage(Text.get("message.first_midasium"));
        Rectangle box = getBoundingRectangle();
        int size = GoldFlecks.sizeOfFind(value);
        for(int i = 0; i < GoldFlecks.COUNTS[size]; i++) {
            //from all over the pile, the first from the middle of it
            int[] speck = SPECKS[(3 + i * 5) % SPECKS.length];
            GoldFlecks.add(box.x + speck[0], box.y + speck[1],
                    i < GoldFlecks.LARGE[size] ? GoldFlecks.LARGE_PIXELS : GoldFlecks.PIXELS[size]);
        }
        destroy();
    }

    void pay(World world) {
        DataService.emptyBlock(world, this, value);
    }
}
