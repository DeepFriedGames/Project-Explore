package com.shdwfghtr.explore;

import com.shdwfghtr.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;

/**
 * Finds out where a player without upgrades can walk, jump and fall on a finished planet, so that WorldLoader can add
 * the ledges that are missing. It uses the numbers of Player, so they only have to be changed there. The
 * soak-worlds skill has a stricter copy of its own, to check this one.
 *
 * A place to stand is a floor. From each one every jump is tried at once: for each step of the game it keeps all the
 * positions the player could be in, half a pixel apart, as the bits of a row of numbers. Jumps are easy ones: a little
 * below the highest, landing with a foot well on the ground, and never changing the keys faster than every 8 steps.
 */
class JumpMap {
    static final int PER_TILE = 32; //half pixels
    static final int BODY = Math.round(2 * Player.WIDTH); //the player's width in half pixels
    //pixels per step, upwards as a jump starts: a little less than the player can, so nobody needs a perfect jump
    private static final float STANDING_JUMP = Math.round((Player.JUMP_SPEED - 0.09f) * 100) / 100f,
            SPIN_JUMP = Math.round((Player.JUMP_SPEED * Player.RUNNING_JUMP - 0.12f) * 100) / 100f;
    private static final float HEIGHT = 24.5f; //of the player in the air
    //half pixels to the side in a step, spinning or walking off
    private static final int STEP = Math.round(2 * Player.WALK_SPEED),
            STANDING_STEP = Math.round(2 * Player.WALK_SPEED * Player.STANDING_JUMP_PACE);
    private static final int HOLD = 8, FOOT = 8, LONGEST = 220; //half pixels, steps, half pixels, steps
    private static final int REACH = 22 * PER_TILE;

    static class Floor {
        final int row, from, to; //the row the player's feet are in, and the positions of their left side

        private Floor(int row, int from, int to) {
            this.row = row;
            this.from = from;
            this.to = to;
        }
    }

    /** What was found out about one floor. */
    private static class Jumps {
        int[] rows, positions; //of a place on each floor that can be reached
        long[][] air; //where the player comes down through each row, starting with the lowest of them
        int airRow, airBase;
    }

    private final char[][] tiles;
    private final ArrayList<ArrayList<Floor>> floors = new ArrayList<ArrayList<Floor>>(); //for each row
    private final HashMap<Floor, Jumps> explored = new HashMap<Floor, Jumps>();
    private final HashMap<Floor, Floor[]> leadsTo = new HashMap<Floor, Floor[]>(); //the same, as floors of this map
    private final int rows, columns, longs;
    private final float gravity;
    //the positions at which a side of the body is in a solid tile, with the breakable blocks and without
    private final long[][] solid, broken;

    //for the floor that is being explored
    private int base, size;
    private long[][] air;
    private ArrayList<Floor> landings;
    private ArrayList<Integer> positions; //one on each of them

    /** @param tiles the whole planet, from the bottom row up */
    JumpMap(char[][] tiles, float gravity) {
        this.tiles = tiles;
        this.gravity = gravity;
        rows = tiles.length;
        columns = tiles[0].length;
        longs = columns * PER_TILE / 64 + 1;
        solid = new long[rows][];
        broken = new long[rows][];
        for(int y = 0; y < rows; y++) readRow(y);
        for(int y = 0; y < rows; y++) {
            floors.add(new ArrayList<Floor>());
            if(y > 0 && y < rows - 1) findFloors(y);
        }
    }

    /** The same planet with a few tiles changed. What was found out about places far from them is kept.
     *  @param changed the row and column of each */
    JumpMap(JumpMap old, char[][] tiles, ArrayList<int[]> changed) {
        this.tiles = tiles;
        gravity = old.gravity;
        rows = old.rows;
        columns = old.columns;
        longs = old.longs;
        solid = old.solid.clone();
        broken = old.broken.clone();
        floors.addAll(old.floors);
        HashSet<Integer> changedRows = new HashSet<Integer>();
        for(int[] tile : changed) changedRows.add(tile[0]);
        for(int y : changedRows) readRow(y);
        for(int y = 1; y < rows - 1; y++)
            if(changedRows.contains(y - 1) || changedRows.contains(y) || changedRows.contains(y + 1)) {
                floors.set(y, new ArrayList<Floor>());
                findFloors(y);
                for(int i = 0; i < floors.get(y).size(); i++) {
                    Floor floor = floors.get(y).get(i), same = old.getFloor(y, floor.from);
                    if(same != null && same.from == floor.from && same.to == floor.to) floors.get(y).set(i, same);
                }
            }
        for(ArrayList<Floor> row : floors)
            for(Floor floor : row) {
                Jumps jumps = old.explored.get(floor);
                if(jumps != null && isFarFrom(floor, changed)) explored.put(floor, jumps);
            }
    }

    /** True if no jump from this floor can touch these tiles. */
    private boolean isFarFrom(Floor floor, ArrayList<int[]> changed) {
        for(int[] tile : changed) {
            float up = STANDING_JUMP * STANDING_JUMP / (2 * gravity); //the highest jump, in pixels
            float down = up + Math.max(0, floor.row + 1 - tile[0]) * Tile.HEIGHT;
            if(down < Tile.HEIGHT || (tile[0] - floor.row) * Tile.HEIGHT > up + HEIGHT) continue; //too high to reach
            float steps = STANDING_JUMP / gravity + (float) Math.sqrt(2 * down / gravity);
            float reach = steps * STEP + PER_TILE;
            if(floor.to + BODY + reach >= tile[1] * PER_TILE && floor.from - reach <= (tile[1] + 1) * PER_TILE) return false;
        }
        return true;
    }

    private void readRow(int y) {
        solid[y] = new long[longs];
        broken[y] = new long[longs];
        for(int x = 0; x < columns; x++)
            if(Tile.isSolid(tiles[y][x])) {
                block(solid[y], x, 0);
                if(!isFragile(tiles[y][x])) block(broken[y], x, 0);
            }
        for(int x = columns * PER_TILE - BODY; x < longs * 64; x++) { //the edge of the planet
            solid[y][x >> 6] |= 1L << x;
            broken[y][x >> 6] |= 1L << x;
        }
    }

    static boolean isFragile(char c) {
        return Tile.isBreakable(c) || Tile.isDisruptable(c);
    }

    /** Marks where a side of the body is in this column. inset leaves out that much of each foot. */
    private static void block(long[] row, int column, int inset) {
        setTile(row, column * PER_TILE - inset);
        setTile(row, column * PER_TILE - BODY + inset);
    }

    /** Sets as many bits as a tile is wide. */
    private static void setTile(long[] row, int from) {
        long bits = (1L << PER_TILE) - 1;
        if(from < 0) {
            row[0] |= bits >>> -from;
            return;
        }
        int i = from >> 6, shift = from & 63;
        row[i] |= bits << shift;
        if(shift > 64 - PER_TILE && i + 1 < row.length) row[i + 1] |= bits >>> 64 - shift;
    }

    private static boolean get(long[] row, int x) {
        return (row[x >> 6] >> x & 1) != 0;
    }

    private void findFloors(int y) {
        long[] ground = new long[longs];
        for(int x = 0; x < columns; x++) //some ground crumbles too soon to jump from
            if(Tile.isSolid(tiles[y - 1][x]) && !Tile.isDisruptable(tiles[y - 1][x])) block(ground, x, FOOT);
        int from = -1;
        for(int x = 0; x <= columns * PER_TILE; x++) {
            boolean stands = x < columns * PER_TILE && get(ground, x) && !get(broken[y], x) && !get(broken[y + 1], x);
            if(stands && from < 0) from = x;
            if(!stands && from >= 0) {
                floors.get(y).add(new Floor(y, from, x - 1));
                from = -1;
            }
        }
    }

    /** The floor under a player whose left side is here, or null. */
    Floor getFloor(int row, int x) {
        if(row >= 0 && row < rows)
            for(Floor floor : floors.get(row))
                if(floor.from <= x && floor.to >= x) return floor;
        return null;
    }

    /** The floor that is under this tile, or under the space below it. */
    Floor getFloorUnder(int tileX, int row) {
        while(row > 1 && !Tile.isSolid(tiles[row - 1][tileX])) row--;
        Floor floor = getFloor(row, tileX * PER_TILE + (PER_TILE - BODY) / 2);
        return floor != null ? floor : getFloor(row, tileX * PER_TILE);
    }

    /** All floors that can be reached from these, with these. */
    ArrayList<Floor> reachFrom(ArrayList<Floor> starts) {
        HashSet<Floor> seen = new HashSet<Floor>(starts);
        ArrayList<Floor> reached = new ArrayList<Floor>(seen);
        for(int i = 0; i < reached.size(); i++)
            for(Floor next : explore(reached.get(i)))
                if(seen.add(next)) reached.add(next);
        return reached;
    }

    /** The floors that can be reached from this one in one jump or fall. */
    Floor[] explore(Floor floor) {
        if(leadsTo.containsKey(floor)) return leadsTo.get(floor);
        Jumps jumps = explored.get(floor);
        if(jumps == null) explored.put(floor, jumps = jumpFrom(floor));
        Floor[] next = new Floor[jumps.rows.length];
        for(int i = 0; i < next.length; i++) next[i] = getFloor(jumps.rows[i], jumps.positions[i]);
        leadsTo.put(floor, next);
        return next;
    }

    private Jumps jumpFrom(Floor floor) {
        landings = new ArrayList<Floor>();
        positions = new ArrayList<Integer>();
        air = new long[rows][];
        base = Math.max(0, floor.from - REACH) >> 6;
        size = Math.min(longs, (floor.to + REACH >> 6) + 1) - base;
        for(int i = 0; i < 2; i++) {
            if(i == 1 && !hasFragileNear(floor.row)) break; //it would be the same again
            long[][] walls = i == 0 ? solid : broken;
            long[][] still = new long[3][size];
            for(int x = floor.from; x <= floor.to; x++)
                if(!get(walls[floor.row], x) && !get(walls[floor.row + 1], x))
                    still[0][(x >> 6) - base] |= 1L << x;
            fly(still, floor.row * Tile.HEIGHT, 0, STEP, walls, false); //off the edge, or through a broken floor
            fly(still, floor.row * Tile.HEIGHT, STANDING_JUMP, STANDING_STEP, walls, true);
            fly(still, floor.row * Tile.HEIGHT, SPIN_JUMP, STEP, walls, true);
        }

        int low = 0, high = rows - 1;
        while(low <= high && air[low] == null) low++;
        while(high >= low && air[high] == null) high--;
        Jumps jumps = new Jumps();
        jumps.air = Arrays.copyOfRange(air, low, high + 1);
        jumps.airRow = low;
        jumps.airBase = base;
        jumps.rows = new int[landings.size()];
        jumps.positions = new int[landings.size()];
        for(int i = 0; i < landings.size(); i++) {
            jumps.rows[i] = landings.get(i).row;
            jumps.positions[i] = positions.get(i);
        }
        return jumps;
    }

    private boolean hasFragileNear(int row) {
        for(int y = Math.min(rows - 1, row + 12); y >= 0; y--) //no jump goes higher
            for(int i = base; i < base + size; i++)
                if(solid[y][i] != broken[y][i]) return true;
        return false;
    }

    /** Adds where the player comes down through each row, on the way from this floor. */
    void addAir(Floor floor, long[][] to) {
        explore(floor);
        Jumps jumps = explored.get(floor);
        for(int y = 0; y < jumps.air.length; y++)
            if(jumps.air[y] != null)
                for(int i = 0; i < jumps.air[y].length; i++)
                    to[y + jumps.airRow][i + jumps.airBase] |= jumps.air[y][i];
    }

    long[][] createAir() {
        return new long[rows][longs];
    }

    /** True if the player could land on a tile put here. */
    boolean canLandOn(long[][] air, int column, int row) {
        for(int x = Math.max(0, column * PER_TILE - BODY + FOOT); x < (column + 1) * PER_TILE - FOOT; x++)
            if(get(air[row], x)) return true;
        return false;
    }

    /** @param where positions while standing still, moving left and moving right
     *  @param step how far to the side each step goes */
    private void fly(long[][] where, float y, float dy, int step, long[][] walls, boolean canRelease) {
        int low = size, high = -1; //the part with any positions in it
        long[][] now = new long[3][];
        for(int k = 0; k < 3; k++) {
            now[k] = where[k].clone();
            for(int i = 0; i < size; i++)
                if(now[k][i] != 0) {
                    low = Math.min(low, i);
                    high = Math.max(high, i);
                }
        }
        long[] next = new long[size];
        for(int t = 0; t < LONGEST && low <= high; t++) {
            if(canRelease && t > 0 && dy > 0 && t % HOLD == 0) fly(now, y, 0, step, walls, false);
            dy -= gravity;
            int feet = row(y), middle = row(y + HEIGHT / 2), head = row(y + HEIGHT);
            if(feet < 0 || head >= rows) return;
            long[] a = walls[feet], b = walls[middle], c = walls[head];
            if(t % HOLD == 0) //any other keys from here on
                for(int i = low; i <= high; i++) now[0][i] = now[1][i] = now[2][i] = now[0][i] | now[1][i] | now[2][i];
            float to = y + dy;
            boolean falling = dy < 0;
            int hit = row(falling ? to : to + HEIGHT);
            if(hit < 0 || hit >= rows) return;
            boolean newRow = falling && hit != feet;
            if(newRow && air[hit] == null) air[hit] = new long[size];
            low = Math.max(0, low - 1);
            high = Math.min(size - 1, high + 1);
            long[][] bumped = null;
            int first = size, last = -1;
            for(int k = 0; k < 3; k++) {
                long[] s = now[k];
                if(k == 0) System.arraycopy(s, low, next, low, high - low + 1);
                else if(k == 1) moveLeft(s, next, a, b, c, low, high, step);
                else moveRight(s, next, a, b, c, low, high, step);
                for(int i = low; i <= high; i++) {
                    long stopped = next[i] & walls[hit][i + base];
                    next[i] &= ~walls[hit][i + base];
                    if(stopped != 0) {
                        if(falling) land(stopped, i, hit + 1);
                        else {
                            if(bumped == null) bumped = new long[3][size];
                            bumped[k][i] = stopped;
                        }
                    }
                    if(next[i] != 0) {
                        first = Math.min(first, i);
                        last = Math.max(last, i);
                        if(newRow) air[hit][i] |= next[i];
                    }
                }
                now[k] = next;
                next = s;
                Arrays.fill(next, low, high + 1, 0);
            }
            //the head hit a ceiling, and the player falls from there
            if(bumped != null) fly(bumped, hit * Tile.HEIGHT - HEIGHT - 0.01f, 0, step, walls, false);
            low = first;
            high = last;
            y = to;
        }
    }

    private static int row(float y) {
        return (int) Math.floor(y / Tile.HEIGHT);
    }

    /** One step to a side. A wall stops the player right in front of it. */
    private void moveRight(long[] s, long[] to, long[] a, long[] b, long[] c, int low, int high, int step) {
        long third = step == 3 ? -1L : 0; //positions two short of a wall only reach it with a step of 3
        long before = 0;
        for(int i = low; i <= high; i++) {
            long f = s[i], open = getOpen(a, b, c, i), wall = ~open >>> 1 | ~getOpen(a, b, c, i + 1) << 63;
            to[i] = open & ((f << step | before >>> 64 - step)
                    | wall & (f | f << 1 | before >>> 63 | third & (f << 2 | before >>> 62)));
            before = f;
        }
    }

    private void moveLeft(long[] s, long[] to, long[] a, long[] b, long[] c, int low, int high, int step) {
        long third = step == 3 ? -1L : 0;
        long before = 0;
        for(int i = high; i >= low; i--) {
            long f = s[i], open = getOpen(a, b, c, i), wall = ~open << 1 | ~getOpen(a, b, c, i - 1) >>> 63;
            to[i] = open & ((f >>> step | before << 64 - step)
                    | wall & (f | f >>> 1 | before << 63 | third & (f >>> 2 | before << 62)));
            before = f;
        }
    }

    private long getOpen(long[] a, long[] b, long[] c, int i) {
        i += base;
        return i < 0 || i >= longs ? 0 : ~(a[i] | b[i] | c[i]);
    }

    private void land(long at, int i, int row) {
        int from = (i + base) * 64;
        for(Floor floor : floors.get(row)) {
            if(floor.to < from || floor.from > from + 63) continue;
            long span = -1L;
            if(floor.from > from) span &= -1L << (floor.from - from);
            if(floor.to < from + 63) span &= -1L >>> (63 - (floor.to - from));
            if((at & span) != 0 && !landings.contains(floor)) {
                landings.add(floor);
                positions.add(from + Long.numberOfTrailingZeros(at & span));
            }
        }
    }
}
