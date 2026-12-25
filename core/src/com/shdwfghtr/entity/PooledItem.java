package com.shdwfghtr.entity;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Pool;
import com.shdwfghtr.asset.TimeService.Timer;
import com.shdwfghtr.asset.TimeService;
import com.shdwfghtr.explore.GdxGame;

public class PooledItem extends Item implements Pool.Poolable {
    public static final Pool<PooledItem> POOL = new Pool<PooledItem>() {
        @Override
        protected PooledItem newObject() {
            return new PooledItem();
        }
    };
    final Timer lifeTimer = new Timer(4.2f) {
        @Override
        public boolean onCompletion() {
            destroy();
            return true;
        }
    };

    private PooledItem() { super(); }

    PooledItem(String name, float x, float y) {
        super(name, x, y);
    }

    public void set(String name, float x, float y) {
        this.lifeTimer.reset();
        this.name = name;
        TextureRegion tr = GdxGame.getTextureAtlasService().findEntityRegion(name);
        int width = tr.getRegionWidth();
        int height = tr.getRegionHeight();
        this.setBounds(x - width / 2, y - height / 2, width, height);
	}
    
    @Override
    public void reset() {
        setBounds(0, 0, 0, 0);
        name = "item_";
    }

    /** Every item ends here, whether it's picked up or runs out. This is the only place that returns one to the pool. */
    @Override
    void setDelete(boolean b) {
        if(b && !isDead()) {
            TimeService.removeTimer(lifeTimer); //or it would return the item a second time
            //the world holds on to it until the next frame, and would refuse to add it again before that
            Gdx.app.postRunnable(new Runnable() {
                @Override
                public void run() {
                    POOL.free(PooledItem.this);
                }
            });
        }
        super.setDelete(b);
    }
}
