import java.util.*;

/**
 * Finds out where a player without upgrades can walk, jump and fall on a whole planet, with the numbers of Player and
 * InputHandler. Change them here too when they change there. Nothing here needs the running game.
 *
 * A place to stand is a "floor". From each one, every jump is tried at once: for each step of the game it keeps all the
 * positions the player could be in, half a pixel apart, as the bits of a row of numbers. It does so in two ways:
 * EASY: about 4 tiles up at most, landing with a foot well on the ground, and at most one change of the keys every 8 steps.
 * PERFECT: any keys at any moment, to the last pixel. What isn't found this way can't be reached.
 * Neither knows about enemies, or creatures that can be ridden.
 */
public class Jumps {
    static final int W = 17, H = 14, TILE = 16;
    static final float JUMP = 4.44f, EASY_JUMP = 4.35f, EASY_SPIN = 4.05f, GRAVITY = 0.14f, HEIGHT = 24.5f; // the player's height in the air
    static final int BODY = 20, PER_TILE = 32; // the player's width, and a tile, in half pixels. A step is 3 of them, and 2 from standing
    static final int HOLD = 8, FOOT = 8; // for EASY: steps between changes of the keys, and half pixels of foot on the ground
    static final int REACH = 22 * PER_TILE, LONGEST = 220;

    final char[][] tiles; final int rows, columns, longs; final float gravity; final boolean easy;
    /** For each row, the positions of the player's left side at which a side of the body is in a solid tile. */
    private final long[][] solid, broken;
    final List<int[]> floors = new ArrayList<>(); // row, first and last position in half pixels
    private final List<List<Integer>> byRow = new ArrayList<>();
    private final int[][] leadsTo; // for each floor explored
    int start = -1;

    Jumps(char[][] tiles, float gravity, boolean easy) {
        this.tiles = tiles; this.easy = easy; this.gravity = GRAVITY * gravity;
        rows = tiles.length; columns = tiles[0].length; longs = columns * PER_TILE / 64 + 1;
        solid = new long[rows][longs]; broken = new long[rows][longs];
        for (int y = 0; y < rows; y++) {
            byRow.add(new ArrayList<>());
            for (int x = 0; x < columns; x++) if (isSolid(tiles[y][x])) { block(solid[y], x, 0); if ("#@I?".indexOf(tiles[y][x]) < 0) block(broken[y], x, 0); }
            for (int x = columns * PER_TILE - BODY; x < longs * 64; x++) { solid[y][x >> 6] |= 1L << x; broken[y][x >> 6] |= 1L << x; } // the edge of the planet
        }
        for (int y = 1; y < rows - 1; y++) findFloors(y);
        leadsTo = new int[floors.size()][];
        for (int y = 1; y < rows; y++) for (int x = 0; x < columns; x++) if (tiles[y][x] == 'S') { int f = y; while (f > 1 && !isSolid(tiles[f - 1][x])) f--; start = floorAt(x * PER_TILE, f); }
    }

    static boolean isSolid(char c) { return "0123456789\\/|-#?@=+".indexOf(c) >= 0; }

    /** Marks where a side of the body is in this column. inset leaves out that much of each foot. */
    private static void block(long[] row, int column, int inset) {
        for (int x = column * PER_TILE; x < (column + 1) * PER_TILE; x++)
            for (int side = inset; side <= BODY - inset; side += BODY - 2 * inset) if (x - side >= 0) row[(x - side) >> 6] |= 1L << (x - side);
    }
    private static boolean get(long[] row, int x) { return (row[x >> 6] >> x & 1) != 0; }

    private void findFloors(int y) {
        long[] ground = new long[longs]; int from = -1;
        for (int x = 0; x < columns; x++) if (isSolid(tiles[y - 1][x]) && !(easy && tiles[y - 1][x] == '?')) block(ground, x, easy ? FOOT : 0); // ? crumbles too soon to jump from
        for (int x = 0; x <= columns * PER_TILE; x++) {
            boolean stands = x < columns * PER_TILE && get(ground, x) && !get(broken[y], x) && !get(broken[y + 1], x); // also where a block was shot
            if (stands && from < 0) from = x;
            if (!stands && from >= 0) { byRow.get(y).add(floors.size()); floors.add(new int[]{y, from, x - 1}); from = -1; }
        }
    }

    /** The floor in this row under a player whose left side is here, or -1. */
    int floorAt(int x, int row) {
        if (row >= 0 && row < rows) for (int f : byRow.get(row)) if (floors.get(f)[1] <= x && floors.get(f)[2] >= x) return f;
        return -1;
    }

    // ---- one floor ------------------------------------------------------
    private int base, size; // the part of each row that is looked at
    private BitSet landings;

    /** The floors that can be reached from this one in one jump or fall. */
    int[] explore(int id) {
        if (leadsTo[id] != null) return leadsTo[id];
        int[] floor = floors.get(id); landings = new BitSet();
        base = Math.max(0, floor[1] - REACH) >> 6; size = Math.min(longs, (floor[2] + REACH >> 6) + 1) - base;
        for (long[][] walls : new long[][][]{solid, broken}) {
            long[] here = new long[size]; for (int x = floor[1]; x <= floor[2]; x++) if (!get(walls[floor[0]], x) && !get(walls[floor[0] + 1], x)) here[(x >> 6) - base] |= 1L << x;
            long[][] still = {here, new long[size], new long[size]};
            fly(still, floor[0] * TILE, 0, 3, walls, false); // off the edge, or through a broken floor
            // PERFECT is as high as from standing and as far as spinning, which is more than any one jump
            if (easy) { fly(still, floor[0] * TILE, EASY_JUMP, 2, walls, true); fly(still, floor[0] * TILE, EASY_SPIN, 3, walls, true); }
            else fly(still, floor[0] * TILE, JUMP, 3, walls, true);
        }
        landings.clear(id);
        return leadsTo[id] = landings.stream().toArray();
    }

    /** where: positions while standing still, moving left and moving right. PERFECT only uses the first. */
    private void fly(long[][] where, float y, float dy, int step, long[][] walls, boolean canRelease) {
        int kinds = easy ? 3 : 1, low = size, high = -1; long[][] now = new long[kinds][]; // low to high is the part with any positions in it
        for (int k = 0; k < kinds; k++) { now[k] = where[k].clone(); for (int i = 0; i < size; i++) if (now[k][i] != 0) { low = Math.min(low, i); high = Math.max(high, i); } }
        long[] next = new long[size], moved = new long[size];
        for (int t = 0; t < LONGEST && low <= high; t++) {
            if (canRelease && t > 0 && dy > 0 && t % (easy ? HOLD : 2) == 0) fly(now, y, 0, step, walls, false);
            dy -= gravity;
            int feet = row(y), middle = row(y + HEIGHT / 2), head = row(y + HEIGHT);
            if (feet < 0 || head >= rows) return;
            long[] a = walls[feet], b = walls[middle], c = walls[head];
            if (easy && t % HOLD == 0) // any other keys from here on
                for (int i = low; i <= high; i++) { long all = now[0][i] | now[1][i] | now[2][i]; now[0][i] = now[1][i] = now[2][i] = all; }
            float to = y + dy; boolean falling = dy < 0; int hit = row(falling ? to : to + HEIGHT);
            if (hit < 0 || hit >= rows) return;
            low = Math.max(0, low - 1); high = Math.min(size - 1, high + 1);
            long[] stop = walls[hit]; long[][] bumped = null; int first = size, last = -1;
            for (int k = 0; k < kinds; k++) {
                long[] s = now[k]; Arrays.fill(moved, low, high + 1, 0);
                if (!easy || k == 0) System.arraycopy(s, low, moved, low, high - low + 1);
                if (!easy || k == 1) left(s, moved, a, b, c, low, high, step);
                if (!easy || k == 2) right(s, moved, a, b, c, low, high, step);
                for (int i = low; i <= high; i++) {
                    long stopped = moved[i] & stop[i + base]; next[i] = moved[i] & ~stop[i + base];
                    if (stopped != 0) { if (falling) land(stopped, i, hit + 1); else { if (bumped == null) bumped = new long[3][size]; bumped[k][i] = stopped; } }
                    if (next[i] != 0) { first = Math.min(first, i); last = Math.max(last, i); }
                }
                now[k] = next; next = s; Arrays.fill(next, low, high + 1, 0);
            }
            if (bumped != null) fly(bumped, hit * TILE - HEIGHT - 0.01f, 0, step, walls, false); // the head hit a ceiling, and the player falls from there
            low = first; high = last; y = to;
        }
    }

    private static int row(float y) { return (int) Math.floor(y / TILE); }

    /** One step to a side. A wall stops the player right in front of it. */
    private void right(long[] s, long[] to, long[] a, long[] b, long[] c, int low, int high, int step) {
        long before = 0, third = step == 3 ? -1L : 0;
        for (int i = low; i <= high; i++) {
            long f = s[i], open = open(a, b, c, i), wall = ~open >>> 1 | ~open(a, b, c, i + 1) << 63;
            to[i] |= open & ((f << step | before >>> 64 - step) | wall & (f | f << 1 | before >>> 63 | third & (f << 2 | before >>> 62)));
            before = f;
        }
    }
    private void left(long[] s, long[] to, long[] a, long[] b, long[] c, int low, int high, int step) {
        long before = 0, third = step == 3 ? -1L : 0;
        for (int i = high; i >= low; i--) {
            long f = s[i], open = open(a, b, c, i), wall = ~open << 1 | ~open(a, b, c, i - 1) >>> 63;
            to[i] |= open & ((f >>> step | before << 64 - step) | wall & (f | f >>> 1 | before << 63 | third & (f >>> 2 | before << 62)));
            before = f;
        }
    }
    private long open(long[] a, long[] b, long[] c, int i) { i += base; return i < 0 || i >= longs ? 0 : ~(a[i] | b[i] | c[i]); }

    private void land(long at, int i, int row) {
        int from = (i + base) * 64;
        for (int id : byRow.get(row)) {
            int[] f = floors.get(id); if (f[2] < from || f[1] > from + 63 || landings.get(id)) continue;
            long span = -1L; if (f[1] > from) span &= -1L << (f[1] - from); if (f[2] < from + 63) span &= -1L >>> (63 - (f[2] - from));
            if ((at & span) != 0) landings.set(id);
        }
    }

    // ---- the whole planet ------------------------------------------------
    BitSet reachFrom(int from) {
        BitSet seen = new BitSet(); ArrayDeque<Integer> todo = new ArrayDeque<>(); if (from < 0) return seen;
        seen.set(from); todo.add(from);
        while (!todo.isEmpty()) for (int next : explore(todo.poll())) if (!seen.get(next)) { seen.set(next); todo.add(next); }
        return seen;
    }

    /** Counted along the rows of the map. */
    int roomOf(int floor) { int[] f = floors.get(floor); return f[0] / H * (columns / W) + (f[1] + f[2] + BODY) / 2 / PER_TILE / W; }

    /** Of the floors that can be reached, those from which none of the goals can be. */
    BitSet stuck(BitSet reached, BitSet goals) {
        Map<Integer, List<Integer>> back = new HashMap<>();
        for (int f = reached.nextSetBit(0); f >= 0; f = reached.nextSetBit(f + 1)) for (int to : explore(f)) back.computeIfAbsent(to, k -> new ArrayList<>()).add(f);
        BitSet fine = (BitSet) goals.clone(); ArrayDeque<Integer> todo = new ArrayDeque<>(); goals.stream().forEach(todo::add);
        while (!todo.isEmpty()) for (int f : back.getOrDefault(todo.poll(), Collections.<Integer>emptyList())) if (!fine.get(f)) { fine.set(f); todo.add(f); }
        BitSet result = (BitSet) reached.clone(); result.andNot(fine); return result;
    }
}
