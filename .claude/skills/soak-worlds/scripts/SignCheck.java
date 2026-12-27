import com.shdwfghtr.entity.*;
import com.shdwfghtr.explore.*;
import java.util.*;

/**
 * Checks the signs that lead the player (docs/WORLDS.md, "Leading the player"). It takes nothing from the game but the
 * signs and the goals: whether they tell the truth is found out here, from the tiles, with the soak's own idea of where
 * a player fits. A sign is wrong if whoever follows it can't get to the goal without coming back the same way, or
 * doesn't end up where the next sign starts. Like the rest of the soak, it can't judge jumps.
 */
class SignCheck {
    static final int W = Soak.W, H = Soak.H, BLOCKED = -1;
    static final boolean DEBUG = true; static final List<String> NOTES = new ArrayList<>();
    static final int[][] DIRS = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}}; // as in the game: right, up, left, down
    static int planets, planetsWithSigns, signs, trails, toItem, toBoss, tooFar, twice, turned, caught;
    static boolean hasSigns, crawl; // crawl: the player has found the compression orb, so one tile is high enough

    static void reset() { planets = planetsWithSigns = signs = trails = toItem = toBoss = tooFar = twice = turned = caught = 0; hasSigns = false; }

    /** Called after the planet has its entities. */
    static void check(World w, long seed, Set<String> bad) throws Exception {
        Object s;
        try { s = World.class.getField("signs").get(w); } catch (NoSuchFieldException older) { return; } // no signs on this branch
        int[][] legs = (int[][]) call(s, "describeLegs"), all = (int[][]) call(s, "describeSigns"); int[] goals = (int[]) call(s, "describeGoals");
        hasSigns = true; planets++;
        char[][] g = Soak.tiles(w); int cols = g[0].length;
        boolean[] shut = new boolean[g.length * cols];
        for (Entity e : w.getInactiveEntities()) if (e instanceof Door && ((Door) e).isLocked()) cover(e, shut, cols, true);

        boolean early = w.index == 0; // plain signs all the way. Mid worlds have them only at forks
        if (all.length > 0) planetsWithSigns++;
        signs += all.length;
        boolean item = false, boss = false;
        for (int[] l : legs) { item |= l[0] == 0; boss |= l[0] == 2; if (l[4] > 0) tooFar++; }
        if (item) toItem++; if (boss) toBoss++;
        // no signs to a goal is only right if there's no way there. Which switch opens which door can't be seen from
        // outside, so this only catches goals that need no switch
        crawl = false; int start = find(g, 'S');
        for (int k = 0; k < 2; k++) if (goals[k] >= 0 && !(k == 0 ? item : boss) && reaches(g, shut, start, goals[k], null, -1))
            bad.add("signs_missing_to_" + (k == 0 ? "key_item" : "boss"));

        List<String> wrong = problems(g, shut.clone(), w, legs, all, early, true);
        bad.addAll(new TreeSet<>(wrong));
        // the check checks itself: one trail of this planet is turned round, which has to be noticed
        if (all.length > 0 && wrong.isEmpty()) {
            int number = all[new Random(seed).nextInt(all.length)][1]; List<int[]> turnedSigns = new ArrayList<>(), part = new ArrayList<>();
            for (int[] a : all) if (a[1] != number || a[2] == 4) turnedSigns.add(a[1] == number ? new int[]{a[0], a[1], a[2], a[3], (a[4] + 2) % 4} : a);
                else part.add(0, a);
            for (int i = 0; i < part.size(); i++) { int[] a = part.get(i), next = i + 1 < part.size() ? part.get(i + 1) : null;
                turnedSigns.add(new int[]{a[0], a[1], a[2], a[3], next == null ? (part.get(part.size() - 1)[4] + 2) % 4 : direction(a[3], next[3], cols)}); }
            turnedSigns.sort(Comparator.comparingInt(a -> a[1])); // stable, so each trail stays in order
            turned++; if (!problems(g, shut.clone(), w, legs, turnedSigns.toArray(new int[0][]), early, false).isEmpty()) caught++;
        }
    }

    static List<String> problems(char[][] g, boolean[] shut, World w, int[][] legs, int[][] all, boolean early, boolean count) throws Exception {
        crawl = false; List<String> wrong = new ArrayList<>(); int cols = g[0].length, i = 0;
        for (int leg = 0; leg < legs.length; leg++) {
            int goal = legs[leg][1], at = legs[leg][3], last = -1; Set<Integer> rooms = new HashSet<>();
            if (!reaches(g, shut, at, goal, null, -1)) wrong.add("signs_to_a_goal_out_of_reach");
            while (i < all.length && all[i][0] == leg) {
                int number = all[i][1], room = room(all[i][3], cols); int[] exit = null; List<int[]> flowers = new ArrayList<>();
                if (count) { trails++; if (!rooms.add(room)) twice++; }
                if (early && !near(all[i][3], at, cols)) wrong.add("signs_have_a_gap"); // the last one led somewhere else
                for (; i < all.length && all[i][1] == number; i++) {
                    int[] a = all[i];
                    if (a[2] == 4) { flowers.add(a); continue; }
                    if (exit != null && step(exit[3], exit[4], cols) != a[3]) { wrong.add("signs_do_not_join_up"); if (DEBUG && count) NOTES.add("SOAK join leg=" + leg + " kind=" + legs[leg][0] + " sign=" + a[2] + " tile=" + a[3] % cols + "," + a[3] / cols + " last=" + exit[3] % cols + "," + exit[3] / cols + " d=" + exit[4] + " goal=" + goal % cols + "," + goal / cols); }
                    if (!Soak.passable(g[a[3] / cols][a[3] % cols])) { wrong.add("signs_inside_a_wall"); if (DEBUG && count) NOTES.add("SOAK wall leg=" + leg + " kind=" + legs[leg][0] + " sign=" + a[2] + " tile=" + a[3] % cols + "," + a[3] / cols + " char=" + g[a[3] / cols][a[3] % cols] + " goal=" + goal % cols + "," + goal / cols); }
                    if (room(a[3], cols) != room) { wrong.add("signs_do_not_join_up"); NOTES.add("SOAK join room leg=" + leg+" kind="+legs[leg][0]); }
                    exit = a;
                }
                if (exit == null) { wrong.add("signs_do_not_join_up"); NOTES.add("SOAK join empty leg=" + leg); continue; }
                int x = exit[3] % cols, to = step(exit[3], exit[4], cols);
                if (to >= 0 && room(to, cols) == room) for (int k = 0; k < 2 && room(to, cols) == room && Soak.passable(g[to / cols][to % cols]); k++) to = step(to, exit[4], cols); // it stops right in front of a door
                boolean arrived = Math.abs(x - goal % cols) + Math.abs(exit[3] / cols - goal / cols) <= 4 && room(goal, cols) == room;
                if (arrived) at = goal;
                else if (to < 0 || room(to, cols) == room) wrong.add("signs_end_in_the_middle_of_a_room");
                else {
                    // from the next room, the goal has to be within reach without this doorway
                    if (!reaches(g, shut, to, goal, room, exit[4])) wrong.add("signs_point_the_wrong_way");
                    at = to;
                }
                for (int[] f : flowers) {
                    if (f[4] != (f[3] % cols < x ? 0 : 2)) wrong.add("flowers_lean_the_wrong_way");
                    if (!Tile.isSolid(g[f[3] / cols - 1][f[3] % cols])) wrong.add("flowers_in_the_air");
                }
            }
            // the last sign has to lead right to the goal, or into the room of the boss
            if (early && at != goal && room(at, cols) != room(goal, cols)) wrong.add("signs_stop_too_early");
            if (!early) for (int f : forks(g, shut, (int[]) World.class.getField("signs").get(w).getClass().getMethod("describePath", int.class).invoke(World.class.getField("signs").get(w), leg), goal, cols)) {
                boolean has = false; for (int[] a : all) has |= a[0] == leg && room(a[3], cols) == f;
                if (!has) wrong.add("fork_without_a_sign");
            }
            crawl |= g[goal / cols][goal % cols] == 'C';
            if (legs[leg][0] == 1) for (Entity e : w.getInactiveEntities()) if (e instanceof Door) { // its door is open from here on
                boolean[] own = new boolean[shut.length]; cover(e, own, cols, true); if (own[legs[leg][2]]) cover(e, shut, cols, false); }
        }
        return wrong;
    }

    /** Rooms on the way with more than one way on. */
    static Set<Integer> forks(char[][] g, boolean[] shut, int[] path, int goal, int cols) {
        Set<Integer> forks = new HashSet<>(); int from = 0;
        while (from < path.length) {
            int room = room(path[from], cols), to = from; while (to + 1 < path.length && room(path[to + 1], cols) == room) to++;
            if (to == path.length - 1 && room == room(goal, cols)) { from = to + 1; continue; } // it's the goal's own room
            boolean[] ways = new boolean[4], seen = new boolean[shut.length]; ArrayDeque<Integer> todo = new ArrayDeque<>(); todo.add(path[from]); seen[path[from]] = true;
            while (!todo.isEmpty()) { int c = todo.poll(); for (int d = 0; d < 4; d++) { int n = step(c, d, cols);
                if (n < 0 || !fits(g, null, n) || seen[n]) continue; seen[n] = true; if (room(n, cols) != room) ways[d] = true; else todo.add(n); } }
            int count = 0; for (int d = 0; d < 4; d++) if (ways[d] && (from == 0 || step(path[from], d, cols) != path[from - 1])) count++;
            if (count > 1) forks.add(room);
            from = to + 1;
        }
        return forks;
    }

    /** Whether a player at from can get to the goal. If a room is given, not through its side in that direction. */
    static boolean reaches(char[][] g, boolean[] shut, int from, int goal, Integer room, int side) {
        int cols = g[0].length; boolean boss = g[goal / cols][goal % cols] == '$'; boolean[] seen = new boolean[shut.length]; ArrayDeque<Integer> todo = new ArrayDeque<>();
        if (!fits(g, shut, from) && from >= cols && fits(g, shut, from - cols)) from -= cols; // the sign was at head height
        todo.add(from); seen[from] = true;
        while (!todo.isEmpty()) {
            int c = todo.poll();
            if (boss ? room(c, cols) == room(goal, cols) : Math.abs(c % cols - goal % cols) + Math.abs(c / cols - goal / cols) <= 4 && room(c, cols) == room(goal, cols)) return true;
            for (int d = 0; d < 4; d++) {
                int n = step(c, d, cols);
                if (n < 0 || n >= seen.length || seen[n] || !fits(g, shut, n)) continue;
                if (room != null && room(n, cols) == room && d == (side + 2) % 4) continue;
                seen[n] = true; todo.add(n);
            }
        }
        return false;
    }

    static boolean fits(char[][] g, boolean[] shut, int i) {
        int cols = g[0].length, x = i % cols, y = i / cols;
        return y + 1 < g.length && Soak.passable(g[y][x]) && (crawl || Soak.passable(g[y + 1][x])) && (shut == null || (!shut[i] && (crawl || !shut[i + cols])));
    }
    static void cover(Entity e, boolean[] tiles, int cols, boolean value) {
        for (float y = e.getY() + 1; y < e.getY() + e.getHeight(); y += 16) for (float x = e.getX() + 1; x < e.getX() + e.getWidth(); x += 16) tiles[(int) (y / 16) * cols + (int) (x / 16)] = value;
    }
    static boolean near(int a, int b, int cols) { return Math.abs(a % cols - b % cols) <= 1 && Math.abs(a / cols - b / cols) <= 1; }
    static int room(int i, int cols) { return i / cols / H * (cols / W) + i % cols / W; }
    static int step(int i, int d, int cols) { int x = i % cols + DIRS[d][0], y = i / cols + DIRS[d][1]; return x < 0 || x >= cols || y < 0 ? -1 : y * cols + x; }
    static int direction(int from, int to, int cols) { for (int d = 0; d < 4; d++) if (step(from, d, cols) == to) return d; return 0; }
    static int find(char[][] g, char c) { for (int y = 0; y < g.length; y++) for (int x = 0; x < g[0].length; x++) if (g[y][x] == c) return y * g[0].length + x; return -1; }
    static Object call(Object o, String name) throws Exception { return o.getClass().getMethod(name).invoke(o); }

    static void report() {
        if (!hasSigns) return; for (String n : NOTES) GameDriver.say(n); NOTES.clear();
        GameDriver.say("SOAK signs: planets_with_signs=" + planetsWithSigns + " of " + planets + " signs=" + signs + " rooms=" + trails + " lead_to_key_item=" + toItem + " lead_to_boss=" + toBoss
                + " legs_with_a_climb_too_high=" + tooFar + " rooms_crossed_twice=" + twice);
        GameDriver.say("SOAK signs, testing the check itself: turned round on purpose=" + turned + " noticed=" + caught);
    }
}
