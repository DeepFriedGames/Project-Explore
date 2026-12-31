package com.shdwfghtr.explore;

import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.IntArray;

import java.util.Arrays;
import java.util.Random;

/** Finds the quickest way over a finished planet, for the signs that lead the player. It only reads a copy of the
 *  tiles, and draws no random numbers. Jumps are counted in whole tiles, so it's a good guess and no proof that
 *  somebody can climb there. Where nobody could, it still finds the way through, but only if there's no better one.
 *  Places are counted along the rows of the whole planet, and a player is where their feet are. */
class RoutePlanner {
    static final int ITEM = 0, SWITCH = 1, BOSS = 2, NOWHERE = 3; //the last is a false goal, on late worlds
    static final int RIGHT = 0, UP = 1, LEFT = 2, DOWN = 3;
    //what a step costs, in about a twentieth of a second each
    private static final int ACROSS = 3, RISE = 3, FALL = 2, BLOCK = 8, SPIKES = 30, CRAWL = 6, ROOM = 12;
    static final int TOO_FAR = 10000; //for each tile that's higher or further than the player can jump
    private static final int LOCKED = 10000000; //for a locked door, which is more than any way around it
    private static final int SHOT = 3; //tiles a shot surely flies, without upgrades

    //asking Tile about each of the 80,000 tiles of a planet takes too long
    private static final boolean[] SOLID = new boolean[Legend.SIZE], FRAGILE = new boolean[Legend.SIZE];
    static {
        for(char c = 0; c < SOLID.length; c++) {
            SOLID[c] = Tile.isSolid(c);
            FRAGILE[c] = Tile.isBreakable(c) || Tile.isDisruptable(c);
        }
    }

    /** A door that opens when its switch is shot. */
    static class Lock {
        final int[] door; //its tiles
        final int target;
        boolean open;
        private boolean busy;

        Lock(int[] door, int target) {
            this.door = door;
            this.target = target;
        }
    }

    /** The way to one goal. The next leg starts where this one ends. */
    static class Leg {
        final int kind, goal; //the tile of the item, switch or boss, or any other for a false goal
        final Lock lock; //what the switch opens
        final IntArray path;
        final int jumpsTooFar;

        private Leg(int kind, int goal, Lock lock, IntArray path, int jumpsTooFar) {
            this.kind = kind;
            this.goal = goal;
            this.lock = lock;
            this.path = path;
            this.jumpsTooFar = jumpsTooFar;
        }
    }

    final char[][] tiles; //from the bottom row up
    final int columns, rows;
    private final Array<Lock> locks;
    private final int[] numbers; //every place with enough space for the player has one, the others have -1
    private final int[] places; //and back
    private final int[] neighbours, costs; //of each number: the four numbers around it, or -1, and the price of being there
    private final boolean[] solid, fragile, ground, wall; //ground and wall are for each number
    private final boolean canCrawl;
    private int jump = 4, drift = 3; //in tiles: up, and sideways without going up or down
    private boolean canWallJump;

    /** @param canCrawl whether the player fits through a gap of one tile */
    RoutePlanner(char[][] tiles, Array<Lock> locks, boolean canCrawl) {
        this.tiles = tiles;
        this.locks = locks;
        this.canCrawl = canCrawl;
        rows = tiles.length;
        columns = tiles[0].length;
        numbers = new int[rows * columns];
        Arrays.fill(numbers, -1);
        solid = new boolean[numbers.length];
        fragile = new boolean[numbers.length];
        for(int i = 0; i < solid.length; i++) {
            char c = getTile(i);
            if(c >= SOLID.length) continue;
            solid[i] = SOLID[c];
            fragile[i] = FRAGILE[c];
        }
        IntArray found = new IntArray();
        for(int i = 0; i < numbers.length; i++)
            if(isPassable(i) && (canCrawl || isPassable(i + columns))) {
                numbers[i] = found.size;
                found.add(i);
            }
        places = found.toArray();

        //all of these are asked for many thousands of times
        neighbours = new int[places.length * 4];
        costs = new int[places.length];
        ground = new boolean[places.length];
        wall = new boolean[places.length];
        for(int n = 0; n < places.length; n++) {
            for(int direction = 0; direction < 4; direction++) {
                int to = next(places[n], direction);
                neighbours[n * 4 + direction] = hasSpace(to) ? numbers[to] : -1;
            }
            costs[n] = getCost(places[n]);
            ground[n] = isGround(places[n]);
            wall[n] = isAtWall(places[n]);
        }
    }

    /** @param height how many tiles up the player can jump */
    void setJump(int height, boolean canWallJump) {
        jump = Math.max(1, Math.min(9, height));
        drift = Math.max(1, Math.min(4, jump - 1));
        this.canWallJump = canWallJump;
    }

    char getTile(int i) {
        return i < 0 || i >= numbers.length ? '1' : tiles[i / columns][i % columns];
    }

    /** Blocks that break when they are shot or stepped on don't stop the player. */
    boolean isPassable(int i) {
        return !isSolid(i) || isFragile(i);
    }

    boolean isSolid(int i) {
        return i < 0 || i >= solid.length || solid[i];
    }

    boolean isFragile(int i) {
        return i >= 0 && i < fragile.length && fragile[i];
    }

    /** Whether the player's feet can be here. */
    boolean hasSpace(int i) {
        return i >= 0 && i < numbers.length && numbers[i] >= 0;
    }

    int getRoom(int i) {
        return i / columns / Sector.HEIGHT * (columns / Sector.WIDTH) + i % columns / Sector.WIDTH;
    }

    /** Next to a place in one of the four directions, or -1 beyond the edge of the planet. */
    int next(int i, int direction) {
        int x = i % columns;
        if(direction == RIGHT) return x == columns - 1 ? -1 : i + 1;
        if(direction == LEFT) return x == 0 ? -1 : i - 1;
        int to = direction == UP ? i + columns : i - columns;
        return to < 0 || to >= numbers.length ? -1 : to;
    }

    /** The direction from one tile to another next to it, or -1 if they aren't neighbours. */
    int getDirection(int from, int to) {
        for(int direction = 0; direction < 4; direction++)
            if(next(from, direction) == to) return direction;
        return -1;
    }

    /** Whether a tile touches no wall, floor or ceiling. */
    boolean isInTheOpen(int i) {
        for(int direction = 0; direction < 4; direction++)
            if(isSolid(next(i, direction))) return false;
        return true;
    }

    /** Somewhere the player could stand. */
    int getRandomPlace(Random random) {
        while(true) {
            int number = random.nextInt(places.length);
            if(ground[number]) return places[number];
        }
    }

    /** Adds the way to a goal, with the switches that have to be shot first. Returns false, and adds nothing, if the
     *  player can't get there. */
    boolean plan(int from, int kind, int goal, Lock lock, Array<Leg> legs) {
        if(!hasSpace(from)) return false;
        boolean[] goals = findGoals(kind, goal);
        int before = legs.size, start = from;
        Array<Lock> opened = new Array<Lock>(), hopeless = new Array<Lock>();
        while(true) {
            Leg leg = search(start, goals, kind, goal, lock, hopeless);
            if(leg == null) break;
            Lock first = getFirstLock(leg.path);
            if(first == null) {
                legs.add(leg);
                return true;
            }
            //a locked door is in the way, so it has to be opened first
            boolean possible = false;
            if(!first.busy) { //or its own switch is behind it
                first.busy = true;
                possible = plan(start, SWITCH, first.target, first, legs);
                first.busy = false;
            }
            if(possible) {
                first.open = true;
                opened.add(first);
                start = legs.peek().path.peek();
            } else hopeless.add(first);
        }
        for(Lock other : opened) other.open = false;
        legs.truncate(before);
        return false;
    }

    private Lock getFirstLock(IntArray path) {
        for(int i = 0; i < path.size; i++) {
            Lock lock = getLock(path.get(i));
            if(lock != null) return lock;
        }
        return null;
    }

    /** The closed door that a player here would be in, or null. */
    private Lock getLock(int i) {
        for(Lock lock : locks)
            if(!lock.open)
                for(int tile : lock.door)
                    if(tile == i || (tile == i + columns && !canCrawl)) return lock;
        return null;
    }

    /** Everywhere the player can touch the item, shoot the switch, or meet the boss. */
    private boolean[] findGoals(int kind, int goal) {
        boolean[] goals = new boolean[places.length];
        if(kind == BOSS) {
            for(int n = 0; n < places.length; n++) goals[n] = getRoom(places[n]) == getRoom(goal);
        } else if(kind == ITEM) {
            setGoal(goals, goal);
            setGoal(goals, goal - columns);
        } else if(kind == NOWHERE) {
            setGoal(goals, goal);
        } else {
            setGoal(goals, next(goal, UP)); //jump, and shoot down
            for(int i = goal - columns; i >= goal - SHOT * columns && isClear(i); i -= columns) setGoal(goals, i - columns);
            for(int side = LEFT; side >= RIGHT; side -= LEFT) {
                int i = next(goal, side);
                for(int n = 0; n < SHOT && isClear(i); n++, i = next(i, side)) {
                    setGoal(goals, i);
                    setGoal(goals, i - columns);
                }
            }
        }
        return goals;
    }

    private boolean isClear(int i) {
        return !isSolid(i);
    }

    private void setGoal(boolean[] goals, int i) {
        if(hasSpace(i)) goals[numbers[i]] = true;
    }

    /** The cheapest way. A state is a place, how many tiles the player can still rise, and how far they can still
     *  drift before they have to fall. */
    private Leg search(int from, boolean[] goals, int kind, int goal, Lock lock, Array<Lock> hopeless) {
        int[] doors = new int[places.length]; //what a door adds to the price, or -1 for one that can't be opened
        for(Lock other : locks)
            if(!other.open)
                for(int tile : other.door)
                    for(int i = tile; i >= tile - (canCrawl ? 0 : columns); i -= columns)
                        if(hasSpace(i)) doors[numbers[i]] = hopeless.contains(other, true) ? -1 : LOCKED;

        int wide = drift + 1, states = (jump + 1) * wide;
        int[] cost = new int[places.length * states], before = new int[cost.length];
        Arrays.fill(cost, Integer.MAX_VALUE);
        //for each place, a bit for every state that's no better than one the player was in there earlier
        long[] worse = new long[places.length], covers = new long[states];
        for(int a = 0; a < states; a++)
            for(int b = 0; b < states; b++)
                if(b / wide <= a / wide && b % wide <= a % wide) covers[a] |= 1L << b;
        Heap todo = new Heap();
        int start = numbers[from] * states + states - 1;
        cost[start] = 0;
        before[start] = -1;
        todo.add(0, start);
        while(todo.size > 0) {
            long top = todo.poll();
            int state = (int) top, total = (int) (top >>> 32);
            if(total > cost[state]) continue;
            int number = state / states, up = state % states / wide, side = state % wide;
            if((worse[number] >> state % states & 1) != 0) continue;
            worse[number] |= covers[state % states];
            if(goals[number]) return new Leg(kind, goal, lock, getPath(state, before, states), total / TOO_FAR);

            for(int direction = 0; direction < 4; direction++) {
                int to = neighbours[number * 4 + direction];
                if(to < 0 || doors[to] < 0 || (long) total + doors[to] >= Integer.MAX_VALUE - LOCKED) continue;
                int newCost = total + costs[to] + doors[to], newUp = 0, newSide;
                if(direction == UP) {
                    newCost += RISE + (up == 0 ? TOO_FAR : 0);
                    newUp = Math.max(0, up - 1);
                    newSide = up == 0 ? drift : Math.min(drift, side + 1);
                } else if(direction == DOWN) {
                    newCost += FALL;
                    newSide = Math.min(drift, side + 1);
                } else {
                    newCost += ACROSS + (!ground[number] && side == 0 ? TOO_FAR : 0);
                    newUp = ground[number] ? 0 : up;
                    newSide = ground[number] ? drift : Math.max(0, side - 1);
                }
                if(getRoom(places[to]) != getRoom(places[number])) newCost += ROOM;
                if(ground[to] || (canWallJump && wall[to])) {
                    newUp = jump;
                    newSide = drift;
                }
                int newState = to * states + newUp * wide + newSide;
                if(newCost >= cost[newState] || (worse[to] >> newState % states & 1) != 0) continue;
                cost[newState] = newCost;
                before[newState] = state;
                todo.add(newCost, newState);
            }
        }
        return null;
    }

    private IntArray getPath(int state, int[] before, int states) {
        IntArray path = new IntArray();
        for(; state >= 0; state = before[state]) {
            int place = places[state / states];
            if(path.size == 0 || path.peek() != place) path.add(place);
        }
        path.reverse();
        return path;
    }

    boolean isGround(int i) {
        return isSolid(i - columns);
    }

    private boolean isAtWall(int i) {
        return (next(i, LEFT) < 0 || !isPassable(next(i, LEFT))) || (next(i, RIGHT) < 0 || !isPassable(next(i, RIGHT)));
    }

    private int getCost(int i) {
        int cost = 0;
        if(isFragile(i)) cost += BLOCK;
        if(!isPassable(i + columns)) cost += CRAWL;
        else if(isFragile(i + columns)) cost += BLOCK;
        if(getTile(i) == '^' || getTile(i + columns) == '^') cost += SPIKES;
        return cost;
    }

    /** Numbers with a cost, the lowest first. */
    static class Heap {
        private long[] items = new long[256];
        int size;

        void add(int cost, int number) {
            if(size == items.length) items = Arrays.copyOf(items, size * 2);
            long item = (long) cost << 32 | number;
            int i = size++;
            for(int parent; i > 0 && items[parent = (i - 1) / 2] > item; i = parent) items[i] = items[parent];
            items[i] = item;
        }

        /** The cost in the upper half, the number in the lower. */
        long poll() {
            long first = items[0], item = items[--size];
            int i = 0;
            while(true) {
                int child = 2 * i + 1;
                if(child >= size) break;
                if(child + 1 < size && items[child + 1] < items[child]) child++;
                if(items[child] >= item) break;
                items[i] = items[child];
                i = child;
            }
            items[i] = item;
            return first;
        }
    }
}
