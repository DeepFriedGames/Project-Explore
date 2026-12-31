package com.shdwfghtr.explore;

import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.IntArray;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Random;

public class WorldLoader implements Runnable {
    private static final int OVERFLOW_LIMIT = 800;
    private static final int MAX_ADDED_DOORS = 6;
    private static final int MAX_PLANS = 60, MAX_ADDED_HALLS = 20, GOLD_ROUNDS = 4;
    private static final float MIN_LEFT = 0.9f; //of maxSectors
    private static final HashMap<String, Integer> VARIATIONS = new HashMap<String, Integer>();
    //each planet starts with its own, because symmetric rooms keep the middle column of the room before them
    private int[][] noise = new int[Sector.HEIGHT][Sector.WIDTH];
    public long seed;
    public char[][] charMap;
    public int width, height, area;
    public int maxSectors;
    private int x1, x2, y1, y2, sectorCount;
    private float progress;
    private boolean bossRoomMissing;
    public World world;
    private Random trialRandom; //only for the trial of generated rooms
    private int nextTrialHall, nextTrialShaft;
    private final Array<Character> rewards = new Array<Character>(); //a letter of Room for each upgrade

    private static int getNumberOfMapVariations(String name) {
        if(VARIATIONS.containsKey(name))
            return VARIATIONS.get(name);
        else {
            int n = 0;
            while (RoomFile.exists(name + n))
                n++;

            VARIATIONS.put(name, n);
            return n;
        }
    }

    @Override
    public void run() {
        world.random.setSeed(seed);
        world.signs.setSeed(seed);

        //a planet type with no map for its boss doesn't get a boss room
        String boss = "boss" + world.index;
        bossRoomMissing = !RoomFile.exists(boss) && getNumberOfMapVariations(boss) == 0;
        Branches branches = generatePlan();

        //each sector's identity is procedurally generated.
        for (int y = height - 1; y >= 0; y--)
            for (int x = 0; x < width; x++) {
                if(isLostBoss(x, y)) {
                    //no random numbers are drawn here, just as for a boss room, so the other rooms stay the same
                    world.setSector(replaceBossRoom(x, y));
                    progress += 1 / ((float) area + 4);
                    continue;
                }

                String name = generateSectorName(x, y);
                if(Cheats.usesGeneratedRooms()) name = mixInGenerated(name);
                if (!name.contains("dead") || getChar(x + 1, y) != Room.NONE || getChar(x - 1, y) != Room.NONE || getChar(x, y + 1) != Room.NONE || getChar(x, y - 1) != Room.NONE)
                    if(name.contains("start"))
                        world.setSector(name, x, y, getChar(x + 1, y) == Room.HALL, false);
                    else if(name.contains("boss") || name.contains("item"))
                        if(name.contains("shaft"))
                            world.setSector(name, x, y, false, (getChar(x, y - 1) == Room.SHAFT));
                        else
                            world.setSector(name, x, y, (getChar(x + 1, y) == Room.SHAFT || getChar(x + 1, y) == Room.HALL), false);
                    else if(name.contains("new"))
                        if(world.random.nextBoolean())
                            world.setSector(generateSector(x, y, 1, 1, name.contains("shaft"), Algorithm.RANDOM));
                        else
                            world.setSector(generateSector(x, y, 1, 1, name.contains("shaft"), Algorithm.SYMMETRIC));
                    else if(name.contains("tunnel"))
                        world.setSector(generateSector(x, y, 1, 1, name.contains("shaft"), Algorithm.TUNNEL));
                    else
                        world.setSector(name, x, y, isMirrored(name, x, y), false);
                else
                    world.setSector(new Sector(x, y));

                progress += 1 / ((float) area + 4);
            }

        //connects each sector with doorways, generates the sector's icons for the minimap, and adds entities to each tile
        generateSectors();
        connectCutOffRooms();
        openWayToBoss();
        Climbs climbs = new Climbs(world);
        climbs.addLedges(branches);
        world.switchSpots = climbs.findSwitchSpots();
        climbs.replaceNeededGold(); //first, so that addGold makes up for it
        Random random = new Random(seed);
        for(int i = 0; i < GOLD_ROUNDS; i++) {
            world.addedGold = climbs.addGold(random, branches);
            if(climbs.replaceNeededGold().isEmpty()) break; //or else there's less gold again
        }
        Wildcards.fill(world, seed);
        progress = 1;
    }

    /** Draws plans until one has enough rooms left once its long dead ends are cut off, or else takes the largest, and adds
     *  short branches with the rewards. */
    private Branches generatePlan() {
        char[][] largest = new char[height][];
        int most = -1;
        for(int i = 0; i < MAX_PLANS && most < maxSectors * MIN_LEFT; i++) {
            generateCharacterMap();
            if(!bossRoomMissing) clearWayPastBoss();
            int rooms = new Branches(charMap).trim();
            if(rooms <= most) continue;
            most = rooms;
            for(int y = 0; y < height; y++) largest[y] = charMap[y].clone();
        }
        for(int y = 0; y < height; y++) charMap[y] = largest[y];
        Branches branches = new Branches(charMap);
        branches.add(rewards, world.random);
        return branches;
    }

    /** Shafts side by side get no door between them, which can cut off part of the planet. Where rooms can't be
     *  reached from the start, one such door is added per cut off part. No random numbers are drawn, so planets
     *  that need no door, and the items and critters on those that do, are the same as without this. */
    private void connectCutOffRooms() {
        //each door piece is read once, because many places are tried. The room on the left has its door on the right
        Sector[] leftHalves = readPieces("doorR"), rightHalves = readPieces("doorL");
        int variations = rightHalves.length;

        //where the player can be. It's kept up to date instead of being worked out again for every try.
        boolean[] open = new boolean[width * Sector.WIDTH * height * Sector.HEIGHT];
        int rooms = 0;
        for(int y = 0; y < height; y++)
            for(int x = 0; x < width; x++)
                //a room with no space in it, like solid rock, can never be reached, so isn't looked for
                if((readOpen(open, x, y) || getChar(x, y) == Room.SHAFT) && getChar(x, y) != Room.NONE)
                    rooms++;

        for(int round = 0; round < MAX_ADDED_DOORS; round++) {
            boolean[] reached = reachFromStart(open);
            int best = countRooms(reached), bestX = 0, bestY = 0, bestDoor = -1;
            for(int y = 0; y < height; y++)
                for(int x = 0; x < width - 1 && best < rooms; x++) {
                    if(getChar(x, y) != Room.SHAFT || getChar(x + 1, y) != Room.SHAFT) continue;
                    //a door the player can't get to from either side joins nothing
                    if(!isReached(reached, x, y) && !isReached(reached, x + 1, y)) continue;
                    //skip the place if even clearing what every door piece clears wouldn't be an improvement
                    if(countRooms(reachWithSpaceCleared(open, reached, x, y, leftHalves, rightHalves)) <= best) continue;

                    Sector left = world.getSector(x, y), right = world.getSector(x + 1, y);
                    char[][] leftTiles = copyTiles(left), rightTiles = copyTiles(right);
                    //each side can have any of the door pieces
                    for(int door = 0; door < leftHalves.length * variations && best < rooms; door++) {
                        if(addDoorBetween(left, right, leftHalves[door / variations], rightHalves[door % variations])) {
                            readOpen(open, x, y);
                            readOpen(open, x + 1, y);
                            boolean[] now = reachFromStart(open);
                            int row = y * Sector.HEIGHT + doorRow(left), edge = (x + 1) * Sector.WIDTH;
                            //it only counts if the player can get to the door from both sides
                            if(isReachedAt(now, edge - 1, row) && isReachedAt(now, edge, row) && countRooms(now) > best) {
                                best = countRooms(now);
                                bestX = x;
                                bestY = y;
                                bestDoor = door;
                            }
                        }
                        setTiles(left, leftTiles);
                        setTiles(right, rightTiles);
                    }
                    readOpen(open, x, y);
                    readOpen(open, x + 1, y);
                }
            if(bestDoor < 0) return;

            Sector left = world.getSector(bestX, bestY), right = world.getSector(bestX + 1, bestY);
            addDoorBetween(left, right, leftHalves[bestDoor / variations], rightHalves[bestDoor % variations]);
            left.clearLooksUnder(leftHalves[bestDoor / variations]);
            right.clearLooksUnder(rightHalves[bestDoor % variations]);
            left.setOpenness();
            right.setOpenness();
            readOpen(open, bestX, bestY);
            readOpen(open, bestX + 1, bestY);
        }
    }

    private static Sector[] readPieces(String kind) {
        Sector[] pieces = new Sector[getNumberOfMapVariations(kind)];
        for(int i = 0; i < pieces.length; i++) pieces[i] = new Sector(kind + i, 0, 0, false, false);
        return pieces;
    }

    /** Now and then a room and the door pieces on top of it leave a gap that's too small for the player. If that keeps
     *  them from the boss, the fewest possible tiles are cleared. Like the above, it's about space, not about how high
     *  the player can jump, and it draws no random numbers. */
    private void openWayToBoss() {
        int columns = width * Sector.WIDTH, boss = -1;
        boolean[] open = new boolean[columns * height * Sector.HEIGHT];
        for(int y = 0; y < height; y++)
            for(int x = 0; x < width; x++)
                readOpen(open, x, y);
        for(int i = 0; i < open.length; i++)
            if(getTile(i) == Letter.BOSS) boss = i;
        boolean[] feet = reachFromStart(open);
        if(boss < 0 || isReachedAt(feet, boss % columns, boss / columns)) return;

        //how many tiles must be cleared to get to each place, and from which place to come
        int[] cleared = new int[open.length], from = new int[open.length];
        Arrays.fill(cleared, Integer.MAX_VALUE);
        IntArray todo = new IntArray();
        for(int i = 0; i < open.length; i++)
            if(feet[i]) {
                cleared[i] = 0;
                todo.add(i);
            }
        for(int next = 0; next < todo.size; next++) {
            int here = todo.get(next), x = here % columns;
            for(int side = 0; side < 4; side++) {
                if((side == 0 && x == columns - 1) || (side == 1 && x == 0)) continue;
                int to = here + (side == 0 ? 1 : side == 1 ? -1 : side == 2 ? columns : -columns);
                if(to < 0 || to + columns >= open.length) continue;
                if(getTile(to) == Letter.SWITCH || getTile(to + columns) == Letter.SWITCH) continue; //it may become a switch
                int total = cleared[here] + (open[to] ? 0 : 1) + (open[to + columns] ? 0 : 1);
                if(total >= cleared[to]) continue;
                cleared[to] = total;
                from[to] = here;
                todo.add(to);
            }
        }
        if(cleared[boss] == Integer.MAX_VALUE) return;

        for(int i = boss; !feet[i]; i = from[i])
            for(int tile = i; tile <= i + columns; tile += columns)
                if(!open[tile])
                    world.getSector(tile % columns / Sector.WIDTH, tile / columns / Sector.HEIGHT)
                            .setChar(' ', tile % columns % Sector.WIDTH, tile / columns % Sector.HEIGHT);
    }

    /** The tile at a place counted along the rows of the whole planet. */
    private char getTile(int i) {
        int x = i % (width * Sector.WIDTH), y = i / (width * Sector.WIDTH);
        return world.getSector(x / Sector.WIDTH, y / Sector.HEIGHT).getChar(x % Sector.WIDTH, y % Sector.HEIGHT);
    }

    /** Adds the two halves of an ordinary door. Items, critters and switches under it are kept. Returns false if
     *  one of those is where the door itself would be. */
    private static boolean addDoorBetween(Sector left, Sector right, Sector leftHalf, Sector rightHalf) {
        addAround(left, leftHalf);
        addAround(right, rightHalf);
        return doorRow(left) >= 0;
    }

    private static void addAround(Sector sector, Sector piece) {
        for(int y = 0; y < Sector.HEIGHT; y++)
            for(int x = 0; x < Sector.WIDTH; x++) {
                char c = piece.getChar(x, y), old = sector.getChar(x, y);
                if(c != ' ' && !Character.isLetter(old) && old != '@' && old != '+')
                    sector.setChar(c, x, y);
            }
    }

    private static int doorRow(Sector sector) {
        for(int y = 0; y < Sector.HEIGHT; y++)
            if(sector.getChar(Sector.WIDTH - 1, y) == Letter.DOOR) return y;
        return -1;
    }

    private static char[][] copyTiles(Sector sector) {
        char[][] tiles = new char[Sector.HEIGHT][Sector.WIDTH];
        for(int y = 0; y < Sector.HEIGHT; y++)
            for(int x = 0; x < Sector.WIDTH; x++)
                tiles[y][x] = sector.getChar(x, y);
        return tiles;
    }

    private static void setTiles(Sector sector, char[][] tiles) {
        for(int y = 0; y < Sector.HEIGHT; y++)
            for(int x = 0; x < Sector.WIDTH; x++)
                sector.setChar(tiles[y][x], x, y);
    }

    /** Blocks that can be shot or stepped through don't stop the player for good. */
    private static boolean isPassable(char c) {
        return Tile.isBreakable(c) || Tile.isDisruptable(c) || !Tile.isSolid(c);
    }

    /** Notes which tiles of a room the player could be in. Returns false if there are none. */
    private boolean readOpen(boolean[] open, int x, int y) {
        Sector sector = world.getSector(x, y);
        boolean any = false;
        for(int ty = 0; ty < Sector.HEIGHT; ty++)
            for(int tx = 0; tx < Sector.WIDTH; tx++) {
                boolean passable = isPassable(sector.getChar(tx, ty));
                open[(y * Sector.HEIGHT + ty) * width * Sector.WIDTH + x * Sector.WIDTH + tx] = passable;
                any |= passable;
            }
        return any;
    }

    /** Every position the player's feet can get to from the start, ignoring how high they can jump. */
    private boolean[] reachFromStart(boolean[] open) {
        boolean[] feet = new boolean[open.length];
        IntArray todo = new IntArray();
        int columns = width * Sector.WIDTH;
        for(int y = 0; y < height; y++)
            for(int x = 0; x < width; x++) {
                if(getChar(x, y) != Room.START) continue;
                Sector sector = world.getSector(x, y);
                for(int ty = 0; ty < Sector.HEIGHT; ty++)
                    for(int tx = 0; tx < Sector.WIDTH; tx++)
                        if(sector.getChar(tx, ty) == Letter.START) {
                            int start = (y * Sector.HEIGHT + ty) * columns + x * Sector.WIDTH + tx;
                            feet[start] = true;
                            todo.add(start);
                        }
            }
        spread(open, feet, todo);
        return feet;
    }

    /** What could be reached around two rooms, at most, with a door between them: starts from what is reached
     *  already, and only clears space. */
    private boolean[] reachWithSpaceCleared(boolean[] open, boolean[] reached, int x, int y, Sector[] left, Sector[] right) {
        int columns = width * Sector.WIDTH, rows = height * Sector.HEIGHT;
        boolean[] cleared = open.clone(), feet = reached.clone();
        for(int ty = 0; ty < Sector.HEIGHT; ty++)
            for(int tx = 0; tx < Sector.WIDTH; tx++) {
                int at = (y * Sector.HEIGHT + ty) * columns + x * Sector.WIDTH + tx;
                if(clears(left, tx, ty)) cleared[at] = true;
                if(clears(right, tx, ty)) cleared[at + Sector.WIDTH] = true;
            }

        IntArray todo = new IntArray();
        for(int ty = Math.max(0, y * Sector.HEIGHT - 2); ty < Math.min(rows, (y + 1) * Sector.HEIGHT + 2); ty++)
            for(int tx = Math.max(0, x * Sector.WIDTH - 2); tx < Math.min(columns, (x + 2) * Sector.WIDTH + 2); tx++)
                if(feet[ty * columns + tx]) todo.add(ty * columns + tx);
        spread(cleared, feet, todo);
        return feet;
    }

    /** Whether any of these pieces makes space here. */
    private static boolean clears(Sector[] pieces, int x, int y) {
        for(Sector piece : pieces)
            if(piece.getChar(x, y) != ' ' && isPassable(piece.getChar(x, y))) return true;
        return false;
    }

    /** Carries on from the positions still to do. The player is two tiles tall. */
    private void spread(boolean[] open, boolean[] feet, IntArray todo) {
        int columns = width * Sector.WIDTH;
        while(todo.size > 0) {
            int from = todo.pop(), x = from % columns;
            for(int side = 0; side < 4; side++) {
                if((side == 0 && x == columns - 1) || (side == 1 && x == 0)) continue;
                int to = from + (side == 0 ? 1 : side == 1 ? -1 : side == 2 ? columns : -columns);
                if(to < 0 || to >= open.length || feet[to] || !open[to]) continue;
                if(to + columns < open.length && !open[to + columns]) continue;
                feet[to] = true;
                todo.add(to);
            }
        }
    }

    /** True if the player's feet or head can be on this tile. */
    private boolean isReachedAt(boolean[] feet, int x, int y) {
        int columns = width * Sector.WIDTH;
        return feet[y * columns + x] || (y > 0 && feet[(y - 1) * columns + x]);
    }

    private boolean isReached(boolean[] feet, int x, int y) {
        for(int ty = y * Sector.HEIGHT; ty < (y + 1) * Sector.HEIGHT; ty++)
            for(int tx = x * Sector.WIDTH; tx < (x + 1) * Sector.WIDTH; tx++)
                if(isReachedAt(feet, tx, ty)) return true;
        return false;
    }

    private int countRooms(boolean[] feet) {
        int count = 0;
        for(int y = 0; y < height; y++)
            for(int x = 0; x < width; x++)
                if(getChar(x, y) != Room.NONE && isReached(feet, x, y))
                    count++;
        return count;
    }

    /** The sides on which the hall or shaft at this place gets a door. Rooms of the same kind are open to each other. */
    private int getDoorSides(int x, int y) {
        char room = getChar(x, y), other = room == Room.HALL ? Room.SHAFT : Room.HALL;
        if(room != Room.HALL && room != Room.SHAFT) return 0;
        return (leadsThroughDoor(getChar(x - 1, y), other) ? RoomFile.LEFT : 0)
                | (leadsThroughDoor(getChar(x + 1, y), other) ? RoomFile.RIGHT : 0)
                | (getChar(x, y + 1) == other ? RoomFile.UP : 0)
                | (getChar(x, y - 1) == other ? RoomFile.DOWN : 0);
    }

    private static boolean leadsThroughDoor(char beside, char other) {
        return beside == other || beside == Room.MYSTERY || beside == Room.BOSS;
    }

    /** At random, unless the room's doors only fit one way round. */
    private boolean isMirrored(String name, int x, int y) {
        boolean mirrored = world.random.nextBoolean();
        RoomFile room = RoomFile.get(name);
        int doors = getDoorSides(x, y);
        return !room.takesDoors(doors, mirrored) && room.takesDoors(doors, !mirrored) ? !mirrored : mirrored;
    }

    private String generateSectorName(int x, int y) {
        //the name of the sector will determine which file to use in assets.
        //sectors are separated by hall, shaft, item, start, boss, and dead
        //any sector may be pulled, the tileset and palette are determined at random.
        String name;
        char c = getChar(x, y);
        //determine from this table look up which type of txt map to use
        if(c == Room.START)
            name = "start";
        else if(Character.isLetter(c))
            name = "item" + c;
        else if(c == Room.BOSS)
            name = "boss" + world.index;
        else if(c == Room.SHAFT) {
            name = "shaft";
            if(getChar(x + 1, y) == Room.NONE && getChar(x - 1, y) == Room.NONE
                    && (getChar(x, y + 1) == Room.NONE || getChar(x, y - 1) == Room.NONE))
                name = name.concat("_new");
        } else if(c == Room.HALL) {
            name = "hall";
            if(getChar(x, y + 1) != Room.SHAFT && getChar(x, y - 1) != Room.SHAFT
                    && (getChar(x + 1, y) == Room.NONE || getChar(x - 1, y) == Room.NONE))
                name = name.concat("_new");
        } else
            name = "dead";

        int rooms = getNumberOfMapVariations(name);
        if(rooms == 0) return name;
        int[] weights = new int[rooms];
        int doors = getDoorSides(x, y);
        for(int i = 0; i < rooms; i++) {
            try {
                RoomFile room = RoomFile.get(name + i);
                boolean takesDoors = room.takesDoors(doors, false) || room.takesDoors(doors, true);
                weights[i] = room.fits(world.index) && takesDoors ? room.weight : 0;
            } catch(IllegalArgumentException e) {
                System.out.println("left out a room with a mistake: " + e.getMessage()); //or loading would never end
            }
        }
        return name + pick(weights, world.random);
    }

    /** One of these numbers, where a weight of 2 comes up twice as often as a 1, and a 0 never does. Only how they
     *  compare matters: 100 and 200 give the same as 1 and 2, from the same random numbers. */
    static int pick(int[] weights, Random random) {
        int total = 0;
        int unit = 0; //the largest number that goes into all of them
        for(int weight : weights) {
            total += weight;
            for(int rest = weight; rest != 0; ) {
                int next = unit % rest;
                unit = rest;
                rest = next;
            }
        }
        if(total == 0) return random.nextInt(weights.length); //nothing fits, but the planet needs a room. Tests prevent it
        int left = random.nextInt(total / unit) * unit, choice = 0;
        while(left >= weights[choice]) left -= weights[choice++];
        return choice;
    }

    /** For the trial: every other hall or shaft, on average, becomes a generated one, each in turn. It has random
     *  numbers of its own, so the map and the other rooms stay the same. */
    private String mixInGenerated(String name) {
        if(!name.matches("(hall|shaft)[0-9]+")) return name;
        if(trialRandom == null) {
            trialRandom = new Random(seed);
            nextTrialHall = trialRandom.nextInt(1000);
            nextTrialShaft = trialRandom.nextInt(1000);
        }
        if(trialRandom.nextBoolean()) return name;
        boolean hall = name.startsWith("hall");
        String kind = Cheats.GENERATED_FOLDER + (hall ? "hall" : "shaft");
        int variations = getNumberOfMapVariations(kind);
        return variations == 0 ? name : kind + (hall ? nextTrialHall++ : nextTrialShaft++) % variations;
    }

    private void generateSectors() {
        Sector sector;
        char c;
        for(int y=0; y<height; y++)
            for(int x=0; x<width; x++) {
                sector = world.getSector(x, y);
                c = getChar(x, y);
                int doors = getDoorSides(x, y);
                if(c == Room.SHAFT) {
                    if((doors & RoomFile.RIGHT) != 0) {
                        //addToInventory a door to the right hand side of the sector
                        int var = world.random.nextInt(getNumberOfMapVariations("doorR"));
                        addDoor(sector, "doorR" + var, false, x+1, y);
                    } if((doors & RoomFile.LEFT) != 0) {
                        //addToInventory a door to the left hand side of the sector
                        int var = world.random.nextInt(getNumberOfMapVariations("doorL"));
                        addDoor(sector, "doorL" + var, true, x-1, y);
                    } if((doors & RoomFile.UP) != 0) {
                        //addToInventory a door to the top side of the sector
                        int var = world.random.nextInt(getNumberOfMapVariations("doorU"));
                        sector.addTiles("doorU" + var, false, false);
                    } if((doors & RoomFile.DOWN) != 0) {
                        //addToInventory a door to the bottom side of the sector
                        int var = world.random.nextInt(getNumberOfMapVariations("doorD"));
                        sector.addTiles("doorD" + var, false, false);
                    } if(getChar(x, y+1) == Room.NONE || getChar(x, y+1) == Room.MYSTERY) {
                        //addToInventory a dead end to the top side of the sector
                        int var = world.random.nextInt(getNumberOfMapVariations("deadD"));
                        sector.addTiles("deadD" + var, false, true);
                    } if(getChar(x, y-1) == Room.NONE || getChar(x, y-1) == Room.MYSTERY) {
                        //addToInventory a dead end to the top side of the sector
                        int var = world.random.nextInt(getNumberOfMapVariations("deadD"));
                        sector.addTiles("deadD" + var, false, false);
                    }
                } else if(c == Room.HALL) {
                    if((doors & RoomFile.RIGHT) != 0) {
                        //addToInventory a door to the right hand side of the sector
                        int var = world.random.nextInt(getNumberOfMapVariations("doorR"));
                        addDoor(sector, "doorR" + var, false, x+1, y);
                    } if((doors & RoomFile.LEFT) != 0) {
                        //addToInventory a door to the left hand side of the sector
                        int var = world.random.nextInt(getNumberOfMapVariations("doorL"));
                        addDoor(sector, "doorL" + var, true, x-1, y);
                    } if(getChar(x+1, y) == Room.NONE) {
                        //addToInventory a dead end to the right hand side of the sector
                        int var = world.random.nextInt(getNumberOfMapVariations("deadR"));
                        sector.addTiles("deadR" + var, false, false);
                    } if(getChar(x-1, y) == Room.NONE) {
                        //addToInventory a dead end to the left hand side of the sector
                        int var = world.random.nextInt(getNumberOfMapVariations("deadR"));
                        sector.addTiles("deadR" + var, true, false);
                    } if((doors & RoomFile.UP) != 0) {
                        //addToInventory a door to the top side of the sector
                        int var = world.random.nextInt(getNumberOfMapVariations("doorU"));
                        sector.addTiles("doorU" + var, false, false);
                    } if((doors & RoomFile.DOWN) != 0) {
                        //addToInventory a door to the bottom side of the sector
                        int var = world.random.nextInt(getNumberOfMapVariations("doorD"));
                        sector.addTiles("doorD" + var, false, false);
                    }
                } else if(c == Room.MYSTERY) {
                    if(getChar(x+1, y) == Room.SHAFT || getChar(x+1, y) == Room.HALL) {
                        int var = world.random.nextInt(getNumberOfMapVariations("doorR"));
                        sector.addTiles("doorR" + var, false, false);
                    }
                    if(getChar(x-1, y) == Room.SHAFT || getChar(x-1, y) == Room.HALL) {
                        int var = world.random.nextInt(getNumberOfMapVariations("doorL"));
                        sector.addTiles("doorL" + var, false, false);
                    }
                }
                sector.setOpenness();
            }
    }

    private void generateCharacterMap() {
        sectorCount = 0;
        rewards.clear();
        //make each sector a dead end (denoted by an index of %)
        for(int y=0; y<height; y++)
            Arrays.fill(charMap[y], Room.NONE);

//        printCharacterMap();

        //create a random number of shafts (between 3 & 6) 
        int numShafts = world.random.nextInt(4) + 3;
        int[][] shafts = new int[numShafts][3];
        int minSize = 4, maxSize = 12;
        for(int n=0; n<numShafts; n++) {
            y1 = world.random.nextInt(height - 2) + 1;  //the initial y-value of the shaft
            y2 = 0;
            while(y2 == 0 || Math.abs(y1 - y2) < minSize || Math.abs(y1 - y2) > maxSize)
                y2 = world.random.nextInt(height - 2) + 1; //choose a second y-value that meets the criteria

            //now choose an x-value for the shaft, so that shafts are nicely spaced apart.
            boolean keepTrying = true;
            int oflow = 0;
            while(keepTrying && oflow < OVERFLOW_LIMIT) {
                keepTrying = false;
                x1 = world.random.nextInt(width - 2) + 1;
                for (int m=0; m<n; m++) {
                    int dist = Math.abs(x1 - shafts[m][0]);
                    if(dist < minSize || dist > maxSize) {
                        keepTrying = true;
                    }
                }
                oflow++;
            }
            createShaft(x1, y1, y2);
            shafts[n][0] = x1; //first number stored is the shaft x-value
            shafts[n][1] = Math.min(y1, y2); //then the shaft's smallest y-value
            shafts[n][2] = Math.max(y1, y2); //last the shaft's largest y-value
        }
//        printCharacterMap();

        //now that the shafts are made, lets make some halls
        //first let's make some halls that's connect each shaft
        for(int n=1; n<numShafts; n++) {
            x1 = shafts[n-1][0]; //the previous shaft's x-value
            x2 = shafts[n][0];  //the current shaft's x-value
            int maxY1 = Math.max(shafts[n - 1][1], shafts[n][1]);
            int minY2 = Math.min(shafts[n - 1][2], shafts[n][2]);
            if(minY2 == maxY1) y1 = minY2;
            else y1 = world.random.nextInt(Math.abs(minY2 - maxY1)) + maxY1;
            y1 = Math.min(y1, height - 1); //shafts far above each other could be joined beyond the edge of the map
            if(minY2 < maxY1) {
                createShaft(x1, y1, shafts[n-1][2]);
                createShaft(x2, y1, shafts[n][2]);
            }
            createHall(x1, x2, y1);
        }
//        printCharacterMap();
        //now from each shaft we'll make some more halls at random
        //now and then the shafts leave no space for that many, and then the plan stays smaller
        for(int tries = 0; sectorCount < maxSectors && tries < OVERFLOW_LIMIT; tries++) {
            int n = world.random.nextInt(numShafts);
            x1 = shafts[n][0];
            x2 = 0;
            while(x2 == 0 || Math.abs(x1 - x2) < minSize || Math.abs(x1 - x2) > maxSize)
                x2 = world.random.nextInt(width - 2) + 1;
            y1 = world.random.nextInt(shafts[n][2] - shafts[n][1]) + shafts[n][1];
            createHall(x1, x2, y1);
        }

//        printCharacterMap();

        //Adds the start and the boss, and chooses one key item and one to three smaller upgrades, which Branches finds
        //places for. Room says which letter is which. The lists are only for star systems from before StarDeal.
        Array<Character> special = new Array<Character>();
        //One of the eight places used to be an empty room. The planet's seed picks what takes that place, because removing
        //it, or drawing another random number, would change planets that players already know.
        char[] extra_items = {Room.BALL, Room.BOMBS, Room.WALL_JUMP, Room.MIDASIUM, Room.DOUBLE_JUMP, Room.PHASE_SHOT};
        char extra = extra_items[(int) (seed % extra_items.length)];
        char[] main_items = {Room.MYSTERY, Room.BALL, Room.BOMBS, Room.WALL_JUMP, Room.MIDASIUM, Room.DOUBLE_JUMP, extra, Room.PHASE_SHOT};
        char[] opt_items = {Room.OXYGEN_TANK, Room.MISSILES, Room.ARMOR};
        char[] other = {Room.BOSS};
        special.addAll(Room.START);
        int num_main_items = 1;
        int num_opt_items = world.random.nextInt(3) + 1;
        float prob_other = 1.0f;

        if(world.upgrades != null)
            for(Upgrade upgrade : world.upgrades) rewards.add(upgrade.room); //the star system decided
        else {
            //adds main items to the world by choosing at random
            int i=0;
            while(i < num_main_items) {
                char choice = main_items[world.random.nextInt(main_items.length)];
                if(rewards.contains(choice, false)) continue; //this avoids duplicates
                rewards.add(choice);
                i++;
            }

            //adds optional items to the world by choosing randomly, allows duplicates
            i=0;
            while(i<num_opt_items) {
                rewards.add(opt_items[world.random.nextInt(opt_items.length)]);
                i++;
            }
        }

        //if the probability for a non-item special sector is met, add one at random
        if(world.random.nextFloat() < prob_other)
            special.add(other[world.random.nextInt(other.length)]);

        int oflow = 0; //this overflow variable helps prevent searching for too long
        int addedHalls = 0;
        while(special.size > 0) {
            y1 = world.random.nextInt(height - 2) + 1;
            x1 = world.random.nextInt(width - 2) + 1;
            char c = special.peek();
            if(oflow > OVERFLOW_LIMIT) {
                if(addedHalls++ > MAX_ADDED_HALLS) return; //there's no place for it, so generatePlan draws another plan
                System.out.println(c);
//                printCharacterMap();
                //if we have overstayed our welcome (not enough sectors to addToInventory specials)
                //then we make a new hall on an existing shaft
                int n = world.random.nextInt(numShafts);
                int y = world.random.nextInt(shafts[n][2] - shafts[n][1]) + shafts[n][1];
                x1 = shafts[n][0];
                x2 = 0;
                int over = 0; //this is a second overflow variable
                while(x2 == 0 || Math.abs(x1 - x2) < minSize || Math.abs(x1 - x2) > maxSize) {
                    x2 = world.random.nextInt(width - 2) + 1;
                    if(over > OVERFLOW_LIMIT) {
                        x1 = shafts[world.random.nextInt(numShafts)][0];
                        over = 0;
                    }
                    over++;
                }
                createHall(x1, x2, y);
                oflow = 0;

            } else if(getChar(x1, y1) == Room.NONE && c == Room.START && (getChar(x1-1, y1) == Room.HALL || getChar(x1+1, y1) == Room.HALL)) {
                charMap[y1][x1] = special.pop();
            } else if(getChar(x1, y1) == Room.NONE && c == Room.BOSS && (getChar(x1+1, y1) == Room.HALL ^ getChar(x1-1, y1) == Room.HALL ^ getChar(x1+1, y1) == Room.SHAFT ^ getChar(x1-1, y1) == Room.SHAFT)) {
                charMap[y1][x1] = special.pop();
            } else
                oflow++;  //every time a search fails oflow is increased by one
        }
    }

    /** A boss room has only one door, but halls that are added later can lead through its place. If that makes it the
     *  only link between two parts of the planet, it becomes a hall and the boss moves to the end of a way. Any other
     *  planet is left alone, and no random numbers are drawn for it. */
    private void clearWayPastBoss() {
        int bossX = -1, bossY = -1;
        for(int y = 0; y < height; y++)
            for(int x = 0; x < width; x++)
                if(charMap[y][x] == Room.BOSS) {
                    bossX = x;
                    bossY = y;
                }
        if(bossX < 0) return;

        int around = countLinkedPlaces();
        charMap[bossY][bossX] = Room.HALL;
        if(countLinkedPlaces() <= around + 1) { //only its own place is new
            charMap[bossY][bossX] = Room.BOSS;
            return;
        }

        IntArray places = new IntArray();
        for(int y = 1; y < height - 1; y++)
            for(int x = 1; x < width - 1; x++) {
                if(getChar(x, y) != Room.NONE) continue;
                char left = getChar(x - 1, y), right = getChar(x + 1, y);
                if((left == Room.NONE && (right == Room.HALL || right == Room.SHAFT)) || (right == Room.NONE && (left == Room.HALL || left == Room.SHAFT)))
                    places.add(y * width + x);
            }
        if(places.size == 0) { //not known to happen
            charMap[bossY][bossX] = Room.BOSS;
            return;
        }
        int place = places.get(world.random.nextInt(places.size));
        charMap[place / width][place % width] = Room.BOSS;
    }

    /** How many places on the map can be reached from the start without going through the boss room. */
    private int countLinkedPlaces() {
        boolean[] linked = new boolean[width * height];
        IntArray todo = new IntArray();
        for(int y = 0; y < height; y++)
            for(int x = 0; x < width; x++)
                if(getChar(x, y) == Room.START) {
                    linked[y * width + x] = true;
                    todo.add(y * width + x);
                }

        int count = 0;
        while(todo.size > 0) {
            int from = todo.pop(), x = from % width, y = from / width;
            count++;
            for(int side = 0; side < 4; side++) {
                int nextX = x + (side == 0 ? 1 : side == 1 ? -1 : 0), nextY = y + (side == 2 ? 1 : side == 3 ? -1 : 0);
                char here = getChar(x, y), next = getChar(nextX, nextY);
                if(next == Room.NONE || next == Room.BOSS || linked[nextY * width + nextX]) continue;
                if(!Branches.isLinked(here, next, side >= 2)) continue;
                linked[nextY * width + nextX] = true;
                todo.add(nextY * width + nextX);
            }
        }
        return count;
    }

    private void createHall(int xi, int xt, int y) {
        //Dig the hall out of dead space
        int minX = Math.min(xi, xt);
        int maxX = Math.max(xi, xt);
        for(int x=minX; x<=maxX; x++) {
            if(getChar(x, y) == Room.NONE) {
                charMap[y][x] = Room.HALL;
                sectorCount++;
            }
        }
    }

    private void createShaft(int x, int yi, int yt) {
        //Dig the shaft out of dead space
        int minY = Math.min(yi, yt);
        int maxY = Math.max(yi, yt);
        for(int y=minY; y<=maxY; y++) {
            if (getChar(x, y) == Room.NONE) {
                charMap[y][x] = Room.SHAFT;
                sectorCount++;
            }
        }
    }

    private Sector generateSector(int sectorX, int sectorY, int iterations, int radius, boolean shaft, Algorithm alg) {
        //let's make some noise!
        switch (alg) {
            case RANDOM:
                for(int y = 0; y < Sector.HEIGHT; y++)
                    for(int x = 0; x < Sector.WIDTH; x++)
                        noise[y][x] = world.random.nextInt(9) - 5;

                //for loop for each iteration of smoothing
                for(int i=0; i<iterations; i++)
                    noise = smoothNoise(noise, radius);

                break;
            case TUNNEL:
                for(int y = 0; y < Sector.HEIGHT; y++)
                    for(int x = 0; x < Sector.WIDTH; x++)
                        noise[y][x] = world.random.nextInt(4);

                //for loop for each iteration of smoothing
                for(int i=0; i<iterations; i++)
                    noise = smoothNoise(noise, radius);

                if(shaft) {
                    //we'll choose a random x value to start at and size to make the path
                    int size = world.random.nextInt(Sector.WIDTH - 6) + 4;
                    int xi = (Sector.WIDTH - size) / 2;

                    for(int y=0; y<Sector.HEIGHT; y++) {
                        int nextX = world.random.nextInt(size) + xi - size / 2;
                        while(nextX < 1 || nextX > Sector.WIDTH - 1 - size)
                            nextX = world.random.nextInt(size) + xi - size / 2;

                        xi = nextX;
                        for (int x = xi; x < xi + size; x++)
                            noise[y][x] = -1;
                    }
                } else {
                    //we'll choose a random y value to start at and size to make the path
                    int size = world.random.nextInt(Sector.HEIGHT - 8) + 6;
                    int yi = (Sector.HEIGHT - size) / 2;

                    for(int x=0; x<Sector.WIDTH; x++) {
                        int nextY = -1;
                        while(nextY < 1 || nextY > Sector.HEIGHT - 1 - size)
                            nextY = world.random.nextInt(size) + yi - size / 2;

                        yi = nextY;
                        for (int y = yi; y < yi + size; y++)
                            noise[y][x] = -1;
                    }
                }
                break;
            case SYMMETRIC:
                for(int y = 0; y < Sector.HEIGHT; y++)
                    for(int x = 0; x < Sector.WIDTH/2; x++) {
                        noise[y][x] = world.random.nextInt(9) - 5;
                        noise[y][Sector.WIDTH - 1 - x] = noise[y][x];
                    }

                //for loop for each iteration of smoothing
                for(int i=0; i<iterations; i++)
                    noise = smoothNoise(noise, radius);

                break;
        }

        if(shaft) {
            for (int y = 0; y < Sector.HEIGHT; y++) {
                if(noise[y][0] < 0)
                    noise[y][0] = 1;
                if(noise[y][Sector.WIDTH - 1] < 0)
                    noise[y][Sector.WIDTH - 1] = 1;
            }
        } else {
            for (int x = 0; x < Sector.WIDTH; x++) {
                if(noise[0][x] < 0)
                    noise[0][x] = 1;
                if(noise[Sector.HEIGHT - 1][x] < 0)
                    noise[Sector.HEIGHT - 1][x] = 1;
            }

        }

        //turns the noise into tile indices
        Sector sector = new Sector(sectorX, sectorY);
        if(shaft) sector.name = "generated_shaft";
        else sector.name = "generated_hall";

        for(int y=0; y<Sector.HEIGHT; y++) {
            for (int x = 0; x < Sector.WIDTH; x++) {
                char index;
                if (noise[y][x] < 0) {
                    sector.setChar(' ', x, y);
                    continue;
                } else {
                    float rand = world.random.nextFloat();
                    if (rand < 0.04) index = '@';
                    else if (rand < 0.10) index ='?';
                    else if (rand < 0.15) index = '#';
                    else index = Integer.toString(world.random.nextInt(3) + 1).charAt(0);
                }
                sector.setChar(index, x, y);
            }
        }

        return sector;
    }

    private static int[][] smoothNoise(int[][] n, int radius) {
        int width = n[0].length;
        int height = n.length;
        int[][] noise = new int[height][width];
        int sum, d;

        //loops to check each integer in the 2d array of numbers
        for(int y=0; y<height; y++)
            for(int x=0; x<width; x++) {
                sum = 0; //sum of all neighboring values
                d = 0; //number of neighboring values
                //loops to find the sum of the value's neighbors
                for (int yi = y - radius; yi <= y + radius; yi++)
                    for (int xi = x - radius; xi <= x + radius; xi++)
                        if (xi > 0 && yi > 0 && xi < width - 1 && yi < height - 1) {
                            sum += n[yi][xi];
                            d++;
                        }

                noise[y][x] = sum / d;  //the new noise value is equal to the average of neighbors
            }

        return noise;
    }

    /** Adds a door on one side of a room, leading to the place at x, y. If that's a boss room with no map and there's
     *  only one way into it, the doorway is walled up. Everything else is added as usual, so the critters and upgrades
     *  around it don't change. */
    private void addDoor(Sector sector, String door, boolean left, int x, int y) {
        sector.addTiles(door, false, false);
        if(!isLostBoss(x, y)) return;

        if(!left) world.beforeLostBoss = sector;
        if(waysInto(x, y) > 1) return;

        //only the outermost column, because the space in front of a door can be the way past it
        int edge = left ? 0 : Sector.WIDTH - 1;
        for(int ty = 0; ty < Sector.HEIGHT; ty++)
            if(sector.getChar(edge, ty) == Letter.DOOR || sector.getChar(edge, ty) == Letter.ERASED)
                sector.setChar('1', edge, ty);
    }

    /** True for the place of a boss room that has no map. */
    private boolean isLostBoss(int x, int y) {
        return bossRoomMissing && getChar(x, y) == Room.BOSS;
    }

    /** How many sides the rooms next door leave open: halls and shafts to the sides, shafts above and below. */
    private int waysInto(int x, int y) {
        int ways = 0;
        if(getChar(x - 1, y) == Room.HALL || getChar(x - 1, y) == Room.SHAFT) ways++;
        if(getChar(x + 1, y) == Room.HALL || getChar(x + 1, y) == Room.SHAFT) ways++;
        if(getChar(x, y - 1) == Room.SHAFT) ways++;
        if(getChar(x, y + 1) == Room.SHAFT) ways++;
        return ways;
    }

    /** What goes where a boss room has no map. With one way in it's solid rock. With more, players could pass
     *  through, so it's a bare room with a floor level with the doors, open towards the same neighbours. */
    private Sector replaceBossRoom(int x, int y) {
        Sector sector = new Sector(x, y);
        if(waysInto(x, y) <= 1) return sector;

        boolean left = getChar(x - 1, y) == Room.HALL || getChar(x - 1, y) == Room.SHAFT,
                right = getChar(x + 1, y) == Room.HALL || getChar(x + 1, y) == Room.SHAFT,
                down = getChar(x, y - 1) == Room.SHAFT,
                up = getChar(x, y + 1) == Room.SHAFT;
        for(int ty = 0; ty < Sector.HEIGHT; ty++)
            for(int tx = 0; tx < Sector.WIDTH; tx++) {
                boolean solid = (tx == 0 && !left) || (tx == Sector.WIDTH - 1 && !right)
                        || (ty == Sector.HEIGHT - 1 && !up) || (ty < 5 && !down)
                        //over a shaft there's no floor, only a ledge in front of each door
                        || (ty == 4 && ((left && tx < 3) || (right && tx >= Sector.WIDTH - 3)));
                sector.setChar(solid ? '1' : ' ', tx, ty);
            }
        sector.name = "cavern";
        return sector;
    }

    private char getChar(int x, int y) {
        if(x >= 0 && y >= 0 && x < width && y < height)
            return charMap[y][x];
        else
            return Room.NONE;
    }

    public float getProgress() {
        return progress;
    }

    public enum Algorithm {
        RANDOM, SYMMETRIC, TUNNEL
    }

    @SuppressWarnings("unused")
    private void printCharacterMap() {
        for(int y=height-1; y>=0; y--) {
            for (int x = 0; x < width; x++)
                System.out.print(charMap[y][x]);
            System.out.println();
        }
    }
}
