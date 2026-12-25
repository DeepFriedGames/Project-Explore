package com.deepfried.mapgeneration;

import com.deepfried.mapgeneration.JumpCheck.Side;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** All the ways in which the game can add doors and walls to a room. */
public class Layouts {
    private final List<char[][]> sideDoors, sideWalls, floorDoors, floorWalls;

    public Layouts(Rooms rooms) {
        sideDoors = rooms.readAll("doorR");
        sideWalls = rooms.readAll("deadR");
        floorDoors = rooms.readAll("doorD");
        floorWalls = rooms.readAll("deadD");
    }

    /** One room with its doors and walls, and what is on each side. */
    public static class Layout {
        public char[][] room;
        public final Side[] sides = new Side[4];

        /** Like check_rooms.py: a gap that is big enough, whatever the jumps. */
        public boolean hasSpace() {
            return new JumpCheck(room, sides, 1, true).hasSpace();
        }

        public boolean isPassable(float gravity, boolean canBreak) {
            return new JumpCheck(room, sides, gravity, canBreak).connectsAll();
        }
    }

    /** Doors are added in the same order as in WorldLoader.generateSectors. */
    private Layout dress(char[][] room, boolean hall, int right, int left, int top, int bottom) {
        Layout layout = new Layout();
        layout.room = Rooms.copy(room);
        layout.sides[JumpCheck.RIGHT] = add(layout.room, right, hall, sideDoors, sideWalls, JumpCheck.RIGHT);
        layout.sides[JumpCheck.LEFT] = add(layout.room, left, hall, sideDoors, sideWalls, JumpCheck.LEFT);
        layout.sides[JumpCheck.TOP] = add(layout.room, top, !hall, floorDoors, floorWalls, JumpCheck.TOP);
        layout.sides[JumpCheck.BOTTOM] = add(layout.room, bottom, !hall, floorDoors, floorWalls, JumpCheck.BOTTOM);
        return layout;
    }

    //choice 0 leaves the side as it is: open at the ends of the room, closed elsewhere
    private Side add(char[][] room, int choice, boolean end, List<char[][]> doors, List<char[][]> walls, int side) {
        if(choice == 0) return end ? Side.OPEN : Side.CLOSED;
        boolean door = choice <= doors.size();
        char[][] piece = door ? doors.get(choice - 1) : walls.get(choice - 1 - doors.size());
        if(side == JumpCheck.LEFT) piece = Rooms.mirror(piece);
        if(side == JumpCheck.TOP) piece = Rooms.flip(piece);
        Rooms.dress(room, piece);
        return door ? Side.DOOR : Side.CLOSED;
    }

    /** The room as it is in its file. */
    public Layout plain(char[][] room, boolean hall) {
        return dress(room, hall, 0, 0, 0, 0);
    }

    public List<Layout> all(char[][] room, boolean hall) {
        int ends = 1 + (hall ? sideDoors.size() + sideWalls.size() : floorDoors.size() + floorWalls.size()),
                others = 1 + (hall ? floorDoors.size() : sideDoors.size());
        List<Layout> layouts = new ArrayList<>();
        for(int a = 0; a < ends; a++)
            for(int b = 0; b < ends; b++)
                for(int c = 0; c < others; c++)
                    for(int d = 0; d < others; d++) {
                        Layout layout = hall ? dress(room, true, a, b, c, d) : dress(room, false, c, d, a, b);
                        if(countWays(layout) > 1) layouts.add(layout);
                    }
        return layouts;
    }

    /** Those without a door in the floor or the ceiling. */
    public static List<Layout> withoutFloorDoors(List<Layout> layouts) {
        List<Layout> ordinary = new ArrayList<>();
        for(Layout layout : layouts)
            if(layout.sides[JumpCheck.TOP] != Side.DOOR && layout.sides[JumpCheck.BOTTOM] != Side.DOOR) ordinary.add(layout);
        return ordinary;
    }

    public static List<Layout> sample(List<Layout> layouts, int size, Random random) {
        List<Layout> sample = new ArrayList<>();
        for(int i = 0; i < size; i++) sample.add(layouts.get(random.nextInt(layouts.size())));
        return sample;
    }

    private static int countWays(Layout layout) {
        int ways = 0;
        for(Side side : layout.sides) if(side != Side.CLOSED) ways++;
        return ways;
    }
}
