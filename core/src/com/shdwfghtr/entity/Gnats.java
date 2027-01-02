package com.shdwfghtr.entity;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.ParticleEffectPool;
import com.badlogic.gdx.graphics.g2d.ParticleEmitter;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.shdwfghtr.asset.ParticleService;
import com.shdwfghtr.explore.Air;
import com.shdwfghtr.explore.GameCamera;
import com.shdwfghtr.explore.GdxGame;
import com.shdwfghtr.explore.DeathCause;
import com.shdwfghtr.explore.World;

/**
 * Created by Stuart on 7/15/2015.
 * Gnats are a type of @Enemy which latch onto the player and slowly drain their oxygen. Near the player they make for
 * where the air comes out of the suit, slower the nearer they get. So they settle on a player who stands still, and
 * trail behind one who moves. Everything is counted in game steps.
 */
public class Gnats extends Enemy {
	private static final float MIN_DST2_TO_PLAYER = 6400; //(5 * Tile.WIDTH)^2
    //faster than the player, but they take half a second to get there, and as long to turn back
    private static final float CHASE_SPEED = 2, ACCELERATION = CHASE_SPEED / 30;
    //what to tune. Distances are the game's pixels, and a step is a sixtieth of a second
    //they head for the leak at this part of the distance each step, up to CHASE_SPEED. More lets a runner get further
    private static final float ARRIVE_STEPS = 36;
    private static final float BUZZ = 1.5f;        //how far they jiggle each way around where they're flying
    private static final float BUZZ_ACROSS = 13, BUZZ_UP = 19; //steps for one jiggle there and back
    private static final float BESIDE = 10;        //a second and third cloud hover this far to the sides
    private final Vector2 wanted = new Vector2(); //the speed that it's working up to
    private final Vector2 buzz = new Vector2();   //how far the jiggle has it from where it's flying
    private int buzzSteps;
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
        fly(delta);
        if(effect == null) effect = GdxGame.getParticleService().obtain("gnats", true);
        if(!GameCamera.CURRENT.getBox().overlaps(World.CURRENT.getSector(getCenter()).getBox()))
            setDelete(true);            
        effect.setPosition(getCenterX(), getCenterY());
    }

    /** Moves them for one step, and picks the speed for the next. */
    void fly(float delta) {
        super.update(delta);
        Player player = Player.CURRENT;
        if(getCenter().dst2(player.getCenterX(), player.getCenterY()) < MIN_DST2_TO_PLAYER) {
            int place = getPlace();
            //the first cloud is on the leak, and the others beside it, so that they don't look like one
            float aside = place % 3 == 0 ? 0 : place % 3 == 1 ? -BESIDE : BESIDE;
            wanted.set(player.getCenterX() + aside,
                    player.getY() + Air.getHoleHeight(player.getRegionHeight()) + Math.abs(aside) / 2)
                    .sub(getCenterX() - buzz.x, getCenterY() - buzz.y)
                    .scl(1 / ARRIVE_STEPS).limit(CHASE_SPEED);
            buzzSteps++;
            float x = BUZZ * MathUtils.sin(buzzSteps * MathUtils.PI2 / BUZZ_ACROSS + 2 * place),
                    y = BUZZ * MathUtils.sin(buzzSteps * MathUtils.PI2 / BUZZ_UP + 2 * place);
            translate(x - buzz.x, y - buzz.y);
            buzz.set(x, y);
        } else if(d.isZero(0.01f))
            wanted.set(World.RANDOM.nextFloat(), World.RANDOM.nextFloat()).setLength(speed);
        else
            wanted.set(d).setAngle(World.RANDOM.nextInt(20) + (d.angle() - 10)).setLength(speed);
        d.add(wanted.sub(d).limit(ACCELERATION));
    }

    /** How many other clouds of gnats that are near enough to chase the player come before this one. */
    private int getPlace() {
        int place = 0;
        for(Entity e : World.CURRENT.getActiveEntities()) {
            if(e == this) break;
            if(e instanceof Gnats && !e.isDead()
                    && e.getCenter().dst2(Player.CURRENT.getCenterX(), Player.CURRENT.getCenterY()) < MIN_DST2_TO_PLAYER)
                place++;
        }
        return place;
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
        buzz.setZero();
        ParticleEmitter[] emitters = effect.getEmitters().toArray(ParticleEmitter.class);
        for(ParticleEmitter emitter : emitters)
            emitter.setContinuous(true);
    }
}
