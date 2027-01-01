package com.deepfried.mapgeneration;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.BitSet;

/** Finds out where a player without upgrades can walk, jump and fall in a room. It tries jumps pixel by pixel with
 *  the numbers of Player and InputHandler, so change them here too when they change there. It only knows a few hundred
 *  ways to jump from each place, so it can miss a way, but every way it finds is possible. */
public class JumpCheck {
    public static final int LEFT = 0, RIGHT = 1, TOP = 2, BOTTOM = 3;
    public enum Side { CLOSED, OPEN, DOOR }

    private static final int TILE = 16, MARGIN = 6;
    private static final float WALK = 1.65f, JUMP = 4.44f, GRAVITY = 0.14f;
    private static final float STANDING_PACE = 2 / 3f; //of walking, in a jump from standing
    private static final float WIDTH = 10, STAND_HEIGHT = 28, AIR_HEIGHT = 24.5f;
    private static final int LONGEST = 170, NEVER = 999;
    private static final int[] DELAYS = {0, 1, 10, 20, 30}, STOPS = {NEVER, 12, 24, 40}, CUTS = {NEVER, 14};
    //a jump still counts for 6 steps after running off an edge (COYOTE_STEPS in Player). These leave some time to spare
    private static final int[] LATE = {2, 4};
    private static final String BREAKABLE = "#@?I";

    private final char[][] tiles; //the room with a bit of what is around it
    private final int rows, columns;
    private final boolean[][] solid, solidBroken; //with and without what can be broken
    private final int[][] exits, floors; //exits are a bit per side, floors the number of the floor there or -1
    private final float gravity;
    private final boolean canBreak;
    private int[] floorRow, floorFrom, floorTo;
    private int floorCount;
    private final BitSet[] leadsTo;
    private final int[] exitsFrom;
    private final boolean[][] visited;
    private final int sides; //a bit for each side with a way in
    private final int[] arrivals = new int[4]; //the floor or point where the player comes in

    private int landed, exitsSeen; //what the last try() found

    /** The room has to have its doors and walls already. Gravity is 1 on a STANDARD planet. */
    public JumpCheck(char[][] room, Side[] ways, float gravity, boolean canBreak) {
        this.gravity = GRAVITY * gravity;
        rows = Rooms.HEIGHT + 2 * MARGIN;
        columns = Rooms.WIDTH + 2 * MARGIN;
        tiles = new char[rows][columns];
        exits = new int[rows][columns];
        floors = new int[rows][columns];
        visited = new boolean[rows][columns];
        for(char[] row : tiles) Arrays.fill(row, '1');
        for(int y = 0; y < Rooms.HEIGHT; y++)
            System.arraycopy(room[y], 0, tiles[y + MARGIN], MARGIN, Rooms.WIDTH);

        int open = 0;
        for(int side = 0; side < 4; side++)
            if(ways[side] != Side.CLOSED) {
                open |= 1 << side;
                addNeighbour(side, ways[side] == Side.DOOR);
            }
        sides = open;
        solid = new boolean[rows][columns];
        solidBroken = new boolean[rows][columns];
        boolean breakable = false;
        for(int y = 0; y < rows; y++)
            for(int x = 0; x < columns; x++) {
                solid[y][x] = Rooms.isSolid(tiles[y][x]);
                solidBroken[y][x] = solid[y][x] && BREAKABLE.indexOf(tiles[y][x]) < 0;
                breakable |= solid[y][x] != solidBroken[y][x];
            }
        this.canBreak = canBreak && breakable;
        findFloors();
        leadsTo = new BitSet[floorCount + 4]; //the last four are for falling in at each side
        exitsFrom = new int[floorCount + 4];
        for(int side = 0; side < 4; side++) arrivals[side] = findArrival(side, ways[side] == Side.DOOR);
    }

    /** The nearest part of the next room, as plain as it can be. */
    private void addNeighbour(int side, boolean door) {
        for(int y = -MARGIN; y < Rooms.HEIGHT + MARGIN; y++)
            for(int x = -MARGIN; x < Rooms.WIDTH + MARGIN; x++) {
                boolean outside, open, exit;
                if(side == LEFT || side == RIGHT) {
                    outside = side == LEFT ? x < 0 : x >= Rooms.WIDTH;
                    open = door ? y >= 6 && y <= 8 : y >= 1 && y <= 12;
                    exit = outside;
                } else {
                    outside = side == TOP ? y < 0 : y >= Rooms.HEIGHT;
                    if(door) {
                        open = x >= 7 && x <= 9 && y >= -4 && y < Rooms.HEIGHT + 4;
                        //the step in the doorway is as far as the player gets without upgrades
                        exit = x >= 7 && x <= 9 && (side == TOP ? y <= 2 : y >= 13);
                    } else {
                        open = x >= 1 && x <= 15 && y < Rooms.HEIGHT + 2;
                        //high enough to stand on a ledge in the bottom row of the shaft above, which all of them have
                        exit = side == TOP ? y <= -2 : outside;
                    }
                }
                if(outside) tiles[y + MARGIN][x + MARGIN] = open ? ' ' : '1';
                if(exit) exits[y + MARGIN][x + MARGIN] |= 1 << side;
            }
    }

    private void findFloors() {
        floorRow = new int[rows * columns];
        floorFrom = new int[rows * columns];
        floorTo = new int[rows * columns];
        for(int[] row : floors) Arrays.fill(row, -1);
        for(int y = 1; y < rows - 1; y++)
            for(int x = 0; x < columns; x++) {
                //blocks that can be shot aren't in the way, but they do hold the player
                if(isSolid(x, y, canBreak) || isSolid(x, y - 1, canBreak) || !isSolid(x, y + 1, false)) continue;
                if(tiles[y][x] == '^') continue; //nobody walks through spikes, so they end a floor
                if(x > 0 && floors[y][x - 1] >= 0) floors[y][x] = floors[y][x - 1];
                else {
                    floors[y][x] = floorCount;
                    floorRow[floorCount] = y;
                    floorFrom[floorCount++] = x;
                }
                floorTo[floors[y][x]] = x;
            }
    }

    private int findArrival(int side, boolean door) {
        if((sides & 1 << side) == 0) return -1;
        if(side == LEFT) return floors[MARGIN + (door ? 8 : 12)][MARGIN - 1];
        if(side == RIGHT) return floors[MARGIN + (door ? 8 : 12)][MARGIN + Rooms.WIDTH];
        if(side == BOTTOM && !door) return floors[MARGIN + Rooms.HEIGHT + 1][MARGIN + 8];
        return floorCount + side;
    }

    private boolean isSolid(int x, int y, boolean broken) {
        if(x < 0 || y < 0 || x >= columns || y >= rows) return true;
        return broken ? solidBroken[y][x] : solid[y][x];
    }

    /** Pixels are counted from the bottom, as in the game. */
    private boolean isBlocked(float x, float y, boolean broken) {
        return isSolid((int) Math.floor(x / TILE), rows - 1 - (int) Math.floor(y / TILE), broken);
    }

    private void explore(int from) {
        leadsTo[from] = new BitSet();
        if(from == floorCount + BOTTOM) {
            //on the step in a doorway in the floor, which may need what is above it to be shot first
            float x = (MARGIN + 8) * TILE + 1, y = (rows - MARGIN - 10) * TILE;
            for(int direction = -1; direction <= 1; direction += 2) {
                jump(from, x, y, JUMP, direction, true);
                jump(from, x, y, JUMP, direction, false);
            }
            return;
        }
        if(from >= floorCount) {
            //falling in from above
            float y = (rows - MARGIN) * TILE + 2;
            for(int column = 6; column <= 10; column++) {
                float x = (MARGIN + column) * TILE + 1;
                if(isBlocked(x, y, false) || isBlocked(x + WIDTH, y, false)) continue;
                for(int direction = -1; direction <= 1; direction += 2) tryJumps(from, x, y, 0, direction);
            }
            return;
        }

        int row = floorRow[from];
        float y = (rows - 1 - row) * TILE;
        //at an edge, with half of the player over it. Some jumps only work from the very last pixel, which nobody can do
        float first = floorFrom[from] * TILE - (isOpenBeside(from, -1) ? WIDTH / 2 : 0),
                last = (floorTo[from] + 1) * TILE - (isOpenBeside(from, 1) ? WIDTH / 2 : WIDTH + 1);
        for(int x = floorFrom[from]; x <= floorTo[from]; x++) {
            exitsFrom[from] |= exits[row][x];
            visited[row][x] = visited[row - 1][x] = true;
        }
        for(int direction = -1; direction <= 1; direction += 2) {
            //walking off the edge, or through something that has been broken
            for(int broken = 0; broken < (canBreak ? 2 : 1); broken++)
                for(int stop : new int[]{NEVER, 8, 16, 30})
                    note(from, attempt(from, direction < 0 ? first : last, y, 0, direction, 0, stop, 0, NEVER, broken == 1));
            for(float x = first; ; x = Math.min(x + TILE, last)) {
                tryJumps(from, x, y, JUMP, direction);
                if(x >= last) break;
            }
            if(isOpenBeside(from, direction)) jumpLate(from, y, direction);
        }
    }

    /** Runs off the edge and jumps just after it, which gets the player out from under a low ceiling first. */
    private void jumpLate(int from, float y, int direction) {
        float edge = direction < 0 ? floorFrom[from] * TILE - WIDTH : (floorTo[from] + 1) * TILE;
        for(int steps : LATE) {
            float fallen = gravity * steps * (steps + 1) / 2;
            tryJumps(from, edge + direction * (steps - 0.5f) * WALK, y - fallen, JUMP, direction);
        }
    }

    private boolean isOpenBeside(int floor, int direction) {
        int x = direction < 0 ? floorFrom[floor] - 1 : floorTo[floor] + 1;
        return !isSolid(x, floorRow[floor], canBreak) && !isSolid(x, floorRow[floor] - 1, canBreak);
    }

    private void tryJumps(int from, float x, float y, float speed, int direction) {
        jump(from, x, y, speed, direction, false);
        if(canBreak) jump(from, x, y, speed, direction, true);
    }

    private void jump(int from, float x, float y, float speed, int direction, boolean broken) {
        for(int i = 0; i < 3 && !broken; i++) //no space here before something is broken
            if(isBlocked(x, y + AIR_HEIGHT * i / 2, false) || isBlocked(x + WIDTH, y + AIR_HEIGHT * i / 2, false)) return;
        for(int cut : CUTS)
            for(int delay : DELAYS)
                for(int stop : STOPS)
                    for(int after = -1; after <= 0; after++) {
                        if(stop == NEVER && after != 0) continue;
                        note(from, attempt(from, x, y, speed, direction, delay, delay + stop, after, cut, broken));
                    }
    }

    private void note(int from, boolean safe) {
        if(!safe) return;
        exitsFrom[from] |= exitsSeen;
        if(landed >= 0) leadsTo[from].set(landed);
    }

    /** One jump, fall or walk. Returns false if it touches spikes. */
    private boolean attempt(int from, float x, float y, float dy, int direction, int delay, int stop, int after, int cut, boolean broken) {
        landed = -1;
        exitsSeen = 0;
        int seen = 0;
        boolean airborne = dy > 0;
        //a jump with the direction already held spins. One from standing steers more slowly
        float walk = airborne && delay > 0 ? WALK * STANDING_PACE : WALK;
        for(int frame = 0; frame < LONGEST; frame++) {
            float dx = frame < delay ? 0 : frame < stop ? direction * walk : after * direction * walk;
            if(frame == cut && dy > 0) dy = 0;
            dy -= gravity;
            float height = airborne && frame > 0 ? AIR_HEIGHT : STAND_HEIGHT; //the picture changes after the first step
            for(int i = 0; i < 3 && dx != 0; i++) {
                float side = dx > 0 ? x + WIDTH + dx : x + dx;
                if(!isBlocked(side, y + height * i / 2, broken)) continue;
                int column = (int) Math.floor(side / TILE);
                x = dx > 0 ? column * TILE - WIDTH - 1 : (column + 1) * TILE;
                dx = 0;
            }
            boolean grounded = false;
            for(int i = 0; i < 2; i++) {
                float side = x + dx + i * WIDTH;
                if(dy < 0 && isBlocked(side, y + dy, broken)) {
                    y = (float) Math.floor((y + dy) / TILE) * TILE + TILE;
                    dy = 0;
                    grounded = true;
                } else if(dy > 0 && isBlocked(side, y + height + dy, broken)) {
                    y = (float) Math.floor((y + height + dy) / TILE) * TILE - height;
                    dy = -0.001f;
                }
            }
            x += dx;
            y += dy;

            int row = rows - 1 - (int) Math.floor(y / TILE), left = (int) Math.floor(x / TILE),
                    right = (int) Math.floor((x + WIDTH) / TILE), middle = (int) Math.floor((x + WIDTH / 2) / TILE);
            if(row < 1 || row >= rows || left < 0 || right >= columns) return true;
            if(tiles[row][left] == '^' || tiles[row][right] == '^' || tiles[row - 1][left] == '^' || tiles[row - 1][right] == '^')
                return false;
            seen |= exits[row][middle];
            exitsSeen = seen;
            visited[row][middle] = visited[row - 1][middle] = true;
            if(grounded) {
                int floor = floors[row][left] >= 0 ? floors[row][left] : floors[row][right];
                if(floor != from || airborne) {
                    landed = floor;
                    return true;
                }
            } else airborne = true;
        }
        return true;
    }

    private BitSet reachFrom(int start) {
        BitSet reached = new BitSet();
        if(start < 0) return reached;
        ArrayDeque<Integer> todo = new ArrayDeque<>();
        reached.set(start);
        todo.add(start);
        while(!todo.isEmpty()) {
            int floor = todo.poll();
            if(leadsTo[floor] == null) explore(floor);
            for(int next = leadsTo[floor].nextSetBit(0); next >= 0; next = leadsTo[floor].nextSetBit(next + 1))
                if(!reached.get(next)) {
                    reached.set(next);
                    todo.add(next);
                }
        }
        return reached;
    }

    private int exitsOf(BitSet reached) {
        int found = 0;
        for(int floor = reached.nextSetBit(0); floor >= 0; floor = reached.nextSetBit(floor + 1)) found |= exitsFrom[floor];
        return found;
    }

    /** Whether there's a way through at all that is big enough for the player, however high they'd have to jump. */
    public boolean hasSpace() {
        ArrayDeque<int[]> todo = new ArrayDeque<>();
        boolean[][] seen = new boolean[rows][columns];
        int found = 0;
        for(int y = 1; y < rows && todo.isEmpty(); y++)
            for(int x = 0; x < columns && todo.isEmpty(); x++)
                if(exits[y][x] != 0 && !solidBroken[y][x] && !solidBroken[y - 1][x]) {
                    todo.add(new int[]{x, y});
                    seen[y][x] = true;
                }
        while(!todo.isEmpty()) {
            int[] at = todo.poll();
            found |= exits[at[1]][at[0]];
            for(int[] step : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int x = at[0] + step[0], y = at[1] + step[1];
                if(x < 0 || y < 1 || x >= columns || y >= rows || seen[y][x] || solidBroken[y][x] || solidBroken[y - 1][x]) continue;
                seen[y][x] = true;
                todo.add(new int[]{x, y});
            }
        }
        return found == sides;
    }

    /** Whether the player gets from each way in to all the others. */
    public boolean connectsAll() {
        for(int side = 0; side < 4; side++)
            if((sides & 1 << side) != 0 && (exitsOf(reachFrom(arrivals[side])) | 1 << side) != (sides | 1 << side)) return false;
        return true;
    }

    /** How many floors the player can get to, but then can't leave by every way out. */
    public int countTraps() {
        BitSet reached = new BitSet();
        for(int side = 0; side < 4; side++) reached.or(reachFrom(arrivals[side]));
        int traps = 0;
        for(int floor = reached.nextSetBit(0); floor >= 0; floor = reached.nextSetBit(floor + 1))
            if((exitsOf(reachFrom(floor)) & sides) != sides) traps++;
        return traps;
    }

    /** The number of the floor at this place in the room, or -1. A floor is one level stretch to stand on. It may go on
     *  outside the room. */
    public int getFloor(int x, int y) {
        return floors[y + MARGIN][x + MARGIN];
    }

    /** The floor on which the player comes in, or a number above all floors if they fall in. -1 if this side is closed. */
    public int getArrival(int side) {
        return arrivals[side];
    }

    /** The floors that are one jump, fall or walk away from this one. */
    public BitSet getNext(int floor) {
        if(leadsTo[floor] == null) explore(floor);
        return (BitSet) leadsTo[floor].clone();
    }

    /** Whether one jump, fall or walk from this floor leaves the room on this side. */
    public boolean leaves(int floor, int side) {
        if(leadsTo[floor] == null) explore(floor);
        return (exitsFrom[floor] & 1 << side) != 0;
    }

    /** The tiles of the room where the player has been, after the checks above. */
    public boolean[][] getVisited() {
        boolean[][] inside = new boolean[Rooms.HEIGHT][];
        for(int y = 0; y < Rooms.HEIGHT; y++) inside[y] = Arrays.copyOfRange(visited[y + MARGIN], MARGIN, MARGIN + Rooms.WIDTH);
        return inside;
    }
}
