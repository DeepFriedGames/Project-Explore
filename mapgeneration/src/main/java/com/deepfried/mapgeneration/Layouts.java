package com.deepfried.mapgeneration;

import com.deepfried.mapgeneration.JumpCheck.Side;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** All the ways in which the game can add doors and walls to a room. */
public class Layouts {
    private final List<List<char[][]>> doors = new ArrayList<>(); //for each side, as numbered by JumpCheck

    public Layouts(Rooms rooms) {
        for(String kind : new String[]{"doorL", "doorR", "doorU", "doorD"}) doors.add(rooms.readAll(kind));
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
        layout.sides[JumpCheck.RIGHT] = add(layout.room, right, hall, JumpCheck.RIGHT);
        layout.sides[JumpCheck.LEFT] = add(layout.room, left, hall, JumpCheck.LEFT);
        layout.sides[JumpCheck.TOP] = add(layout.room, top, !hall, JumpCheck.TOP);
        layout.sides[JumpCheck.BOTTOM] = add(layout.room, bottom, !hall, JumpCheck.BOTTOM);
        return layout;
    }

    //choice 0 leaves the side as it is: open at the ends of the room, closed elsewhere. The one after the doors is a wall
    private Side add(char[][] room, int choice, boolean end, int side) {
        if(choice == 0) return end ? Side.OPEN : Side.CLOSED;
        if(choice <= doors.get(side).size()) {
            Rooms.dress(room, doors.get(side).get(choice - 1));
            return Side.DOOR;
        }
        boolean upright = side == JumpCheck.LEFT || side == JumpCheck.RIGHT;
        for(int i = 0; i < (upright ? Rooms.HEIGHT : Rooms.WIDTH); i++)
            room[upright ? i : side == JumpCheck.TOP ? 0 : Rooms.HEIGHT - 1][!upright ? i : side == JumpCheck.LEFT ? 0 : Rooms.WIDTH - 1] = '*';
        return Side.CLOSED;
    }

    /** The room as it is in its file. */
    public Layout plain(char[][] room, boolean hall) {
        return dress(room, hall, 0, 0, 0, 0);
    }

    public List<Layout> all(char[][] room, boolean hall) {
        int[] choices = new int[4];
        for(int side = 0; side < 4; side++) {
            boolean sideways = side == JumpCheck.LEFT || side == JumpCheck.RIGHT;
            choices[side] = 1 + doors.get(side).size() + (sideways == hall ? 1 : 0);
        }
        List<Layout> layouts = new ArrayList<>();
        for(int right = 0; right < choices[JumpCheck.RIGHT]; right++)
            for(int left = 0; left < choices[JumpCheck.LEFT]; left++)
                for(int top = 0; top < choices[JumpCheck.TOP]; top++)
                    for(int bottom = 0; bottom < choices[JumpCheck.BOTTOM]; bottom++) {
                        Layout layout = dress(room, hall, right, left, top, bottom);
                        if(countWays(layout) > 1) layouts.add(layout);
                    }
        return layouts;
    }

    /** Those with doors only on the allowed sides, one boolean for each as numbered by JumpCheck. */
    public static List<Layout> withDoorsOn(boolean[] allowed, List<Layout> layouts) {
        List<Layout> fitting = new ArrayList<>();
        for(Layout layout : layouts) {
            boolean fits = true;
            for(int side = 0; side < 4; side++) fits &= allowed[side] || layout.sides[side] != Side.DOOR;
            if(fits) fitting.add(layout);
        }
        return fitting;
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
