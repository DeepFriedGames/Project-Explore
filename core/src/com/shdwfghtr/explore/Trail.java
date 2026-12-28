package com.shdwfghtr.explore;

import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.IntArray;

import java.util.Arrays;
import java.util.Random;

/** The signs in one room, for one leg of the route: a line that grows from where the player comes in to where they go
 *  on, or cracks and flowers beside the last part of the way. */
class Trail {
    static final int STRAIGHT = 0, CORNER = 1, FORK = 2, END = 3, FLOWER = 4, KINDS = 5;
    private static final int TURN = 4, IN_THE_OPEN = 3, HIDDEN = 6;
    private static final int FORK_EVERY = 4; //on average, a piece of the line in this many has a side shoot
    private static final int SWING = 10;
    //mid worlds, all in tiles: how much of the way has signs, how far those may be from it, and how close together
    private static final int MID_LENGTH = 16, CRACK_REACH = 2, FLOWER_REACH = 6, FAR = 14;
    private static final int MAX_FLOWERS = 5, CRACK_DISTANCE = 3, FLOWER_SPACE = 2;
    private static final float TAIL_LIGHT = 0.7f;

    /** One piece, on one tile. It points from where the line comes from (in) to where it goes (out). */
    static class Sign {
        final int place, kind, in, out;
        final int surface; //the side where it lies against something solid, or -1 if it needs nothing to hold on to
        final boolean flipped;
        float light = 1;

        private Sign(int place, int kind, int in, int out, boolean flipped, int surface) {
            this.place = place;
            this.kind = kind;
            this.in = in;
            this.out = out;
            this.flipped = flipped;
            this.surface = surface;
        }
    }

    final int room;
    final Array<Sign> line = new Array<Sign>(), flowers = new Array<Sign>();
    boolean fork; //whether the player has a choice here

    private Trail(int room) {
        this.room = room;
    }

    /** Divides one leg into rooms, and makes the signs for each. */
    static Array<Trail> plant(RoutePlanner map, RoutePlanner.Leg leg, SignStyle style, Random random) {
        Array<Trail> trails = new Array<Trail>();
        IntArray path = leg.path;
        for(int from = 0; from < path.size; ) {
            int room = map.getRoom(path.get(from)), to = from;
            int entry = from == 0 ? -1 : getDirection(map, path.get(from - 1), path.get(from));
            while(true) {
                while(to + 1 < path.size && map.getRoom(path.get(to + 1)) == room) to++;
                //a jump that only swings through the next room for a moment isn't worth a sign of its own
                int back = to + 1;
                while(back < path.size && back <= to + SWING && map.getRoom(path.get(back)) != room) back++;
                if(back >= path.size || map.getRoom(path.get(back)) != room
                        || new Trail(room).findLine(map, path.get(from), path.get(back), entry, -1).size == 0) break;
                to = back;
            }
            boolean last = to == path.size - 1;
            if(last && leg.kind == RoutePlanner.BOSS) break; //inside the player has other things to look at

            Trail trail = new Trail(room);
            int exit = last ? -1 : getDirection(map, path.get(to), path.get(to + 1));
            trail.fork = countWays(map, room, entry < 0 ? -1 : (entry + 2) % 4, path.get(from)) > 1;
            if(style.everywhere || trail.fork) {
                IntArray places = trail.findLine(map, path.get(from), path.get(to), entry, exit);
                if(last) addAim(map, places, leg);
                else trimBeforeDoor(map, places, exit);
                if(style.everywhere) trail.addLine(map, places, entry, exit, random);
                else {
                    trail.addCracks(map, places, exit, CRACK_REACH, random);
                    trail.addFlowers(map, places, FLOWER_REACH);
                    //a room that is nearly empty has something further off
                    if(trail.line.size + trail.flowers.size == 0) trail.addCracks(map, places, exit, FAR, random);
                    if(trail.line.size + trail.flowers.size == 0) trail.addFlowers(map, places, FAR);
                }
            }
            trails.add(trail);
            from = to + 1;
        }
        return trails;
    }

    static int getDirection(RoutePlanner map, int from, int to) {
        for(int direction = 0; direction < 4; direction++)
            if(map.next(from, direction) == to) return direction;
        return -1;
    }

    /** How many sides of a room the player could leave by, from this place in it, without the one they came from. */
    static int countWays(RoutePlanner map, int room, int cameFrom, int start) {
        boolean[] ways = new boolean[4];
        IntArray todo = new IntArray();
        boolean[] seen = new boolean[map.columns * map.rows];
        todo.add(start);
        seen[start] = true;
        while(todo.size > 0) {
            int here = todo.pop();
            for(int direction = 0; direction < 4; direction++) {
                int to = map.next(here, direction);
                if(!map.hasSpace(to) || seen[to]) continue;
                seen[to] = true;
                if(map.getRoom(to) != room) ways[direction] = true;
                else todo.add(to);
            }
        }
        int count = 0;
        for(int direction = 0; direction < 4; direction++)
            if(ways[direction] && direction != cameFrom) count++;
        return count;
    }

    /** A smoother way through the room than the player's jumps, along the walls where it can, with few turns. It stays
     *  where the player fits, so it never goes through a gap they can't. It goes on in the direction in which the line
     *  in the last room ended (entry, or -1), and if it can, it doesn't turn right round. */
    private IntArray findLine(RoutePlanner map, int from, int to, int entry, int exit) {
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
                int newCost = total + 2 + (direction == state % 4 ? 0 : TURN) + getCost(map, next);
                if(newCost >= cost[newState]) continue;
                cost[newState] = newCost;
                before[newState] = state;
                todo.add(newCost, newState);
            }
        }
        if(best < 0 && entry >= 0) return findLine(map, from, to, -1, exit);
        if(best < 0 && exit >= 0) return findLine(map, from, to, -1, -1);
        IntArray places = new IntArray();
        for(int state = best; state >= 0; state = before[state])
            places.add((bottom + state / 4 / Sector.WIDTH) * map.columns + left + state / 4 % Sector.WIDTH);
        places.reverse();
        return places;
    }

    private static int getCost(RoutePlanner map, int i) {
        char c = map.getTile(i);
        if(map.isFragile(i) || c == '%' || c == '^') return HIDDEN; //these tiles are drawn on top of it
        boolean above = map.next(i, RoutePlanner.UP) >= 0 && map.isSolid(map.next(i, RoutePlanner.UP));
        for(int side = RoutePlanner.RIGHT; side <= RoutePlanner.LEFT; side += 2)
            above |= map.next(i, side) < 0 || map.isSolid(map.next(i, side));
        if(above) return 0;
        return map.isGround(i) ? 1 : IN_THE_OPEN;
    }

    /** The last bit, up to the item or the switch itself. */
    private static void addAim(RoutePlanner map, IntArray places, RoutePlanner.Leg leg) {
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

    /** The tip would be hidden behind a door, so it stops right in front of it. */
    private static void trimBeforeDoor(RoutePlanner map, IntArray places, int exit) {
        int size = places.size;
        if(size < 3 || exit == RoutePlanner.UP || exit == RoutePlanner.DOWN) return;
        int edge = places.peek();
        if(getDirection(map, places.get(size - 2), edge) != exit || getDirection(map, places.get(size - 3), places.get(size - 2)) != exit) return;
        //the letter is at the bottom of the three tiles, on the left side of the door
        int door = exit == RoutePlanner.RIGHT ? edge : map.next(edge, RoutePlanner.LEFT);
        for(int i = 0; i < 3 && door >= 0; i++, door -= map.columns)
            if(map.getTile(door) == 'D') {
                places.pop();
                return;
            }
    }

    private void addLine(RoutePlanner map, IntArray places, int entry, int exit, Random random) {
        for(int i = 0; i < places.size; i++) {
            boolean last = i == places.size - 1;
            int out = !last ? getDirection(map, places.get(i), places.get(i + 1)) : exit;
            int in = i > 0 ? getDirection(map, places.get(i - 1), places.get(i)) : entry >= 0 ? entry : out;
            if(out < 0) out = in;
            if(out < 0) return; //the player starts right at the goal
            boolean flipped = random.nextBoolean();
            boolean fork = random.nextInt(FORK_EVERY) == 0;
            int kind = in != out ? CORNER : last ? END : fork ? FORK : STRAIGHT;
            line.add(new Sign(places.get(i), kind, in, out, flipped, -1));
        }
    }

    /** Cracks don't hang in the air: they run along the floors, walls and undersides of ledges beside the last part of
     *  the way through the room. Where there are none, there's a break in them. */
    private void addCracks(RoutePlanner map, IntArray places, int exit, int reach, Random random) {
        int[] far = getDistances(map, places.peek());
        IntArray used = new IntArray();
        Array<Sign> run = new Array<Sign>();
        int side = -1;
        //backwards, so where the way comes past the same surface twice, the later time counts
        for(int i = places.size - 1; i >= Math.max(0, places.size - MID_LENGTH); i--) {
            int here = places.get(i);
            int out = i < places.size - 1 ? getDirection(map, here, places.get(i + 1)) : exit >= 0 ? exit
                    : i > 0 ? getDirection(map, places.get(i - 1), here) : -1;
            if(out < 0) continue;
            int right = (out + 3) % 4, left = (out + 1) % 4; //the two sides of the way
            int onRight = findSurface(map, here, right, reach), onLeft = findSurface(map, here, left, reach);
            boolean useRight; //stay on the same side, or else take the floor, or else the nearer one
            if(onRight < 0 || onLeft < 0) useRight = onLeft < 0;
            else if(side == right || side == left) useRight = side == right;
            else if(right == RoutePlanner.DOWN || left == RoutePlanner.DOWN) useRight = right == RoutePlanner.DOWN;
            else useRight = getDistance(map, here, onRight) <= getDistance(map, here, onLeft);
            int place = useRight ? onRight : onLeft;
            side = useRight ? right : left;
            if(place < 0 || used.contains(place)) {
                endRun(map, run, far);
                side = -1;
                continue;
            }
            if(run.size > 0 && (run.peek().out != out || run.peek().surface != side || map.next(place, out) != run.peek().place)) endRun(map, run, far);
            used.add(place);
            int kind = run.size == 0 ? END : random.nextInt(FORK_EVERY) == 0 ? FORK : STRAIGHT;
            run.add(new Sign(place, kind, out, out, side != (out + 3) % 4, side));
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
    private void addFlowers(RoutePlanner map, IntArray places, int reach) {
        IntArray ledges = new IntArray();
        int end = places.peek(), endX = end % map.columns;
        int left = room % (map.columns / Sector.WIDTH) * Sector.WIDTH, bottom = room / (map.columns / Sector.WIDTH) * Sector.HEIGHT;
        for(int y = bottom; y < bottom + Sector.HEIGHT; y++)
            for(int x = left + 1; x < left + Sector.WIDTH - 1; x++) {
                int i = y * map.columns + x, below = i - map.columns;
                if(Math.abs(x - endX) < 2 || map.getTile(i) != ' ' || !map.hasSpace(i) || !map.isGround(i)
                        || map.isFragile(below) || map.getTile(below) == '=') continue;
                ledges.add(i);
            }
        for(int i = places.size - 1; i >= Math.max(0, places.size - MID_LENGTH) && flowers.size < MAX_FLOWERS; i--) {
            int here = places.get(i), best = -1;
            if(isNear(map, line, here, CRACK_DISTANCE)) continue;
            for(int n = 0; n < ledges.size; n++) {
                int distance = getDistance(map, here, ledges.get(n));
                if(distance <= reach && (best < 0 || distance < getDistance(map, here, best))) best = ledges.get(n);
            }
            if(best < 0 || isNear(map, flowers, best, FLOWER_SPACE)) continue;
            int lean = best % map.columns < endX ? RoutePlanner.RIGHT : RoutePlanner.LEFT;
            flowers.add(new Sign(best, FLOWER, lean, lean, false, RoutePlanner.DOWN));
        }
    }

    private static boolean isNear(RoutePlanner map, Array<Sign> signs, int place, int distance) {
        for(int i = 0; i < signs.size; i++)
            if(getDistance(map, signs.get(i).place, place) <= distance) return true;
        return false;
    }
}
