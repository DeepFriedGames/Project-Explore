package com.shdwfghtr.entity;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Pool;
import com.shdwfghtr.asset.TimeService;
import com.shdwfghtr.explore.GameCamera;
import com.shdwfghtr.explore.GdxGame;

public class Wasp extends Enemy implements Pool.Poolable {
    public static final Pool<Wasp> POOL = new Pool<Wasp>() {
        @Override
        protected Wasp newObject() {
            return new Wasp();
        }
    };
    private WaspNest nest; //the one waiting for this wasp to go. Null once it has gone

    private Wasp() {
        super("enemy_wasp");
        this.health = 3;
        this.damage = Damage.WASP;
        this.speed = 0.6f;
    }

    @Override
    void setAnimation(Animation<TextureRegion> animation) {
        animation.setFrameDuration(0.05f);
        super.setAnimation(animation);
    }

    @Override
    public void update(float delta) {
        super.update(delta);
        if(!GameCamera.CURRENT.getBox().overlaps(getBox())) {
            //it goes quietly: no explosion and no drops
            setDelete(true);
            leave();
            return;
        }
        if(d.x == 0) {
            left = Player.CURRENT.getCenterX() < getCenterX();
            
            if (Math.abs(getCenterY() - Player.CURRENT.getCenterY()) < getHeight() / 2)
                if (left) d.set(-3 * speed, 0);
                else d.set(3 * speed, 0);
        }
    }

    @Override
    public void draw(Batch batch) {
        TextureRegion tr = getAnimation().getKeyFrame(TimeService.getTime());
        if((!tr.isFlipX() && !left) || (tr.isFlipX() && left))
            tr.flip(true, false);
        batch.draw(tr, getX(), getY());
    }

    @Override
    public void respawn() {
        super.respawn();
        this.health = 3;
    }

    @Override
    public void takeDamage(float amount) {
        if(!hurt) GdxGame.getAudioService().playSound("enemy_damage");
        super.takeDamage(amount);
    }

    @Override
    public void reset() {
        setPosition(0, 0);
    }
    
    /** Only for the nest that has just taken this wasp from the pool. */
    void setNest(WaspNest nest) {
        this.nest = nest;
    }

    @Override
    void destroy() {
        super.destroy();
        leave();
    }

    /** Beaten or off camera: tells its nest, even one that isn't being updated, and returns to the pool, only once. */
    private void leave() {
        if(nest == null) return;
        nest.waspGone(this);
        nest = null;
        //the world holds on to it until the next frame, and would refuse to add it again before that
        Gdx.app.postRunnable(new Runnable() {
            @Override
            public void run() {
                POOL.free(Wasp.this);
            }
        });
    }
}
