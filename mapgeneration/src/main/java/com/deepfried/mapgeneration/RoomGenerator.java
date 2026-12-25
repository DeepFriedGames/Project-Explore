package com.deepfried.mapgeneration;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Fills a hall or a shaft with pieces of hand-made rooms. The ways in and a few platforms are fixed before the rest
 *  is filled in, so there's always something to stand on. Whether the player can really get through is for JumpCheck. */
public class RoomGenerator {
    private static final char ANY = 'a', OPEN = 'o', SOLID = 's', FLOOR = 'f', ROCK = 'r', PIPE = 'p', SPIKES = '^';

    private final PatternBook book;
    private final boolean hall;

    public RoomGenerator(Rooms rooms, boolean hall) {
        this.hall = hall;
        //halls look alike from side to side, and shafts from top to bottom
        book = hall ? new PatternBook(4, 2) : new PatternBook(2, 5);
        for(char[][] room : rooms.readAll("hall")) book.learn(room, !hall);
        for(char[][] room : rooms.readAll("shaft")) book.learn(room, hall);
        book.finish();
    }

    public int countPatterns() { return book.patterns.size(); }

    /** One try. Returns null when the pieces don't fit. The same random numbers always give the same room. */
    public char[][] tryGenerate(Random random) {
        char[][] plan = plan(random);
        PatternCell[][] grid = new PatternCell[PatternBook.ROWS][PatternBook.COLUMNS];
        for(int y = 0; y < PatternBook.ROWS; y++)
            for(int x = 0; x < PatternBook.COLUMNS; x++) {
                List<Pattern> possible = new ArrayList<>();
                for(Pattern pattern : book.patterns)
                    if(pattern.places.get(y * PatternBook.COLUMNS + x) && follows(plan, pattern, x, y)) possible.add(pattern);
                if(possible.isEmpty()) return null;
                grid[y][x] = new PatternCell(x, y, possible);
            }

        WaveFunction<Pattern> waveFunction = new WaveFunction<>(grid);
        for(PatternCell[] row : grid)
            for(PatternCell cell : row) waveFunction.updateNeighborsFrom(cell);

        while(!waveFunction.hasContradiction()) {
            WaveCell<Pattern> cell = waveFunction.getCellWithLowestNonZeroEntropy();
            if(cell == null) return toRoom(grid);
            cell.collapse(random);
            waveFunction.updateNeighborsFrom(cell);
        }
        return null;
    }

    private static boolean follows(char[][] plan, Pattern pattern, int x, int y) {
        for(int ty = 0; ty < PatternBook.SIZE; ty++)
            for(int tx = 0; tx < PatternBook.SIZE; tx++) {
                char wanted = plan[y + ty][x + tx], c = pattern.tiles[ty][tx];
                if(wanted == OPEN && (Rooms.isSolid(c) || c == '^')) return false;
                if(wanted == SOLID && !Rooms.isSolid(c)) return false;
                if(wanted == ROCK && "1\\/".indexOf(c) < 0) return false;
                if(wanted == PIPE && "7|".indexOf(c) < 0) return false;
                if(wanted == SPIKES && c != '^') return false;
                //something to stand on that stays there
                if(wanted == FLOOR && (!Rooms.isSolid(c) || c == '#' || c == '?')) return false;
            }
        return true;
    }

    private static char[][] toRoom(PatternCell[][] grid) {
        char[][] room = new char[Rooms.HEIGHT][Rooms.WIDTH];
        for(int y = 0; y < Rooms.HEIGHT; y++)
            for(int x = 0; x < Rooms.WIDTH; x++) {
                int px = Math.min(x, PatternBook.COLUMNS - 1), py = Math.min(y, PatternBook.ROWS - 1);
                room[y][x] = grid[py][px].superposition.get(0).tiles[y - py][x - px];
            }
        return room;
    }

    /** The ways in, and a route of platforms from one to the other. */
    private char[][] plan(Random random) {
        char[][] plan = new char[Rooms.HEIGHT][Rooms.WIDTH];
        char wall = random.nextInt(3) == 0 ? PIPE : ROCK; //the same on both sides
        for(int y = 0; y < Rooms.HEIGHT; y++)
            for(int x = 0; x < Rooms.WIDTH; x++) {
                int fromSide = Math.min(x, Rooms.WIDTH - 1 - x), fromEnd = Math.min(y, Rooms.HEIGHT - 1 - y);
                char wanted = ANY;
                if(hall) {
                    if(fromEnd == 0) wanted = SOLID;
                    else if(fromSide == 0 && y >= 5) wanted = OPEN;
                    if(fromSide < 2 && y == Rooms.HEIGHT - 1) wanted = FLOOR;
                } else {
                    if(fromSide == 0) wanted = wall;
                    else if(fromEnd == 0 && fromSide >= 6) wanted = OPEN;
                }
                if(fromSide > 0 && fromSide < 3 && y >= 6 && y <= 8) wanted = OPEN; //where the doors are
                plan[y][x] = wanted;
            }

        if(hall) {
            if(random.nextInt(3) == 0) {
                int width = 3 + random.nextInt(3), from = 5 + random.nextInt(7 - width + 1);
                for(int i = from; i < from + width; i++) plan[Rooms.HEIGHT - 1][i] = SPIKES;
            }
            int platforms = random.nextInt(4), x = 2 + random.nextInt(4), y = 9 + random.nextInt(3);
            for(int i = 0; i < platforms; i++) {
                int width = 2 + random.nextInt(4);
                if(x + width > Rooms.WIDTH - 2) break;
                addPlatform(plan, x, y, width);
                x += width + 1 + random.nextInt(3);
                y = Math.max(5, Math.min(11, y + random.nextInt(5) - 2));
            }
        } else {
            //ledges at the bottom, wide enough to stick out from under a side door, one in the middle that can be reached from them, and from there up from side to
            //side. Side doors bring ledges of their own to row 9, and both have to be near one of these
            boolean left = random.nextBoolean(), both = random.nextInt(3) > 0;
            if(left || both) addPlatform(plan, 1, Rooms.HEIGHT - 1, 5);
            if(!left || both) addPlatform(plan, Rooms.WIDTH - 6, Rooms.HEIGHT - 1, 5);
            for(int y = 10 + random.nextInt(2); y >= 2; y -= 2 + random.nextInt(2)) {
                int width = 3 + random.nextInt(4), from = y > 8 ? 5 : y > 4 ? 3 : 1;
                addPlatform(plan, from + random.nextInt(Rooms.WIDTH - 2 * from - width + 1), y, width);
            }
        }
        return plan;
    }

    private static void addPlatform(char[][] plan, int from, int y, int width) {
        for(int x = from; x < from + width; x++) {
            plan[y][x] = FLOOR;
            for(int above = Math.max(0, y - 2); above < y; above++) if(plan[above][x] != FLOOR) plan[above][x] = OPEN;
        }
    }
}
