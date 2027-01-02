package com.shdwfghtr.entity;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.ParticleEffectPool;
import com.badlogic.gdx.graphics.g2d.ParticleEmitter;
import com.badlogic.gdx.math.Vector2;
import com.shdwfghtr.asset.ParticleService;
import com.shdwfghtr.explore.GameCamera;
import com.shdwfghtr.explore.GdxGame;
import com.shdwfghtr.explore.DeathCause;
import com.shdwfghtr.explore.World;

/**
 * Created by Stuart on 7/15/2015.
 * Gnats are a type of @Enemy which latch onto the player and slowly drain their oxygen
 */
public class Gnats extends Enemy {
	private static final float MIN_DST2_TO_PLAYER = 6400; //(5 * Tile.WIDTH)^2
    //faster than the player, but they take half a second to get there, and as long to turn back
    private static final float CHASE_SPEED = 2, ACCELERATION = CHASE_SPEED / 30;
    private final Vector2 wanted = new Vector2(); //the speed that it's working up to
    private transient ParticleEffectPool.PooledEffect effect;
    
    public Gnats(float x, float y) {
        super("enemy_gnats", x, y);
        this.damage = Damage.GNATS;
        this.health = 1;
        this.speed = 0.5f;
        this.d.set(speed, 0);
        effect = GdxGame.getParticleService().obtain("gnats", true);
        ParticleEmitter[] emitters = effect.getEmitters().toArray(ParticleEmitter.class);
        for(ParticleEmitter emitter : emitters)
            emitter.setContinuous(true);
    }

    @Override
    public void loadAnimation(World world) {
        super.loadAnimation(world);
        getAnimation().setFrameDuration(0.08f);
        getAnimation().setPlayMode(Animation.PlayMode.LOOP_RANDOM);
        ParticleService.colorEffect(effect, world.palette[2]);
    }

    @Override
    public void update(float delta) {
        super.update(delta);
        if(effect == null) effect = GdxGame.getParticleService().obtain("gnats", true);
        if(!GameCamera.CURRENT.getBox().overlaps(World.CURRENT.getSector(getCenter()).getBox()))
            setDelete(true);            
        effect.setPosition(getCenterX(), getCenterY());

        if(getCenter().dst2(Player.CURRENT.getCenterX(), Player.CURRENT.getCenterY()) < MIN_DST2_TO_PLAYER)
            wanted.set(Player.CURRENT.getCenterX() - getCenterX(), Player.CURRENT.getCenterY() - getCenterY()).setLength(CHASE_SPEED);
        else if(d.isZero(0.01f))
            wanted.set(World.RANDOM.nextFloat(), World.RANDOM.nextFloat()).setLength(speed);
        else
            wanted.set(d).setAngle(World.RANDOM.nextInt(20) + (d.angle() - 10)).setLength(speed);
        d.add(wanted.sub(d).limit(ACCELERATION));
    }
    
    @Override
    public void collideWith(Entity e) {
        super.collideWith(e);
        if(e instanceof Player && !e.hurt) {
            GdxGame.getAudioService().playSound("gnat", 0.4f, 1, (getCenterX() - e.getCenterX()) / 16f);
            ((Player) e).takeDamage(damage, DeathCause.of(getName()), this); //too small to throw them
        }
    }

    @Override
    public void takeDamage(float amount) {
        if(!hurt) GdxGame.getAudioService().playSound("enemy_damage");
        super.takeDamage(amount);
    }
        
    @Override
    public void setDelete(boolean b) {
        super.setDelete(b);
        if(b) {
            setPosition(0, 0);
            effect.setPosition(0, 0);
            ParticleEmitter[] emitters = effect.getEmitters().toArray(ParticleEmitter.class);
            for(ParticleEmitter emitter : emitters)
                emitter.setContinuous(false);
        }
    }

    @Override
    public void respawn() {
        super.respawn();
        effect = GdxGame.getParticleService().obtain("gnats", true);
        this.health = 1;
        this.d.set(speed, 0);
        ParticleEmitter[] emitters = effect.getEmitters().toArray(ParticleEmitter.class);
        for(ParticleEmitter emitter : emitters)
            emitter.setContinuous(true);
    }
}
