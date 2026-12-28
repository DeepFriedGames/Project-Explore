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
    static final int[][] DIRS = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}}; // as in the game: right, up, left, down
    static int planets, planetsWithSigns, signs, trails, toItem, toBoss, tooFar, twice, turned, caught, lockedOut, walledIn, changes, gaps;
    static final List<Long> UNNOTICED = new ArrayList<>(); // where the way back leads to the goal as well
    static boolean[] open; // the tiles of this planet that don't stop a player
    static boolean hasSigns, crawl; // crawl: the player has found the compression orb, so one tile is high enough

    static void reset() { planets = planetsWithSigns = signs = trails = toItem = toBoss = tooFar = twice = turned = caught = lockedOut = walledIn = changes = gaps = 0; hasSigns = false; UNNOTICED.clear(); }

    /** Called after the planet has its entities. */
    static void check(World w, long seed, Set<String> bad) throws Exception {
        Object s;
        try { s = World.class.getField("signs").get(w); } catch (NoSuchFieldException older) { return; } // no signs on this branch
        int[][] legs = (int[][]) call(s, "describeLegs"), all = (int[][]) call(s, "describeSigns"); int[] goals = (int[]) call(s, "describeGoals");
        hasSigns = true; planets++;
        char[][] g = Soak.tiles(w); int cols = g[0].length;
        boolean[] shut = new boolean[g.length * cols]; open = new boolean[shut.length];
        for (int i = 0; i < open.length; i++) open[i] = Soak.passable(g[i / cols][i % cols]);
        for (Entity e : w.getInactiveEntities()) if (e instanceof Door && ((Door) e).isLocked()) cover(e, shut, cols, true);

        boolean early = w.index == 0; // plain signs all the way. Mid worlds have them only at forks
        if (all.length > 0) planetsWithSigns++;
        signs += all.length;
        boolean item = false, boss = false;
        for (int[] l : legs) { item |= l[0] == 0; boss |= l[0] == 2; if (l[4] > 0) tooFar++; }
        if (item) toItem++; if (boss) toBoss++;
        // no signs to a goal is only right if there's no way there, whichever switches are shot first
        crawl = false; int start = find(g, 'S'); boolean[] opened = shut.clone(); boolean more = true; Set<Switch> done = new HashSet<>();
        while (more) { more = false; for (Entity e : w.getInactiveEntities()) if (e instanceof Switch && !done.contains(e)
                && reaches(g, opened, start, (int) (e.getY() / 16) * cols + (int) (e.getX() / 16), null, -1)) { done.add((Switch) e); cover(door((Switch) e), opened, cols, false); more = true; } }
        for (int k = 0; k < 2; k++) if (goals[k] >= 0 && !(k == 0 ? item : boss)) {
            if (reaches(g, opened, start, goals[k], null, -1)) bad.add("signs_missing_to_" + (k == 0 ? "key_item" : "boss"));
            else if (reaches(g, new boolean[shut.length], start, goals[k], null, -1)) lockedOut++; else walledIn++; }

        List<String> wrong = problems(g, shut.clone(), w, legs, all, early, true);
        bad.addAll(new TreeSet<>(wrong));
        // the check checks itself: one trail of this planet is turned round, which has to be noticed
        if (all.length > 0 && wrong.isEmpty()) {
            int number = all[new Random(seed).nextInt(all.length)][1]; List<int[]> turnedSigns = new ArrayList<>(), part = new ArrayList<>();
            for (int[] a : all) if (a[1] != number || a[2] == 4) turnedSigns.add(a[1] == number ? turn(a) : a);
                else part.add(0, a);
            for (int[] a : part) turnedSigns.add(turn(a));
            turnedSigns.sort(Comparator.comparingInt(a -> a[1])); // stable, so each trail stays in order
            turned++; if (!problems(g, shut.clone(), w, legs, turnedSigns.toArray(new int[0][]), early, false).isEmpty()) caught++; else if (UNNOTICED.size() < 5) UNNOTICED.add(seed);
        }
    }

    static int[] turn(int[] a) { return new int[]{a[0], a[1], a[2], a[3], (a[5] + 2) % 4, (a[4] + 2) % 4, a[6]}; }

    static List<String> problems(char[][] g, boolean[] shut, World w, int[][] legs, int[][] all, boolean early, boolean count) throws Exception {
        crawl = false; List<String> wrong = new ArrayList<>(); int cols = g[0].length, i = 0;
        for (int leg = 0; leg < legs.length; leg++) {
            int goal = legs[leg][1], at = legs[leg][3], out = -1, cursor = 0; int[] path = (int[]) World.class.getField("signs").get(w).getClass().getMethod("describePath", int.class).invoke(World.class.getField("signs").get(w), leg); Set<Integer> rooms = new HashSet<>();
            if (!reaches(g, shut, at, goal, null, -1)) wrong.add("signs_to_a_goal_out_of_reach");
            while (i < all.length && all[i][0] == leg) {
                if (!count && !wrong.isEmpty()) return wrong; // one is enough to notice
                int number = all[i][1], room = room(all[i][3], cols); int[] exit = null; 
                if (count) { trails++; if (!rooms.add(room)) twice++; }
                if (!early) { // cracks along the surfaces and flowers, both beside the way
                    List<int[]> part = new ArrayList<>(); for (; i < all.length && all[i][1] == number; i++) part.add(all[i]);
                    while (cursor < path.length && room(path[cursor], cols) != room) cursor++;
                    int to = cursor; for (int k = cursor; k < path.length && k <= to + 11; k++) if (room(path[k], cols) == room) to = k; // it may swing through the next room for a moment
                    cursor = to + 1; beside(g, shut, part, room, to, path, goal, cols, wrong); continue;
                }
                // after a room change the line has to go on at the very next tile, and come in from the side where the last
                // room's line went out. Otherwise the two pictures don't meet
                if ((out < 0 ? !near(all[i][3], at, cols) : all[i][3] != at || all[i][5] != out)) { wrong.add("signs_have_a_gap"); if (count) gaps++; }
                if (count && out >= 0) changes++;
                for (; i < all.length && all[i][1] == number; i++) {
                    int[] a = all[i];
                    if (exit != null && (step(exit[3], exit[4], cols) != a[3] || a[5] != exit[4])) { wrong.add("signs_do_not_join_up"); }
                    if (Math.abs(a[4] - a[5]) == 2) { wrong.add("signs_turn_right_round"); } // no piece looks like that
                    if (!Soak.passable(g[a[3] / cols][a[3] % cols])) { wrong.add("signs_inside_a_wall"); }
                    if (room(a[3], cols) != room) { wrong.add("signs_do_not_join_up"); }
                    exit = a;
                }
                if (exit == null) { wrong.add("signs_do_not_join_up"); continue; }
                int x = exit[3] % cols, to = step(exit[3], exit[4], cols);
                if (to >= 0 && room(to, cols) == room) for (int k = 0; k < 2 && room(to, cols) == room && Soak.passable(g[to / cols][to % cols]); k++) to = step(to, exit[4], cols); // it stops right in front of a door
                boolean arrived = Math.abs(x - goal % cols) + Math.abs(exit[3] / cols - goal / cols) <= 4 && (legs[leg][0] == 1 || room(goal, cols) == room); // a switch can be shot from the next room
                out = arrived ? -1 : exit[4];
                if (arrived) at = goal;
                else if (to < 0 || room(to, cols) == room) wrong.add("signs_end_in_the_middle_of_a_room");
                else {
                    // from the next room, the goal has to be within reach without this doorway. Now and then the only
                    // ledge to jump from is in the next room, and the signs lead there and back. Every step of that is
                    // followed here, so it's fine if they do come back
                    boolean back = false; for (int k = i; k < all.length && all[k][0] == leg; k++) back |= room(all[k][3], cols) == room;
                    if (!back && !reaches(g, shut, to, goal, room, exit[4])) wrong.add("signs_point_the_wrong_way");
                    at = to;
                }
            }
            // the last sign has to lead right to the goal, or into the room of the boss
            if (early && at != goal && room(at, cols) != room(goal, cols)) wrong.add("signs_stop_too_early");
            if (!early) for (int f : forks(g, shut, path, goal, cols)) {
                boolean has = false; for (int[] a : all) has |= a[0] == leg && room(a[3], cols) == f;
                if (!has) wrong.add("fork_without_a_sign");
            }
            crawl |= g[goal / cols][goal % cols] == 'C';
            if (legs[leg][0] == 1) for (Entity e : w.getInactiveEntities()) if (e instanceof Door) { // its door is open from here on
                boolean[] own = new boolean[shut.length]; cover(e, own, cols, true); if (own[legs[leg][2]]) cover(e, shut, cols, false); }
        }
        return wrong;
    }

    /** Signs that only stand beside the way. The way leaves the room after path[to], which has to be right, and every sign
     *  has to lead there: a crack to where it's less far to walk, a flower to the side where the way out is. */
    static void beside(char[][] g, boolean[] shut, List<int[]> part, int room, int to, int[] path, int goal, int cols, List<String> wrong) {
        int last = path[to]; boolean leaves = to + 1 < path.length;
        if (leaves) for (int d = 0; d < 4; d++) if (step(last, d, cols) == path[to + 1] && !reaches(g, shut, path[to + 1], goal, room, d)) wrong.add("signs_point_the_wrong_way");
        int[] far = new int[open.length]; Arrays.fill(far, -1); ArrayDeque<Integer> todo = new ArrayDeque<>(); 
        // at the end of the way the signs lead to the goal itself: a switch can be shot from a few tiles away
        int target = !leaves && room(goal, cols) == room ? goal : last; todo.add(target); far[target] = 0;
        while (!todo.isEmpty()) { int c = todo.poll(); for (int d = 0; d < 4; d++) { int n = step(c, d, cols);
            if (n >= 0 && n < far.length && far[n] < 0 && room(n, cols) == room && (fits(g, null, n) || n >= cols && fits(g, null, n - cols))) { far[n] = far[c] + 1; todo.add(n); } } }
        for (int i = 0; i < part.size(); i++) {
            int[] a = part.get(i); int at = a[3], x = at % cols;
            if (room(at, cols) != room) wrong.add("signs_do_not_join_up");
            if (!Tile.isSolid(g[Math.max(0, step(at, a[6], cols)) / cols][Math.max(0, step(at, a[6], cols)) % cols])) wrong.add(a[2] == 4 ? "flowers_in_the_air" : "cracks_in_the_air");
            if (!Soak.passable(g[at / cols][x])) wrong.add("signs_inside_a_wall");
            if (a[2] == 4) { if (a[4] != (x < target % cols ? 0 : 2)) wrong.add("flowers_lean_the_wrong_way"); continue; }
            // one stretch of crack, as far as the pieces join
            int end = i; while (end + 1 < part.size() && part.get(end + 1)[2] != 4 && part.get(end + 1)[4] == a[4] && part.get(end + 1)[6] == a[6] && step(part.get(end)[3], a[4], cols) == part.get(end + 1)[3]) end++;
            if (end == i) wrong.add("cracks_in_loose_pieces");
            else if (far[at] < 0 || far[part.get(end)[3]] < 0) wrong.add("signs_out_of_reach");
            else if (far[part.get(end)[3]] >= far[at]) { wrong.add("cracks_lead_the_wrong_way"); }
            i = end;
        }
    }

    /** Rooms on the way with more than one way on. */
    static Set<Integer> forks(char[][] g, boolean[] shut, int[] path, int goal, int cols) {
        Set<Integer> forks = new HashSet<>(); int from = 0;
        while (from < path.length) {
            int room = room(path[from], cols), to = from; while (to + 1 < path.length && room(path[to + 1], cols) == room) to++;
            if (to == path.length - 1 && room == room(goal, cols)) { from = to + 1; continue; } // it's the goal's own room
            // a jump that swings up to ten tiles through this room, and back into the one it came from, isn't a choice
            if (from > 0 && to + 1 < path.length && to - from < 10 && room(path[from - 1], cols) == room(path[to + 1], cols)) { from = to + 1; continue; }
            boolean[] ways = new boolean[4], seen = new boolean[shut.length]; ArrayDeque<Integer> todo = new ArrayDeque<>(); todo.add(path[from]); seen[path[from]] = true;
            while (!todo.isEmpty()) { int c = todo.poll(); for (int d = 0; d < 4; d++) { int n = step(c, d, cols);
                if (n < 0 || !fits(g, null, n) || seen[n]) continue; seen[n] = true; if (room(n, cols) != room) ways[d] = true; else todo.add(n); } }
            int count = 0; for (int d = 0; d < 4; d++) if (ways[d] && (from == 0 || step(path[from], d, cols) != path[from - 1])) count++;
            if (count > 1) forks.add(room);
            from = to + 1;
        }
        return forks;
    }

    /** Whether a player at from can get to the goal. If a room is given, not back into it by the opening they just came
     *  through, in that direction. Another opening is fine: some ways go up a shaft and down again behind a wall. */
    static boolean reaches(char[][] g, boolean[] shut, int from, int goal, Integer room, int side) {
        int cols = g[0].length; boolean boss = g[goal / cols][goal % cols] == '$', item = Character.isUpperCase(g[goal / cols][goal % cols]); boolean[] seen = new boolean[shut.length]; int[] todo = new int[shut.length]; int size = 0;
        if (!fits(g, shut, from) && from >= cols && fits(g, shut, from - cols)) from -= cols; // the sign was at head height
        if (room != null) for (int d = (side + 1) % 4; d < 4; d += 2) blockOpening(g, shut, from, (side + 2) % 4, d, seen);
        if (room != null) for (int d = (side + 1) % 4 - 2; d >= 0; d -= 2) blockOpening(g, shut, from, (side + 2) % 4, d, seen);
        todo[size++] = from; seen[from] = true;
        for (int i = 0; i < size; i++) {
            int c = todo[i];
            if (boss ? room(c, cols) == room(goal, cols) : item ? c == goal || c + cols == goal : shoots(g, c, goal)) return true;
            for (int d = 0; d < 4; d++) {
                int n = step(c, d, cols);
                if (n < 0 || n >= seen.length || seen[n] || !fits(g, shut, n)) continue;
                seen[n] = true; todo[size++] = n;
            }
        }
        return false;
    }

    /** Marks the tiles just behind an opening, from this place on along the edge of the room. */
    static void blockOpening(char[][] g, boolean[] shut, int from, int back, int along, boolean[] seen) {
        int cols = g[0].length;
        for (int i = from; i >= 0 && fits(g, shut, i) && step(i, back, cols) >= 0 && fits(g, shut, step(i, back, cols)); i = step(i, along, cols)) seen[step(i, back, cols)] = true;
    }

    /** Whether a shot from here surely hits a switch: straight up, down or to a side, past at most three open tiles. */
    static boolean shoots(char[][] g, int c, int target) {
        int cols = g[0].length, dx = target % cols - c % cols, dy = target / cols - c / cols; // c is where the feet are
        if (dx == 0 && dy < 0) return dy == -1;
        if (dx != 0 && dy != 0 && dy != 1 || Math.abs(dx) > 3 || dy > 4) return false;
        if (dx == 0) { for (int y = 1; y < dy; y++) if (Tile.isSolid(g[c / cols + y][c % cols])) return false; return true; }
        for (int x = Integer.signum(dx); x != dx; x += Integer.signum(dx)) if (Tile.isSolid(g[target / cols][c % cols + x])) return false;
        return true;
    }

    /** The door that a switch opens, which only the switch itself knows. */
    static Door door(Switch s) throws Exception {
        for (java.lang.reflect.Field f : s.getClass().getDeclaredFields()) if (f.getType() == Door.class) { f.setAccessible(true); return (Door) f.get(s); }
        throw new IllegalStateException("a switch without a door");
    }

    static boolean fits(char[][] g, boolean[] shut, int i) {
        int cols = g[0].length;
        return i + cols < open.length && open[i] && (crawl || open[i + cols]) && (shut == null || (!shut[i] && (crawl || !shut[i + cols])));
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
        if (!hasSigns) return;
        GameDriver.say("SOAK signs: planets_with_signs=" + planetsWithSigns + " of " + planets + " signs=" + signs + " rooms=" + trails + " lead_to_key_item=" + toItem + " lead_to_boss=" + toBoss
                + " legs_with_a_climb_too_high=" + tooFar + " rooms_crossed_twice=" + twice + " room_changes=" + changes + " where_the_line_breaks=" + gaps);
        GameDriver.say("SOAK signs, goals left out because there is no way there: behind_a_door_that_cannot_be_unlocked=" + lockedOut + " walled_in=" + walledIn);
        GameDriver.say("SOAK signs, testing the check itself: turned round on purpose=" + turned + " noticed=" + caught + (UNNOTICED.isEmpty() ? "" : " not_noticed=" + UNNOTICED));
    }
}
