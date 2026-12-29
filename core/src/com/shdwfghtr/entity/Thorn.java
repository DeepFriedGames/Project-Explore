package com.shdwfghtr.entity;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.ParticleEffectPool;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import com.shdwfghtr.asset.ParticleService;
import com.shdwfghtr.explore.GdxGame;
import com.shdwfghtr.explore.RunText;
import com.shdwfghtr.explore.Tile;
import com.shdwfghtr.explore.World;

/** One of Gorgebloom's thorns, which pushes up out of a floor or sideways out of a wall. It hurts only while it shoots
 *  out. After that it can be stood on, from above only, so it never traps or crushes anyone.
 *  The one from the ceiling is different: it stays, and it's solid, so only a phase shot gets past it. */
public class Thorn extends Entity {
    //To be tuned. Times are in steps of the game, of which there are 60 in a second
    static final int WARN_STEPS = 30,   //the tip pokes out and dirt flies, before anything can hurt
            RISE_STEPS = 10,            //shooting out, the only time it hurts
            OUT_STEPS = 240,            //standing still
            SHAKE_STEPS = 36,           //shaking, before it pulls back
            RETRACT_STEPS = 48,         //pulling back, which is a pixel a step
            REST_STEPS = 120,           //before another can come out of the same place
            FIRST_STEPS = 40,           //from the start of the fight to the first thorn
            GAP_STEPS = 70,             //between thorns. Keep it above WARN + RISE, so there's only one warning at once
            MOST_AT_ONCE = 4;
    static final float DAMAGE = 10,     //the same as a vine. Armor lowers it
            LENGTH = 48,                //how far it comes out: a floor thorn's height. A jump is 68
            THICKNESS = 16,
            WALL_HEIGHT = 48;           //how far above the floor the top of a wall thorn is
    private static final char SOLID = '='; //can't be seen
    private static final float PEEK = 5; //how much shows as a warning

    enum Side { FLOOR, LEFT_WALL, RIGHT_WALL, CEILING }
    private enum Phase { WARN, RISE, OUT, SHAKE, RETRACT, GONE }

    private final Side side;
    private final float rootX, rootY; //the left end of a floor or ceiling thorn's foot, or where a wall thorn's top meets the wall
    private final TextureRegion shown = new TextureRegion();
    private Phase phase = Phase.WARN;
    private int step;
    private float length;
    int rest = REST_STEPS; //counted down by the boss once it has gone

    Thorn(Side side, float x, float y) {
        super(side == Side.FLOOR || side == Side.CEILING ? "boss_bergamot_thorn_up" : "boss_bergamot_thorn_side");
        this.side = side;
        this.rootX = x;
        this.rootY = y;
        stretch(1);
    }

    private void stretch(float length) {
        this.length = length;
        if(side == Side.FLOOR) setBounds(rootX, rootY, THICKNESS, length);
        else if(side == Side.CEILING) setBounds(rootX, rootY - length, THICKNESS, length);
        else setBounds(side == Side.LEFT_WALL ? rootX : rootX - length, rootY - THICKNESS, length, THICKNESS);
    }

    boolean isGone() {
        return phase == Phase.GONE;
    }

    /** Whether it would be, fully out, where another one is or would be. */
    boolean isInTheWayOf(Thorn other) {
        return left() < other.left() + other.fullWidth() && left() + fullWidth() > other.left()
                && bottom() < other.bottom() + other.fullHeight() && bottom() + fullHeight() > other.bottom();
    }

    private float left() { return side == Side.RIGHT_WALL ? rootX - LENGTH : rootX; }
    private float bottom() { return side == Side.FLOOR ? rootY : rootY - THICKNESS; }
    private float fullWidth() { return side == Side.FLOOR ? THICKNESS : LENGTH; }
    private float fullHeight() { return side == Side.FLOOR ? LENGTH : THICKNESS; }

    /** It can be landed on once it's out, and rides down with whoever is on it as it pulls back. */
    boolean isStandable() {
        return side != Side.CEILING && (phase == Phase.OUT || phase == Phase.SHAKE || phase == Phase.RETRACT);
    }

    /** Blows up, as the boss dies. */
    void burst() {
        if(isGone()) return;
        if(side == Side.CEILING) fill(' ');
        ParticleEffectPool.PooledEffect effect = GdxGame.getParticleService().obtain("explosion", false);
        ParticleService.colorEffect(effect, World.CURRENT.palette[8]);
        effect.setPosition(getCenterX(), getCenterY());
        GdxGame.getParticleService().add(effect);
        go();
    }

    /** Makes the tiles behind a ceiling thorn solid or empty. One with somebody in it waits, so nobody gets stuck. */
    private void fill(char tile) {
        float x = rootX + THICKNESS / 2;
        for(float y = rootY - Tile.HEIGHT / 2f; y > rootY - LENGTH; y -= Tile.HEIGHT)
            if(tile == ' ' || !World.CURRENT.isBlocked(x, y) && !isOccupied(World.getTileBox(x, y)))
                World.CURRENT.setChar(tile, x, y);
    }

    private static boolean isOccupied(Rectangle box) {
        if(Player.CURRENT.getBox().overlaps(box)) return true;
        for(Entity e : World.CURRENT.getActiveEntities())
            if(e instanceof Crawler && e.getBox().overlaps(box)) return true;
        return false;
    }

    /** Nothing destroys one, not even landing on it with the razor jump. */
    @Override
    void takeDamage(float amount) {}

    private void go() {
        phase = Phase.GONE;
        destroy();
    }

    @Override
    public void update(float delta) {
        step++;
        switch(phase) {
            case WARN:
                stretch(1 + (PEEK - 1) * step / WARN_STEPS);
                if(step % 8 == 1) dust();
                if(step >= WARN_STEPS) {
                    next(Phase.RISE);
                    GdxGame.getAudioService().playSound("disruption", 0.5f, 1.4f, 0);
                    dust();
                }
                break;
            case RISE:
                stretch(PEEK + (LENGTH - PEEK) * step / RISE_STEPS);
                if(step >= RISE_STEPS) next(Phase.OUT);
                break;
            case OUT:
                if(side == Side.CEILING) fill(SOLID);
                else if(step >= OUT_STEPS) next(Phase.SHAKE);
                break;
            case SHAKE:
                if(step >= SHAKE_STEPS) next(Phase.RETRACT);
                break;
            case RETRACT:
                float shorter = length - LENGTH / RETRACT_STEPS;
                //a floor thorn's top moves down, and takes its rider along
                d.y = side == Side.FLOOR ? shorter - length : 0;
                if(shorter <= 0) go();
                else stretch(shorter);
                break;
            default:
                break;
        }
    }

    private void next(Phase next) {
        phase = next;
        step = 0;
    }

    /** Dirt flies from where it's about to come out. */
    private void dust() {
        ParticleEffectPool.PooledEffect effect = GdxGame.getParticleService().obtain("dust", true);
        if(effect == null) return;
        ParticleService.colorEffect(effect, World.CURRENT.palette[2]);
        if(side == Side.FLOOR) effect.setPosition(rootX + THICKNESS / 2, rootY + 1);
        else if(side == Side.CEILING) effect.setPosition(rootX + THICKNESS / 2, rootY - 1);
        else effect.setPosition(rootX + (side == Side.LEFT_WALL ? 2 : -2), rootY - THICKNESS / 2);
    }

    @Override
    public void collideWith(Entity e) {
        if(phase == Phase.RISE && e == Player.CURRENT)
            Player.CURRENT.hit(this, DAMAGE, RunText.cause(getName()));
    }

    @Override
    public void draw(Batch batch) {
        //the barbs come out over the first few steps after it has
        int frame = phase == Phase.WARN || phase == Phase.RISE ? 0 : phase == Phase.OUT && step < 8 ? 1 : 2;
        TextureRegion picture = getAnimation().getKeyFrame((frame + 0.5f) * getAnimation().getFrameDuration());
        int pixels = Math.max(1, Math.round(length));
        //only the end nearest the tip shows: the rest is still inside
        boolean upright = side == Side.FLOOR || side == Side.CEILING;
        if(upright) shown.setRegion(picture, 0, 0, (int) THICKNESS, pixels);
        else shown.setRegion(picture, (int) LENGTH - pixels, 0, pixels, (int) THICKNESS);
        shown.flip(side == Side.RIGHT_WALL, side == Side.CEILING);
        float shake = (phase == Phase.WARN || phase == Phase.SHAKE) && step / 3 % 2 == 0 ? 1 : 0;
        batch.draw(shown, getX() + (upright ? shake : 0), getY() + (upright ? 0 : shake),
                getWidth(), getHeight());
    }
}
