import com.deepfried.mapgeneration.*;
import com.deepfried.mapgeneration.JumpCheck.Side;
import java.io.File;
import java.util.*;

/** Maps the ways through a room for a player without upgrades. Started by paths.sh, which explains the output. */
public class RoomPaths {
    static final int W = 17, H = 14, FAR = 99;
    static final String CRITTERS = "chdswgt", REWARDS = "@+WCBJPOMAGI";

    public static void main(String[] args) {
        Rooms doors = new Rooms(new File(args[0])), rooms = new Rooms(new File(args[1]));
        List<String> names = new ArrayList<>(Arrays.asList(args).subList(2, args.length));
        boolean pairsOnly = names.remove("--pairs"), quick = names.remove("--quick");
        if (names.isEmpty()) for (String kind : new String[]{"hall", "shaft"}) for (int i = 0; i < rooms.readAll(kind).size(); i++) names.add(kind + i);
        Layouts layouts = new Layouts(doors); // every room on its own, so they can run at the same time
        if (!pairsOnly) names.parallelStream().map(name -> look(name, rooms.read(name), doorsOf(new File(args[1], name + ".toml")), layouts, quick)).forEachOrdered(System.out::print);
        pairs(names, rooms, doors);
    }

    static String look(String name, char[][] room, boolean[] allowed, Layouts layouts, boolean quick) {
        StringBuilder text = new StringBuilder();
        boolean hall = name.startsWith("hall"); int in = hall ? JumpCheck.LEFT : JumpCheck.BOTTOM, out = hall ? JumpCheck.RIGHT : JumpCheck.TOP;
        Layouts.Layout plain = layouts.plain(room, hall); JumpCheck check = new JumpCheck(plain.room, plain.sides, 1, true);
        text.append("\n== " + name).append("\n");
        for (char[] row : room) text.append("  " + new String(row)).append("\n");
        if (!check.connectsAll()) text.append("  BLOCKED: can't be crossed both ways with normal jumps").append("\n");
        if (check.countTraps() > 0) text.append("  TRAP: " + check.countTraps() + " place(s) with no way out by every side").append("\n");
        int floors = 0; // one more than the highest number in the room or at its ends
        Map<Integer, int[]> where = new TreeMap<>(); // row, first and last column
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) { int f = check.getFloor(x, y); if (f < 0) continue;
            int[] at = where.get(f); if (at == null) where.put(f, new int[]{y, x, x}); else at[2] = x; }
        Set<Integer> risky = new TreeSet<>(), rewarded = new HashSet<>(); Map<Integer, String> why = new HashMap<>();
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
            char c = room[y][x]; int f = under(check, x, y);
            if (CRITTERS.indexOf(c) >= 0 && f >= 0) { risky.add(f); why.merge(f, "" + c, String::concat); }
            if (c == '?' && y > 0 && check.getFloor(x, y - 1) >= 0) { f = check.getFloor(x, y - 1); if (risky.add(f) || !why.get(f).contains("?")) why.merge(f, "?", String::concat); }
            if (REWARDS.indexOf(c) >= 0) for (Map.Entry<Integer, int[]> e : where.entrySet()) { int[] at = e.getValue(); // can be shot or taken from there
                if (at[0] >= y - 1 && at[0] - y <= 5 && x >= at[1] - 3 && x <= at[2] + 3) rewarded.add(e.getKey()); }
        }
        Map<Integer, Integer> there = from(check, check.getArrival(in), Collections.<Integer>emptySet()), back = from(check, check.getArrival(out), Collections.<Integer>emptySet());
        int best = cost(check, there, out), bestBack = cost(check, back, in);
        text.append("  Fewest jumps to cross: " + best + (hall ? " to the right, " + bestBack + " to the left" : " up, " + bestBack + " down")).append("\n");
        Set<Integer> pays = new HashSet<>(rewarded); // and the stepping stones on the shortest way to a reward
        for (int f : where.keySet()) if (there.containsKey(f) || back.containsKey(f)) { Map<Integer, Integer> on = from(check, f, Collections.<Integer>emptySet());
            for (int r : rewarded) for (Map<Integer, Integer> way : Arrays.asList(there, back)) if (way.containsKey(f) && way.containsKey(r) && on.containsKey(r) && way.get(f) + on.get(r) == way.get(r)) pays.add(f); }
        for (Map.Entry<Integer, int[]> e : where.entrySet()) {
            int f = e.getKey(); int[] at = e.getValue(); String place = "row " + at[0] + ", columns " + at[1] + "-" + at[2];
            boolean got = there.containsKey(f) || back.containsKey(f);
            if (!got) { if (at[0] > 0) text.append("  OUT OF REACH: " + place).append("\n"); continue; }
            int extra = Math.min(extra(check, there, f, out, best), extra(check, back, f, in, bestBack));
            String note = (risky.contains(f) ? ", danger " + why.get(f) : "") + (rewarded.contains(f) ? ", reward" : "");
            text.append("  " + (extra <= 0 ? "route " : "detour") + " " + place + (extra > 0 && extra < FAR ? ", " + extra + " more jump(s)" : "") + note).append("\n");
            if (extra > 0 && !pays.contains(f) && at[2] > at[1]) text.append("  NO REASON to go to " + place).append("\n");
        }
        boolean hasCritters = false; for (String w : why.values()) hasCritters |= !w.equals("?");
        for (boolean critters : new boolean[]{false, true}) {
            Set<Integer> avoid = new HashSet<>(); for (int f : risky) if (critters || why.get(f).contains("?")) avoid.add(f);
            if (avoid.isEmpty() || critters && !hasCritters) continue;
            avoid.remove(check.getArrival(in)); avoid.remove(check.getArrival(out)); if (avoid.isEmpty()) continue;
            int safe = cost(check, from(check, check.getArrival(in), avoid), out), safeBack = cost(check, from(check, check.getArrival(out), avoid), in);
            boolean worth = true; for (int f : avoid) worth &= pays.contains(f);
            if (safe <= best + 1 && safeBack <= bestBack + 1 && !worth) text.append("  EASILY AVOIDED: " + (critters ? "critters" : "crumbling blocks") + ". The safe way costs " + Math.max(0, safe - best) + " more jump(s), and the danger has no reward").append("\n");
        }
        List<Layouts.Layout> any = layouts.all(room, hall), all = Layouts.withDoorsOn(allowed, any), ordinary = Layouts.withoutFloorDoors(all); if (quick) all = ordinary; int works = 0, space = 0, usual = 0, heavy = 0;
        for (Layouts.Layout l : all) { if (l.isPassable(1, true)) works++; if (l.hasSpace()) space++; }
        for (Layouts.Layout l : ordinary) if (l.isPassable(1, true)) usual++;
        text.append("  Doors: crossable in " + usual + " of " + ordinary.size() + " ordinary layouts, " + works + " of " + all.size() + (quick ? " (floor and ceiling doors not tried); " : " with floor and ceiling doors; ")
                + (all.size() - space) + " have no gap at all. HEAVY planet: " + (plain.isPassable(1.4f, true) ? "yes" : "no")).append("\n");
        if (!quick) text.append("  " + doors(any, allowed)).append("\n");
        return text.toString();
    }

    static final String[] SIDES = {"left", "right", "up", "down"}; // as numbered by JumpCheck

    /** The sides where the room lets a door go: the last line that check_rooms.py writes. */
    static boolean[] doorsOf(File file) {
        try { List<String> lines = java.nio.file.Files.readAllLines(file.toPath()); String last = lines.size() > H ? lines.get(H) : "LRUD";
            return new boolean[]{last.contains("L"), last.contains("R"), last.contains("U"), last.contains("D")};
        } catch (java.io.IOException e) { throw new IllegalStateException(e); }
    }

    /** Which sides can have doors, in any mix, without spoiling the room for a player who only jumps. */
    static String doors(List<Layouts.Layout> all, boolean[] allowed) {
        boolean[] spoiled = new boolean[16]; int now = 0; List<String> best = new ArrayList<>(); int most = -1;
        for (Layouts.Layout l : all) { int mix = 0; for (int s = 0; s < 4; s++) if (l.sides[s] == Side.DOOR) mix |= 1 << s; if (!spoiled[mix] && !l.isPassable(1, true)) spoiled[mix] = true; }
        for (int s = 0; s < 4; s++) if (allowed[s]) now |= 1 << s;
        boolean fine = true;
        for (int m = 0; m < 16; m++) { boolean works = true; for (int k = 0; k < 16; k++) works &= (k & m) != k || !spoiled[k];
            if (m == now) fine = works;
            if (!works || Integer.bitCount(m) < most) continue;
            if (Integer.bitCount(m) > most) { most = Integer.bitCount(m); best.clear(); }
            List<String> names = new ArrayList<>(); for (int s = 0; s < 4; s++) if ((m & 1 << s) != 0) names.add('"' + SIDES[s] + '"'); best.add("doors = " + names); }
        if (best.isEmpty()) return "NO DOORS fit, and the room can't be crossed without them either";
        return (fine ? "The room's doors all fit." : "SPOILED by some of the room's doors.") + (most == 4 ? "" : " The most it can take: " + String.join(" or ", best));
    }

    /** The floor that a critter here stands on, or drops to. */
    static int under(JumpCheck check, int x, int y) { for (; y < H; y++) if (check.getFloor(x, y) >= 0) return check.getFloor(x, y); return -1; }

    /** Jumps needed to get from here to each floor. */
    static Map<Integer, Integer> from(JumpCheck check, int start, Set<Integer> avoid) {
        Map<Integer, Integer> cost = new HashMap<>(); if (start < 0) return cost;
        Deque<Integer> todo = new ArrayDeque<>(); todo.add(start); cost.put(start, 0);
        while (!todo.isEmpty()) { int f = todo.poll(); BitSet next = check.getNext(f);
            for (int n = next.nextSetBit(0); n >= 0; n = next.nextSetBit(n + 1)) if (!cost.containsKey(n) && !avoid.contains(n)) { cost.put(n, cost.get(f) + 1); todo.add(n); } }
        return cost;
    }
    static int cost(JumpCheck check, Map<Integer, Integer> reached, int side) {
        int best = FAR; for (Map.Entry<Integer, Integer> e : reached.entrySet()) if (check.leaves(e.getKey(), side)) best = Math.min(best, e.getValue() + (e.getKey() == check.getArrival(side) ? 0 : 1));
        return best;
    }
    static int extra(JumpCheck check, Map<Integer, Integer> reached, int f, int side, int best) {
        return reached.containsKey(f) ? reached.get(f) + cost(check, from(check, f, Collections.<Integer>emptySet()), side) - best : FAR;
    }

    /** Puts every shaft on top of and below every other one, and tries to climb through both and to fall back down. */
    static void pairs(List<String> names, Rooms rooms, Rooms doors) {
        List<char[][]> shafts = new ArrayList<>(doors.readAll("shaft")); List<String> all = new ArrayList<>(); for (int i = 0; i < shafts.size(); i++) all.add("game's shaft" + i);
        List<String> mine = new ArrayList<>(); for (String n : names) if (n.startsWith("shaft")) mine.add(n);
        if (mine.isEmpty()) return;
        // a draft that's already in the game is only counted once
        for (String n : mine) { int same = all.indexOf("game's " + n); if (same >= 0 && Arrays.deepEquals(shafts.get(same), rooms.read(n))) { shafts.remove(same); all.remove(same); } shafts.add(rooms.read(n)); all.add(n); }
        System.out.println("\n== Shafts on top of each other, both ways round");
        java.util.stream.IntStream.range(all.size() - mine.size(), all.size()).parallel().mapToObj(m -> {
            int tried = 0; List<String> up = new ArrayList<>(), down = new ArrayList<>();
            for (int o = 0; o < all.size(); o++) for (int flip = 0; flip < 2; flip++) for (boolean above : new boolean[]{true, false}) {
                char[][] other = flip == 1 ? Rooms.mirror(shafts.get(o)) : shafts.get(o); tried++;
                boolean[] ways = above ? stack(other, shafts.get(m)) : stack(shafts.get(m), other); String label = all.get(o) + (flip == 1 ? " mirrored" : "") + (above ? " above" : " below");
                if (!ways[0]) up.add(label); if (!ways[1]) down.add(label);
            }
            return "  " + all.get(m) + ": of " + tried + ", can't climb " + up.size() + " " + brief(up) + ", can't get down " + down.size() + " " + brief(down);
        }).forEachOrdered(System.out::println);
    }

    static String brief(List<String> all) { return all.isEmpty() ? "" : all.size() > 6 ? all.subList(0, 6) + "..." : all.toString(); }

    /** Can the player climb from every ledge in the lower room to the upper half of the upper one, and get back down? */
    static boolean[] stack(char[][] top, char[][] bottom) {
        int under = 6; char[][] tiles = new char[2 * H + 2 * under][3 * W]; // row 0 is the lowest one
        for (char[] row : tiles) Arrays.fill(row, '1');
        for (int y = 2; y < tiles.length - 2; y++) Arrays.fill(tiles[y], W + 1, 2 * W - 1, ' ');
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) { tiles[under + H - 1 - y][W + x] = bottom[y][x]; tiles[under + 2 * H - 1 - y][W + x] = top[y][x]; }
        Jumps jumps = new Jumps(tiles, 1, false); BitSet high = new BitSet(), low = new BitSet(), fallen = new BitSet();
        for (int f = 0; f < jumps.floors.size(); f++) { int row = jumps.floors.get(f)[0];
            if (row >= under + H + H / 2 && row <= under + 2 * H) high.set(f); if (row > under && row < under + H) low.set(f); }
        for (int f = high.nextSetBit(0); f >= 0; f = high.nextSetBit(f + 1)) fallen.or(jumps.reachFrom(f));
        low.and(fallen); boolean climbs = !low.isEmpty();
        for (int f = low.nextSetBit(0); f >= 0; f = low.nextSetBit(f + 1)) climbs &= jumps.reachFrom(f).intersects(high);
        return new boolean[]{climbs, fallen.get(jumps.floorAt((W + 7) * Jumps.PER_TILE, 2))};
    }
}
