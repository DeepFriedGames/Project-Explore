package com.shdwfghtr.entity;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.ParticleEffectPool;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.IntArray;
import com.badlogic.gdx.utils.Pool;
import com.shdwfghtr.asset.TimeService.Timer;
import com.shdwfghtr.asset.TimeService;
import com.shdwfghtr.explore.GameCamera;
import com.shdwfghtr.explore.GdxGame;
import com.shdwfghtr.explore.Tile;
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
    static final float SIZE = 4; //width and height of a plain or wide shot's hit box, before any charge
    static final float SPREAD = 10; //degrees between the middle bullet of a wide shot and each of the other two
    private static final float TURN_RATE = 5; //degrees a homing missile can turn in a frame
    private static final float HOMING_TIME = 1.2f; //in seconds, enough for a full turn. Then it stops circling a target it can't reach
    Entity target;
    Volley volley; //only the bullets of a wide shot have one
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

    /** What the bullets of one wide shot share, so that together they set off a switch or a door, or break into a wall,
     *  no more than one shot would. An enemy needs no help, because it can't be hurt again for a moment. */
    static class Volley {
        private final Array<Object> struck = new Array<Object>();
        private final IntArray holes = new IntArray();

        /** Whether this is the first of them to hit this. */
        boolean strikes(Object target) {
            if(hasStruck(target)) return false;
            struck.add(target);
            return true;
        }

        boolean hasStruck(Object target) {
            return struck.contains(target, true);
        }

        void addHole(float x, float y) {
            holes.add(tile(x, y));
        }

        /** Whether one of them has broken the block that was here. */
        boolean hasHole(float x, float y) {
            return holes.contains(tile(x, y));
        }

        private static int tile(float x, float y) {
            return (int) (y / Tile.HEIGHT) * 100000 + (int) (x / Tile.WIDTH);
        }
    }

    /** Whether this is the first bullet of its shot to hit this. */
    boolean isFirstToHit(Entity entity) {
        return volley == null || volley.strikes(entity);
    }

    /** Whether a bullet of the same wide shot has already hit this. */
    boolean shotHasHit(Entity entity) {
        return volley != null && volley.hasStruck(entity);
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
        } else if(getName().equals("wide_shot")) {
            //a long picture that faces right, turned the way it flies. The hit box inside it is square
            if(!isDead()) {
                TextureRegion picture = getAnimation().getKeyFrame(stateTime);
                float grown = getWidth() - SIZE, w = picture.getRegionWidth() + grown, h = picture.getRegionHeight() + grown;
                batch.draw(picture, getCenterX() - w / 2, getCenterY() - h / 2, w / 2, h / 2, w, h, 1, 1, d.angle());
            }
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
        boolean phase = Player.CURRENT.itemActive("phase_shot");
        //the others of a wide shot stop where one of them broke a block, instead of going on into the next one
        if(!phase && volley != null && volley.hasHole(getCenterX(), getCenterY())) destroy();
        else if(World.CURRENT.isBlocked(getCenterX(), getCenterY())) {
            if (!phase) destroy();
            if(volley != null && Tile.isBreakable(World.CURRENT.getChar(getCenterX(), getCenterY())))
                volley.addHole(getCenterX(), getCenterY());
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
        volley = null;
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
