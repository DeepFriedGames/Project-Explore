package com.deepfried.mapgeneration;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** The work after the pieces are in place: tidying up, the looks of the rock, and critters. */
public class RoomFinisher {
    private static final String CRITTERS = "chdgsw";
    private static final int WIDTH = Rooms.WIDTH, HEIGHT = Rooms.HEIGHT;

    /** Removes bits that hang in the air, and fills holes that nobody can get into. */
    public static void tidy(char[][] room) {
        for(int y = 1; y < HEIGHT - 1; y++)
            for(int x = 1; x < WIDTH - 1; x++) {
                //slopes hang from something. On their own they look like a mistake
                if(room[y][x] == '\\' && !Rooms.isSolid(room[y - 1][x]) && !Rooms.isSolid(room[y][x - 1]))
                    for(int tx = x; Rooms.isSolid(room[y][tx]) && !Rooms.isSolid(room[y - 1][tx]) && !Rooms.isSolid(room[y + 1][tx]); tx++)
                        room[y][tx] = ' ';
            }
        int[][] areas = new int[HEIGHT][WIDTH];
        for(int y = 0, area = 1; y < HEIGHT; y++)
            for(int x = 0; x < WIDTH; x++) {
                if(areas[y][x] != 0) continue;
                boolean solid = Rooms.isSolid(room[y][x]);
                int[] found = {0, 0}; //how many tiles, and how many at the edge of the room
                mark(room, areas, x, y, area, solid, found);
                if(found[1] == 0 && (!solid || found[0] < 3))
                    for(int ty = 0; ty < HEIGHT; ty++)
                        for(int tx = 0; tx < WIDTH; tx++)
                            if(areas[ty][tx] == area) room[ty][tx] = solid ? ' ' : '1';
                area++;
            }
        //background and spikes need something to hold on to
        for(int y = 1; y < HEIGHT - 1; y++)
            for(int x = 0; x < WIDTH; x++) {
                boolean alone = room[y][x] == '%' && room[y - 1][x] != '%' && room[y + 1][x] != '%'
                        && (x == 0 || room[y][x - 1] != '%') && (x == WIDTH - 1 || room[y][x + 1] != '%');
                if(alone && (!Rooms.isSolid(room[y + 1][x]) || x == 0 || x == WIDTH - 1)) room[y][x] = ' ';
                if(room[y][x] == '^' && !Rooms.isSolid(room[y + 1][x]) && !Rooms.isSolid(room[y - 1][x])) room[y][x] = ' ';
                if(room[y][x] == '%' && !isHeld(room, x, y, -1) && !isHeld(room, x, y, 1)) room[y][x] = ' ';
            }
    }

    private static boolean isHeld(char[][] room, int x, int y, int step) {
        while(y > 0 && y < HEIGHT - 1 && room[y][x] == '%') y += step;
        return Rooms.isSolid(room[y][x]);
    }

    private static void mark(char[][] room, int[][] areas, int x, int y, int area, boolean solid, int[] found) {
        if(x < 0 || y < 0 || x >= WIDTH || y >= HEIGHT || areas[y][x] != 0 || Rooms.isSolid(room[y][x]) != solid) return;
        areas[y][x] = area;
        found[0]++;
        if(x == 0 || y == 0 || x == WIDTH - 1 || y == HEIGHT - 1) found[1]++;
        mark(room, areas, x - 1, y, area, solid, found);
        mark(room, areas, x + 1, y, area, solid, found);
        mark(room, areas, x, y - 1, area, solid, found);
        mark(room, areas, x, y + 1, area, solid, found);
    }

    /** Gives the rock its looks: two kinds in stripes for the big parts, one kind for things that stand alone. */
    public static void paint(char[][] room, Random random) {
        char[] big = {(char) ('1' + random.nextInt(2)), (char) ('1' + random.nextInt(3))};
        char small = "1334".charAt(random.nextInt(4));
        int[][] areas = new int[HEIGHT][WIDTH];
        int area = 1;
        for(int y = 0; y < HEIGHT; y++)
            for(int x = 0; x < WIDTH; x++) {
                if(areas[y][x] != 0 || !Rooms.isSolid(room[y][x])) continue;
                int[] found = {0, 0};
                mark(room, areas, x, y, area, true, found);
                char kind = big[0];
                int left = 0;
                for(int ty = 0; ty < HEIGHT; ty++)
                    for(int tx = 0; tx < WIDTH; tx++) {
                        if(areas[ty][tx] != area || room[ty][tx] != '1') continue;
                        if(left-- <= 0) {
                            left = 1 + random.nextInt(6);
                            kind = big[random.nextInt(2)];
                        }
                        room[ty][tx] = found[1] > 0 ? kind : small;
                    }
                area++;
            }
    }

    public static int countCritters(char[][] room) {
        int count = 0;
        for(char[] row : room)
            for(char c : row) if(CRITTERS.indexOf(c) >= 0) count++;
        return count;
    }

    /** Adds one main kind of critter, and another if there's room for more. In the game each appears about half the time. */
    public static void addCritters(char[][] room, boolean[][] reachable, int most, Random random) {
        List<Character> kinds = new ArrayList<>(Arrays.asList('c', 'c', 'h', 'd', 'g', 's', 'w'));
        Collections.shuffle(kinds, random);
        List<int[]> taken = new ArrayList<>();
        int added = 0;
        char first = 0;
        for(char kind : kinds) {
            if(kind == first) continue;
            if(added == 2 || taken.size() == most) return;
            int wanted = Math.min(most - taken.size(), kind == 'w' || kind == 'h' ? 2 : 3), before = taken.size();
            List<int[]> places = new ArrayList<>();
            for(int y = 2; y < HEIGHT - 1; y++)
                for(int x = 4; x < WIDTH - 4; x++)
                    if(suits(room, reachable, kind, x, y)) places.add(new int[]{x, y});
            Collections.shuffle(places, random);
            for(int[] place : places) {
                boolean free = taken.size() - before < wanted;
                for(int[] other : taken)
                    if(Math.abs(place[0] - other[0]) + Math.abs(place[1] - other[1]) < 5) free = false;
                if(!free) continue;
                taken.add(place);
                room[place[1]][place[0]] = kind;
            }
            if(taken.size() == before) continue;
            first = kind;
            added++;
        }
    }

    private static boolean suits(char[][] room, boolean[][] reachable, char kind, int x, int y) {
        if(room[y][x] != ' ' || !reachable[y][x]) return false;
        if(kind == 'g') {
            for(int ty = y - 1; ty <= y + 1; ty++)
                for(int tx = x - 1; tx <= x + 1; tx++) if(Rooms.isSolid(room[ty][tx])) return false;
            return y > 3 && y < 10;
        }
        if(kind == 'd' || kind == 'w') //hanging, with space to fall
            return isFirm(room[y - 1][x]) && y < 9 && room[y + 1][x] == ' ' && room[y + 2][x] == ' ' && room[y + 3][x] == ' '
                    && room[y][x - 1] == ' ' && room[y][x + 1] == ' ';
        if(!isFirm(room[y + 1][x]) || room[y - 1][x] != ' ') return false;
        return kind != 'h' || isFirm(room[y + 1][x - 1]) && isFirm(room[y + 1][x + 1]) && room[y][x - 1] == ' ' && room[y][x + 1] == ' ';
    }

    private static boolean isFirm(char c) {
        return Rooms.isSolid(c) && c != '#' && c != '?';
    }
}
