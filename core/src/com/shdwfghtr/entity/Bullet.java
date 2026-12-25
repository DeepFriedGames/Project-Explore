package com.shdwfghtr.entity;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.ParticleEffectPool;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Pool;
import com.shdwfghtr.asset.TimeService.Timer;
import com.shdwfghtr.asset.TimeService;
import com.shdwfghtr.explore.GameCamera;
import com.shdwfghtr.explore.GdxGame;
import com.shdwfghtr.explore.World;


public class Bullet extends Entity  implements Pool.Poolable {
    public static final Pool<Bullet> POOL = new Pool<Bullet>() {
        @Override
        protected Bullet newObject() {
            return new Bullet();
        }
    };
    private static final float TRAUMA_RATIO = 0.1f / 6; //0.1 trauma for every 3 power
    static final float SPEED = 6f;
    private static final float TURN_RATE = 5; //degrees a homing missile can turn in a frame
    private static final float HOMING_TIME = 1.2f; //in seconds, enough for a full turn. Then it stops circling a target it can't reach
    Entity target;
    final Timer rangeTimer = new Timer(0.18f) {
        @Override
        public boolean onCompletion() {
            setDelete(true);
            return true;
        }
    };

    @Override
    void setAnimation(Animation<TextureRegion> animation) {
        animation.setFrameDuration(0.03f);
        super.setAnimation(animation);
    }

    @Override
    public void draw(Batch batch) {
        if(getName().equals("missile")) {
            //its picture faces right. One that has just hit something has stopped, so it has no direction
            if(!isDead())
                batch.draw(getAnimation().getKeyFrame(stateTime), getX(), getY(), getWidth() / 2, getHeight() / 2,
                        getWidth(), getHeight(), 1, 1, d.angle());
        } else
            super.draw(batch);
    }

    @Override
    public void update(float delta) {
        super.update(delta);
        if(!GameCamera.CURRENT.getBox().overlaps(getBox()))
            destroy();

        if(target != null && !target.isDead() && stateTime < HOMING_TIME) {
            World.VECTOR2.set(target.getCenter().sub(getCenterX(), getCenterY()));
            //the shortest way to turn, from -180 to 180 degrees
            float turn = (World.VECTOR2.angle() - d.angle() + 540) % 360 - 180;
            d.setAngle(d.angle() + MathUtils.clamp(turn, -TURN_RATE, TURN_RATE));
        }
    }

    @Override
    public void collideWith(Entity entity) {
        if(entity instanceof Enemy) {
            destroy();
        }
    }

    @Override
    public void checkCollisions() {
        if(World.CURRENT.isBlocked(getCenterX(), getCenterY())) {
            if (!Player.CURRENT.itemActive("phase_shot")) destroy();
            World.CURRENT.breakTile(getCenterX(), getCenterY());
            if(getName().matches("missile"))
                GameCamera.CURRENT.addTrauma(power * TRAUMA_RATIO);
        }
    }

    @Override
    public void reset() {
        super.respawn();
        super.setDelete(true); //until it's fired again
        target = null;
    }

    /** Every bullet ends here, whatever stopped it. This is the only place that returns one to the pool. */
    @Override
    void setDelete(boolean b) {
        if(b && !isDead()) {
            TimeService.removeTimer(rangeTimer); //or it could stop the next shot
            //the world holds on to it until the next frame, and would refuse to add it again before that
            Gdx.app.postRunnable(new Runnable() {
                @Override
                public void run() {
                    POOL.free(Bullet.this);
                }
            });
        }
        super.setDelete(b);
    }

    @Override
    void destroy() {
        if(isDead()) return;
        ParticleEffectPool.PooledEffect effect = GdxGame.getParticleService().obtain("bullet", false);
        effect.setPosition(getCenterX(), getCenterY());
        GdxGame.getParticleService().add(effect);
        d.setZero();
        super.destroy();
    }
}
