import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.utils.IntArray;
import com.shdwfghtr.entity.*;
import com.shdwfghtr.explore.*;
import java.io.*;
import java.lang.reflect.*;
import java.util.*;
import java.util.concurrent.*;

/**
 * Generates many planets inside the running game and checks each one.
 * Called through the run-game driver: run Soak COUNT [FIRST_SEED],   run Soak time COUNT FIRST_SEED   or   run Soak land SEED
 * Planet n uses seed FIRST_SEED + n, so any failure can be repeated alone.
 */
public class Soak {
    static final int W = 17, H = 14;
    static final long LIMIT_MS = 5000;

    /** Java's Random gives nearly the same first numbers for neighbouring seeds, which would make every planet alike. */
    static long mix(long seed) { return new SplittableRandom(seed).nextLong() >>> 16; }

    static WorldLoader loader(long planet) throws Exception {
        long seed = mix(planet);
        try { return WorldLoader.class.getConstructor(long.class).newInstance(seed); } // refactor
        catch (NoSuchMethodException old) { // main: the star map fills these fields in by hand
            WorldLoader l = WorldLoader.class.getConstructor().newInstance();
            Random r = new Random(seed);
            WorldLoader.class.getField("seed").setLong(l, seed);
            l.width = r.nextInt(World.MAX_WIDTH - World.MIN_WIDTH) + World.MIN_WIDTH;
            l.height = Math.round(World.AVG_AREA / l.width);
            l.area = l.width * l.height;
            l.charMap = new char[l.height][l.width];
            l.maxSectors = Math.round(l.area * World.DENSITY);
            World w = new World(l.width, l.height);
            int number = r.nextInt(World.NUM_INDICES);
            w.index = type(number);
            w.setName("soak" + planet);
            Class<?> colors = World.class; try { colors = Class.forName("com.shdwfghtr.asset.PaletteService"); } catch (ClassNotFoundException older) { }
            Object palette; // any colours will do, since nothing here is looked at
            try { palette = colors.getMethod("generatePalette", float.class).invoke(null, 0.1f); }
            catch (NoSuchMethodException newer) { palette = colors.getMethod("getPalette", String.class).invoke(null, "environment"); }
            World.class.getField("palette").set(w, palette);
            try { World.class.getField("atmosphere").setFloat(w, 1f); } catch (NoSuchFieldException newer) { } // a percentage, in older builds
            float g = r.nextFloat(); // code without gravity per planet type picks LIGHT, STANDARD or HEAVY at random
            if (!GameDriver.typeGravity(w)) GameDriver.field(World.class, "gravity").setFloat(w, g < 1 / 3f ? 0.6f : g < 2 / 3f ? 1f : 1.4f);
            l.world = w;
            deal(w, seed);
            return l;
        }
    }

    /** Upgrades as in a star system of three planets, where this one is the first, and the player has none yet. Does nothing in builds from before StarDeal. */
    static void deal(World w, long seed) throws Exception {
        Class<?> upgrade, stage;
        try { upgrade = Class.forName("com.shdwfghtr.explore.Upgrade"); stage = Class.forName("com.shdwfghtr.explore.Upgrade$Stage"); }
        catch (ClassNotFoundException older) { return; }
        Object stages = java.lang.reflect.Array.newInstance(stage, 3);
        java.lang.reflect.Array.set(stages, 0, Class.forName("com.shdwfghtr.explore.Economy").getMethod("getStage", int.class).invoke(null, w.index));
        for (int i = 0; i < 2; i++) java.lang.reflect.Array.set(stages, i + 1, stage.getEnumConstants()[i]);
        Object all = Class.forName("com.shdwfghtr.explore.StarDeal").getMethod("deal", long.class, stages.getClass(), Set.class).invoke(null, seed, stages, new HashSet<Object>());
        World.class.getField("upgrades").set(w, java.lang.reflect.Array.get(all, 0));
    }

    /** The game's own choice of planet type. Each soak planet stands alone, so no type is still missing from its star system. */
    static int type(int number) throws Exception {
        try { return (Integer) World.class.getMethod("pickType", int.class, IntArray.class, int.class).invoke(null, number, new IntArray(), Integer.MAX_VALUE); }
        catch (NoSuchMethodException old) { return number; }
    }

    /** null when it worked, otherwise what went wrong */
    static String generate(WorldLoader l) throws Exception { return generate(l, true); }

    /** clean: forget what the previous planet left in the generator's shared noise, so one seed can be repeated alone. */
    static String generate(WorldLoader l, boolean clean) throws Exception {
        if (clean) try { GameDriver.field(WorldLoader.class, "noise").set(null, new int[H][W]); } catch (Exception e) { /* not static on this branch */ }
        Throwable[] error = {null};
        Thread t = new Thread(l); t.setDaemon(true);
        t.setUncaughtExceptionHandler((th, e) -> error[0] = e);
        t.start(); t.join(LIMIT_MS);
        if (t.isAlive()) return "hang";
        return error[0] == null ? null : "generator_crash " + where(error[0]);
    }

    static String where(Throwable t) {
        for (StackTraceElement e : t.getStackTrace()) if (e.getClassName().startsWith("com.shdwfghtr")) return t.getClass().getSimpleName() + " at " + e.getFileName() + ":" + e.getLineNumber();
        return t.toString();
    }

    static char[][] tiles(World w) {
        char[][] g = new char[w.getHeight() * H][w.getWidth() * W];
        for (int sy = 0; sy < w.getHeight(); sy++) for (int sx = 0; sx < w.getWidth(); sx++) {
            Sector s = w.getSector(sx, sy);
            for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) g[sy * H + y][sx * W + x] = s == null ? '1' : s.getChar(x, y);
        }
        return g;
    }

    /** Everything the player can get to from the start, ignoring jump height. The player is two tiles tall; small also allows one-tile gaps. */
    static boolean[][] flood(char[][] g, boolean small) {
        int h = g.length, w = g[0].length; boolean[][] feet = new boolean[h][w], seen = new boolean[h][w]; ArrayDeque<int[]> todo = new ArrayDeque<>();
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) if (g[y][x] == 'S') { feet[y][x] = true; todo.add(new int[]{x, y}); }
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!todo.isEmpty()) {
            int[] c = todo.poll(); seen[c[1]][c[0]] = true; if (!small && c[1] + 1 < h) seen[c[1] + 1][c[0]] = true;
            for (int[] d : dirs) {
                int x = c[0] + d[0], y = c[1] + d[1];
                if (x < 0 || y < 0 || y >= h || x >= w || feet[y][x] || !passable(g[y][x])) continue;
                if (!small && y + 1 < h && !passable(g[y + 1][x])) continue;
                feet[y][x] = true; todo.add(new int[]{x, y});
            }
        }
        return seen;
    }
    /** Open space, plus blocks anyone can open: # @ I by shooting, ? by landing on it, and doors. 0 is the void left by a missing room file. */
    static boolean passable(char c) { return c == 0 || "0123456789\\/|-=+".indexOf(c) < 0; }

    /** Can the player get out of the start room climbing one tile at a time? Drifting sideways is unlimited, so this is generous. */
    static boolean leavesStart(char[][] g) {
        int h = g.length, w = g[0].length, room = -1; int[][] best = new int[h][w]; ArrayDeque<int[]> todo = new ArrayDeque<>(); // best: 1 + climb left
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) if (g[y][x] == 'S') { best[y][x] = 2; room = y / H * w + x / W; todo.add(new int[]{x, y}); }
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!todo.isEmpty()) {
            int[] c = todo.poll(); if (c[1] / H * w + c[0] / W != room) return true;
            for (int[] d : dirs) {
                int x = c[0] + d[0], y = c[1] + d[1], left = d[1] > 0 ? best[c[1]][c[0]] - 1 : d[1] < 0 ? 1 : best[c[1]][c[0]];
                if (left < 1 || x < 0 || y < 0 || x >= w || y + 1 >= h || !passable(g[y][x]) || !passable(g[y + 1][x])) continue;
                if (y > 0 && (!passable(g[y - 1][x]) || "#@I?".indexOf(g[y - 1][x]) >= 0)) left = 2; // standing on something
                if (left > best[y][x]) { best[y][x] = left; todo.add(new int[]{x, y}); }
            }
        }
        return false;
    }

    static final Map<String, Integer> suspects = new HashMap<>();

    static void check(WorldLoader l, Set<String> bad) throws Exception {
        char[][] m = l.charMap; int h = l.height, wd = l.width;
        boolean[][] v = new boolean[h][wd]; ArrayDeque<int[]> todo = new ArrayDeque<>(); boolean boss = false;
        for (int y = 0; y < h; y++) for (int x = 0; x < wd; x++) { if (m[y][x] == 'S') { v[y][x] = true; todo.add(new int[]{x, y}); } if (m[y][x] == '$') boss = true; }
        if (todo.size() != 1) bad.add("start_rooms=" + todo.size());
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!todo.isEmpty()) { int[] c = todo.poll(); for (int[] d : dirs) { int x = c[0] + d[0], y = c[1] + d[1];
            if (x < 0 || y < 0 || x >= wd || y >= h || v[y][x] || m[y][x] == '%') continue; v[y][x] = true; todo.add(new int[]{x, y}); } }
        for (int y = 0; y < h; y++) for (int x = 0; x < wd; x++) if (m[y][x] != '%' && !v[y][x]) bad.add("room_cut_off");
        if (!boss) bad.add("no_boss_room");
        else if (!Gdx.files.internal("map/boss" + l.world.index + ".txt").exists()) bad.add("boss_file_missing");

        char[][] g = tiles(l.world); boolean[][] open = flood(g, false), all = flood(g, true);
        Set<Integer> rooms = new HashSet<>(); int used = 0;
        for (int y = 0; y < g.length; y++) for (int x = 0; x < g[0].length; x++) if (open[y][x]) rooms.add(y / H * wd + x / W);
        for (char[] row : m) for (char c : row) if (c != '%') used++;
        if (rooms.size() <= 3 && used > 3) bad.add("sealed_in_first_3_rooms");
        if (rooms.size() * 4 < used) {
            bad.add("sealed_in_a_quarter_of_the_map"); Set<String> edge = new TreeSet<>();
            for (int k : rooms) for (int[] d : dirs) { int x = k % wd + d[0], y = k / wd + d[1];
                if (x < 0 || y < 0 || x >= wd || y >= h || m[y][x] == '%' || rooms.contains(y * wd + x)) continue;
                edge.add(l.world.getSector(k % wd, k / wd).name); edge.add(l.world.getSector(x, y).name); }
            for (String n : edge) suspects.merge(n, 1, Integer::sum);
        }
        // measured in the running game on main: a two-tile ledge can be climbed at 214% but not at 216%, a one-tile step at 250%
        if (GameDriver.field(World.class, "gravity").getFloat(l.world) > 2.15f && !leavesStart(g)) bad.add("start_ledge_too_high_for_gravity");
        for (int y = 0; y < g.length; y++) for (int x = 0; x < g[0].length; x++) {
            char c = g[y][x]; boolean goal = c == '$' || (Character.isUpperCase(c) && "SDI".indexOf(c) < 0);
            if (!goal || open[y][x]) continue;
            bad.add((all[y][x] ? "behind_one_tile_gap_" : "walled_in_") + (c == '$' ? "boss" : "item_" + c));
        }
    }

    static void entities(WorldLoader l, Set<String> bad) throws Exception {
        try {
            try { World.class.getMethod("createEntities").invoke(l.world); }           // main
            catch (NoSuchMethodException e) { WorldLoader.class.getMethod("createEntities").invoke(l); } // refactor
        } catch (InvocationTargetException e) { bad.add("landing_crash " + where(e.getCause()) + " type=" + l.world.index); }
    }

    // ---- jumps and locked doors, for a player without upgrades ----------

    /** Gravity as a new player feels it who has bought the Anti-Gravity Field Generator if the planet is HEAVY (#29). */
    static float felt(float gravity) { return Math.min(1, gravity); }

    static final int[] heavy = new int[2]; // HEAVY planets, and those whose boss can be reached without the generator

    /** The tiles of a planet that has been landed on, to be checked on another thread while the next one is made. */
    static class Climb {
        final char[][] g; final String[] names; final float gravity;
        final List<int[]> locks = new ArrayList<>(); // of each locked door: its column and row, and those of its switch
        Climb(WorldLoader l) throws Exception {
            g = tiles(l.world); gravity = GameDriver.field(World.class, "gravity").getFloat(l.world); names = new String[l.width * l.height];
            for (int i = 0; i < names.length; i++) { Sector s = l.world.getSector(i % l.width, i / l.width); names[i] = s == null ? "" : s.name; }
            for (Entity e : l.world.getInactiveEntities()) if (e instanceof Switch) for (Field f : e.getClass().getDeclaredFields()) if (Door.class.isAssignableFrom(f.getType())) {
                f.setAccessible(true); Door d = (Door) f.get(e); locks.add(new int[]{(int) d.getX() / 16, (int) d.getY() / 16, (int) e.getX() / 16, (int) e.getY() / 16}); }
        }

        Set<String> check() {
            Set<String> bad = new TreeSet<>(); Jumps easy = new Jumps(g, felt(gravity), true); BitSet reached = easy.reachFrom(easy.start), goal = boss(easy, reached);
            boolean isThere = Arrays.stream(names).anyMatch(n -> n.startsWith("boss"));
            if (gravity > 1) { Jumps without = new Jumps(g, gravity, true); boolean can = !boss(without, without.reachFrom(without.start)).isEmpty(); synchronized (heavy) { heavy[0]++; if (can) heavy[1]++; } }
            if (isThere && goal.isEmpty()) { Jumps perfect = new Jumps(g, felt(gravity), false); bad.add(boss(perfect, perfect.reachFrom(perfect.start)).isEmpty() ? "boss_too_high_to_jump_to" : "boss_needs_perfect_jumps"); }
            else if (isThere && !unlocks()) bad.add("boss_behind_a_lock");
            if (easy.start >= 0) goal.set(easy.start);
            BitSet stuck = easy.stuck(reached, goal);
            if (stuck.stream().anyMatch(f -> !wayOut(names[easy.roomOf(f)]))) bad.add("no_way_back_out");
            withoutGold(!boss(easy, reached).isEmpty(), bad.contains("no_way_back_out"), bad);
            open(false); if (end.start >= 0) new DeadEnds(end.tiles, names).check(end, endReached, locks, bad);
            return bad;
        }
        /** Gold blocks stay broken, so the player must never need one to stand on: the same again, with all of them gone. */
        void withoutGold(boolean reachedBoss, boolean wasStuck, Set<String> bad) {
            char[][] gone = new char[g.length][]; for (int y = 0; y < g.length; y++) gone[y] = new String(g[y]).replace('@', ' ').toCharArray();
            Jumps j = new Jumps(gone, felt(gravity), true); BitSet reached = j.reachFrom(j.start), goal = boss(j, reached);
            if (reachedBoss && goal.isEmpty()) bad.add("boss_needs_a_gold_block");
            if (j.start >= 0) goal.set(j.start);
            if (!wasStuck && j.stuck(reached, goal).stream().anyMatch(f -> !wayOut(names[j.roomOf(f)]))) bad.add("no_way_back_out_once_gold_blocks_are_gone");
        }
        /** Where the item itself is the way out: the ball, the bombs, the wall jump and the double jump. */
        static boolean wayOut(String room) { return room.startsWith("item") && "CBWJ".indexOf(room.charAt(4)) >= 0; }
        BitSet boss(Jumps j, BitSet reached) { BitSet b = new BitSet(); reached.stream().filter(f -> names[j.roomOf(f)].startsWith("boss")).forEach(b::set); return b; }

        /** Shoots every switch that can be got at, goes through the doors that opens, and so on until the boss. */
        boolean unlocks() { return open(true); }
        Jumps end; BitSet endReached; // when no more switches can be shot
        boolean open(boolean stopAtBoss) {
            for (List<int[]> left = new ArrayList<>(locks); ; ) {
                char[][] now = new char[g.length][]; for (int y = 0; y < g.length; y++) now[y] = g[y].clone();
                for (int[] k : left) for (int y = k[1]; y < k[1] + 3; y++) for (int x = k[0]; x < k[0] + 2; x++) now[y][x] = '='; // a side door is 2 tiles wide and 3 high
                Jumps j = new Jumps(now, felt(gravity), true); BitSet r = j.reachFrom(j.start); end = j; endReached = r; if (stopAtBoss && !boss(j, r).isEmpty()) return true;
                if (!left.removeIf(k -> isShot(now, j, r, k[2], k[3]))) return false;
            }
        }
        /** From the ground, or in a jump of up to 2 tiles straight up, over 3 tiles. Also up from below, and down while jumping on top of it. */
        static boolean isShot(char[][] g, Jumps j, BitSet reached, int x, int y) {
            if (stands(j, reached, x, y + 1)) return true;
            for (int row = y - 1; row >= y - 4 && row > 0 && !Jumps.isSolid(g[row][x]); row--) if (stands(j, reached, x, row)) return true;
            for (int side = -1; side < 2; side += 2) for (int c = x + side; Math.abs(c - x) <= 3 && c >= 0 && c < g[0].length && !Jumps.isSolid(g[y][c]); c += side)
                for (int row = y - 1; row >= y - 3 && row > 0 && !Jumps.isSolid(g[row][c]) && !Jumps.isSolid(g[y + 1][c]); row--) if (stands(j, reached, c, row)) return true;
            return false;
        }
        static boolean stands(Jumps j, BitSet reached, int x, int row) { int left = x * Jumps.PER_TILE - Jumps.BODY / 2; // with the middle of the player over this column
            for (int p = Math.max(0, left); p < left + Jumps.PER_TILE; p++) { int f = j.floorAt(p, row); if (f >= 0 && reached.get(f)) return true; } return false; }
    }

    public static void run(String[] a) throws Exception {
        if (a[0].equals("land")) { land(Long.parseLong(a[1])); return; }
        if (a[0].equals("time")) { time(Integer.parseInt(a[1]), Long.parseLong(a[2])); return; }
        int count = Integer.parseInt(a[0]); long first = a.length > 1 ? Long.parseLong(a[1]) : 1000;
        World world = World.CURRENT; Player player = Player.CURRENT; PrintStream out = System.out, err = System.err;
        PrintStream quiet = new PrintStream(new OutputStream() { public void write(int b) { } });
        Map<String, List<Long>> problems = new TreeMap<>(); int clean = 0, repeats = 0; suspects.clear(); SignCheck.reset(); DeadEnds.reset(); long slowest = 0, total = 0;
        ExecutorService pool = Executors.newFixedThreadPool(Math.max(1, Runtime.getRuntime().availableProcessors() - 1)); List<Future<Set<String>>> climbs = new ArrayList<>(); List<Set<String>> found = new ArrayList<>(); List<Integer> types = new ArrayList<>(); Arrays.fill(heavy, 0);
        for (int i = 0; i < count; i++) {
            if (i % 25 == 24) { System.gc(); Thread.sleep(50); } // the game leaves room files open; this lets Java close them
            long seed = first + i; Set<String> bad = new TreeSet<>(); WorldLoader l = null; Future<Set<String>> climb = null;
            System.setOut(quiet); System.setErr(quiet);
            try {
                l = loader(seed); World.CURRENT = l.world; long t0 = System.nanoTime();
                String e = generate(l); long ms = (System.nanoTime() - t0) / 1000000; slowest = Math.max(slowest, ms); total += ms;
                if (e != null) bad.add(e);
                else {
                    check(l, bad);
                    if (i % 5 == 0) { repeats++; WorldLoader again = loader(seed); World.CURRENT = again.world;
                        if (generate(again, false) != null || !Arrays.deepEquals(tiles(l.world), tiles(again.world))) bad.add("same_seed_differs"); dispose(again); World.CURRENT = l.world; }
                    entities(l, bad); climb = pool.submit(new Climb(l)::check);
                    SignCheck.check(l.world, seed, bad);
                }
            } catch (Throwable t) { bad.add("checker_error " + t); }
            finally { System.setOut(out); System.setErr(err); if (l != null) dispose(l); }
            climbs.add(climb); found.add(bad); types.add(l == null ? -1 : l.world.index);
            if (count == 1 && l != null) { GameDriver.say("SOAK type=" + l.world.index + " gravity=" + Math.round(GameDriver.field(World.class, "gravity").getFloat(l.world) * 100) + "%"); drawStart(l); }
            if (count == 1 && l != null) for (int y = l.height - 1; y >= 0; y--) GameDriver.say("SOAK map " + new String(l.charMap[y]).replace('%', '.'));
        }
        Map<Integer, int[]> byType = new TreeMap<>(); // planets, then those whose boss can be reached with easy jumps, with perfect ones, is locked in, and with a pit
        for (int i = 0; i < count; i++) {
            long seed = first + i; Set<String> bad = found.get(i);
            if (climbs.get(i) != null) try { bad.addAll(climbs.get(i).get()); } catch (ExecutionException e) { bad.add("checker_error " + e.getCause()); }
            if (bad.isEmpty()) clean++;
            if (climbs.get(i) != null) { int[] c = byType.computeIfAbsent(types.get(i), k -> new int[5]); boolean never = bad.contains("boss_too_high_to_jump_to"), hard = bad.contains("boss_needs_perfect_jumps");
                c[0]++; if (!never && !hard) c[1]++; if (!never) c[2]++; if (bad.contains("boss_behind_a_lock")) c[3]++; if (bad.contains("no_way_back_out")) c[4]++; }
            for (String b : bad) { problems.computeIfAbsent(b, k -> new ArrayList<>()).add(seed);
                if (count == 1) GameDriver.say("SOAK seed=" + seed + " " + b); }
        }
        pool.shutdown();
        World.CURRENT = world; Player.CURRENT = player;
        GameDriver.say("SOAK planets=" + count + " clean=" + clean + " seeds=" + first + ".." + (first + count - 1) + " average_ms=" + total / Math.max(1, count) + " slowest_ms=" + slowest);
        for (Map.Entry<String, List<Long>> p : problems.entrySet())
            GameDriver.say("SOAK problem " + p.getKey() + " planets=" + p.getValue().size() + (p.getKey().equals("same_seed_differs") ? " of " + repeats + " checked" : "") + " example_seeds=" + p.getValue().subList(0, Math.min(3, p.getValue().size())));
        for (Map.Entry<Integer, int[]> t : byType.entrySet()) { int[] c = t.getValue();
            GameDriver.say("SOAK type=" + t.getKey() + " planets=" + c[0] + " boss reached by jumping: at least " + c[1] + " (easy jumps), at most " + c[2] + " (perfect jumps). Boss locked in: " + c[3] + ". With a pit nobody gets out of: " + c[4]); }
        if (heavy[0] > 0) GameDriver.say("SOAK of " + heavy[0] + " HEAVY planets, " + heavy[1] + " bosses can be reached without the generator, by easy jumps");
        SignCheck.report();
        DeadEnds.report();
        if (!suspects.isEmpty()) { List<Map.Entry<String, Integer>> top = new ArrayList<>(suspects.entrySet()); top.sort((x, y) -> y.getValue() - x.getValue());
            StringBuilder b = new StringBuilder("SOAK rooms most often where a sealed area ends:"); for (int i = 0; i < Math.min(6, top.size()); i++) b.append(" ").append(top.get(i).getKey()).append("=").append(top.get(i).getValue()); GameDriver.say(b.toString()); }
    }

    /** Only makes the planets, one at a time and with nothing else going on, to see how long that takes. Each counts at its best of two. */
    static void time(int count, long first) throws Exception {
        PrintStream out = System.out; World world = World.CURRENT; long[] times = new long[count]; long slowest = 0;
        for (int i = -20; i < count; i++) {
            if (i % 25 == 24) { System.gc(); Thread.sleep(50); }
            long best = Long.MAX_VALUE;
            for (int n = 0; n < 2; n++) {
                WorldLoader l = loader(first + Math.max(0, i)); World.CURRENT = l.world; System.setOut(new PrintStream(new OutputStream() { public void write(int b) { } }));
                try { long t = System.nanoTime(); generate(l); best = Math.min(best, System.nanoTime() - t); } finally { System.setOut(out); dispose(l); }
            }
            if (i >= 0) { times[i] = best; if (best > times[(int) slowest]) slowest = i; }
        }
        World.CURRENT = world; long worst = first + slowest; Arrays.sort(times);
        GameDriver.say(String.format("SOAK time planets=%d median_ms=%.0f 99th_percentile_ms=%.0f worst_ms=%.0f worst_seed=%d", count, times[count / 2] / 1e6, times[count * 99 / 100] / 1e6, times[count - 1] / 1e6, worst));
    }

    /** Draws the start room and its neighbours. ~ marks everywhere the player can get to. */
    static void drawStart(WorldLoader l) {
        char[][] g = tiles(l.world); boolean[][] seen = flood(g, false); int sx = 0, sy = 0;
        for (int y = 0; y < g.length; y++) for (int x = 0; x < g[0].length; x++) if (g[y][x] == 'S') { sx = x / W; sy = y / H; }
        int x0 = Math.max(0, sx - 1), x1 = Math.min(l.width - 1, sx + 1);
        StringBuilder names = new StringBuilder("SOAK rooms"); for (int x = x0; x <= x1; x++) names.append("  ").append(l.world.getSector(x, sy).name); GameDriver.say(names.toString());
        for (int y = sy * H + H - 1; y >= sy * H; y--) { StringBuilder b = new StringBuilder("SOAK ");
            for (int x = x0 * W; x < (x1 + 1) * W; x++) { if (x % W == 0) b.append(' '); b.append(seen[y][x] && (g[y][x] == ' ' || g[y][x] == '!') ? '~' : g[y][x] == 0 ? '0' : g[y][x]); } GameDriver.say(b.toString()); }
    }

    /** Puts a soak planet on the star map as planet 0 and lands on it, to see a failure for yourself. */
    static void land(long seed) throws Exception {
        Object list = GameDriver.get(GameDriver.screen(), "loaders", "worldUIGroups");
        if (list == null) throw new IllegalStateException("start from the star map (restart the game)");
        if (list instanceof WorldLoader[]) ((WorldLoader[]) list)[0] = loader(seed);
        else GameDriver.field(java.lang.reflect.Array.get(list, 0).getClass(), "worldLoader").set(java.lang.reflect.Array.get(list, 0), loader(seed));
        GameDriver.land(0, null);
    }

    static void dispose(WorldLoader l) {
        try { Object atlas = GameDriver.get(l.world, "entityAtlas"); if (atlas instanceof com.badlogic.gdx.utils.Disposable) ((com.badlogic.gdx.utils.Disposable) atlas).dispose(); }
        catch (Exception e) { /* nothing to free on refactor */ }
    }
}
