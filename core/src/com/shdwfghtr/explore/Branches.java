package com.shdwfghtr.explore;

import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.IntArray;

import java.util.Random;

/**
 * Keeps the ways that lead nowhere short, few and worth it (#153). It works on the plan of a planet, before any room is
 * chosen. First it cuts off every place that isn't on some way from the start to the boss. Then it adds a few short
 * branches, each with a reward at its end: an upgrade's room, or a hall where Climbs.addGold puts gold blocks.
 */
class Branches {
    //to be tuned
    /** The most rooms on a branch, with the one at its end. */
    static final int LONGEST = 3;
    /** How many branches a planet has, unless it was dealt more upgrades than that. */
    static final int COUNT = 3;

    private final char[][] plan;
    private final int width, height;
    /** The last place of each branch, counted along the rows of the plan, and the place before each. */
    final IntArray ends = new IntArray(), before = new IntArray();

    Branches(char[][] plan) {
        this.plan = plan;
        height = plan.length;
        width = plan[0].length;
    }

    /** Cuts off every place that can be left out on all ways from the start to the boss. Returns how many are left, or 0
     *  if there's no such way, or the plan is no good for another reason. */
    int trim() {
        int start = find(Room.START), boss = find(Room.BOSS);
        //their rooms are open on one side only, so a way to the other one would lead nowhere
        if(start < 0 || boss < 0 || hasTwoSides(start) || hasTwoSides(boss)) return 0;
        boolean[] needed = getNeeded(start, boss);
        if(!needed[boss]) return 0;
        int left = 0;
        for(int i = 0; i < needed.length; i++)
            if(needed[i]) left++;
            else plan[i / width][i % width] = Room.NONE;
        return left;
    }

    private boolean hasTwoSides(int place) {
        int x = place % width, y = place / width;
        return isLinked(getRoom(x, y), getRoom(x - 1, y), false) && isLinked(getRoom(x, y), getRoom(x + 1, y), false);
    }

    /** The places on any way from the start to the boss that visits no place twice. */
    private boolean[] getNeeded(int start, int boss) {
        boolean[] needed = flood(start, -1);
        for(int cut = 0; cut < needed.length; cut++) {
            if(!needed[cut] || cut == start || cut == boss) continue;
            //what can't be reached from either end any more is behind this place, so on no such way
            boolean[] fromStart = flood(start, cut), fromBoss = flood(boss, cut);
            for(int i = 0; i < needed.length; i++)
                if(i != cut && !fromStart[i] && !fromBoss[i]) needed[i] = false;
        }
        return needed;
    }

    /** Adds a branch for each upgrade's room, and then others up to COUNT, which end in a hall. */
    void add(Array<Character> rooms, Random random) {
        for(char room : rooms)
            if(!addBranch(room, random)) putOnTheWay(room, random);
        while(ends.size < COUNT)
            if(!addBranch(Room.HALL, random)) return;
    }

    /** A branch to the side, at a random place where it leads nowhere else. It may go one room up or down first. */
    private boolean addBranch(char end, Random random) {
        Array<int[]> places = getPlaces(true);
        //rooms above each other can have holes that line up, so that's only for planets with little space
        if(places.size == 0) places = getPlaces(false);
        if(places.size == 0) return false;

        int[] place = places.get(random.nextInt(places.size));
        int x = place[0], y = place[1] + place[2], side = place[3], length = place[4];
        if(place[2] != 0) plan[y][x] = Room.SHAFT;
        for(int i = 1; i <= length; i++) plan[y][x + side * i] = i == length ? end : Room.HALL;
        ends.add(y * width + x + side * length);
        before.add(y * width + x + side * (length - 1));
        return true;
    }

    /** Where a branch fits: the column and row of the place it starts from, whether it first goes up (1) or down (-1), its
     *  side, and how many rooms it has to that side.
     *  @param apart whether there must be nothing above or below it */
    private Array<int[]> getPlaces(boolean apart) {
        Array<int[]> places = new Array<int[]>();
        for(int y = 1; y < height - 1; y++)
            for(int x = 1; x < width - 1; x++) {
                if((getRoom(x, y) != Room.HALL && getRoom(x, y) != Room.SHAFT) || ends.contains(y * width + x)) continue;
                for(int up = -1; up <= 1; up++) {
                    if(up != 0 && !canTurn(x, y + up, up)) continue;
                    //a hall comes first, because not every upgrade's room has places for gold, and most have no door to a shaft
                    for(int length = 2; length <= LONGEST - Math.abs(up); length++)
                        for(int side = -1; side <= 1; side += 2)
                            if(hasSpace(x, y + up, side, length, apart)) places.add(new int[]{x, y, up, side, length});
                }
            }
        return places;
    }

    /** Whether one room of a shaft fits here, with nothing beside it or beyond it. */
    private boolean canTurn(int x, int y, int up) {
        return y > 0 && y < height - 1 && getRoom(x, y) == Room.NONE && getRoom(x, y + up) == Room.NONE
                && getRoom(x - 1, y) == Room.NONE && getRoom(x + 1, y) == Room.NONE;
    }

    private boolean hasSpace(int x, int y, int side, int length, boolean apart) {
        for(int i = 1; i <= length; i++) {
            int at = x + side * i;
            char above = getRoom(at, y + 1), below = getRoom(at, y - 1);
            if(at < 1 || at >= width - 1 || getRoom(at, y) != Room.NONE || above == Room.SHAFT || below == Room.SHAFT) return false;
            if(apart && (above != Room.NONE || below != Room.NONE)) return false;
        }
        return getRoom(x + side * (length + 1), y) == Room.NONE;
    }

    /** For a planet with no space left, which isn't known to happen: a hall becomes the upgrade's room, as every one used to. */
    private void putOnTheWay(char room, Random random) {
        IntArray places = new IntArray();
        for(int y = 0; y < height; y++)
            for(int x = 0; x < width; x++)
                if(getRoom(x, y) == Room.HALL && getRoom(x, y + 1) != Room.SHAFT && getRoom(x, y - 1) != Room.SHAFT
                        && getRoom(x + 1, y) != Room.SHAFT && getRoom(x - 1, y) != Room.SHAFT) places.add(y * width + x);
        if(places.size == 0) return;
        int place = places.get(random.nextInt(places.size));
        plan[place / width][place % width] = room;
    }

    /** Every place that can be reached from this one without going through another. */
    private boolean[] flood(int from, int without) {
        boolean[] reached = new boolean[width * height];
        IntArray todo = new IntArray();
        reached[from] = true;
        todo.add(from);
        while(todo.size > 0) {
            int here = todo.pop(), x = here % width, y = here / width;
            for(int side = 0; side < 4; side++) {
                int nextX = x + (side == 0 ? 1 : side == 1 ? -1 : 0), nextY = y + (side == 2 ? 1 : side == 3 ? -1 : 0);
                int next = nextY * width + nextX;
                if(getRoom(nextX, nextY) == Room.NONE || next == without || reached[next]) continue;
                if(!isLinked(getRoom(x, y), getRoom(nextX, nextY), side >= 2)) continue;
                //shafts side by side only get a door where there's no other way
                if(side < 2 && getRoom(x, y) == Room.SHAFT && getRoom(nextX, nextY) == Room.SHAFT) continue;
                reached[next] = true;
                todo.add(next);
            }
        }
        return reached;
    }

    /** Whether rooms next to each other, or one above the other, can have a way between them. */
    static boolean isLinked(char here, char next, boolean above) {
        if(here == Room.NONE || next == Room.NONE) return false;
        //only shafts lead up and down
        if(above) return (here == Room.SHAFT && (next == Room.SHAFT || next == Room.HALL)) || (here == Room.HALL && next == Room.SHAFT);
        //the start has no door to a shaft
        return !((here == Room.START && next == Room.SHAFT) || (here == Room.SHAFT && next == Room.START));
    }

    private int find(char room) {
        for(int i = 0; i < width * height; i++)
            if(plan[i / width][i % width] == room) return i;
        return -1;
    }

    private char getRoom(int x, int y) {
        return x >= 0 && y >= 0 && x < width && y < height ? plan[y][x] : Room.NONE;
    }
}
