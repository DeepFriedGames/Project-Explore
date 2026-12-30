import com.shdwfghtr.explore.Economy;

import java.util.*;
import java.util.concurrent.ConcurrentSkipListMap;

/**
 * Looks at the ways that lead nowhere needed (#153). A room is needed if some way from the start to the boss, or to the
 * switch of the boss's door, leads through it without coming back. Every other room is on a dead end. Its length is counted in
 * rooms from the last needed one, and what counts as its end is each room there with a single way in. Rooms are joined if
 * the player fits through somewhere, whatever the layout says. Rewards are judged with Jumps, for a player without upgrades.
 * An end pays with an upgrade they can take, and carry back out if it's a small one, or with gold blocks there and in
 * the room before it that they can shoot and get back from. A dead end with a major upgrade in it may be longer, and doesn't count towards MOST.
 */
class DeadEnds {
    static final int W = Soak.W, H = Soak.H;
    static final String REWARDS = "BCGHIJMOPWA";
    static final int MOST = 3, LONGEST = 3, BLOCKS = 8; // as in Branches and Economy, but written out, so that older code can be checked too
    static final List<int[]> ALL = new ArrayList<>(); // of each planet: ends, longest, and so on. See report()
    static final Map<String, int[]> KINDS = new TreeMap<>(); // of each reward: how many, can be collected, and got out again
    static final Map<String, Integer> EMPTY = new ConcurrentSkipListMap<>(); // ends that don't pay, by room, and whether they have some gold
    static final int[] LENGTHS = new int[60];

    static void reset() { ALL.clear(); KINDS.clear(); EMPTY.clear(); Arrays.fill(LENGTHS, 0); }

    final char[][] g; final String[] names; final int wide, high;
    DeadEnds(char[][] g, String[] names) { this.g = g; this.names = names; wide = g[0].length / W; high = g.length / H; }

    boolean fits(int x, int y) { return x >= 0 && y >= 0 && x < g[0].length && y + 1 < g.length && Soak.passable(g[y][x]) && Soak.passable(g[y + 1][x]); }
    boolean solidRock(int room) { return names[room].startsWith("dead") || names[room].isEmpty(); }

    boolean joined(int a, int b) { // b is right of a, or above it
        if (solidRock(a) || solidRock(b)) return false;
        int x0 = a % wide * W, y0 = a / wide * H;
        if (b == a + 1) { for (int y = y0; y < y0 + H; y++) if (fits(x0 + W - 1, y) && fits(x0 + W, y)) return true; }
        else for (int x = x0; x < x0 + W; x++) if (Soak.passable(g[y0 + H - 1][x]) && Soak.passable(g[y0 + H][x])) return true;
        return false;
    }

    List<List<Integer>> next = new ArrayList<>();
    BitSet flood(int without, int... from) {
        BitSet seen = new BitSet(); ArrayDeque<Integer> todo = new ArrayDeque<>();
        for (int f : from) if (f >= 0 && f != without && !seen.get(f)) { seen.set(f); todo.add(f); }
        while (!todo.isEmpty()) for (int n : next.get(todo.poll())) if (n != without && !seen.get(n)) { seen.set(n); todo.add(n); }
        return seen;
    }
    /** The rooms on any way from a to b that visits no room twice. */
    BitSet between(int a, int b) { BitSet s = flood(-1, a); if (b < 0 || !s.get(b)) return s; for (int cut = s.nextSetBit(0); cut >= 0; cut = s.nextSetBit(cut + 1)) { BitSet left = flood(cut, a, b); left.set(cut); s.and(left); } return s; }

    /** @param end the planet when every switch that can be shot has been
     *  @param locks as in Soak.Climb */
    void check(Jumps end, BitSet reached, List<int[]> locks, Set<String> bad) {
        int rooms = names.length, start = -1, boss = -1, used = 0, gold = 0;
        for (int i = 0; i < rooms; i++) next.add(new ArrayList<>());
        for (int i = 0; i < rooms; i++) {
            if (names[i].startsWith("start")) start = i; if (names[i].startsWith("boss")) boss = i; if (!solidRock(i)) used++;
            for (int to : new int[]{i % wide + 1 < wide ? i + 1 : -1, i + wide < rooms ? i + wide : -1}) if (to >= 0 && joined(i, to)) { next.get(i).add(to); next.get(to).add(i); }
        }
        for (int y = 0; y < g.length; y++) for (int x = 0; x < g[0].length; x++) { gold += g[y][x] == '@' ? Economy.BLOCK_MIDASIUM : g[y][x] == 'G' ? Economy.BOSS_MIDASIUM : 0;
            if (g[y][x] == 'D' && x % W == W - 1 && y % H != H - 1 && !(fits(x, y) && fits(x + 1, y))) bad.add("door_to_nowhere");
            if (g[y][x] == 'D' && y % H == H - 1 && !(Soak.passable(g[y][x]) && y + 1 < g.length && Soak.passable(g[y + 1][x]))) bad.add("door_to_nowhere"); }
        if (start < 0 || boss < 0) return;
        BitSet needed = between(start, boss);
        for (int[] k : locks) { int door = k[1] / H * wide + k[0] / W; if (door == boss || door + 1 == boss) needed.or(between(start, k[3] / H * wide + k[2] / W)); }

        int[] played = played(end, reached, start, boss);
        BitSet goal = new BitSet(); goal.set(end.start); reached.stream().filter(f -> names[end.roomOf(f)].startsWith("boss")).forEach(goal::set);
        BitSet stuck = end.stuck(reached, goal);
        int[] far = new int[rooms]; Arrays.fill(far, -1); ArrayDeque<Integer> todo = new ArrayDeque<>(); needed.stream().forEach(r -> { far[r] = 0; todo.add(r); });
        while (!todo.isEmpty()) { int r = todo.poll(); for (int n : next.get(r)) if (far[n] < 0) { far[n] = far[r] + 1; todo.add(n); } }
        BitSet home = (BitSet) reached.clone(); home.andNot(stuck);
        int ends = 0, longest = 0, empty = 0, onWay = 0, count = 0, got = 0, back = 0, out = 0; int[] roomGold = new int[rooms], paid = new int[rooms];
        for (int y = 0; y < g.length; y++) for (int x = 0; x < g[0].length; x++) if (g[y][x] == '@' && shot(end, reached, x, y)) { roomGold[y / H * wide + x / W]++; if (shot(end, home, x, y)) paid[y / H * wide + x / W]++; }
        BitSet pays = new BitSet();
        for (int r = 0; r < rooms; r++) if (isReward(r)) {
            count++; if (far[r] == 0) onWay++; if (far[r] < 0) out++;
            boolean can = false, safe = false; String kind = names[r].replaceAll("[0-9]", "");
            if (names[r].startsWith("vault")) { int all = 0; for (int y = r / wide * H; y < (r / wide + 1) * H; y++) for (int x = r % wide * W; x < (r % wide + 1) * W; x++) if (g[y][x] == '@') all++;
                can = roomGold[r] == all; safe = true; if (!can) bad.add("vault_gold_out_of_reach"); for (int f = stuck.nextSetBit(0); f >= 0; f = stuck.nextSetBit(f + 1)) if (end.roomOf(f) == r) safe = false; }
            else for (int y = r / wide * H; y < (r / wide + 1) * H; y++) for (int x = r % wide * W; x < (r % wide + 1) * W; x++) if (Character.isUpperCase(g[y][x]) && REWARDS.indexOf(g[y][x]) >= 0) { can |= collect(end, reached, null, x, y); safe |= collect(end, reached, stuck, x, y); }
            int[] k; synchronized (KINDS) { k = KINDS.computeIfAbsent(names[r], n -> new int[3]); k[0]++; if (can) k[1]++; if (can && safe) k[2]++; }
            if (can && (safe || isMajor(r))) pays.set(r);
            if (can) got++; if (can && safe) back++; else bad.add((can ? "reward_no_way_back_" : "reward_unreachable_") + kind);
        }
        for (int r = 0; r < rooms; r++) if (far[r] > 0) {
            boolean major = false;
            BitSet branch = branch(r, needed); for (int b = branch.nextSetBit(0); b >= 0; b = branch.nextSetBit(b + 1)) major |= isMajor(b);
            if (!major) longest = Math.max(longest, far[r]);
            if (next.get(r).size() >= 2) continue;
            LENGTHS[Math.min(59, far[r])]++; if (!major) ends++;
            int all = paid[r]; for (int n : next.get(r)) if (!needed.get(n)) all += paid[n];
            if (!pays.get(r) && all < BLOCKS) { empty++; EMPTY.merge(names[r].replaceAll("hall[0-9]+", "hall").replaceAll("shaft[0-9]+", "shaft") + " " + all, 1, Integer::sum); }
        }
        int way = -1; { int[] d = new int[rooms]; Arrays.fill(d, -1); d[start] = 0; todo.add(start); while (!todo.isEmpty()) { int r = todo.poll(); for (int n : next.get(r)) if (d[n] < 0) { d[n] = d[r] + 1; todo.add(n); } } way = d[boss]; }
        int reachedGold = Arrays.stream(roomGold).sum() * (int) Economy.BLOCK_MIDASIUM; if (longest > LONGEST) bad.add("dead_end_too_long"); if (ends > MOST) bad.add("too_many_dead_ends"); if (empty > 0) bad.add("dead_end_without_reward"); if (onWay > 0) bad.add("reward_on_the_way");
        synchronized (ALL) { ALL.add(new int[]{ends, longest, empty, count, got, back, onWay, used, needed.cardinality(), way, gold, reachedGold, played[0], played[1], played[2]}); }
    }
    /** The same with rooms joined only where the player really jumps, walks or falls across: a room that is blocked inside
     *  makes a dead end of the way through it. Returns the ends, the longest, and the rooms that nobody gets into. */
    int[] played(Jumps j, BitSet reached, int start, int boss) {
        List<List<Integer>> layout = next; next = new ArrayList<>(); for (int i = 0; i < names.length; i++) next.add(new ArrayList<>());
        BitSet entered = new BitSet(); entered.set(start);
        for (int f = reached.nextSetBit(0); f >= 0; f = reached.nextSetBit(f + 1)) { int a = j.roomOf(f); entered.set(a);
            for (int to : j.explore(f)) { int b = j.roomOf(to); // a long fall leads through the rooms above the one where it ends
                while (b / wide < a / wide && b != a && b + wide < names.length && !solidRock(b + wide)) { link(b, b + wide); entered.set(b + wide); b += wide; }
                if (Math.abs(a - b) == 1 || Math.abs(a - b) == wide) link(a, b); } }
        BitSet way = between(start, boss); int[] far = new int[names.length]; Arrays.fill(far, -1); ArrayDeque<Integer> todo = new ArrayDeque<>(); way.stream().forEach(r -> { far[r] = 0; todo.add(r); });
        int ends = 0, longest = 0, never = 0;
        while (!todo.isEmpty()) { int r = todo.poll(); for (int n : next.get(r)) if (far[n] < 0) { far[n] = far[r] + 1; todo.add(n); } }
        for (int r = 0; r < names.length; r++) { if (far[r] > 0 && next.get(r).size() < 2) { ends++; longest = Math.max(longest, far[r]); } if (!solidRock(r) && !entered.get(r)) never++; }
        next = layout; return new int[]{ends, longest, never};
    }
    void link(int a, int b) { if (!next.get(a).contains(b)) { next.get(a).add(b); next.get(b).add(a); } }
    boolean isMajor(int r) { return names[r].startsWith("item") && "OMA".indexOf(names[r].charAt(4)) < 0; }
    /** This room and every one that can be reached from it without passing a needed one. */
    BitSet branch(int r, BitSet needed) { BitSet s = new BitSet(); ArrayDeque<Integer> todo = new ArrayDeque<>(); s.set(r); todo.add(r);
        while (!todo.isEmpty()) for (int n : next.get(todo.poll())) if (!needed.get(n) && !s.get(n)) { s.set(n); todo.add(n); } return s; }
    boolean isReward(int r) { return names[r].startsWith("item") || names[r].startsWith("vault"); }

    /** Whether the player can break this gold block, which pays at once: by touching distance, or by shooting at it like at a switch. */
    static boolean shot(Jumps j, BitSet from, int x, int y) { return collect(j, from, null, x, y) || Soak.Climb.isShot(j.tiles, j, from, x, y); }
    /** Whether the player touches this tile, standing or in a jump straight up to it. not: floors that don't count. */
    static boolean collect(Jumps j, BitSet reached, BitSet not, int x, int y) {
        for (int row = y; row > 0 && row >= y - 4; row--) {
            if (row < y && Jumps.isSolid(j.tiles[row][x]) && "#@I".indexOf(j.tiles[row][x]) < 0) return false;
            for (int p = Math.max(0, x * Jumps.PER_TILE - Jumps.BODY + 4); p < (x + 1) * Jumps.PER_TILE - 4; p++) { int f = j.floorAt(p, row); if (f >= 0 && reached.get(f) && (not == null || !not.get(f))) return true; }
        }
        return false;
    }

    static void report() {
        if (ALL.isEmpty()) return;
        String[] what = {"dead ends without a major upgrade", "longest of them, in rooms", "ends that don't pay", "reward rooms", "rewards that can be collected", "and carried back out", "reward rooms not on a dead end", "rooms", "rooms on ways to the boss", "rooms from start to boss", "midasium without the boss (early planet)", "of that in blocks within reach", "dead ends as played", "longest dead end as played", "rooms never entered"};
        for (int i = 0; i < what.length; i++) { int n = i; int[] all = ALL.stream().mapToInt(p -> p[n]).sorted().toArray(); int size = all.length;
            GameDriver.say("SOAK ends " + what[i] + ": average " + Math.round(Arrays.stream(all).average().orElse(0) * 100) / 100f + ", median " + all[size / 2] + ", 1st to 99th percentile " + all[size / 100] + " to " + all[size * 99 / 100] + ", least " + all[0] + ", most " + all[size - 1]); }
        StringBuilder b = new StringBuilder("SOAK ends of each length:"); for (int i = 1; i < 60; i++) if (LENGTHS[i] > 0) b.append(" ").append(i).append("=").append(LENGTHS[i]); GameDriver.say(b.toString());
        GameDriver.say("SOAK ends that don't pay, by room: " + EMPTY);
        b = new StringBuilder("SOAK ends rewards (rooms/collected/and back):"); for (Map.Entry<String, int[]> k : KINDS.entrySet()) b.append(" ").append(k.getKey()).append("=").append(k.getValue()[0]).append("/").append(k.getValue()[1]).append("/").append(k.getValue()[2]); GameDriver.say(b.toString());
    }
}
