package com.shdwfghtr.entity;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Array;
import com.shdwfghtr.explore.GdxGame;
import com.shdwfghtr.explore.World;

/** An explosion that's only a picture: it hurts nobody and breaks nothing. */
class Blast extends Entity {
    static final String TINY = "tiny", SMALL = "small", MEDIUM = "medium", LARGE = "large"; //pictures 16, 32, 48 and 64 pixels wide
    private static final float FRAME = 0.05f; //in seconds

    private Blast(String size, float centerX, float centerY) {
        super();
        name = size;
        setBounds(centerX - 1, centerY - 1, 2, 2);
    }

    static void add(String size, float centerX, float centerY) {
        World.CURRENT.addEntity(new Blast(size, centerX, centerY));
    }

    /** One that suits the size of what blows up. */
    static void add(Entity entity) {
        //a creature that crawls up a wall is turned, and then its height is its length. Its picture isn't
        add(sizeFor(Math.min(entity.getHeight(), entity.getRegionHeight())), entity.getCenterX(), entity.getCenterY());
    }

    /** The size for something this many pixels high. */
    static String sizeFor(float height) {
        if(height < 10) return TINY;
        return height < 20 ? SMALL : MEDIUM;
    }

    @Override
    public void loadAnimation(World world) {
        Array<TextureRegion> pictures = new Array<TextureRegion>();
        pictures.addAll(GdxGame.getTextureAtlasService().findExplosionRegions(name));
        setAnimation(new Animation<TextureRegion>(FRAME, pictures, Animation.PlayMode.NORMAL));
    }

    @Override
    public boolean drawsOverTiles() {
        return true;
    }

    @Override
    public void update(float delta) {
        stateTime += delta;
        if(getAnimation().isAnimationFinished(stateTime)) destroy();
    }

    @Override
    public void draw(Batch batch) {
        TextureRegion picture = getAnimation().getKeyFrame(stateTime);
        batch.draw(picture, Math.round(getCenterX() - picture.getRegionWidth() / 2f),
                Math.round(getCenterY() - picture.getRegionHeight() / 2f));
    }
}
