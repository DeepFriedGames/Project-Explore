package com.shdwfghtr.entity;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Pool;
import com.badlogic.gdx.utils.Pool.Poolable;
import com.shdwfghtr.asset.TimeService.Timer;
import com.shdwfghtr.asset.TimeService;
import com.shdwfghtr.explore.Tile;
import com.shdwfghtr.explore.World;

/** Slime on one side of a tile. The player slides on it. It touches nothing else. */
public class Slick extends Entity implements Poolable {
    public static final Pool<Slick> POOL = new Pool<Slick>() {
        protected Slick newObject() {
            return new Slick();
        }
    };
    static final float GRIP = 0.06f; //the part of the difference in speed that the player makes up for in a frame
    static final float MIN_GRIP = 0.052f; //or this much speed, if that's more. Entities stop below 0.05
    private static final float LIFETIME = 8, FADE_TIME = 2; //in seconds
    private static final int THICKNESS = 3; //the rest of the picture is behind the tile
    private static final int MAX_PER_SNAIL = 6;

    //all the slime in this world, so nothing has to search through every entity for it
    private static final Array<Slick> ALL = new Array<Slick>();
    private static World world;

    private Entity owner;
    private float tileX, tileY; //the middle of the tile that it's on
    private final Timer lifeTimer = new Timer(LIFETIME) {
        public boolean onCompletion() {
            destroy();
            return true;
        }
    };

    private Slick() {
        super("enemy_slick");
        setSize(Tile.WIDTH, Tile.HEIGHT);
        setOriginCenter();
        super.setDelete(true); //until it's placed
    }

    @Override
    public void update(float delta) {
        super.update(delta);
        if(!World.CURRENT.isBlocked(tileX, tileY)) destroy(); //the tile broke
    }

    @Override
    public void draw(Batch batch) {
        setAlpha(Math.max(0, Math.min(1, (lifeTimer.start + LIFETIME - TimeService.getPlanetTime()) / FADE_TIME)));
        super.draw(batch);
    }

    @Override
    public void reset() {
        respawn();
        super.setDelete(true); //until it's placed again
        owner = null;
        setPosition(0, 0);
        World.CURRENT.removeEntity(this);
    }

    /** All slime ends here. This is the only place that returns it to the pool. */
    @Override
    void setDelete(boolean b) {
        if(b && !isDead()) {
            TimeService.removeTimer(lifeTimer);
            ALL.removeValue(this, true);
            //the world holds on to it until the next frame, and would refuse to add it again before that
            Gdx.app.postRunnable(new Runnable() {
                @Override
                public void run() {
                    POOL.free(Slick.this);
                }
            });
        }
        super.setDelete(b);
    }

    /** Puts slime on the tile at x, y. The side is the way from the tile to the open air: one of the two is 0, the other 1 or -1.
     *  Slime that's already there is only renewed. */
    static void spawn(Entity owner, float x, float y, int sideX, int sideY) {
        forgetOldWorld();
        float tileX = World.getTileX(x) + Tile.WIDTH / 2, tileY = World.getTileY(y) + Tile.HEIGHT / 2;
        float rotation = sideY > 0 ? 0 : sideY < 0 ? 180 : sideX > 0 ? 270 : 90;
        Slick oldest = null;
        int count = 0;
        for(Slick slick : ALL) {
            if(slick.tileX == tileX && slick.tileY == tileY && slick.getRotation() == rotation) {
                slick.lifeTimer.reset();
                return;
            }
            if(slick.owner == owner) {
                count++;
                if(oldest == null || slick.lifeTimer.start < oldest.lifeTimer.start) oldest = slick;
            }
        }
        if(count >= MAX_PER_SNAIL) oldest.destroy();

        Slick slick = POOL.obtain();
        slick.setDelete(false);
        slick.owner = owner;
        slick.tileX = tileX;
        slick.tileY = tileY;
        slick.setRotation(rotation);
        slick.setPosition(tileX - Tile.WIDTH / 2 + sideX * THICKNESS, tileY - Tile.HEIGHT / 2 + sideY * THICKNESS);
        slick.lifeTimer.reset();
        ALL.add(slick);
        World.CURRENT.addEntity(slick);
    }

    /** Whether there is slime on top of the tile at x, y. */
    static boolean isFloor(float x, float y) {
        if(ALL.size == 0) return false;
        forgetOldWorld();
        for(Slick slick : ALL)
            if(slick.getRotation() == 0 && Math.abs(x - slick.tileX) <= Tile.WIDTH / 2
                    && Math.abs(y - slick.tileY) <= Tile.HEIGHT / 2)
                return true;
        return false;
    }

    private static void forgetOldWorld() {
        if(world != World.CURRENT) ALL.clear();
        world = World.CURRENT;
    }
}
