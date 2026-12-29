package com.shdwfghtr.explore;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.IntArray;
import com.shdwfghtr.asset.PaletteService;
import com.shdwfghtr.asset.TimeService;
import com.shdwfghtr.entity.Door;
import com.shdwfghtr.entity.Player;
import com.shdwfghtr.entity.Switch;

/** The signs on one planet: roots, cracks and the like, that hint at the way to the key item and then to the boss. They
 *  are made once, when the planet has its entities, and never change: not when a door opens, nor when a goal is reached,
 *  nor on a later visit. They are chosen with random numbers of their own, so the planet is the same as without them.
 *  They are drawn between the background and the tiles. */
public class Signs {
    private static final String KEY_ITEMS = "ICBWGJP"; //the ones that WorldLoader calls main items
    private static final String[] PIECES = {"straight", "corner", "fork", "end", "flower", "start"}; //as numbered in Trail
    //a gentle light runs along the signs, towards the way on: pieces per second, pieces from one to the next, and how
    //dark it is in between
    private static final float LIGHT_SPEED = 9, LIGHT_LENGTH = 12, LIGHT_LOW = 0.72f;

    private final World world;
    private long seed;
    private final Array<Door> doors = new Array<Door>();
    private final Array<Switch> switches = new Array<Switch>(); //for each door
    private int columns, keyPlace = -1, bossPlace = -1;
    private Array<RoutePlanner.Leg> legs = new Array<RoutePlanner.Leg>();
    private Array<Array<Trail>> trails = new Array<Array<Trail>>(); //for each leg
    private Array<IntArray> ways = new Array<IntArray>();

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
        switches.add(target);
    }

    /** Called once, when everything on the planet is in its place. */
    void plan() {
        SignStyle style = SignStyle.of(world.index);
        if(style == null) return;
        columns = world.getWidth() * Sector.WIDTH;
        char[][] tiles = new char[world.getHeight() * Sector.HEIGHT][columns];
        int start = -1;
        for(int y = 0; y < tiles.length; y++)
            for(int x = 0; x < columns; x++) {
                Sector sector = world.getSector(x / Sector.WIDTH, y / Sector.HEIGHT);
                char c = tiles[y][x] = sector.getChar(x % Sector.WIDTH, y % Sector.HEIGHT);
                if(c == Letter.START) start = y * columns + x;
                else if(c == Letter.BOSS) bossPlace = y * columns + x;
                else if(isKeyItem(sector, c)) keyPlace = y * columns + x;
            }
        if(start < 0) return;
        //without any jump_up, or a planet's trail would change after one
        float speed = Player.JUMP_SPEED;
        int height = (int) (speed * speed / (2 * World.GRAVITY * world.gravity) / Tile.HEIGHT);
        SignPlan plan = new SignPlan(tiles, createLocks(), start, keyPlace, bossPlace, height, style, seed);
        plan.make();
        legs = plan.legs;
        trails = plan.trails;
        ways = plan.ways;
    }

    /** Every door with a switch counts as locked, even if the player has opened it on an earlier visit. */
    private Array<RoutePlanner.Lock> createLocks() {
        Array<RoutePlanner.Lock> locks = new Array<RoutePlanner.Lock>();
        for(int i = 0; i < doors.size; i++) {
            Door door = doors.get(i);
            Switch target = switches.get(i);
            //a door is wider than its letter
            IntArray covered = new IntArray();
            for(float y = door.getY() + 1; y < door.getTop(); y += Tile.HEIGHT)
                for(float x = door.getX() + 1; x < door.getRight(); x += Tile.WIDTH) covered.add(getPlace(x, y));
            locks.add(new RoutePlanner.Lock(covered.toArray(), getPlace(target.getCenterX(), target.getCenterY())));
        }
        return locks;
    }

    private static boolean isKeyItem(Sector sector, char c) {
        String name = sector.getName();
        return name.startsWith("item") && name.length() > 4 && name.charAt(4) == c && KEY_ITEMS.indexOf(c) >= 0;
    }

    private int getPlace(float x, float y) {
        return (int) (y / Tile.HEIGHT) * columns + (int) (x / Tile.WIDTH);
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
        if(atlas == null) return;
        for(int leg = 0; leg < trails.size; leg++)
            for(int i = 0; i < trails.get(leg).size; i++) drawTrail(batch, trails.get(leg).get(i));
        batch.setColor(Color.WHITE);
    }

    private void drawTrail(Batch batch, Trail trail) {
        Sector sector = world.getSector(trail.room % world.getWidth(), trail.room / world.getWidth());
        if(sector.getX() > GameCamera.CURRENT.getRight() || sector.getRight() < GameCamera.CURRENT.getX()
                || sector.getY() > GameCamera.CURRENT.getTop() || sector.getTop() < GameCamera.CURRENT.getY()) return;
        float time = TimeService.getPlanetTime();
        drawPieces(batch, trail.shoots, time);
        drawPieces(batch, trail.line, time);
        for(int n = 0; n < trail.flowers.size; n++) {
            Trail.Sign sign = trail.flowers.get(n);
            boolean sway = (int) (time * 1.5f + n * 0.4f) % 2 == 1;
            setLight(batch, sign.step - time * LIGHT_SPEED, sign.light);
            drawPiece(batch, pieces[sway ? Trail.KINDS : Trail.FLOWER], sign.place, sign.out == RoutePlanner.LEFT ? -1 : 1, 1, 0);
        }
    }

    private void drawPieces(Batch batch, Array<Trail.Sign> signs, float time) {
        for(int n = 0; n < signs.size; n++) {
            Trail.Sign sign = signs.get(n);
            boolean left = sign.kind == Trail.CORNER ? (sign.out - sign.in + 4) % 4 == 3 : sign.flipped;
            setLight(batch, sign.step - time * LIGHT_SPEED, sign.light);
            drawPiece(batch, pieces[sign.kind], sign.place, 1, left ? -1 : 1, sign.in * 90);
        }
    }

    private static void setLight(Batch batch, float at, float most) {
        float wave = 0.5f + 0.5f * (float) Math.cos(at * 2 * Math.PI / LIGHT_LENGTH);
        float light = most * (LIGHT_LOW + (1 - LIGHT_LOW) * wave * wave);
        batch.setColor(light, light, light, 1);
    }

    private void drawPiece(Batch batch, TextureRegion piece, int place, float scaleX, float scaleY, float rotation) {
        if(piece == null) return;
        batch.draw(piece, place % columns * Tile.WIDTH, place / columns * Tile.HEIGHT,
                Tile.WIDTH / 2, Tile.HEIGHT / 2, Tile.WIDTH, Tile.HEIGHT, scaleX, scaleY, rotation);
    }

    /** For testing: the whole route on a map where each tile is one pixel. The way to the first goal is white, and what
     *  comes later is in the planet's highlight color. Rooms with a choice on the first part have a bar below them. */
    public void drawRoute(Batch batch, float x, float y) {
        if(dot == null) return;
        for(int i = legs.size - 1; i >= 0; i--) {
            batch.setColor(i == 0 ? Color.WHITE : world.palette[1]);
            IntArray path = legs.get(i).path;
            for(int n = 0; n < path.size; n++)
                batch.draw(dot, x + path.get(n) % columns, y + path.get(n) / columns, 1, 1);
            if(i == 0)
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

    /** Every leg: what its goal is (0 item, 1 switch, 2 boss, 3 a false one), the goal's tile, a tile of the door that its switch opens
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
     *  the piece before it points if they join. Then the side where it lies against something solid, or -1, and last
     *  whether it's a side shoot (1) or not (0). */
    public int[][] describeSigns() {
        Array<int[]> all = new Array<int[]>();
        int number = 0;
        for(int i = 0; i < trails.size; i++)
            for(Trail trail : trails.get(i)) {
                describe(all, trail.line, i, number, 0);
                describe(all, trail.flowers, i, number, 0);
                describe(all, trail.shoots, i, number, 1);
                number++;
            }
        return all.toArray(int[].class);
    }

    private static void describe(Array<int[]> all, Array<Trail.Sign> signs, int leg, int number, int shoot) {
        for(Trail.Sign sign : signs) all.add(new int[]{leg, number, sign.kind, sign.place, sign.out, sign.in, sign.surface, shoot});
    }

    /** The line that the signs of one leg follow, tile by tile, with its gaps. */
    public int[] describeWay(int leg) {
        return ways.get(leg).toArray();
    }

    /** The player's way for one leg, tile by tile. */
    public int[] describePath(int leg) {
        return legs.get(leg).path.toArray();
    }

    /** The tiles of the key item and the boss, or -1. */
    public int[] describeGoals() {
        return new int[]{keyPlace, bossPlace};
    }
}
