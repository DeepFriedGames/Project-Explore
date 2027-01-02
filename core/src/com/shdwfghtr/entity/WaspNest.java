package com.shdwfghtr.entity;

import com.shdwfghtr.asset.TimeService.Timer;
import com.shdwfghtr.explore.GameCamera;
import com.shdwfghtr.explore.GdxGame;
import com.shdwfghtr.explore.World;

/**
 * Created by Stuart on 7/14/2015.
 * A wasp nest is a spawner that periodically creats @Wasp instances.
 */
public class WaspNest extends Enemy {
    /** Seconds of play from when its last wasp was beaten or left the screen to when it makes another. */
    private static final float SPAWN_COOLDOWN = 2;

    private Wasp wasp;
    private final Timer spawnTimer = new Timer(SPAWN_COOLDOWN);

    public WaspNest(float x, float y) {
        super("enemy_wasp_nest", x, y);
        this.health = 10;
        this.drawLayer = DrawLayer.FOREGROUND;
   
    }

    @Override
    public void update(float delta) {
        //only where it can be seen, or the wasp would leave at once
        if(wasp == null && spawnTimer.isComplete() && Player.CURRENT.getCenterY() < getY()
                && GameCamera.CURRENT.getBox().overlaps(getBox())) {
            wasp = Wasp.POOL.obtain();
            wasp.respawn();
            wasp.setNest(this);
            wasp.setPosition(getCenterX() - wasp.getWidth() / 2, getCenterY() - wasp.getHeight() / 2);
            wasp.d.set(0, -wasp.speed);
            World.CURRENT.addEntity(wasp);
        }
    }

    /** Its wasp says so when it's beaten or leaves. */
    void waspGone(Wasp gone) {
        if(gone != wasp) return;
        wasp = null;
        spawnTimer.reset();
    }

    @Override
    public void takeDamage(float amount) {
        if(!hurt) GdxGame.getAudioService().playSound("damage1");
        super.takeDamage(amount);
    }

    @Override
    public void respawn() {
        super.respawn();
        this.health = 10;
    }
}
