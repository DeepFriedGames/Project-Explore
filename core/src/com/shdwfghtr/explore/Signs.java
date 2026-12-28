package com.shdwfghtr.explore;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.IntArray;
import com.shdwfghtr.asset.PaletteService;
import com.shdwfghtr.asset.TimeService;
import com.shdwfghtr.entity.Boss;
import com.shdwfghtr.entity.Door;
import com.shdwfghtr.entity.Entity;
import com.shdwfghtr.entity.Item;
import com.shdwfghtr.entity.Player;
import com.shdwfghtr.entity.Switch;

import java.util.Random;

/** The signs on one planet: roots, cracks and the like, that lead the player to the key item and then to the boss. The
 *  way is worked out once, when the planet has its entities, and the signs are chosen with random numbers of their own,
 *  so the planet is the same as without them. They are drawn between the background and the tiles. */
public class Signs {
    private static final String KEY_ITEMS = "ICBWGJP"; //the ones that WorldLoader calls main items
    private static final String[] PIECES = {"straight", "corner", "fork", "end", "flower"}; //as numbered in Trail
    private static final int CHECK_EVERY = 10; //steps between looking whether a goal has been reached
    private static final float GROW = 40, FADE = 1; //pieces per second, and seconds for the old ones to go
    //a gentle light runs along the signs, towards the way on: pieces per second, pieces from one to the next, and how
    //dark it is in between
    private static final float LIGHT_SPEED = 9, LIGHT_LENGTH = 12, LIGHT_LOW = 0.72f;

    private final World world;
    private long seed;
    private final Array<Door> doors = new Array<Door>();
    private final Array<RoutePlanner.Lock> locks = new Array<RoutePlanner.Lock>();
    private char[][] tiles; //as they were on landing, with every door shut and every block whole
    private RoutePlanner planner;
    private Entity keyItem; //null if the planet has none, or the player already has it
    private int keyPlace = -1, bossPlace = -1;
    private boolean bossBeaten;
    private final Array<RoutePlanner.Leg> legs = new Array<RoutePlanner.Leg>();
    private final Array<Array<Trail>> trails = new Array<Array<Trail>>(); //for each leg
    private int current, old = -1, steps;
    private float changed = -100; //when the player reached the last goal, on the planet's clock

    private TextureAtlas atlas;
    private TextureRegion dot;
    private final TextureRegion[] pieces = new TextureRegion[Trail.KINDS + 1];

    Signs(World world) {
        this.world = world;
    }

    void setSeed(long seed) {
        this.seed = seed;
    }

    // ---- the way ---------------------------------------------------------

    /** Called for each door with a switch, before plan. */
    void addLock(Door door, Switch target) {
        doors.add(door);
        locks.add(new RoutePlanner.Lock(null, getPlace(target.getCenterX(), target.getCenterY())));
    }

    /** Called once, when everything on the planet is in its place. */
    void plan() {
        if(SignStyle.of(world.index) == null) return;
        tiles = new char[world.getHeight() * Sector.HEIGHT][world.getWidth() * Sector.WIDTH];
        int start = -1;
        for(int y = 0; y < tiles.length; y++)
            for(int x = 0; x < tiles[y].length; x++) {
                Sector sector = world.getSector(x / Sector.WIDTH, y / Sector.HEIGHT);
                char c = tiles[y][x] = sector.getChar(x % Sector.WIDTH, y % Sector.HEIGHT);
                if(c == 'S') start = y * tiles[y].length + x;
                else if(c == '$') bossPlace = y * tiles[y].length + x;
                else if(isKeyItem(sector, c)) keyPlace = y * tiles[y].length + x;
            }
        //a door is wider than its letter
        for(int i = 0; i < doors.size; i++) {
            Door door = doors.get(i);
            IntArray covered = new IntArray();
            for(float y = door.getY() + 1; y < door.getTop(); y += Tile.HEIGHT)
                for(float x = door.getX() + 1; x < door.getRight(); x += Tile.WIDTH) covered.add(getPlace(x, y));
            locks.set(i, new RoutePlanner.Lock(covered.toArray(), locks.get(i).target));
        }
        if(keyPlace >= 0) {
            float x = (keyPlace % tiles[0].length + 0.5f) * Tile.WIDTH, y = (keyPlace / tiles[0].length + 0.5f) * Tile.HEIGHT;
            for(Entity entity : world.getInactiveEntities())
                if(entity instanceof Item && entity.getBox().contains(x, y)) keyItem = entity;
        }
        bossBeaten = bossPlace < 0 || Boss.isDefeated(world);
        if(start >= 0) planFrom(start);
    }

    private static boolean isKeyItem(Sector sector, char c) {
        String name = sector.getName();
        return name.startsWith("item") && name.length() > 4 && name.charAt(4) == c && KEY_ITEMS.indexOf(c) >= 0;
    }

    private void planFrom(int start) {
        legs.clear();
        trails.clear();
        current = 0;
        old = -1;
        lookAtDoors();
        planner = createPlanner((char) 0);
        RoutePlanner map = planner, mapAfterItem = planner;
        int before = 0;
        if(!isKeyTaken() && map.plan(start, RoutePlanner.ITEM, keyPlace, null, legs)) {
            before = legs.size;
            start = legs.peek().path.peek();
            mapAfterItem = createPlanner(map.getTile(keyPlace)); //it may open other ways
        }
        if(!bossBeaten) mapAfterItem.plan(start, RoutePlanner.BOSS, bossPlace, null, legs);
        lookAtDoors(); //planning opened those that the player will have to

        Random random = new Random(seed);
        for(int i = 0; i < legs.size; i++)
            trails.add(Trail.plant(i < before ? map : mapAfterItem, legs.get(i), SignStyle.of(world.index), random));
    }

    private void lookAtDoors() {
        for(int i = 0; i < locks.size; i++) locks.get(i).open = !doors.get(i).isLocked();
    }

    /** With what the player can do now, or with one more item. */
    private RoutePlanner createPlanner(char item) {
        Player player = Player.CURRENT;
        RoutePlanner planner = new RoutePlanner(tiles, locks, item == 'C' || player.itemActive("compression_orb"));
        float gravity = player.itemActive("anti_gravity") ? Math.min(world.gravity, World.STANDARD_GRAVITY) : world.gravity;
        int height = (int) (player.jump_speed * player.jump_speed / (2 * World.GRAVITY * gravity) / Tile.HEIGHT);
        if(item == 'J' || player.itemActive("double_jump")) height += Math.max(1, height - 1);
        planner.setJump(height, item == 'W' || player.itemActive("wall_jump"));
        return planner;
    }

    private int getPlace(float x, float y) {
        return (int) (y / Tile.HEIGHT) * world.getWidth() * Sector.WIDTH + (int) (x / Tile.WIDTH);
    }

    private boolean isKeyTaken() {
        return keyItem == null || keyItem.isDead();
    }

    private boolean isDone(RoutePlanner.Leg leg) {
        if(leg.kind == RoutePlanner.SWITCH) return leg.lock.open;
        return leg.kind == RoutePlanner.ITEM ? isKeyTaken() : bossBeaten;
    }

    /** Called once for each step of play. When the player reaches a goal, the signs lead on to the next one. After the
     *  boss there's nothing left to lead to, so they fade away. */
    void step() {
        if(current >= legs.size || ++steps % CHECK_EVERY != 0) return;
        for(int i = 0; i < locks.size; i++)
            if(!locks.get(i).open && !doors.get(i).isLocked()) locks.get(i).open = true;
        if(!bossBeaten) bossBeaten = Boss.isDefeated(world);
        if(!isDone(legs.get(current))) return;

        old = current++;
        changed = TimeService.getPlanetTime();
        if(current >= legs.size || !isDone(legs.get(current))) return;
        //goals can be reached in another order. Then the next signs would start somewhere else, so they're made again
        int place = getPlace(Player.CURRENT.getCenterX(), Player.CURRENT.getY() + 1);
        planFrom(planner.hasSpace(place) ? place : legs.get(old).path.peek());
    }

    // ---- the pictures ----------------------------------------------------

    /** The pieces are drawn in the colors of palette/environment.pal, like the tiles, and get the planet's own. */
    public void loadArt() {
        if(SignStyle.of(world.index) == null) return;
        atlas = new TextureAtlas("atlas/Signs.atlas");
        PaletteService.recolorAtlasByRegion(PaletteService.getPalette("environment"), world.palette, atlas, "signSheet");
        for(int i = 0; i < PIECES.length; i++) pieces[i] = atlas.findRegion(PIECES[i], world.index);
        pieces[Trail.KINDS] = atlas.findRegion("flower_sway", world.index);
        dot = atlas.findRegion("dot");
    }

    /** Only the rooms in view are drawn, and nothing is worked out or made here. */
    void draw(Batch batch) {
        if(atlas == null || trails.size == 0) return;
        float since = TimeService.getPlanetTime() - changed;
        if(old >= 0 && since < FADE) drawLeg(batch, trails.get(old), 1 - since / FADE, Integer.MAX_VALUE);
        if(current < trails.size) drawLeg(batch, trails.get(current), 1, (int) (since * GROW));
        batch.setColor(Color.WHITE);
    }

    private void drawLeg(Batch batch, Array<Trail> leg, float alpha, int length) {
        for(int i = 0; i < leg.size; i++) {
            Trail trail = leg.get(i);
            Sector sector = world.getSector(trail.room % world.getWidth(), trail.room / world.getWidth());
            if(sector.getX() > GameCamera.CURRENT.getRight() || sector.getRight() < GameCamera.CURRENT.getX()
                    || sector.getY() > GameCamera.CURRENT.getTop() || sector.getTop() < GameCamera.CURRENT.getY()) continue;
            float time = TimeService.getPlanetTime();
            for(int n = 0; n < trail.line.size && n < length; n++) {
                Trail.Sign sign = trail.line.get(n);
                boolean left = sign.kind == Trail.CORNER ? (sign.out - sign.in + 4) % 4 == 3 : sign.flipped;
                setLight(batch, n - time * LIGHT_SPEED, alpha);
                drawPiece(batch, pieces[sign.kind], sign.place, 1, left ? -1 : 1, sign.in * 90);
            }
            for(int n = 0; n < trail.flowers.size && n < length; n++) {
                Trail.Sign sign = trail.flowers.get(n);
                boolean sway = (int) (time * 1.5f + n * 0.4f) % 2 == 1;
                setLight(batch, n * 3 - time * LIGHT_SPEED, alpha);
                drawPiece(batch, pieces[sway ? Trail.KINDS : Trail.FLOWER], sign.place, sign.out == RoutePlanner.LEFT ? -1 : 1, 1, 0);
            }
        }
    }

    private static void setLight(Batch batch, float at, float alpha) {
        float wave = 0.5f + 0.5f * (float) Math.cos(at * 2 * Math.PI / LIGHT_LENGTH);
        float light = LIGHT_LOW + (1 - LIGHT_LOW) * wave * wave;
        batch.setColor(light, light, light, alpha);
    }

    private void drawPiece(Batch batch, TextureRegion piece, int place, float scaleX, float scaleY, float rotation) {
        if(piece == null) return;
        batch.draw(piece, place % tiles[0].length * Tile.WIDTH, place / tiles[0].length * Tile.HEIGHT,
                Tile.WIDTH / 2, Tile.HEIGHT / 2, Tile.WIDTH, Tile.HEIGHT, scaleX, scaleY, rotation);
    }

    /** For testing: the whole route on a map where each tile is one pixel. What the signs show now is white, and what
     *  comes later is in the planet's highlight color. Rooms with a choice have a bar below them. */
    public void drawRoute(Batch batch, float x, float y) {
        if(dot == null) return;
        for(int i = legs.size - 1; i >= current; i--) {
            batch.setColor(i == current ? Color.WHITE : world.palette[1]);
            IntArray path = legs.get(i).path;
            for(int n = 0; n < path.size; n++)
                batch.draw(dot, x + path.get(n) % tiles[0].length, y + path.get(n) / tiles[0].length, 1, 1);
            if(i == current)
                for(Trail trail : trails.get(i))
                    if(trail.fork) batch.draw(dot, x + trail.room % world.getWidth() * Sector.WIDTH + 1,
                            y + trail.room / world.getWidth() * Sector.HEIGHT, Sector.WIDTH - 2, 1);
        }
        batch.setColor(Color.WHITE);
    }

    void dispose() {
        if(atlas != null) atlas.dispose();
    }

    // ---- for the soak-worlds skill ---------------------------------------

    /** Every leg: what its goal is (0 item, 1 switch, 2 boss), the goal's tile, a tile of the door that its switch opens
     *  or -1, where it starts, and how many tiles of climbing are more than the player can do. */
    public int[][] describeLegs() {
        int[][] all = new int[legs.size][];
        for(int i = 0; i < all.length; i++) {
            RoutePlanner.Leg leg = legs.get(i);
            all[i] = new int[]{leg.kind, leg.goal, leg.lock == null ? -1 : leg.lock.door[0], leg.path.first(), leg.jumpsTooFar};
        }
        return all;
    }

    /** Every sign: its leg, its trail (one for each room on the leg, counted through), its kind as in PIECES, its tile,
     *  where it points, as 0 right, 1 up, 2 left or 3 down, and the same for where it comes from: the direction in which
     *  the piece before it points if they join. */
    public int[][] describeSigns() {
        Array<int[]> all = new Array<int[]>();
        int number = 0;
        for(int i = 0; i < trails.size; i++)
            for(Trail trail : trails.get(i)) {
                for(Trail.Sign sign : trail.line) all.add(new int[]{i, number, sign.kind, sign.place, sign.out, sign.in});
                for(Trail.Sign sign : trail.flowers) all.add(new int[]{i, number, sign.kind, sign.place, sign.out, sign.in});
                number++;
            }
        return all.toArray(int[].class);
    }

    /** The player's way for one leg, tile by tile. */
    public int[] describePath(int leg) {
        return legs.get(leg).path.toArray();
    }

    /** The tiles of the key item and the boss, or -1. */
    public int[] describeGoals() {
        return new int[]{isKeyTaken() ? -1 : keyPlace, bossBeaten ? -1 : bossPlace};
    }
}
