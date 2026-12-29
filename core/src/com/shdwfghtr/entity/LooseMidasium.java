package com.shdwfghtr.entity;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.utils.Array;
import com.shdwfghtr.asset.DataService;
import com.shdwfghtr.explore.Economy;
import com.shdwfghtr.explore.World;

/** Midasium that's thrown out of something: it flies, bounces and can be caught in the air. */
public class LooseMidasium extends Midasium {
    //To be tuned. In pixels, and steps of the game, of which there are 60 in a second
    private static final float FALL = 0.13f, MAX_FALL = 4, BOUNCE = 0.55f;
    private static final int LIFE = 600, BLINK = 150, //it blinks before it goes
            GRACE = 14; //before it can be caught, or what falls out right beside the player would never be seen

    private final boolean fromBoss;
    private int steps;

    private LooseMidasium(long value, boolean fromBoss, float x, float y, float dx, float dy) {
        super(value, x, y);
        this.fromBoss = fromBoss;
        translate(-getWidth() / 2, -getHeight() / 2);
        d.set(dx, dy);
    }

    /** Throws this many specks out of a beaten creature, each worth 1 before the planet type multiplies it. */
    static void dropFrom(Entity creature, int specks) {
        World world = World.CURRENT;
        for(int i = 0; i < specks; i++)
            world.addEntity(new LooseMidasium(Economy.getMultiplier(world.index), false, creature.getCenterX(), creature.getCenterY(),
                    World.RANDOM.nextFloat() * 2 - 1, 1.6f + World.RANDOM.nextFloat()));
    }

    /** One piece of a boss's payment, thrown high enough to be jumped for. */
    static LooseMidasium fromBoss(long value, float x, float y) {
        return new LooseMidasium(value, true, x, y, World.RANDOM.nextFloat() * 4 - 2, 1 + World.RANDOM.nextFloat() * 1.6f);
    }

    /** Puts back what wasn't picked up of a boss beaten in an earlier visit, falling apart from the middle of its
     *  prizes. No random numbers here: this runs while the planet is made, and planets have to repeat. */
    static void addLeftOver(World world, float x, float y) {
        Array<Long> values = split(DataService.getBossMidasium(world), Economy.BOSS_PIECES);
        for(int i = 0; i < values.size; i++)
            world.addEntity(new LooseMidasium(values.get(i), true, x, y, (i - (values.size - 1) / 2f) * 0.2f, 1.5f));
    }

    /** A payment in no more than this many pieces, of sizes that have a picture: some of them large, the rest small. */
    static Array<Long> split(long payment, int pieces) {
        Array<Long> values = new Array<Long>();
        long size = 1;
        while(size * 10 * pieces <= payment * 2) size *= 10;
        //about half of it in larger pieces
        for(long large = size * 10; payment - large >= payment / 2 && values.size < pieces / 3; payment -= large) values.add(large);
        while(payment > 0 && values.size < pieces - 1) {
            long value = Math.min(size, payment);
            values.add(value);
            payment -= value;
        }
        if(payment > 0) values.add(payment);
        return values;
    }

    @Override
    void pay(World world) {
        if(fromBoss) DataService.takeBossMidasium(world, value);
        else DataService.addMidasium(value);
    }

    @Override
    void collect(World world) {
        if(steps >= GRACE) super.collect(world);
    }

    @Override
    public void update(float delta) {
        stateTime += delta;
        if(++steps >= LIFE && !fromBoss) {
            destroy();
            return;
        }
        World world = World.CURRENT;
        float x = getCenterX(), y = getCenterY(), half = getHalfHeight();
        if(world.isBlocked(x + d.x + Math.copySign(half, d.x), y)) d.x *= -BOUNCE;
        else translateX(d.x);
        x = getCenterX();
        d.y = Math.max(d.y - FALL, -MAX_FALL);
        if(d.y > 0 && world.isBlocked(x, y + d.y + half)) d.y = 0;
        else if(d.y < 0 && world.isBlocked(x, y + d.y - half)) {
            setY(World.getTileY(y + d.y - half) + 16 + half - getHeight() / 2);
            d.y = d.y < -0.6f ? -d.y * BOUNCE : 0;
            d.x = Math.abs(d.x) < 0.1f ? 0 : d.x * 0.7f;
        } else translateY(d.y);
    }

    @Override
    public void draw(Batch batch) {
        if(fromBoss || steps < LIFE - BLINK || steps / 6 % 2 == 0) super.draw(batch);
    }
}
