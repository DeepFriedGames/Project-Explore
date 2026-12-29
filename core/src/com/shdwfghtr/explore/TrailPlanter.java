package com.shdwfghtr.explore;

import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.IntArray;

import java.util.Arrays;
import java.util.Random;

/** Turns the way over a whole planet into signs that hint at it. A line winds about the way of each leg, some stretches
 *  of it are left out, and the rest is planted. Where a leg comes along the line of an earlier one, they share it. */
class TrailPlanter {
    private static final int PATCH = 3; //tiles from one random number to the next, for the winding
    private static final int WEAVE_MIN = 5, WEAVE_MAX = 9; //stretches in which the line keeps off the player's way, or not
    private static final int SWING = 10;
    private static final int FORK_EVERY = 4; //on average, a piece of the line in this many has more leaves
    //pieces of the line that are always there: where a leg starts and ends, before and after a room with a choice, and
    //next to a door or to an older line
    private static final int AT_ENDS = 5, BEFORE_CHOICE = 4, AFTER_CHOICE = 3, AT_JOINT = 3;
    private static final int SHOOT_MIN = 2, SHOOT_MAX = 4, SHOOT_EVERY = 7; //side shoots: their length, and the space between them

    private final SignStyle style;
    private final Random random;
    private final int columns;
    private final float[][] hills;
    private final int[] winding; //what each tile costs extra
    private final boolean[] wound; //rooms that have their winding
    private final boolean[] line, signs; //tiles that have the line of a leg, with its gaps, and those with a sign

    final Array<Array<Trail>> trails = new Array<Array<Trail>>(); //for each leg, one for each room
    final Array<IntArray> ways = new Array<IntArray>(); //for each leg

    TrailPlanter(char[][] tiles, SignStyle style, Random random) {
        this.style = style;
        this.random = random;
        columns = tiles[0].length;
        line = new boolean[tiles.length * columns];
        signs = new boolean[line.length];
        winding = new int[line.length];
        wound = new boolean[line.length / Sector.WIDTH / Sector.HEIGHT];
        hills = new float[tiles.length / PATCH + 2][columns / PATCH + 2];
        for(float[] row : hills)
            for(int x = 0; x < row.length; x++) row[x] = random.nextFloat();
    }

    /** Random hills and valleys. The line looks for the valleys, so it winds. Only the rooms on the way need them. */
    private void addWinding(int room) {
        if(wound[room]) return;
        wound[room] = true;
        int left = room % (columns / Sector.WIDTH) * Sector.WIDTH, bottom = room / (columns / Sector.WIDTH) * Sector.HEIGHT;
        for(int y = bottom; y < bottom + Sector.HEIGHT; y++)
            for(int x = left; x < left + Sector.WIDTH; x++) {
                float[] below = hills[y / PATCH], above = hills[y / PATCH + 1];
                float right = x % PATCH / (float) PATCH, up = y % PATCH / (float) PATCH;
                float height = (below[x / PATCH] * (1 - right) + below[x / PATCH + 1] * right) * (1 - up)
                        + (above[x / PATCH] * (1 - right) + above[x / PATCH + 1] * right) * up;
                //mostly near the middle, so the slopes are made steeper
                int cost = Math.round(style.wander * Math.max(0, Math.min(1, height * 2 - 0.5f)));
                winding[y * columns + x] = Math.max(winding[y * columns + x], cost);
            }
    }

    /** Makes some stretches of the player's way cost more, so the line goes round them where there's space, and weaves
     *  about the way. */
    private void leavePath(IntArray path) {
        boolean avoid = false;
        for(int i = 0, left = 0; i < path.size; i++, left--) {
            if(left == 0) {
                avoid = !avoid;
                left = WEAVE_MIN + random.nextInt(WEAVE_MAX - WEAVE_MIN + 1);
            }
            if(!avoid) continue;
            int feet = path.get(i), head = feet + columns;
            winding[feet] = Math.max(winding[feet], style.wander);
            if(head < winding.length) winding[head] = Math.max(winding[head], style.wander);
        }
    }

    /** Makes the signs for one leg, room by room. */
    void plant(RoutePlanner map, RoutePlanner.Leg leg) {
        Array<Trail> rooms = new Array<Trail>();
        IntArray path = leg.path, way = new IntArray();
        leavePath(path);
        for(int from = 0; from < path.size; ) {
            int room = map.getRoom(path.get(from)), to = from;
            addWinding(room);
            int entry = from == 0 ? -1 : map.getDirection(path.get(from - 1), path.get(from));
            while(true) {
                while(to + 1 < path.size && map.getRoom(path.get(to + 1)) == room) to++;
                //a jump that only swings through the next room for a moment isn't worth a sign of its own
                int back = to + 1;
                while(back < path.size && back <= to + SWING && map.getRoom(path.get(back)) != room) back++;
                if(back >= path.size || map.getRoom(path.get(back)) != room
                        || new Trail(room).findLine(map, path.get(from), path.get(back), entry, -1, winding, line).size == 0) break;
                to = back;
            }
            boolean last = to == path.size - 1;
            if(last && leg.kind == RoutePlanner.BOSS) break; //inside the player has other things to look at

            Trail trail = new Trail(room);
            trail.entry = entry;
            trail.exit = last ? -1 : map.getDirection(path.get(to), path.get(to + 1));
            trail.target = last && map.getRoom(leg.goal) == room ? leg.goal : path.get(to);
            trail.fork = Trail.countWays(map, room, entry < 0 ? -1 : (entry + 2) % 4, path.get(from)) > 1;
            trail.places = trail.findLine(map, path.get(from), path.get(to), entry, trail.exit, winding, line);
            if(last) Trail.addAim(map, trail.places, leg);
            trail.first = way.size;
            way.addAll(trail.places);
            rooms.add(trail);
            from = to + 1;
        }
        trails.add(rooms);
        ways.add(way);
        if(style.joined) plantLine(map, rooms, way);
        else plantPieces(map, rooms, way);
        for(int i = 0; i < way.size; i++) line[way.get(i)] = true;
    }

    /** Which places of the line get signs: a stretch, then a gap, and so on. A gap likes to start in the open, where
     *  there's nothing to hold on to. */
    private boolean[] leaveGaps(RoutePlanner map, Array<Trail> rooms, IntArray way) {
        boolean[] shown = new boolean[way.size];
        int gap = 0, run = 0;
        for(int i = 0; i < shown.length; i++) {
            if(gap > 0) {
                gap--;
                continue;
            }
            shown[i] = true;
            run++;
            if(run < style.minRun || (run < style.maxRun && (!map.isInTheOpen(way.get(i)) || random.nextInt(3) > 0))) continue;
            gap = style.minGap + random.nextInt(style.maxGap - style.minGap + 1);
            run = 0;
        }
        show(shown, 0, AT_ENDS);
        show(shown, shown.length - AT_ENDS, shown.length);
        for(Trail trail : rooms) {
            int end = trail.first + trail.places.size;
            if(trail.fork) show(shown, end - BEFORE_CHOICE, end + AFTER_CHOICE);
        }
        return shown;
    }

    private static void show(boolean[] shown, int from, int to) {
        for(int i = Math.max(0, from); i < Math.min(shown.length, to); i++) shown[i] = true;
    }

    // ---- a line, for early worlds ----------------------------------------

    private void plantLine(RoutePlanner map, Array<Trail> rooms, IntArray way) {
        int size = way.size;
        boolean[] shown = leaveGaps(map, rooms, way), old = new boolean[size], covered = new boolean[size];
        for(Trail trail : rooms) {
            int end = trail.first + trail.places.size - 1;
            covered[end] = Trail.isBehindDoor(map, trail.places, trail.exit);
        }
        for(int i = 0; i < size; i++) old[i] = line[way.get(i)];
        //gaps don't run on into those of an older line, or behind a door, so none gets longer than it should be
        for(int i = 0; i < size; i++)
            if(old[i] || covered[i]) show(shown, i - AT_JOINT, i + AT_JOINT + 1);
        for(int i = 0; i < size; i++)
            if(covered[i]) shown[i] = false;
            else if(old[i] && !isJoint(old, i)) shown[i] = signs[way.get(i)];
            else if(i > 0 && i < size - 1 && shown[i - 1] && shown[i + 1]) shown[i] = true;

        for(Trail trail : rooms)
            for(int n = 0; n < trail.places.size; n++) {
                int i = trail.first + n, place = way.get(i);
                if(!shown[i] || (old[i] && !isJoint(old, i))) continue;
                boolean before = i > 0 && shown[i - 1], after = i < size - 1 && shown[i + 1];
                int in = i > 0 ? map.getDirection(way.get(i - 1), place) : -1;
                int out = i < size - 1 ? map.getDirection(place, way.get(i + 1)) : trail.exit;
                if(out < 0) out = in;
                if(in < 0) in = out;
                if(out < 0) continue; //the player starts right at the goal
                boolean flipped = random.nextBoolean(), leaves = random.nextInt(FORK_EVERY) == 0;
                if(!before && after) in = out;
                if(!after) out = in;
                int kind = !after ? Trail.END : !before ? Trail.START : in != out ? Trail.CORNER : leaves ? Trail.FORK : Trail.STRAIGHT;
                trail.line.add(new Trail.Sign(place, kind, in, out, flipped, -1, i));
                signs[place] = true;
            }
    }

    /** Where the line leaves an older one, or comes to it. */
    private static boolean isJoint(boolean[] old, int i) {
        return old[i] && ((i > 0 && !old[i - 1]) || (i < old.length - 1 && !old[i + 1]));
    }

    /** Short side shoots that lead nowhere. They come last, so they stay clear of every line. */
    void addShoots(RoutePlanner map) {
        if(!style.joined) return;
        for(Array<Trail> rooms : trails) {
            int wait = random.nextInt(SHOOT_EVERY);
            for(Trail trail : rooms)
                for(int i = 0; i < trail.line.size; i++) {
                    Trail.Sign sign = trail.line.get(i);
                    if(--wait > 0 || (sign.kind != Trail.STRAIGHT && sign.kind != Trail.FORK)) continue;
                    int side = random.nextBoolean() ? 1 : 3;
                    if(addShoot(map, trail, sign, (sign.out + side) % 4) || addShoot(map, trail, sign, (sign.out + side + 2) % 4))
                        wait = SHOOT_EVERY + random.nextInt(SHOOT_EVERY);
                }
        }
    }

    private boolean addShoot(RoutePlanner map, Trail trail, Trail.Sign from, int side) {
        IntArray places = new IntArray(), directions = new IntArray();
        int length = SHOOT_MIN + random.nextInt(SHOOT_MAX - SHOOT_MIN + 1), here = from.place, direction = side;
        while(places.size < length) {
            int best = -1, bestCost = Integer.MAX_VALUE;
            for(int turn = places.size == 0 ? 0 : -1; turn <= (places.size == 0 ? 0 : 1); turn++) {
                int to = (direction + turn + 4) % 4, place = map.next(here, to);
                if(!isFree(map, trail.room, place, here) || places.contains(place)) continue;
                int cost = Trail.getCost(map, place) + random.nextInt(6);
                if(cost >= bestCost) continue;
                bestCost = cost;
                best = to;
            }
            if(best < 0) break;
            direction = best;
            here = map.next(here, best);
            places.add(here);
            directions.add(best);
        }
        if(places.size < SHOOT_MIN) return false;
        trail.shoots.add(new Trail.Sign(from.place, Trail.CORNER, from.in, side, false, -1, from.step));
        for(int i = 0; i < places.size; i++) {
            boolean last = i == places.size - 1;
            int in = directions.get(i), out = last ? in : directions.get(i + 1);
            int kind = last ? Trail.END : in != out ? Trail.CORNER : Trail.STRAIGHT;
            trail.shoots.add(new Trail.Sign(places.get(i), kind, in, out, random.nextBoolean(), -1, from.step + i + 1));
            signs[places.get(i)] = true;
        }
        return true;
    }

    private boolean isFree(RoutePlanner map, int room, int place, int from) {
        if(place < 0 || map.getRoom(place) != room || map.getTile(place) != ' ' || line[place] || signs[place]) return false;
        for(int direction = 0; direction < 4; direction++) {
            int next = map.next(place, direction);
            if(next >= 0 && next != from && signs[next]) return false;
        }
        return true;
    }

    // ---- pieces along the surfaces, for mid and late worlds --------------

    private void plantPieces(RoutePlanner map, Array<Trail> rooms, IntArray way) {
        boolean[] shown = leaveGaps(map, rooms, way), taken = signs.clone();
        for(Trail trail : rooms) {
            if(trail.places.size == 0) continue;
            boolean[] here = Arrays.copyOfRange(shown, trail.first, trail.first + trail.places.size);
            //an older leg has shown its way through here
            if(trail.fork || !hasSign(map, trail.room, taken)) trail.addPieces(map, here, signs, random);
            for(Trail.Sign sign : trail.line) signs[sign.place] = true;
            for(Trail.Sign sign : trail.flowers) signs[sign.place] = true;
        }
    }

    private static boolean hasSign(RoutePlanner map, int room, boolean[] signs) {
        int left = room % (map.columns / Sector.WIDTH) * Sector.WIDTH, bottom = room / (map.columns / Sector.WIDTH) * Sector.HEIGHT;
        for(int y = bottom; y < bottom + Sector.HEIGHT; y++)
            for(int x = left; x < left + Sector.WIDTH; x++)
                if(signs[y * map.columns + x]) return true;
        return false;
    }
}
