package com.shdwfghtr.entity;

import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.shdwfghtr.explore.Asset;
import com.shdwfghtr.explore.Sector;
import com.shdwfghtr.explore.Tile;
import com.shdwfghtr.explore.World;

/**
 * A small working boss to copy (main branch): the Dropper enemy, three times the size.
 * It follows the player from above, shakes, drops, then sits on the floor and can be shot.
 * Dodging only takes walking, so gravity can't make the fight unwinnable.
 */
public class StarterBoss extends Boss {
    private enum State { WAITING, HOVERING, WARNING, FALLING, RESTING, RISING }

    private static final float MAX_HEALTH = 45; // 15 basic shots
    private static final float SCALE = 3, WIDTH = 14 * SCALE, HEIGHT = 11 * SCALE;
    private static final float MAX_FALL = 7;

    private final float hoverY, minX, maxX;
    private State state = State.WAITING;
    private float inState = 0; // seconds spent in the current state

    public StarterBoss(World world, float x, float y) {
        super("enemy_dropper", x, y);
        setSize(WIDTH, HEIGHT);
        this.world = world;
        this.health = MAX_HEALTH;
        this.power = 8;
        this.hoverY = y;
        Sector room = world.getSector(x, y);
        this.minX = room.getX() + Tile.WIDTH;
        this.maxX = room.getRight() - Tile.WIDTH - WIDTH;
        initialize(world);
    }

    // One key per planet, because a boss moves and the usual save name includes its position
    private static String defeatedKey(World world) { return "boss_defeated," + world.getName(); }

    // Set while the door is shut for a fight, so that quitting halfway doesn't leave it shut for good
    private String fightingKey() { return "boss_fighting," + world.getName(); }

    public static boolean isDefeated(World world) { return Asset.DATA.getBoolean(defeatedKey(world), false); }

    @Override
    void initialize(World world) {
        intro_music = Asset.getManager().get("audio/Bergamot_Intro.ogg", Music.class); //TODO give it its own music
        main_music = Asset.getManager().get("audio/Bergamot.ogg", Music.class);
        super.initialize(world);
    }

    private boolean angry() { return health <= MAX_HEALTH / 2; }

    private void enter(State next) {
        state = next;
        inState = 0;
        d.setZero();
    }

    @Override
    public void update(float delta) {
        inState += delta;
        switch (state) {
            case WAITING:
                if (playerIsInside()) {
                    if (shutDoor()) {
                        Asset.MESSAGES.add("-STARTER BOSS-");
                        Asset.getMusicHandler().setVolume(1);
                        Asset.getMusicHandler().setMusic(intro_music, false);
                        enter(State.HOVERING);
                    }
                } else if (Asset.DATA.getBoolean(fightingKey(), false) && findDoor()) openDoor();
                break;
            case HOVERING: // always slower than the player walks
                float gap = Player.CURRENT.getCenterX() - getCenterX();
                float speed = angry() ? 1.3f : 1f;
                d.x = Math.abs(gap) < speed ? 0 : Math.copySign(speed, gap);
                if (getX() + d.x < minX || getX() + d.x > maxX) d.x = 0;
                if (inState > (angry() ? 1f : 1.6f)) enter(State.WARNING);
                break;
            case WARNING: // it has stopped following: time to walk out from underneath
                if (inState > (angry() ? 0.6f : 0.9f)) enter(State.FALLING);
                break;
            case FALLING:
                d.y = Math.max(d.y - 0.35f, -MAX_FALL);
                if (world.isBlocked(getCenterX(), getY() + d.y)) {
                    setY(World.getTileY(getY() + d.y) + Tile.HEIGHT);
                    Asset.CAMERA.addTrauma(0.3f);
                    Asset.getMusicHandler().playSound("disruption");
                    enter(State.RESTING);
                    if (health <= 0) destroy();
                }
                break;
            case RESTING: // the player's chance to hit back
                if (inState > (angry() ? 1.4f : 2f)) enter(State.RISING);
                break;
            case RISING:
                d.y = Math.min(angry() ? 2f : 1.5f, hoverY - getY());
                if (getY() >= hoverY) enter(State.HOVERING);
                break;
        }
        super.update(delta);
    }

    private boolean playerIsInside() {
        return world.getSector(getCenterX(), getCenterY()) == world.getSector(Player.CURRENT.getCenterX(), Player.CURRENT.getCenterY());
    }

    /** Remembers the nearest loaded door in Boss's own field. False when there is none yet. */
    private boolean findDoor() {
        float nearest = Float.MAX_VALUE;
        for (Entity e : world.getActiveEntities()) {
            if (!(e instanceof Door)) continue;
            float distance = getCenter().dst2(e.getCenterX(), e.getCenterY());
            if (distance < nearest) { nearest = distance; door = (Door) e; }
        }
        return door != null;
    }

    private boolean shutDoor() {
        if (!findDoor()) return false;
        door.openTimer.onCompletion();
        Asset.DATA.putBoolean(fightingKey(), true);
        door.setLocked(true); // also saves the line above
        return true;
    }

    private void openDoor() {
        Asset.DATA.remove(fightingKey());
        door.setLocked(false);
    }

    @Override
    public void collideWith(Entity other) {
        if (state != State.WAITING) super.collideWith(other); // no free hits through the doorway
    }

    @Override
    public void takeDamage(float amount) {
        if (!hurt) Asset.getMusicHandler().playSound("boss_damage", 1, 1, 0);
        super.takeDamage(amount);
    }

    @Override
    public void draw(Batch batch) {
        if (hurt && Asset.RANDOM.nextBoolean()) return;
        boolean clawsOut = state == State.WARNING || state == State.FALLING;
        Object[] frames = getAnimation().getKeyFrames();
        TextureRegion frame = (TextureRegion) frames[clawsOut ? 3 : (int) (stateTime * 3) % 2];
        float height = frame.getRegionHeight() * SCALE; // the claws hang below the body, and don't hurt
        float shake = state == State.WARNING ? ((int) (inState * 20) % 2 == 0 ? -2 : 2) : 0;
        if (state == State.WARNING && (int) (inState * 12) % 2 == 0) batch.setColor(1, 0.4f, 0.4f, 1);
        batch.draw(frame, getX() + shake, getTop() - height, WIDTH, height);
        batch.setColor(1, 1, 1, 1);
    }

    @Override
    public void destroy() {
        if (isDead()) return;
        if (state != State.RESTING) { // shot in the air: crash down first, so the rewards land within reach
            power = 0;
            if (state != State.FALLING) enter(State.FALLING);
            return;
        }
        Asset.DATA.putBoolean(defeatedKey(world), true);
        Asset.DATA.remove(fightingKey());
        Asset.DATA.flush();
        if (door == null) findDoor(); // killed before the fight began: Boss needs a door to unlock
        super.destroy();
    }
}
