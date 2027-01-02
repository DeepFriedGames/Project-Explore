package com.shdwfghtr.entity;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.ParticleEffectPool;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;
import com.shdwfghtr.asset.DataService;
import com.shdwfghtr.asset.InventoryService;
import com.shdwfghtr.asset.ParticleService;
import com.shdwfghtr.asset.TimeService;
import com.shdwfghtr.explore.Cheats;
import com.shdwfghtr.explore.GameCamera;
import com.shdwfghtr.explore.GameState;
import com.shdwfghtr.explore.GdxGame;
import com.shdwfghtr.explore.DeathCause;
import com.shdwfghtr.explore.Tile;
import com.shdwfghtr.explore.Upgrade;
import com.shdwfghtr.explore.Economy;
import com.shdwfghtr.explore.World;
import com.shdwfghtr.screens.GameScreen;

import java.util.HashMap;
import com.shdwfghtr.asset.Text;

public class Player extends Entity {
    //How movement feels, to be tuned. Speeds are in pixels per step of the game, of which there are 60 in a second.
    public static final float JUMP_SPEED = 4.44f; //upwards as a jump starts. Each jump_up adds to it
    public static final float STANDING_JUMP_PACE = 2 / 3f,    //the part of the walking speed that a jump from standing can steer with
            WALK_SPEED = 1.65f;             //each speed_up adds to it
    private static final float
            WALK_ACCEL = 0.17f,             //gained each step on the ground: full walking speed in 10 steps
            WALK_DECEL = 0.3f,              //lost each step after letting go: stopped in 6 steps
            WALK_TURN = 0.45f;              //lost each step while still going the other way
    //JumpMap works out from the public ones what can be climbed, so changing one of those also changes planets. JumpCheck
    //in mapgeneration, and Jumps in the soak-worlds skill, have copies. Change those too

    public static final float MAX_CHARGE = 3f, CHARGE_RATE = 1.005f, SCALE = 7 / 8f;
    private static final float STAND_HEIGHT = 32 * SCALE; //the other pictures are shorter
    public static final float WIDTH = 10; //of the body that collides. The picture is wider, and centred on it
    //how far from the middle the gun's end and the back foot are in the pictures
    private static final float MUZZLE = 7, STEP_BEHIND = 7, STEP_AHEAD = 2;
    private static final float WALL_REACH = 11; //how far beside the body a wall can still be jumped off
    private static final float WALL_GAP = 1.01f; //just over the pixel that stopping at a wall leaves
    private static final float TRAUMA_RATIO = 0.1f / 3;  //the amount of trauma per damage
    public static Player CURRENT;
    private static long soundID = -1;
    private static final float FRICTION = 0.95f; //the part of the speed that is left after a frame of walking
    //how forgiving jumps are, in steps of the game, of which there are 60 in a second. 0 turns one off
    private static final int COYOTE_STEPS = 6,      //a jump still counts this long after walking off a ledge
            JUMP_BUFFER_STEPS = 6;                  //and a press this long before landing counts on landing

    public ParticleEffectPool.PooledEffect oxygenEffect;
    private ParticleEffectPool.PooledEffect stepEffect;
    private final HashMap<String, Animation<TextureRegion>> animations = new HashMap<>();
    public float charge = 1, jump_speed = JUMP_SPEED, bullet_life = 0.18f; //bullet_life is in seconds
    public boolean UP, SPIN, RUN, DOWN, MORPH, MISSILE;
    /** Where the player is steering: -1 is all the way left, 1 all the way right, and 0 nowhere. */
    public float push;
    private boolean walking; //the speed to the side is from steering, not from a hit or a ride
    private boolean standingJump; //in a jump that started from standing
    private boolean slowed; //by the ground, in the last step
    private boolean doubleJumped; //since the player last jumped from the ground
    private int airSteps = COYOTE_STEPS + 1; //since walking off the ground. Above COYOTE_STEPS the chance is gone
    private int bufferSteps; //left for a jump that was pressed too early to still happen
    private int heldSteps; //how long the button was held for that press
    private boolean letGo; //of the button, before the jump happened
    private int hopSteps; //above 0 while a jump from an early press still has to rise, even if the button was let go of
    private Entity ride; //the snail, dropper or thorn the player last stood on
    private int rideFrames; //above 0 while standing on it
    private boolean sliding; //on slime
    private boolean fallen; //out of oxygen. There's no way back from this
    private String deathCause; //what took the last of the oxygen
    private final Rectangle body = new Rectangle();
    private float slideSpeed; //the real speed while sliding. d.x is the speed that the player is trying to reach
    public int maxHealth = 99, maxMissiles, missiles, armor, maxArmor;

    public Player() {
        this(0, 0);
    }

    public Player(float x, float y) {
        super("player_stand_front", x, y);
        this.health = 99;
        this.power = 3;
        this.speed = WALK_SPEED;
        this.persistent = true;
        fitBody(getRegionHeight() * SCALE);
    }

    /** The body is narrower than the picture, which stays as large as it was and centred over the feet. */
    private void fitBody(float height) {
        setSize(WIDTH, height);
        setScale(getRegionWidth() / WIDTH, getRegionHeight() / height);
        setOrigin(WIDTH / 2, 0);
    }

    /** Gives the body the height of the picture, but never pushes it into anything solid. A taller picture under a
     *  ceiling moves the player down. Where there's no room for that, the body stays short until there is. */
    private void resizeBody() {
        float height = getRegionHeight() * SCALE;
        if(height > getHeight() && !fits(getX(), getY(), height)) {
            float lower = World.getTileY(getY() + height - 0.01f) - height;
            if(fits(getX(), lower, height)) setY(lower);
            else height = getHeight();
        }
        fitBody(height);
    }

    /** Whether nothing solid is where a body this tall would be, with its left side and feet here. */
    private boolean fits(float x, float y, float height) {
        for(float atY : new float[]{y + 0.01f, y + height / 2, y + height - 0.01f})
            if(World.CURRENT.isBlocked(x, atY) || World.CURRENT.isBlocked(x + WIDTH, atY)) return false;
        return true;
    }

    /** What collides, instead of the rectangle around the picture. */
    @Override
    public Rectangle getBoundingRectangle() {
        return body.set(getX(), getY(), getWidth(), getHeight());
    }

    /** @param heading which way the player goes, by its sign */
    private boolean isByWall(float heading) {
        return (World.CURRENT.isBlocked(getX() - WALL_REACH, getY()) && heading > 0)
                || (World.CURRENT.isBlocked(getRight() + WALL_REACH, getY()) && heading < 0);
    }

    /** Whether the player is walking into something solid beside them. The speed doesn't tell: after a stop at a
     *  wall there can be a little room left, which takes a few more steps to close. */
    boolean isPushingWall() {
        float heading = push != 0 ? push : d.x;
        //a run that's faster than walking may be about to break through
        if(heading == 0 || Math.abs(d.x) > speed || !super.onGround()) return false;
        float x = heading > 0 ? getRight() + WALL_GAP : getX() - WALL_GAP;
        return World.CURRENT.isBlocked(x, getY()) || World.CURRENT.isBlocked(x, getCenterY())
                || World.CURRENT.isBlocked(x, getTop());
    }

    public void loadAnimations() {
        Animation.PlayMode playMode;
        float duration;
        Array<TextureAtlas.AtlasRegion> regions = World.CURRENT.entityAtlas.getRegions();
        int size = regions.size;
        for (int i = 0; i < size; i++) {
            TextureAtlas.AtlasRegion ar = regions.get(i);

            if(ar.name.contains("player")) {
                if(!animations.containsKey(ar.name)){
                    duration = 0.1f;
                    playMode = Animation.PlayMode.LOOP;
                    if (ar.name.contains("walk")) duration = 0.8f / speed / 6;
                    else if (ar.name.contains("spin")) duration = 0.05f;
                    else if (ar.name.contains("phase")) duration = 0.016f;
                    else if (ar.name.contains("bomb")) duration = 0.2f;
                    else if (ar.name.contains("explosion")) {
                        duration = 0.02f;
                        playMode = Animation.PlayMode.NORMAL;
                    }
                    animations.put(ar.name, new Animation<TextureRegion>(duration, World.CURRENT.entityAtlas.findRegions(ar.name), playMode));

                }
            }
        }
    }

    /** Tears the suit, so that oxygen leaks out over the next moments, and then takes some of the armor.
     *  @param cause what did it, from DeathCause
     *  @param from the creature that did it, which the air escapes away from, or null */
    void takeDamage(Damage damage, String cause, Entity from) {
        if(Cheats.noDamage) return;
        if(!hurt) {
            wound(damage, cause, from);
            hurt = true;
            Entity.HurtTimer hurtTimer = HURT_TIMER_POOL.obtain();
            hurtTimer.entity = this;
            hurtTimer.duration = 0.8f;
            hurtTimer.reset();
        }
    }

    /** A gnat bite. Unlike a hit it leaves the player open to everything else, and they don't flash: the gnats wait
     *  on their own before the next one. They don't bite while the player is hurt by something else.
     *  @return whether they bit */
    boolean bite(Damage damage, String cause, Entity from) {
        if(hurt || Cheats.noDamage || !World.CURRENT.air.bite()) return false;
        wound(damage, cause, from);
        return true;
    }

    private void wound(Damage damage, String cause, Entity from) {
        GdxGame.getAudioService().playSound("player_damage");
        float oxygen = damage.getOxygen(armor);
        World.CURRENT.air.leak(oxygen, cause);
        World.CURRENT.air.tearSuit(this, from);
        armor = Math.max(armor - damage.armor, 0);
        GameCamera.CURRENT.addTrauma((oxygen + damage.armor) * TRAUMA_RATIO);
    }

    /** All oxygen is lost through here, so that the death screen can say what took the last of it. */
    public void loseHealth(float amount, String cause) {
        if(health > 0 && health - amount <= 0) deathCause = cause;
        health -= amount;
    }

    public boolean hasFallen() {
        return fallen || health <= 0;
    }

    /** May be null, if nothing said what it was. */
    public String getDeathCause() {
        return deathCause;
    }

    @Override
    public void update(float delta) {
        sliding = !MORPH && !isRiding() && d.y <= 0 && Slick.isFloor(getCenterX(), getY() - 1);
        steer();
        if(sliding) slide(delta);
        else {
            super.update(delta);
            slideSpeed = d.x;
        }
        updateJump();
        final Sound razorJumpSound = GdxGame.getAssetService().getResource("audio/razor_jump.wav", Sound.class);
        if(SPIN && itemActive("razor_jump") && soundID < 0)
            soundID = GdxGame.getAudioService().playSound("razor_jump", 0.7f, 1, 0, true);
        else if(!SPIN || !itemActive("razor_jump")) {
            razorJumpSound.stop(soundID);
            soundID = -1;
        }
        if(oxygenEffect != null)
            oxygenEffect.setPosition(getCenterX(), getTop());

        if(missiles <= 0) {
            missiles = 0;
            MISSILE = false;
        } else if(missiles > maxMissiles) missiles = maxMissiles;
        if(Cheats.endlessMissiles) missiles = 99;
        if(health <= 0) fallen = true; //the game screen ends the run when this step is over
        else if(health > maxHealth) health = maxHealth;
        if(armor < 0) armor = 0;
        else if(armor > maxArmor) armor = maxArmor;

    }

    /** Turns where the player is steering into speed. On the ground that builds up and slows down over a few steps.
     *  In the air, on a ride, and on slime,
     *  which slows things down in its own way, it's there at once. */
    private void steer() {
        boolean wasSlowed = slowed;
        slowed = false;
        boolean easing = !sliding && !isRiding() && d.y <= 0 && super.onGround();
        float target = push * speed;
        if(push != 0) {
            walking = true;
            if(!easing) {
                if(standingJump) target *= STANDING_JUMP_PACE;
                if(Math.abs(push) < 1 || Math.abs(d.x) < Math.abs(target)) d.x = target;
                else if(RUN && !standingJump) d.x += Math.signum(push) * 0.05f;
                return;
            }
        } else if(!walking) return; //the speed is from something else
        else if(!easing) {
            stop();
            return;
        }

        float own = wasSlowed ? d.x / FRICTION : d.x; //without what the ground took
        if(push == 0) own = approach(own, 0, WALK_DECEL);
        else if(own * target < 0) own = approach(own, target, WALK_TURN);
        else if(Math.abs(push) >= 1 && Math.abs(own) > speed - 0.001f) {
            if(RUN) own += Math.signum(push) * 0.05f;
            else own = approach(own, target, WALK_DECEL);
        } else own = approach(own, target, Math.abs(own) < Math.abs(target) ? WALK_ACCEL : WALK_DECEL);
        d.x = own;
        walking = own != 0;
    }

    private static float approach(float value, float target, float step) {
        return value < target ? Math.min(value + step, target) : Math.max(value - step, target);
    }

    /** Whether the speed to the side is the player's own, and not from a hit or a ride. */
    public boolean isSteering() {
        return walking;
    }

    /** Stops at once, such as to crouch. */
    public void stop() {
        d.x = 0;
        walking = false;
    }

    /** A direction was let go of. In the air and on a ride that stops the player at once, and on the ground they
     *  slow down over a few steps. */
    public void stopIfNotOnGround() {
        if(isRiding() || d.y > 0 || !super.onGround()) stop();
    }

    /** Keeps count for the forgiving jumps. Called once a step, after the player has moved. */
    private void updateJump() {
        if(onGround()) {
            airSteps = 0;
            standingJump = false;
        }
        else if(d.y > 0) airSteps = COYOTE_STEPS + 1; //thrown into the air, which isn't walking off a ledge
        else if(airSteps <= COYOTE_STEPS) airSteps++;

        if(hopSteps > 0 && --hopSteps == 0 && letGo && d.y > 0) d.y = 0;

        if(bufferSteps <= 0) return;
        if(!letGo) heldSteps++;
        if(onGround() && !MORPH) {
            jump();
            hopSteps = Math.max(1, heldSteps); //so a tap goes as high as it would have from the ground
        } else bufferSteps--;
    }

    public void jump() {
        GdxGame.getAudioService().playSound("jump");
        if(push == 0 && walking && !isRiding()) stop(); //still coasting to a halt, which is standing
        //a direction that's held gives the spin jump its full speed, however short the run-up
        else if(push != 0 && (d.x * push <= 0 || Math.abs(d.x) < Math.abs(push * speed))) d.x = push * speed;
        if(d.x != 0) {
            SPIN = true;
            walking = push != 0;
        }
        d.y = jump_speed; //as high from standing as spinning (#174)
        standingJump = !SPIN;
        DOWN = false;
        //or the player could jump again in mid-air
        airSteps = COYOTE_STEPS + 1;
        rideFrames = 0;
        bufferSteps = 0;
        hopSteps = 0;
    }

    /** The jump button was pressed too early to jump. It still counts if the player lands very soon. */
    public void bufferJump() {
        bufferSteps = JUMP_BUFFER_STEPS;
        heldSteps = 0;
        letGo = false;
    }

    /** The jump button was let go of, which ends the way up. */
    public void releaseJump() {
        letGo = true;
        if(hopSteps == 0 && d.y > 0) d.y = 0;
    }

    /** Drops a press that is still waiting for the ground. */
    public void forgetJump() {
        bufferSteps = 0;
    }

    /** Ends the sound of the razor spin, which would go on by itself after the player is gone. */
    public static void stopSounds() {
        if(soundID < 0) return;
        GdxGame.getAssetService().getResource("audio/razor_jump.wav", Sound.class).stop(soundID);
        soundID = -1;
    }

    /** The Anti-Gravity Field Generator makes HEAVY planets feel STANDARD. LIGHT planets stay light. */
    private float getGravity() {
        float gravity = World.CURRENT.getGravity();
        if(itemActive("anti_gravity")) return Math.min(gravity, World.GRAVITY * World.STANDARD_GRAVITY);
        return gravity;
    }

    private boolean isRiding() {
        return rideFrames > 0 && !MORPH;
    }

    /** Whether the player fits with their left side and feet here, all the way across, and with room to stand up. */
    private boolean hasHeadroom(float x, float feet) {
        float top = feet + (MORPH ? getHeight() : STAND_HEIGHT);
        return !World.CURRENT.isBlocked(x, top)
                && !World.CURRENT.isBlocked(x + getWidth() / 2, top)
                && !World.CURRENT.isBlocked(x + getWidth(), top);
    }

    /** Just below a ceiling that only blocks one side of the player, moves them a pixel towards the gap next to it. */
    private void slideIntoGap() {
        float feet = getY() + 2; //early enough to finish before a climbing ride gets there
        if(hasHeadroom(getX(), feet)) return;
        for(int distance = 1; distance <= getWidth() / 2; distance++)
            for(int side = -1; side <= 1; side += 2) {
                if(!hasHeadroom(getX() + side * distance, feet)) continue;
                float edge = (side < 0 ? getX() : getRight()) + side;
                if(d.x * side >= 0 //walking the other way stops it
                        && !World.CURRENT.isBlocked(edge, getY())
                        && !World.CURRENT.isBlocked(edge, getCenterY())
                        && !World.CURRENT.isBlocked(edge, getTop()))
                    translateX(side);
                return;
            }
    }

    @Override
    public boolean onGround() {
        return isRiding() || super.onGround();
    }

    /** Asked when the jump button is pressed. Saying yes in mid-air, away from a wall, uses up the double jump. */
    public boolean canJump() {
        if(onGround() || airSteps <= COYOTE_STEPS) {
            doubleJumped = false;
            return true;
        }
        if(!SPIN) return false;
        //a direction that was just pressed counts, though it only turns into speed in the next step
        if(itemActive("wall_jump") && isByWall(push != 0 ? push : d.x))
            return true;
        if(itemActive("double_jump") && !doubleJumped && d.y > -3.8 && d.y < -1.6) {
            doubleJumped = true;
            return true;
        }
        return false;
    }

    /** Chooses the player's picture, which also decides how tall they are. Called once after each step of the game. */
    public void pose() {
        try {
            String newName = "player_";

            if (MORPH) newName = newName.concat("roll");
            else if (SPIN && !DOWN)
                if (itemActive("wall_jump") && isByWall(d.x))
                    newName = newName.concat("jump_wall");
                else if (itemActive("razor_jump")) newName = newName.concat("razor_spin");
                else newName = newName.concat("spin");
            else if (d.y != 0 && !isRiding())
                if (UP) newName = newName.concat("jump_up");
                else if (DOWN) newName = newName.concat("jump_down");
                else newName = newName.concat("jump");
            else if (((GdxGame) Gdx.app.getApplicationListener()).getScreen() instanceof GameScreen)
                if (((GameScreen) ((GdxGame) Gdx.app.getApplicationListener()).getScreen()).getState() == GameState.PAUSE)
                    newName = newName.concat("stand_front");
                else if (isRiding() ? Math.abs(d.x - ride.d.x) > 0.01f : d.x != 0 && !isPushingWall())
                    if (UP) newName = newName.concat("walk_up");
                    else if (RUN) newName = newName.concat("run");
                    else newName = newName.concat("walk");
                else if (DOWN) newName = newName.concat("crouch");
                else if (UP) newName = newName.concat("stand_up");
                else newName = newName.concat("stand");

            //some poses have no picture with missiles, such as the razor spin
            if (MISSILE && animations.containsKey(newName.concat("_missile"))) newName = newName.concat("_missile");

            if (!newName.matches(name)) {
                name = newName;
                setAnimation(animations.get(name));
            }

            setRegion(getAnimation().getKeyFrame(TimeService.getTime()));
            resizeBody();

            //creates cute little dust particles when the player takes a step

            if (name.contains("walk") && (getAnimation().getKeyFrameIndex(TimeService.getTime()) == 1 || getAnimation().getKeyFrameIndex(TimeService.getTime()) == 4)) {
                float efx = getCenterX() + (left ? -STEP_BEHIND : STEP_AHEAD);
                stepEffect = GdxGame.getParticleService().obtain("step", true);

                if (World.CURRENT.isBlocked(efx, getY() - World.CURRENT.getGravity() * GdxGame.STEP) && stepEffect != null) {
                    ParticleService.colorEffect(stepEffect, World.CURRENT.palette[2]);
                    stepEffect.setPosition(efx, getY());
                }
            }
        } catch (Exception e) {
            System.out.println(getName());
            e.printStackTrace();
        }
    }

    @Override
    public void draw(Batch batch) {
        if (itemActive("mach_boots"))
            for (int i = 1; i < speed * 2; i++)
                if (Math.abs(d.x) > speed && World.RANDOM.nextFloat() < 0.4f)
                    batch.draw(this, getCenterX() - getRegionWidth() / 2f - (Math.abs(d.x) - speed) * i * d.x, getY() - (Math.abs(d.x) - speed) * i * d.y);
        super.draw(batch);
        if (charge > 1.2f) drawGlow(batch);
    }

    /** Adds the player's picture on top of itself, which brightens it. It pulses, and gets stronger with the charge. */
    private void drawGlow(Batch batch) {
        int src = batch.getBlendSrcFunc(), dst = batch.getBlendDstFunc();
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
        setAlpha(charge / MAX_CHARGE * (0.6f + 0.4f * (float) Math.sin(TimeService.getTime() * 15)));
        super.draw(batch);
        setAlpha(1);
        batch.setBlendFunction(src, dst);
    }

    @Override
    public void collideWith(Entity e) {
        if(fallen) return; //nothing that's picked up now may bring the player back
        if(e instanceof Midasium) {
            if(health > 0 && !World.CURRENT.isBlocked(e.getCenterX(), e.getCenterY()))
                ((Midasium) e).collect(World.CURRENT);
            return;
        }
        if(e instanceof Item && !World.CURRENT.isBlocked(e.getCenterX(), e.getCenterY())) {
            Item item = (Item) e;
            String itemName = item.getName();
            Upgrade major = Upgrade.findMajor(itemName);
            if(major != null && InventoryService.knows(major)) {
                if(health > 0) sell(item, major);
                return;
            }
            if(itemName.contains("O2_large")) {
                health += 25;
                GdxGame.getAudioService().playSound("oxygen");
            } else if(itemName.contains("O2_small")) {
                health += 10;
                GdxGame.getAudioService().playSound("oxygen");
            } else if(itemName.contains("oxygen_tank")) {
                maxHealth += 100;
                health = maxHealth;
                GdxGame.getAudioService().playSound("oxygen");
            } else if(itemName.contains("ammo")) {
                missiles += 1;
                GdxGame.getAudioService().playSound("ammo");
            } else if(itemName.contains("armor")) {
                armor += 2;
                if(itemName.contains("armor_up"))
                    maxArmor += 2;
                GdxGame.getAudioService().playSound("armor");
            } else {
                GdxGame.getAudioService().playSound("power_up");
                if(itemName.contains("oxygen_tank")) {
                    maxHealth += 100;
                    health = maxHealth;
                } else if(itemName.contains("missile")) {
                    maxMissiles += 3;
                    missiles += 3;
                }
                else if(itemName.contains("power_up"))
                    power += 0.1f;
                else if(itemName.contains("speed_up"))
                    speed += 0.02f;
                else if(itemName.contains("jump_up"))
                    jump_speed += 0.05f;
                else if(itemName.contains("range_up"))
                    bullet_life += 0.6f;
            }
            final String message = Text.get("item." + itemName.replace("item_", ""));
            GdxGame.getUiService().addMessage(message);
            addToInventory(item);
        } if (e instanceof Snail || e instanceof Dropper
                || e instanceof Thorn && ((Thorn) e).isStandable()) {
            if (hasHeadroom(getX(), e.getTop()) && d.y <= 0
                    //the ride may have moved away too since the last frame, for example up a wall
                    && Math.abs(getY() - e.getTop()) <= Math.abs(d.y) + Math.abs(e.d.y) + 0.5f
                    && getRight() > e.getX() && getX() < e.getRight()) {
                if (Math.abs(d.x) < Math.abs(e.d.x)) {
                    d.x = e.d.x;
                }
                if (Math.abs(d.y) < Math.abs(e.d.y)) {
                    d.y = e.d.y;
                }
                if (d.y < -speed) GdxGame.getAudioService().playSound("footstep");
                if (itemActive("razor_jump") && SPIN) e.takeDamage(12);
                setY(e.getTop());
                SPIN = false;
                ride = e;
                rideFrames = 2; //the ride may be checked before or after the player moves
                if (MORPH) d.y /= -3;
                else d.y = Math.abs(e.d.y) < 0.01f ? 0 : e.d.y;
                if (e.d.y > 0.01f) slideIntoGap();
            }
        } else if(e instanceof Enemy && !hurt && ((Enemy) e).damage != null) {
            if((itemActive("razor_jump") && SPIN) || (itemActive("mach_boots") && Math.abs(d.x) > speed*2))
                e.takeDamage(12);
            else if(!(e instanceof Gnats)) //too small to throw anyone. They bite for themselves
                hit(e, ((Enemy) e).damage, DeathCause.of(e.getName()));
        }
    }

    /** Hurts the player and throws them away from what did it, unless they were hurt just now. */
    void hit(Entity e, Damage damage, String cause) {
        if(hurt || Cheats.noDamage) return;
        takeDamage(damage, cause, e);
        World.VECTOR2.set(getCenterX() - e.getCenterX(), 16);
        World.VECTOR2.limit(1.8f);
        d.set(World.VECTOR2);
        walking = false; //thrown
        hopSteps = 0; //a short hop doesn't cut this off
    }

    @Override
    public void checkCollisions() {
        if(Math.abs(d.x) >= speed * 2 ) d.x = Math.copySign(speed * 2, d.x);
        d.y -= getGravity();
        if(rideFrames > 0) rideFrames--;

        float[] ys = {getY(), getCenterY(), getTop()};
        for(float y : ys)
            if(d.x != 0) {
                float x = d.x;
                if(d.x > 0) x += getRight();
                else if(d.x < 0) x += getX();
                Rectangle box = World.getTileBox(x, y);
                char c = World.CURRENT.getChar(x, y);
                if(c == '^') takeDamage(Damage.SPIKES, DeathCause.SPIKES, null);
                if(!World.CURRENT.isBlocked(x, y)) continue;
                if((itemActive("razor_jump") && SPIN && Tile.isBreakable(c)) ||
                        (itemActive("mach_boots") && Math.abs(d.x) > speed * 2 && c == '>'))
                    World.CURRENT.breakTile(x, y);
                else {
                    //up to the wall, but never further than a step, which would be a jump to somewhere else
                    float flush = box.x + (d.x > 0 ? -(getWidth() + 1) : box.width);
                    if(Math.abs(flush - getX()) <= Math.abs(d.x) + 1 && fits(flush, getY(), getHeight()))
                        setX(flush);

                    RUN = false;
                    d.x = 0;
                }
            }
        float[] xs = {getX() + d.x, getRight() + d.x};
        for(float x : xs) {
            float y = getY() + d.y;
            Rectangle box = World.getTileBox(x, y);
            char c = World.CURRENT.getChar(x, y);
            if(d.y < 0) {
                if(!World.CURRENT.isBlocked(x, y)) continue;
                if (itemActive("razor_jump") && SPIN && Tile.isBreakable(World.CURRENT.getChar(x, y)))
                    World.CURRENT.breakTile(x, y);
                else {
                    if(World.VECTOR2.set(getCenterX(), getY()).dst2(x, box.y + box.height) < Tile.HEIGHT * Tile.HEIGHT)
                        setY(box.y + box.height);

                    if (d.y < -3) {
                        GdxGame.getAudioService().playSound("footstep", 1, World.RANDOM.nextFloat() * 0.4f + 0.8f, 0);
                        stepEffect = GdxGame.getParticleService().obtain("dust", true);

                        if (stepEffect != null) {
                            ParticleService.colorEffect(stepEffect, World.CURRENT.palette[2]);
                            stepEffect.setPosition(getCenterX() - STEP_BEHIND, getY());
                        }
                    }
                    World.CURRENT.disruptTile(x, y);
                    SPIN = false;
                    if (MORPH) d.y /= -3;
                    else d.y = 0;
                    if (!RUN && !sliding) {
                        d.x *= FRICTION;
                        slowed = true;
                    }
                }
            }
            if(d.y > 0) {
                y = getTop() + d.y;
                box.set(World.getTileBox(x, y));
                if(c == '^') takeDamage(Damage.SPIKES, DeathCause.SPIKES, null);
                if(!World.CURRENT.isBlocked(x, y)) continue;
                if(itemActive("razor_jump") && SPIN && Tile.isBreakable(World.CURRENT.getChar(x, y)))
                    World.CURRENT.breakTile(x, y);
                else {
                    setY(box.y - getHeight());
                    d.y = -0.001f;
                }
            }
        }
    }

    /** Moves the player over slime: they start, stop and turn around gently.
     *  d.x stays what it would be without slime, so a jump is the same as from normal ground. */
    private void slide(float delta) {
        if(Math.abs(d.x) >= speed * 2) d.x = Math.copySign(speed * 2, d.x);
        float wanted = RUN ? d.x : d.x * FRICTION;
        float change = wanted - slideSpeed;
        float grip = Math.max(Math.abs(change) * Slick.GRIP, Slick.MIN_GRIP);
        slideSpeed += Math.copySign(Math.min(grip, Math.abs(change)), change);
        d.x = slideSpeed;
        super.update(delta);
        if(d.x == 0) slideSpeed = 0; //against a wall, or as good as stopped
        else d.x = wanted;
    }

    public boolean itemActive(String itemName) {
        if(Cheats.allItems) return true;
        return InventoryService.isActive(itemName);
    }

    /** The shoot button was let go of, which fires a charged shot. */
    public void releaseShot() {
        if(charge > 1.2f) fire();
        charge = 1;
    }

    public void fire() {
        SPIN = false;
        if(!MORPH) {
            String name;
            if(MISSILE) {
                name = "missile";
                missiles --;
            } else if(itemActive("phase_shot")) name = "phase_shot";
            else if(itemActive("wide_shot")) name = "wide_shot";
            else name = "bullet";
            GdxGame.getAudioService().playSound(name, 1, World.RANDOM.nextFloat() * 0.4f + 0.8f, 0);

            //a wide shot is three bullets, fanned out. A missile is always one
            if(!MISSILE && itemActive("wide_shot")) {
                Bullet.Volley volley = new Bullet.Volley();
                fireBullet(name, 0, volley);
                fireBullet(name, Bullet.SPREAD, volley);
                fireBullet(name, -Bullet.SPREAD, volley);
            } else fireBullet(name, 0, null);
        } else if(itemActive("bomb")) {
            GdxGame.getAudioService().playSound("bomb");
            Bomb bomb = Bomb.POOL.obtain();
            bomb.setDelete(false);
            bomb.setPower(charge);
            bomb.setPosition(getCenterX() - bomb.getWidth() / 2, getCenterY() - bomb.getHeight()/2);
            bomb.timer.reset();
            World.CURRENT.addEntity(bomb);
        }
    }

    /** Makes one bullet, turned this many degrees from the way the player is aiming. */
    private void fireBullet(String name, float angle, Bullet.Volley volley) {
        Bullet bullet = Bullet.POOL.obtain();
        bullet.setDelete(false);
        bullet.name = name;
        bullet.volley = volley;
        //get the animation for the bullet
        bullet.loadAnimation(World.CURRENT);

        //set the width and height of the bullet
        float w = GdxGame.getTextureAtlasService().findEntityRegion(bullet.name).getRegionWidth(),
                h = GdxGame.getTextureAtlasService().findEntityRegion(bullet.name).getRegionHeight();
        //the base bullet's picture is too small to see at its own size, and the wide shot's is only drawn
        if(name.equals("bullet") || name.equals("wide_shot")) w = h = Bullet.SIZE;
        w += charge - 1;
        h += charge - 1;
        bullet.power = power * charge + (MISSILE ? 2 : 0);
        if(Cheats.strongShots) bullet.power *= Cheats.SHOT_STRENGTH;

        float x, y;
        //set the position of the bullet
        if(UP) {
            y = getTop();
            x = getCenterX() + (left ? -3 : 3) - w / 2;
        } else if(!onGround() && DOWN) {
            y = getCenterY() - h / 2;
            x = getCenterX() - w / 2;
        } else {
            y = getTop() - 9 - h / 2;
            x = getCenterX() + (left ? -MUZZLE - w : MUZZLE);
        }
        bullet.setBounds(x, y, w, h);

        //set the velocity of the bullet
        bullet.d.setZero();
        bullet.target = null;
        if(UP)
            bullet.d.y = Bullet.SPEED;
        else if(!onGround() && DOWN)
            bullet.d.y = -Bullet.SPEED;
        else
            bullet.d.x = left ? -Bullet.SPEED : Bullet.SPEED;
        if(angle != 0) bullet.d.rotate(angle);

        if(MISSILE && itemActive("homing_missile")) {
            float oldDst2 = 100000f;
            for(Entity e : World.CURRENT.getActiveEntities()) {
                if (!(e instanceof Enemy) || !e.getBox().overlaps(GameCamera.CURRENT.getBox())) continue;
                float newDst2 = e.getCenter().dst2(bullet.getCenterX(), bullet.getCenterY());
                if (bullet.target == null || newDst2 < oldDst2) {
                    bullet.target = e;
                    oldDst2 = newDst2;
                }
            }
        }

        //without the long shot bullets will be deleted after 1/10 of a second
        if(!MISSILE) bullet.rangeTimer.reset(bullet_life);

        //bullet is added to the World.CURRENT
        World.CURRENT.addEntity(bullet);
    }

    public static float calculateJumpHeight(float initial_velocity) {
        float maxX = (initial_velocity - World.GRAVITY) / World.GRAVITY; //max of the jump parabola
        float maxHeight = (initial_velocity - World.GRAVITY)*maxX - 0.5f*World.GRAVITY*maxX*maxX; //jump height in pixels
        maxHeight /= Tile.HEIGHT; //jump height in meters
        maxHeight *= 100; //round to the nearest 100th
        maxHeight = Math.round(maxHeight);
        maxHeight /= 100;
        return maxHeight;
    }

    public static float calculateSpeed(float speed) {
        float mpsSpeed = speed; //speed starts in pixels per frame
        mpsSpeed *= 60; //assume 60 frames per second
        mpsSpeed /= Tile.WIDTH; //16 pixels per meter
        mpsSpeed *= 100; //round to the nearest 100th
        mpsSpeed = Math.round(mpsSpeed);
        mpsSpeed /= 100;
        return mpsSpeed;
    }

    public static float calculateBulletRange(float lifetime) {
        float range = lifetime; //how many seconds the bullet is alive for
        range *= 60; //assume 60 frames per second
        range *= Bullet.SPEED; //bullets have a speed of 6 pixels per frame
        range /= Tile.WIDTH; //16 pixels per meter
        range *= 100; //round to the nearest 100th
        range = Math.round(range);
        range /= 100;
        return range;
    }

    /** The player has one already, so this one becomes midasium. */
    private static void sell(Item item, Upgrade upgrade) {
        long value = Economy.getDuplicateValue(World.CURRENT);
        DataService.sell(World.CURRENT, item, value);
        GoldFlecks.count(value);
        GdxGame.getAudioService().playSound("item", 0.6f);
        GdxGame.getUiService().addMessage(Text.get("message.sold", upgrade.getTitle(), value));
        item.destroy();
    }

    private void addToInventory(Item item) {
        if(!InventoryService.isRefill(item.getName()) && health > 0) {
            DataService.save(this); //with the item, or its effect would be lost if the game closes before the next save
            String s = DataService.getSaveString(item);
            if(InventoryService.add(s))
                ((GameScreen) ((GdxGame) Gdx.app.getApplicationListener()).getScreen()).addItemActor(s);
        }
        item.destroy();
    }

    public void save() {
        DataService.save(this);
        GdxGame.getUiService().addMessage(Text.get("message.saved"));
    }

    public static void load(Player player) {
        InventoryService.removeRefills();
        DataService.load(player);
    }
}
