package com.shdwfghtr.entity;

import com.badlogic.gdx.graphics.g2d.Batch;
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
            this.pivot.set(getX() + 2, getCenterY() - 2); //this represents the arm's pivot point
        } else if(world.isBlocked(tile.x + tile.width + 1, tile.y + tile.height / 2)) {
            this.angle = 90;
            this.pivot.set(getRight() - 2, getCenterY() - 2); //this represents the arm's pivot point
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
        if(!hurt || World.RANDOM.nextBoolean())
            batch.draw(getAnimation().getKeyFrame(TimeService.getTime()), getX(), getY(), getWidth() / 2, getHeight() / 2,
                    getWidth(), getHeight(), 1, 1, angle);
    }

    public void fire() {
        Projectile bullet = Projectile.POOL.obtain();
        bullet.setCenter(pivot.x, pivot.y);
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
        private static final float SIZE = 6; //its picture is too small to see at its own size
        
        private Projectile() {
            super("enemy_turret_bullet", 0, 0);
            setSize(SIZE, SIZE);
            setOriginCenter();
            this.power = 4;
            this.health = 1;
            this.speed = SPEED;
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
            setBounds(0, 0, SIZE, SIZE);
            health = 1;
            d.setZero();
            World.CURRENT.removeEntity(this);
        }
    }
}
