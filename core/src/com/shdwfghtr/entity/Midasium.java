package com.shdwfghtr.entity;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.shdwfghtr.asset.DataService;
import com.shdwfghtr.explore.GdxGame;
import com.shdwfghtr.explore.Messages;
import com.shdwfghtr.explore.World;

/** A piece of gold to pick up. It's counted, and never becomes an item in the inventory. */
public class Midasium extends Item {
    private final long value;
    private final boolean fromBoss;

    /** @param fromBoss a piece of a boss's payment, rather than what was in a gold block */
    public Midasium(long value, boolean fromBoss, float x, float y) {
        //the picture it borrows here is replaced by loadAnimation
        super("item_midasium", "item_ammo", x, y);
        this.value = value;
        this.fromBoss = fromBoss;
    }

    @Override
    public void loadAnimation(World world) {
        setAnimation(new Animation<TextureRegion>(0.2f, GdxGame.getTextureAtlasService().getMidasiumRegion()));
    }

    void collect(World world) {
        if(isDead()) return;
        boolean first = DataService.getMidasium() == 0;
        if(fromBoss) DataService.payBossMidasium(value);
        else DataService.emptyBlock(world, this, value);
        GdxGame.getAudioService().playSound("item", 0.6f);
        if(first) GdxGame.getUiService().addMessage(Messages.FIRST_MIDASIUM);
        destroy();
    }
}
