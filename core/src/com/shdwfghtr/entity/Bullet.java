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
    private TextureRegion echo; //only the phase shot has one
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
    public void loadAnimation(World world) {
        //the atlas picture named phase_shot only gives the hit box its size. This is what's seen
        if(name.equals("phase_shot"))
            setAnimation(new Animation<TextureRegion>(0, world.entityAtlas.findRegions("phase_orb"), Animation.PlayMode.LOOP));
        else super.loadAnimation(world);
        echo = name.equals("phase_shot") ? world.entityAtlas.findRegion("phase_echo") : null;
    }

    /** The phase shot goes through walls, so it has to be seen inside them. */
    @Override
    public boolean drawsOverTiles() {
        return echo != null;
    }

    /** A ring with two faint copies behind it. None of them is turned, and the hit box stays as it was. */
    private void drawPhaseShot(Batch batch) {
        float size = 8 + getWidth() - GdxGame.getTextureAtlasService().findEntityRegion(name).getRegionWidth();
        float x = getCenterX() - size / 2, y = getCenterY() - size / 2;
        //a copy only shows once the shot has been that far
        for(float steps = 2.8f; steps > 1; steps -= 1.3f)
            if(!isDead() && stateTime >= steps * GdxGame.STEP)
                batch.draw(echo, x - d.x * steps, y - d.y * steps, size, size);
        if(!isDead()) batch.draw(getAnimation().getKeyFrame(stateTime), x, y, size, size);
    }

    @Override
    public void draw(Batch batch) {
        if(echo != null) drawPhaseShot(batch);
        else if(getName().equals("missile")) {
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
