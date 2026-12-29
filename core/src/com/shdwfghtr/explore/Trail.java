package com.shdwfghtr.explore;

import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.IntArray;

import java.util.Arrays;
import java.util.Random;

/** The signs in one room, for one leg of the route: a line that winds from where the player comes in to where they go
 *  on, or cracks and flowers beside it. */
class Trail {
    static final int STRAIGHT = 0, CORNER = 1, FORK = 2, END = 3, FLOWER = 4, START = 5, KINDS = 6;
    private static final int TURN = 2, IN_THE_OPEN = 5, HIDDEN = 40;
    private static final int FORK_EVERY = 4; //on average, a crack in this many has more splinters
    //cracks and flowers, all in tiles: how far they may be from the line, and how close together. In a room with a
    //choice that would have none, the last part of the line has them, from further off if need be
    private static final int CRACK_REACH = 3, FLOWER_REACH = 6, FAR = 14, LAST_PART = 16;
    private static final int MAX_FLOWERS = 5, CRACK_DISTANCE = 3, FLOWER_SPACE = 2;
    private static final int CHANGE_SIDE = 5; //cracks go over to the other side of the way after about this many
    private static final float TAIL_LIGHT = 0.7f;

    /** One piece, on one tile. It points from where the line comes from (in) to where it goes (out). */
    static class Sign {
        final int place, kind, in, out;
        final int surface; //the side where it lies against something solid, or -1 if it needs nothing to hold on to
        final boolean flipped;
        final int step; //how far along the leg it is, for the light that runs along the signs
        float light = 1;

        Sign(int place, int kind, int in, int out, boolean flipped, int surface, int step) {
            this.place = place;
            this.kind = kind;
            this.in = in;
            this.out = out;
            this.flipped = flipped;
            this.surface = surface;
            this.step = step;
        }
    }

    final int room;
    final Array<Sign> line = new Array<Sign>(), flowers = new Array<Sign>(), shoots = new Array<Sign>();
    boolean fork; //whether the player has a choice here
    IntArray places; //the line through the room, with its gaps
    int first; //how many places of the leg come before these
    int target; //where the player has to get to in this room: the way out, or the goal itself
    int entry, exit; //the directions in which the line comes in and goes on, or -1

    Trail(int room) {
        this.room = room;
    }

    /** How many sides of a room the player could leave by, from this place in it, without the one they came from. */
    static int countWays(RoutePlanner map, int room, int cameFrom, int start) {
        boolean[] ways = new boolean[4];
        IntArray todo = new IntArray();
        boolean[] seen = new boolean[Sector.WIDTH * Sector.HEIGHT];
        todo.add(start);
        seen[getNumber(map, start)] = true;
        while(todo.size > 0) {
            int here = todo.pop();
            for(int direction = 0; direction < 4; direction++) {
                int to = map.next(here, direction);
                if(!map.hasSpace(to)) continue;
                if(map.getRoom(to) != room) ways[direction] = true;
                else if(!seen[getNumber(map, to)]) {
                    seen[getNumber(map, to)] = true;
                    todo.add(to);
                }
            }
        }
        int count = 0;
        for(int direction = 0; direction < 4; direction++)
            if(ways[direction] && direction != cameFrom) count++;
        return count;
    }

    /** A smoother way through the room than the player's jumps, along the walls where it can, with few turns. It stays
     *  where the player fits, so it never goes through a gap they can't. It goes on in the direction in which the line
     *  in the last room ended (entry, or -1), and if it can, it doesn't turn right round. It winds, because it avoids the
     *  tiles that cost extra, and it joins the line of an older leg where there is one. */
    IntArray findLine(RoutePlanner map, int from, int to, int entry, int exit, int[] winding, boolean[] older) {
        int size = Sector.WIDTH * Sector.HEIGHT, states = size * 4;
        int left = room % (map.columns / Sector.WIDTH) * Sector.WIDTH, bottom = room / (map.columns / Sector.WIDTH) * Sector.HEIGHT;
        int[] cost = new int[states], before = new int[states];
        Arrays.fill(cost, Integer.MAX_VALUE);
        RoutePlanner.Heap todo = new RoutePlanner.Heap();
        for(int direction = 0; direction < 4; direction++) {
            if(entry >= 0 && direction != entry) continue;
            int state = getNumber(map, from) * 4 + direction;
            cost[state] = 0;
            before[state] = -1;
            todo.add(0, state);
        }
        int end = getNumber(map, to), best = -1, bestCost = Integer.MAX_VALUE;
        while(todo.size > 0) {
            long top = todo.poll();
            int state = (int) top, total = (int) (top >>> 32);
            if(total > cost[state]) continue;
            if(total >= bestCost) break;
            int number = state / 4, here = (bottom + number / Sector.WIDTH) * map.columns + left + number % Sector.WIDTH;
            if(number == end && (exit < 0 || Math.abs(exit - state % 4) != 2)) {
                int all = total + (exit < 0 || exit == state % 4 ? 0 : 2 * TURN);
                if(all < bestCost) {
                    bestCost = all;
                    best = state;
                }
            }
            for(int direction = 0; direction < 4; direction++) {
                int next = map.next(here, direction);
                if(next < 0 || map.getRoom(next) != room || Math.abs(direction - state % 4) == 2) continue;
                if(!map.isPassable(next) || (!map.hasSpace(next) && !map.hasSpace(next - map.columns))) continue;
                int newState = getNumber(map, next) * 4 + direction;
                int newCost = total + 2 + (direction == state % 4 ? 0 : TURN) + (older[next] ? 0 : getCost(map, next) + winding[next]);
                if(newCost >= cost[newState]) continue;
                cost[newState] = newCost;
                before[newState] = state;
                todo.add(newCost, newState);
            }
        }
        if(best < 0 && entry >= 0) return findLine(map, from, to, -1, exit, winding, older);
        if(best < 0 && exit >= 0) return findLine(map, from, to, -1, -1, winding, older);
        IntArray places = new IntArray();
        for(int state = best; state >= 0; state = before[state])
            places.add((bottom + state / 4 / Sector.WIDTH) * map.columns + left + state / 4 % Sector.WIDTH);
        places.reverse();
        return places;
    }

    static int getCost(RoutePlanner map, int i) {
        char c = map.getTile(i);
        if(map.isFragile(i) || c == '%' || c == '^') return HIDDEN; //these tiles are drawn on top of it
        boolean above = map.next(i, RoutePlanner.UP) >= 0 && map.isSolid(map.next(i, RoutePlanner.UP));
        for(int side = RoutePlanner.RIGHT; side <= RoutePlanner.LEFT; side += 2)
            above |= map.next(i, side) < 0 || map.isSolid(map.next(i, side));
        if(above) return 0;
        return map.isGround(i) ? 1 : IN_THE_OPEN;
    }

    /** The last bit, up to the item or the switch itself. */
    static void addAim(RoutePlanner map, IntArray places, RoutePlanner.Leg leg) {
        int from = places.peek(), goal = leg.goal;
        if(from % map.columns != goal % map.columns && from / map.columns != goal / map.columns) {
            int up = map.next(from, RoutePlanner.UP); //the switch is as high as the player's head
            if(up < 0 || up / map.columns != goal / map.columns || !map.isPassable(up)) return;
            if(places.size > 1 && places.get(places.size - 2) == up) places.pop();
            else places.add(up);
            from = up;
        }
        int direction = from % map.columns == goal % map.columns ? (goal > from ? RoutePlanner.UP : RoutePlanner.DOWN)
                : goal > from ? RoutePlanner.RIGHT : RoutePlanner.LEFT;
        //if the line came past the goal's side on the way here, it mustn't end by leading away from it
        while(from != goal && places.size > 1 && places.get(places.size - 2) == map.next(from, direction)) {
            places.pop();
            from = places.peek();
        }
        while(from != goal) {
            from = map.next(from, direction);
            if(from < 0 || (from == goal && leg.kind == RoutePlanner.SWITCH) || places.contains(from) || map.getRoom(from) != map.getRoom(places.peek())
                    || map.isSolid(from)) return;
            places.add(from);
        }
    }

    /** Whether the last tile is behind a door. A sign there would be hidden, and its tip would stick out on the other
     *  side. */
    static boolean isBehindDoor(RoutePlanner map, IntArray places, int exit) {
        int size = places.size;
        if(size < 3 || (exit != RoutePlanner.RIGHT && exit != RoutePlanner.LEFT)) return false;
        int edge = places.peek();
        if(map.getDirection(places.get(size - 2), edge) != exit) return false;
        //the letter is at the bottom of the three tiles, on the left side of the door
        int door = exit == RoutePlanner.RIGHT ? edge : map.next(edge, RoutePlanner.LEFT);
        for(int i = 0; i < 3 && door >= 0; i++, door -= map.columns)
            if(map.getTile(door) == Letter.DOOR) return true;
        return false;
    }

    /** Cracks and flowers for the places that are shown. A room with a choice always gets some, if there's a surface.
     *  @param signs the tiles that have a sign already */
    void addPieces(RoutePlanner map, boolean[] shown, boolean[] signs, Random random) {
        addCracks(map, shown, CRACK_REACH, signs, random);
        addFlowers(map, shown, FLOWER_REACH, signs);
        if(!fork) return;
        boolean[] lastPart = new boolean[shown.length];
        Arrays.fill(lastPart, Math.max(0, shown.length - LAST_PART), shown.length, true);
        for(int reach = CRACK_REACH; reach <= FAR && line.size + flowers.size == 0; reach += FAR - CRACK_REACH) {
            addCracks(map, lastPart, reach, signs, random);
            if(line.size == 0) addFlowers(map, lastPart, Math.max(reach, FLOWER_REACH), signs);
        }
    }

    /** Cracks don't hang in the air: they run along the floors, walls and undersides of ledges beside the line. They
     *  weave from one side of it to the other. Where there's no surface, there's a break in them. */
    private void addCracks(RoutePlanner map, boolean[] shown, int reach, boolean[] signs, Random random) {
        int[] far = getDistances(map, target);
        IntArray used = new IntArray();
        Array<Sign> run = new Array<Sign>();
        int side = -1;
        //backwards, so where the line comes past the same surface twice, the later time counts
        for(int i = places.size - 1; i >= 0; i--) {
            int here = places.get(i);
            int out = i < places.size - 1 ? map.getDirection(here, places.get(i + 1)) : exit >= 0 ? exit
                    : i > 0 ? map.getDirection(places.get(i - 1), here) : -1;
            int right = (out + 3) % 4, left = (out + 1) % 4; //the two sides of the line
            int onRight = -1, onLeft = -1;
            if(out >= 0 && shown[i]) {
                onRight = findSurface(map, here, right, reach);
                onLeft = findSurface(map, here, left, reach);
            }
            boolean useRight = onLeft < 0;
            if(onRight >= 0 && onLeft >= 0) {
                if(side != right && side != left) useRight = random.nextBoolean();
                else useRight = (side == right) != (run.size >= 2 && random.nextInt(CHANGE_SIDE) == 0);
            }
            int place = useRight ? onRight : onLeft;
            side = useRight ? right : left;
            if(place < 0 || used.contains(place) || signs[place]) {
                endRun(map, run, far);
                side = -1;
                continue;
            }
            if(run.size > 0 && (run.peek().out != out || run.peek().surface != side || map.next(place, out) != run.peek().place)) endRun(map, run, far);
            used.add(place);
            int kind = run.size == 0 ? END : random.nextInt(FORK_EVERY) == 0 ? FORK : STRAIGHT;
            run.add(new Sign(place, kind, out, out, side != (out + 3) % 4, side, first + i));
        }
        endRun(map, run, far);
        line.reverse();
    }

    /** One piece alone doesn't look like a crack, and points nowhere. And where the way makes a small detour, a crack
     *  could lead away from where the player has to go. */
    private void endRun(RoutePlanner map, Array<Sign> run, int[] far) {
        boolean good = run.size > 1 && far[getNumber(map, run.first().place)] < far[getNumber(map, run.peek().place)];
        for(int i = 0; i < run.size && good; i++) {
            run.get(i).light = 1 - (1 - TAIL_LIGHT) * i / (run.size - 1); //brightest where it leads on
            line.add(run.get(i));
        }
        run.clear();
    }

    /** How far it is to walk to this place, from everywhere in the room that the player's feet or head can be. */
    private int[] getDistances(RoutePlanner map, int to) {
        int[] far = new int[Sector.WIDTH * Sector.HEIGHT];
        Arrays.fill(far, Integer.MAX_VALUE);
        IntArray todo = new IntArray();
        todo.add(to);
        far[getNumber(map, to)] = 0;
        for(int i = 0; i < todo.size; i++)
            for(int direction = 0; direction < 4; direction++) {
                int next = map.next(todo.get(i), direction);
                if(next < 0 || map.getRoom(next) != room || far[getNumber(map, next)] < Integer.MAX_VALUE
                        || (!map.hasSpace(next) && !map.hasSpace(next - map.columns))) continue;
                far[getNumber(map, next)] = far[getNumber(map, todo.get(i))] + 1;
                todo.add(next);
            }
        return far;
    }

    private static int getNumber(RoutePlanner map, int place) {
        return place / map.columns % Sector.HEIGHT * Sector.WIDTH + place % map.columns % Sector.WIDTH;
    }

    /** The first tile this way that lies against something solid, or -1. */
    private int findSurface(RoutePlanner map, int from, int side, int reach) {
        for(int n = 0; n <= reach; n++) {
            int next = map.next(from, side);
            if(map.getRoom(from) != room || map.isSolid(from)) return -1;
            if(next < 0) return -1;
            if(map.isSolid(next)) return map.isFragile(next) || "%^D=".indexOf(map.getTile(from)) >= 0 ? -1 : from;
            from = next;
        }
        return -1;
    }

    private static int getDistance(RoutePlanner map, int a, int b) {
        return Math.abs(a % map.columns - b % map.columns) + Math.abs(a / map.columns - b / map.columns);
    }

    /** They stand on the ledges nearest to the way where it crosses open space, and lean to the side where it leaves the
     *  room. */
    private void addFlowers(RoutePlanner map, boolean[] shown, int reach, boolean[] signs) {
        IntArray ledges = new IntArray();
        int endX = target % map.columns;
        int left = room % (map.columns / Sector.WIDTH) * Sector.WIDTH, bottom = room / (map.columns / Sector.WIDTH) * Sector.HEIGHT;
        for(int y = bottom; y < bottom + Sector.HEIGHT; y++)
            for(int x = left + 1; x < left + Sector.WIDTH - 1; x++) {
                int i = y * map.columns + x, below = i - map.columns;
                if(Math.abs(x - endX) < 2 || map.getTile(i) != ' ' || signs[i] || !map.hasSpace(i) || !map.isGround(i)
                        || map.isFragile(below) || map.getTile(below) == Letter.SHUT) continue;
                ledges.add(i);
            }
        for(int i = places.size - 1; i >= 0 && flowers.size < MAX_FLOWERS; i--) {
            if(!shown[i]) continue;
            int here = places.get(i), best = -1;
            if(isNear(map, line, here, CRACK_DISTANCE)) continue;
            for(int n = 0; n < ledges.size; n++) {
                int distance = getDistance(map, here, ledges.get(n));
                if(distance <= reach && (best < 0 || distance < getDistance(map, here, best))) best = ledges.get(n);
            }
            if(best < 0 || isNear(map, flowers, best, FLOWER_SPACE)) continue;
            int lean = best % map.columns < endX ? RoutePlanner.RIGHT : RoutePlanner.LEFT;
            flowers.add(new Sign(best, FLOWER, lean, lean, false, RoutePlanner.DOWN, first + i));
        }
    }

    private static boolean isNear(RoutePlanner map, Array<Sign> signs, int place, int distance) {
        for(int i = 0; i < signs.size; i++)
            if(getDistance(map, signs.get(i).place, place) <= distance) return true;
        return false;
    }
}
