package com.shdwfghtr.entity;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.shdwfghtr.explore.World;

import java.util.ArrayList;

public class Item extends Entity {
    public static final ArrayList<String> OPTIONAL_ITEMS = new ArrayList<String>();
    public static final ArrayList<String> GENERIC_ITEMS = new ArrayList<String>();
    public static final float PROB_GENERIC_ITEM = 1.0f;

    private String picture; //only for an item that borrows the picture of another

    Item() {
        super();
        this.importance = 0.15f;
    }

    public Item(String name, float x, float y) {
        super(name, x, y, 18, 18);
        setScale(8 / 9f);
        this.importance = 0.7f;
    }

    public Item(String name, String picture, float x, float y) {
        this(picture, x, y);
        this.name = name;
        this.picture = picture;
    }

    @Override
    public void loadAnimation(World world) {
        if(picture == null) super.loadAnimation(world);
        else setAnimation(new Animation<TextureRegion>(0.2f, world.entityAtlas.findRegions(picture), Animation.PlayMode.LOOP_PINGPONG));
    }

    @Override
    void setAnimation(Animation<TextureRegion> animation) {
        animation.setFrameDuration(0.08f);
        super.setAnimation(animation);
    }
}
