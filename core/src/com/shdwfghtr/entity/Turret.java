package com.shdwfghtr.entity;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Pool;
import com.shdwfghtr.asset.TimeService;
import com.shdwfghtr.explore.GameCamera;
import com.shdwfghtr.explore.World;

/**
 * Created by Stuart on 8/28/2015.
 * A turret is an enemy which fires bullets in the @Player 's direction
 */
public class Turret extends Enemy {
    private static final float ARM_LENGTH = 14; //as long as its picture
    private final Vector2 pivot = new Vector2();
    private final int angle;
    private float arm_angle;
    
    public Turret(Rectangle tile, World world) {
        super("enemy_smart_turret", tile.x, tile.y);
        if(world.random.nextBoolean()) this.name = "enemy_turret";
        this.health = 12;
        this.speed = 0;
        this.power = 0;
        if(world.isBlocked(tile.x - 1, tile.y + tile.height / 2)) {
            this.angle = 270;
            this.pivot.set(getX() + 4, getCenterY()); //this represents the arm's pivot point
        } else if(world.isBlocked(tile.x + tile.width + 1, tile.y + tile.height / 2)) {
            this.angle = 90;
            this.pivot.set(getRight() - 4, getCenterY()); //this represents the arm's pivot point
        } else if(world.isBlocked(tile.x + tile.width / 2, tile.y + tile.height + 1)) {
            this.angle = 180;
            this.pivot.set(getCenterX(), getTop() - 4); //this represents the arm's pivot point
        } else {
            this.angle = 0;
            this.pivot.set(getCenterX(), getY() + 4); //this represents the arm's pivot point
        }
    }

    @Override
    public void update(float delta) {
        super.update(delta);

        if(name.contains("smart")) {
            float dist = Player.CURRENT.getCenter().dst(pivot);
            float frames = dist / Projectile.SPEED;
            World.VECTOR2.set(Player.CURRENT.getCenter());
            World.VECTOR2.add(Player.CURRENT.d.x * frames, Player.CURRENT.d.y * frames);
        } else
            World.VECTOR2.set(Player.CURRENT.getCenter());
        
        arm_angle = World.VECTOR2.sub(pivot).angle();
        if(arm_angle < angle - 90) arm_angle += 360; //on a left wall, up is past the full circle
        if(arm_angle < angle) arm_angle = angle;
        else if(arm_angle > angle + 180) arm_angle = angle + 180;
    }

    /** Its flat side is always against what it's fixed to: a floor, a wall or a ceiling. */
    @Override
    public void draw(Batch batch) {
        if(hurt && World.RANDOM.nextBoolean()) return;
        TextureRegion arm = World.CURRENT.entityAtlas.findRegion(name + "_arm");
        float length = arm.getRegionWidth(), thickness = arm.getRegionHeight();
        //its shaded side stays below when it points left
        batch.draw(arm, pivot.x, pivot.y - thickness / 2, 0, thickness / 2, length, thickness,
                1, MathUtils.cosDeg(arm_angle) < 0 ? -1 : 1, arm_angle);
        batch.draw(getAnimation().getKeyFrame(TimeService.getTime()), getX(), getY(), getWidth() / 2, getHeight() / 2,
                getWidth(), getHeight(), 1, 1, angle);
    }

    public void fire() {
        Projectile bullet = Projectile.POOL.obtain();
        //from the end of the arm, unless that's inside something
        float x = pivot.x + ARM_LENGTH * MathUtils.cosDeg(arm_angle), y = pivot.y + ARM_LENGTH * MathUtils.sinDeg(arm_angle);
        if(World.CURRENT.isBlocked(x, y)) bullet.setCenter(pivot.x, pivot.y);
        else bullet.setCenter(x, y);
        bullet.d.set(0, bullet.speed);
        bullet.d.setAngle(arm_angle);
        World.CURRENT.addEntity(bullet);
    }
    
    private static class Projectile extends Enemy implements Pool.Poolable {
        private static final Pool<Projectile> POOL = new Pool<Projectile>() {
            @Override
            protected Projectile newObject() {
                return new Projectile();
            }
        };
        private static final float SPEED = 3.8f;
        
        private Projectile() {
            super("enemy_turret_bullet", 0, 0);
            this.power = 1;
            this.health = 1;
            this.speed = SPEED;
        }

        /** Round and lit from the upper left, so it isn't turned the way it flies. */
        @Override
        public void draw(Batch batch) {
            batch.draw(getAnimation().getKeyFrame(TimeService.getTime()), getX(), getY(), getWidth(), getHeight());
        }

        /** Stone stops it, so a player can shelter. */
        @Override
        void checkCollisions() {
            if(World.CURRENT.isBlocked(getCenterX(), getCenterY()) || !GameCamera.CURRENT.getBox().overlaps(getBox()))
                setDelete(true);
        }

        @Override
        public void reset() {
            super.respawn();
            setBounds(0, 0, getRegionWidth(), getRegionHeight());
            health = 1;
            d.setZero();
            World.CURRENT.removeEntity(this);
        }
    }
}
