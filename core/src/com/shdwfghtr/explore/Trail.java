package com.shdwfghtr.explore;

import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.IntArray;

import java.util.Arrays;
import java.util.Random;

/** The signs in one room, for one leg of the route: a line that grows from where the player comes in to where they go
 *  on, and sometimes flowers that lean the same way. */
class Trail {
    static final int STRAIGHT = 0, CORNER = 1, FORK = 2, END = 3, FLOWER = 4, KINDS = 5;
    private static final int TURN = 4, IN_THE_OPEN = 3, HIDDEN = 6;
    private static final int FORK_EVERY = 4; //on average, a piece of the line in this many has a side shoot
    private static final int MID_LENGTH = 10, SWING = 10, MAX_FLOWERS = 4, FLOWER_DISTANCE = 5;

    /** One piece, on one tile. It points from where the line comes from (in) to where it goes (out). */
    static class Sign {
        final int place, kind, in, out;
        final boolean flipped;

        private Sign(int place, int kind, int in, int out, boolean flipped) {
            this.place = place;
            this.kind = kind;
            this.in = in;
            this.out = out;
            this.flipped = flipped;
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
                trail.addLine(map, places, entry, exit, random);
                if(!style.everywhere && trail.line.size > MID_LENGTH) trail.line.removeRange(0, trail.line.size - MID_LENGTH - 1);
                if(style.flowers) trail.addFlowers(map, places.peek(), random);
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
            int state = getNumber(map, from, left, bottom) * 4 + direction;
            cost[state] = 0;
            before[state] = -1;
            todo.add(0, state);
        }
        int end = getNumber(map, to, left, bottom), best = -1, bestCost = Integer.MAX_VALUE;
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
                int newState = getNumber(map, next, left, bottom) * 4 + direction;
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

    private static int getNumber(RoutePlanner map, int place, int left, int bottom) {
        return (place / map.columns - bottom) * Sector.WIDTH + place % map.columns - left;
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
            line.add(new Sign(places.get(i), kind, in, out, flipped));
        }
    }

    /** On the ground near the line, leaning to the side where it leaves the room. */
    private void addFlowers(RoutePlanner map, int end, Random random) {
        IntArray places = new IntArray();
        int endX = end % map.columns;
        for(int i = room / (map.columns / Sector.WIDTH) * Sector.HEIGHT * map.columns; i < map.columns * map.rows; i++) {
            if(i / map.columns / Sector.HEIGHT != room / (map.columns / Sector.WIDTH)) break;
            int x = i % map.columns % Sector.WIDTH;
            if(map.getRoom(i) != room || x < 2 || x > Sector.WIDTH - 3 || Math.abs(i % map.columns - endX) < 2) continue;
            int below = i - map.columns;
            if(map.getTile(i) != ' ' || !map.hasSpace(i) || !map.isGround(i) || map.isFragile(below) || map.getTile(below) == '=') continue;
            for(Sign sign : line)
                if(Math.abs(sign.place % map.columns - i % map.columns) + Math.abs(sign.place / map.columns - i / map.columns) <= FLOWER_DISTANCE) {
                    places.add(i);
                    break;
                }
        }
        while(places.size > 0 && flowers.size < MAX_FLOWERS) {
            int place = places.removeIndex(random.nextInt(places.size));
            boolean free = true;
            for(Sign other : flowers) free &= Math.abs(other.place - place) > 1;
            int lean = place % map.columns < endX ? RoutePlanner.RIGHT : RoutePlanner.LEFT;
            if(free) flowers.add(new Sign(place, FLOWER, lean, lean, false));
        }
    }
}
