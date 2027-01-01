package com.shdwfghtr.explore;

import com.badlogic.gdx.utils.IntArray;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;

/**
 * The last step in making a planet. Rooms and the door pieces on top of them sometimes leave a climb that's higher than
 * the player can jump. This adds the few ledges that are missing, so that a player without upgrades can get from the
 * start to the boss, and out of nearly every pit on the way. It also finds out which switches they can shoot. It draws
 * no random numbers, so the rest of the planet, its items and its critters stay the same.
 *
 * On a HEAVY planet it goes by the jump with the Anti-Gravity Field Generator, which feels like STANDARD (#29).
 */
class Climbs {
    private static final char LEDGE = '7';
    private static final int MAX_LEDGES = 80, MAX_TRIES = 60, MAX_BRANCHES = 3, MAX_PIT = 3,
            DETOUR = 40; //in the measure of createDistance
    /** How many times the pits of one planet may be worked on: each pit that's looked at and each ledge that's tried
     *  counts as one. It's counted and not timed, so the same seed gives the same planet on every device. The way to the
     *  boss has no such limit. */
    private static final int MAX_PIT_WORK = 120, MAX_BRANCH_WORK = 25; //the same for ledges on the ways into branches
    private static final int SHOT = 3; //tiles a shot surely flies, without upgrades
    private static final int FAR = Integer.MAX_VALUE;
    private static final int REACH = 4; //rows above the player's feet that a jump surely gets to
    private static final int GOLD_FAR = 16; //tiles from a pit in which gold blocks may have to go

    private static final int[][] SIDES = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};

    private final World world;
    private final int columns, rows;
    private char[][] tiles;
    private JumpMap map;
    private int triesLeft, nearestYet, workLeft = FAR;
    private int detour; //how much further from the goal than the player already gets a ledge may be
    int added; //ledges
    private int goldGoal; //how many blocks the planet should have
    private final HashSet<Integer> gold = new HashSet<Integer>(); //the blocks that were added, by column and row
    private final HashMap<Integer, Character> ground = new HashMap<Integer, Character>(); //what was there before each of them
    private JumpMap without, with; //the same planet without its gold blocks and with them, and the tiles of each
    private char[][] goneBefore, goldBefore;

    Climbs(World world) {
        this.world = world;
        columns = world.getWidth() * Sector.WIDTH;
        rows = world.getHeight() * Sector.HEIGHT;
        tiles = new char[rows][columns];
        for(int y = 0; y < rows; y++)
            for(int x = 0; x < columns; x++)
                tiles[y][x] = getSector(x, y).getChar(x % Sector.WIDTH, y % Sector.HEIGHT);
        map = new JumpMap(tiles, World.GRAVITY * Math.min(world.gravity, World.STANDARD_GRAVITY));
    }

    /** @param branches the player should get into these too */
    void addLedges(Branches branches) {
        ArrayList<JumpMap.Floor> start = getStart(map);
        if(start.isEmpty()) return;
        int boss = find(Letter.BOSS);
        if(boss >= 0) connectTo(start, boss);
        if(world.upgrades != null) //the star map shows these, so they have to be there for the taking
            for(int y = 0; y < rows; y++)
                for(int x = 0; x < columns; x++)
                    if(isMajorUpgrade(x, y) && !isRoomReached(map.reachFrom(getStart(map)), y * columns + x))
                        connectTo(getStart(map), y * columns + x);
        workLeft = MAX_BRANCH_WORK;
        for(int i = 0; i < branches.ends.size; i++) {
            connectToRoom(branches.before.get(i));
            connectToRoom(branches.ends.get(i));
        }
        addWaysOut(boss);
    }

    /** Adds ledges until the player can get to the room of this tile, if that's possible. */
    private void connectTo(ArrayList<JumpMap.Floor> start, int goal) {
        int[][] distance = createDistance();
        distance[goal / columns][goal % columns] = 0;
        connectTo(start, getRoom(goal % columns, goal / columns), distance);
    }

    /** The same for a room where any place will do. */
    private void connectToRoom(int number) {
        ArrayList<JumpMap.Floor> start = getStart(map);
        int left = number % world.getWidth() * Sector.WIDTH, bottom = number / world.getWidth() * Sector.HEIGHT;
        if(isRoomReached(map.reachFrom(start), bottom * columns + left)) return;
        int[][] distance = createDistance();
        for(int y = bottom; y < bottom + Sector.HEIGHT; y++)
            for(int x = left; x < left + Sector.WIDTH; x++)
                if(isOpen(x, y)) distance[y][x] = 0;
        connectTo(start, number, distance);
    }

    private void connectTo(ArrayList<JumpMap.Floor> start, int number, int[][] distance) {
        HashSet<Integer> room = new HashSet<Integer>();
        room.add(number);
        spread(distance);
        //some ways start by going back a little, which is only tried when the straight search fails
        if(!connect(start, distance, room, null)) {
            detour = DETOUR;
            connect(start, distance, room, null);
            detour = 0;
        }
    }

    /** Not the bombs: they're behind a gap that only the ball fits through, and are of no use without it. */
    private boolean isMajorUpgrade(int x, int y) {
        char tile = tiles[y][x];
        for(Upgrade upgrade : world.upgrades)
            if(upgrade.isMajor() && upgrade != Upgrade.BOMBS && upgrade.room == tile
                    && getSector(x, y).getItem() == upgrade.room) return true;
        return false;
    }

    /** Wherever the player can get to, they must be able to get on to the boss or back to the start, except where an
     *  item is the way out. */
    private void addWaysOut(int boss) {
        HashSet<Integer> givenUp = new HashSet<Integer>();
        workLeft = MAX_PIT_WORK;
        while(added < MAX_LEDGES && workLeft-- > 0) {
            ArrayList<JumpMap.Floor> start = getStart(map), reached = map.reachFrom(start);
            HashSet<JumpMap.Floor> fine = getFine(map, start, reached, boss);

            JumpMap.Floor stuck = null;
            for(JumpMap.Floor floor : reached)
                if(!fine.contains(floor) && !givenUp.contains(getKey(floor)) && !isItemWayOut(getMiddle(floor), floor.row))
                    if(stuck == null || floor.row > stuck.row) stuck = floor; //from the top down, as others may lead there
            if(stuck == null) return;

            int[][] distance = createDistance();
            for(JumpMap.Floor floor : fine)
                for(int x = floor.from / JumpMap.PER_TILE; x <= (floor.to + JumpMap.BODY) / JumpMap.PER_TILE && x < columns; x++)
                    if(isOpen(x, floor.row)) distance[floor.row][x] = 0;
            spread(distance);

            char[][] before = copy(tiles);
            JumpMap mapBefore = map;
            int addedBefore = added, rooms = countRooms(reached);
            ArrayList<JumpMap.Floor> from = new ArrayList<JumpMap.Floor>();
            from.add(stuck);
            boolean out = connect(from, distance, null, fine) || fillUp(stuck);
            ArrayList<JumpMap.Floor> now = map.reachFrom(getStart(map));
            if(!out || countRooms(now) < rooms || (boss >= 0 && isRoomReached(reached, boss) && !isRoomReached(now, boss))) {
                givenUp.add(getKey(stuck));
                added = addedBefore;
                restore(before, mapBefore);
            }
        }
    }

    /** A pit that's too narrow for a ledge gets one tile less deep. The rest of it, if any, is looked at next. */
    private boolean fillUp(JumpMap.Floor floor) {
        int left = floor.from / JumpMap.PER_TILE, right = (floor.to + JumpMap.BODY - 1) / JumpMap.PER_TILE;
        while(left <= right && !canHoldLedge(left, floor.row)) left++;
        while(left <= right && !canHoldLedge(right, floor.row)) right--;
        if(left > right || right - left >= MAX_PIT) return false;
        ArrayList<int[]> changed = new ArrayList<int[]>();
        for(int x = left; x <= right; x++)
            if(canHoldLedge(x, floor.row)) {
                setTile(x, floor.row, LEDGE);
                changed.add(new int[]{floor.row, x});
            }
        map = new JumpMap(map, tiles, changed);
        added++;
        return true;
    }

    /** Adds ledges until they reach one of the rooms or floors. Without success the planet is left as it was. */
    private boolean connect(ArrayList<JumpMap.Floor> from, int[][] distance, HashSet<Integer> rooms, HashSet<JumpMap.Floor> goals) {
        HashSet<Integer> goalKeys = new HashSet<Integer>();
        if(goals != null)
            for(JumpMap.Floor goal : goals) goalKeys.add(getKey(goal));
        nearestYet = FAR;
        triesLeft = MAX_TRIES; //since it last got nearer
        return connectFrom(from, distance, rooms, goalKeys);
    }

    /** Each ledge is as far on the way as the player can jump. If that leads nowhere, the next best place is tried. */
    private boolean connectFrom(ArrayList<JumpMap.Floor> from, int[][] distance, HashSet<Integer> rooms, HashSet<Integer> goals) {
        ArrayList<JumpMap.Floor> reached = map.reachFrom(from);
        for(JumpMap.Floor floor : reached)
            if((rooms != null && rooms.contains(getRoom(floor))) || goals.contains(getKey(floor))) return true;

        int nearest = getDistance(reached, distance), roomsBefore = countRooms(reached);
        if(nearest < nearestYet) {
            nearestYet = nearest;
            triesLeft = MAX_TRIES;
        }
        JumpMap mapBefore = map;
        int branches = 0;
        for(int[] place : findPlaces(reached, distance, nearest))
            for(int width = 2; width > 0; width--) {
                if(triesLeft <= 0 || workLeft <= 0 || branches == MAX_BRANCHES) return false;
                int x = place[1], y = place[2], other = x;
                if(width == 2) {
                    boolean left = canHoldLedge(x - 1, y), right = canHoldLedge(x + 1, y);
                    if(!left && !right) continue;
                    other = right && (isWall(x - 1, y) || !left) ? x + 1 : left ? x - 1 : x + 1;
                }
                triesLeft--;
                workLeft--;
                char old = tiles[y][x], oldOther = tiles[y][other];
                setTile(x, y, LEDGE);
                setTile(other, y, LEDGE);
                ArrayList<int[]> changed = new ArrayList<int[]>();
                changed.add(new int[]{y, x});
                changed.add(new int[]{y, other});
                map = new JumpMap(mapBefore, tiles, changed);
                ArrayList<JumpMap.Floor> starts = new ArrayList<JumpMap.Floor>();
                for(JumpMap.Floor floor : from) {
                    JumpMap.Floor same = map.getFloor(floor.row, floor.from);
                    if(same == null) same = map.getFloor(floor.row + 1, floor.from); //the ledge fills up a narrow pit
                    if(same != null) starts.add(same);
                }
                ArrayList<JumpMap.Floor> now = map.reachFrom(starts);
                //a new ledge mustn't close the way it's meant to help with, so the distances are worked out again
                int[][] distanceNow = starts.size() == from.size() && getDistance(now, distance) < nearest
                        && countRooms(now) >= roomsBefore ? respread(distance) : null;
                if(distanceNow != null && getDistance(now, distanceNow) < nearest) {
                    added++;
                    branches++;
                    if(connectFrom(starts, distanceNow, rooms, goals)) return true;
                    added--;
                }
                setTile(x, y, old);
                setTile(other, y, oldOther);
                map = mapBefore;
            }
        return false;
    }

    /** Where the player could land on a ledge that's nearer to the goal. The best place is first. */
    private ArrayList<int[]> findPlaces(ArrayList<JumpMap.Floor> reached, int[][] distance, int nearest) {
        long[][] air = map.createAir();
        for(JumpMap.Floor floor : reached) map.addAir(floor, air);
        ArrayList<int[]> places = new ArrayList<int[]>(); //how good each one is, and where
        for(int y = 1; y < rows - 2; y++)
            for(int x = 0; x < columns; x++)
                if(distance[y + 1][x] < nearest + detour && canHoldLedge(x, y) && map.canLandOn(air, x, y)) {
                    //a ledge on a wall looks better than one in the air, and leaves more space to jump past it
                    int score = distance[y + 1][x] + (isWall(x - 1, y) || isWall(x + 1, y) ? 0 : 5);
                    //an item room is meant to be hard to leave without its item
                    if(isItemRoom(x, y)) score += 8;
                    places.add(new int[]{score, x, y});
                }
        Collections.sort(places, new Comparator<int[]>() {
            @Override
            public int compare(int[] a, int[] b) {
                return a[0] - b[0];
            }
        });
        return places;
    }

    // ---- switches --------------------------------------------------------

    /** Which tiles that may become a switch can be shot by a player who hasn't opened any locked door yet, and can still
     *  get back to the start. */
    HashSet<Integer> findSwitchSpots() {
        char[][] closed = copy(tiles);
        ArrayList<int[]> doors = new ArrayList<int[]>();
        for(int y = 0; y < rows; y++)
            for(int x = 0; x < columns; x++)
                if(tiles[y][x] == Letter.DOOR && world.isLockable(x / Sector.WIDTH, y / Sector.HEIGHT, x % Sector.WIDTH, y % Sector.HEIGHT))
                    for(int i = 0; i < 6; i++) //a door is 2 tiles wide and 3 high
                        if(x + i % 2 < columns && y + i / 2 < rows) {
                            closed[y + i / 2][x + i % 2] = Letter.SHUT;
                            doors.add(new int[]{y + i / 2, x + i % 2});
                        }
        JumpMap locked = new JumpMap(map, closed, doors);
        ArrayList<JumpMap.Floor> start = getStart(locked), reached = locked.reachFrom(start);
        HashSet<JumpMap.Floor> fine = leadingTo(locked, reached, new HashSet<JumpMap.Floor>(start));
        boolean[][] standing = new boolean[rows][columns];
        for(JumpMap.Floor floor : fine)
            for(int x = floor.from; x <= floor.to; x++) standing[floor.row][(x + JumpMap.BODY / 2) / JumpMap.PER_TILE] = true;

        HashSet<Integer> spots = new HashSet<Integer>();
        for(int y = 2; y < rows - 1; y++)
            for(int x = 0; x < columns; x++)
                if(closed[y][x] == Letter.SWITCH && canBeShot(closed, standing, x, y)) spots.add(y * columns + x);
        return spots;
    }

    private boolean canBeShot(char[][] closed, boolean[][] standing, int x, int y) {
        if(standing[y + 1][x]) return true; //jump, and shoot down
        for(int i = 1; i <= SHOT + 1; i++) { //shoot up. The player's head is in the row above their feet
            if(y - i < 1 || Tile.isSolid(closed[y - i][x])) break;
            if(standing[y - i][x]) return true;
        }
        for(int side = -1; side <= 1; side += 2)
            for(int i = 1; i <= SHOT; i++) {
                int from = x + side * i;
                if(from < 0 || from >= columns || Tile.isSolid(closed[y][from])) break;
                //standing, or up to 2 tiles higher in a jump straight up
                for(int feet = y - 1; feet >= Math.max(1, y - 3) && !Tile.isSolid(closed[feet][from]); feet--)
                    if(standing[feet][from] && !Tile.isSolid(closed[y + 1][from])) return true;
            }
        return false;
    }

    // ---- gold ------------------------------------------------------------

    /** Broken gold blocks never come back. Where the player couldn't get out again without them, or on to the boss, they
     *  become breakable blocks without gold, which do come back, or the ground that addGold made them from. So does gold
     *  that addGold put into the floor of a hollow, if the deeper hollow could only be left by way of a breakable block.
     *  Returns those, by column and row like addGold. */
    HashSet<Integer> replaceNeededGold() {
        HashSet<Integer> replaced = new HashSet<Integer>();
        int boss = find(Letter.BOSS);
        HashSet<Integer> stuckBefore = new HashSet<Integer>();
        for(JumpMap.Floor floor : getStuck(map, boss)) stuckBefore.add(getRoom(floor));
        if(without == null) { //the map fits the tiles, as the first time is before addGold
            without = with = map;
            goneBefore = goldBefore = copy(tiles);
        }
        for(int near = 2; near <= GOLD_FAR; near *= 2) {
            char[][] gone = new char[rows][], now = copy(tiles);
            for(int y = 0; y < rows; y++) gone[y] = new String(tiles[y]).replace('@', ' ').toCharArray();
            //most of the jumps are the same as the last time, which saves working them out
            without = update(without, goneBefore, gone);
            goneBefore = gone;
            boolean fine = replaceGoldNear(getStuck(without, boss), stuckBefore, near, false, replaced);
            if(!gold.isEmpty()) {
                with = update(with, goldBefore, now);
                goldBefore = now;
                fine &= replaceGoldNear(getStuck(with, boss), stuckBefore, near, true, replaced);
            }
            if(fine) break;
        }
        gold.removeAll(replaced);
        //map is still the one from before addGold, which is right because breaking the gold that's left opens no new pit
        return replaced;
    }

    /** The jumps with these tiles.
     *  @param old from the last time, with the tiles of then */
    private JumpMap update(JumpMap old, char[][] before, char[][] now) {
        ArrayList<int[]> changed = new ArrayList<int[]>();
        for(int y = 0; y < rows; y++)
            for(int x = 0; x < columns; x++)
                if(now[y][x] != before[y][x]) changed.add(new int[]{y, x});
        return new JumpMap(old, now, changed);
    }

    /** Returns false if the player is stuck in a room where they weren't before.
     *  @param onlyAdded leaves the gold alone that was drawn in the room */
    private boolean replaceGoldNear(ArrayList<JumpMap.Floor> stuck, HashSet<Integer> stuckBefore, int near, boolean onlyAdded, HashSet<Integer> replaced) {
        boolean fine = true;
        for(JumpMap.Floor floor : stuck) {
            if(stuckBefore.contains(getRoom(floor))) continue; //that has another reason
            fine = false;
            int left = floor.from / JumpMap.PER_TILE - near, right = floor.to / JumpMap.PER_TILE + near;
            for(int y = Math.max(0, floor.row - near); y < Math.min(rows, floor.row + near); y++)
                for(int x = Math.max(0, left); x <= Math.min(columns - 1, right); x++)
                    if(tiles[y][x] == '@') {
                        Character before = ground.get(y * columns + x);
                        if(before == null && onlyAdded) continue;
                        setTile(x, y, before == null ? '#' : before); //what addGold added becomes ground again
                        replaced.add(y * columns + x);
                    }
        }
        return fine;
    }

    /** Where the player can get to, but neither back from nor on to the boss. Places where an item is the way out don't count. */
    private ArrayList<JumpMap.Floor> getStuck(JumpMap map, int boss) {
        ArrayList<JumpMap.Floor> start = getStart(map), reached = map.reachFrom(start), stuck = new ArrayList<JumpMap.Floor>();
        HashSet<JumpMap.Floor> fine = getFine(map, start, reached, boss);
        for(JumpMap.Floor floor : reached)
            if(!fine.contains(floor) && !isItemWayOut(getMiddle(floor), floor.row)) stuck.add(floor);
        return stuck;
    }

    /** Of the floors that the player can get to, those with a way on to the boss or back to the start. */
    private HashSet<JumpMap.Floor> getFine(JumpMap map, ArrayList<JumpMap.Floor> start, ArrayList<JumpMap.Floor> reached, int boss) {
        HashSet<JumpMap.Floor> goals = new HashSet<JumpMap.Floor>(start);
        for(JumpMap.Floor floor : reached)
            if(boss >= 0 && getRoom(floor) == getRoom(boss % columns, boss / columns)) goals.add(floor);
        return leadingTo(map, reached, goals);
    }

    /** Turns some ground into gold blocks, where a player without upgrades can stand and shoot it, and get away again. Each one
     *  has solid ground behind and beside it, so breaking it opens no new way. Returns where they
     *  are, with those from earlier calls. A later call makes up for the ones that replaceNeededGold took away.
     *  @param seed of the planet. Each place draws its own number from it, so a change in one room moves little gold in the others
     *  @param branches get theirs first, unless the upgrade there is reward enough */
    HashSet<Integer> addGold(final long seed, Branches branches) {
        ArrayList<JumpMap.Floor> start = getStart(map), reached = map.reachFrom(start);
        int boss = find(Letter.BOSS), blocks = 0;
        for(char[] row : tiles)
            for(char c : row)
                if(c == Letter.GOLD) blocks++;
        if(goldGoal == 0) goldGoal = Math.max(blocks + Economy.MORE_BLOCKS, Economy.GOLD_BLOCKS);
        ArrayList<Integer> places = new ArrayList<Integer>();
        HashSet<JumpMap.Floor> fine = getFine(map, start, reached, boss);
        for(JumpMap.Floor floor : fine) {
            if(boss >= 0 && getRoom(floor) == getRoom(boss % columns, boss / columns)) continue;
            for(int x = (floor.from + JumpMap.BODY / 2) / JumpMap.PER_TILE; x <= (floor.to + JumpMap.BODY / 2) / JumpMap.PER_TILE; x++) {
                //a wall in front of the gun, or the floor, to jump and shoot down at
                int[][] around = {{x - 1, floor.row + 1}, {x + 1, floor.row + 1}, {x, floor.row - 1}};
                for(int[] place : around)
                    if(canBeGold(place[0], place[1], true) && !places.contains(place[1] * columns + place[0]))
                        places.add(place[1] * columns + place[0]);
            }
        }
        Collections.sort(places, new Comparator<Integer>() {
            @Override
            public int compare(Integer a, Integer b) {
                int order = Long.compare(draw(a), draw(b));
                return order != 0 ? order : a.compareTo(b);
            }

            private long draw(int place) { return PlaceSeed.at(seed, place % columns, place / columns); }
        });
        for(int i = 0; i < branches.ends.size; i++) {
            if(hasReward(branches.ends.get(i), reached, fine)) continue;
            int end = branches.ends.get(i), before = branches.before.get(i), left = Economy.BRANCH_BLOCKS;
            for(int place : gold)
                if(getRoom(place % columns, place / columns) == end || getRoom(place % columns, place / columns) == before) left--;
            left = turnToGold(places, end, left);
            left = turnToGold(places, before, left); //what doesn't fit
            pileUpGold(fine, before, pileUpGold(fine, end, left));
        }
        blocks = 0;
        for(char[] row : tiles)
            for(char c : row)
                if(c == Letter.GOLD) blocks++;
        turnToGold(places, -1, goldGoal - blocks);
        return gold;
    }

    /** Returns how many didn't fit.
     *  @param room only there, or anywhere if it's -1 */
    private int turnToGold(ArrayList<Integer> places, int room, int count) {
        for(int i = 0; i < places.size() && count > 0; i++) {
            int x = places.get(i) % columns, y = places.get(i) / columns;
            if(room >= 0 && getRoom(x, y) != room) continue;
            if(ground.containsKey(places.get(i))) continue; //already gold, or was and mustn't be
            if(!canBeGold(x, y, room >= 0)) continue; //the one before may be next to it
            ground.put(places.get(i), tiles[y][x]);
            setTile(x, y, Letter.GOLD);
            gold.add(places.get(i));
            count--;
        }
        return count;
    }

    /** Puts gold blocks on the ground of a room, one or two high. Without them the room is as it was. Returns how many
     *  didn't fit. */
    private int pileUpGold(HashSet<JumpMap.Floor> fine, int room, int count) {
        if(count == 0) return 0;
        int left = room % world.getWidth() * Sector.WIDTH, bottom = room / world.getWidth() * Sector.HEIGHT;
        for(int layer = 0; layer < 2; layer++)
            for(int y = Math.max(1, bottom); y < bottom + Sector.HEIGHT - 3; y++)
                for(int x = left + 2; x < left + Sector.WIDTH - 2 && count > 0; x++) {
                    if(tiles[y + layer][x] != ' ' || isDoor(x, y + layer) || ground.containsKey((y + layer) * columns + x)) continue;
                    if(layer == 0 ? !isWall(x, y - 1) || !isStoodOn(fine, x, y) : tiles[y][x] != Letter.GOLD || !gold.contains(y * columns + x)) continue;
                    ground.put((y + layer) * columns + x, ' ');
                    setTile(x, y + layer, Letter.GOLD);
                    gold.add((y + layer) * columns + x);
                    count--;
                }
        return count;
    }

    private static boolean isStoodOn(HashSet<JumpMap.Floor> floors, int x, int y) {
        for(JumpMap.Floor floor : floors)
            if(floor.row == y && floor.from < (x + 1) * JumpMap.PER_TILE && floor.to + JumpMap.BODY > x * JumpMap.PER_TILE) return true;
        return false;
    }

    /** Whether this room has an upgrade that a player without any can take. They must be able to carry a smaller one back
     *  out. A major one can be the way out itself.
     *  @param fine the floors that lead back to the start or on to the boss */
    private boolean hasReward(int room, ArrayList<JumpMap.Floor> reached, HashSet<JumpMap.Floor> fine) {
        int left = room % world.getWidth() * Sector.WIDTH, bottom = room / world.getWidth() * Sector.HEIGHT;
        if(!isItemRoom(left, bottom)) return false;
        char item = getSector(left, bottom).getItem();
        for(int y = bottom; y < bottom + Sector.HEIGHT; y++)
            for(int x = left; x < left + Sector.WIDTH; x++)
                if(tiles[y][x] == item) {
                    boolean small = item == Room.OXYGEN_TANK || item == Room.MISSILES || item == Room.ARMOR;
                    for(JumpMap.Floor floor : reached)
                        if((!small || fine.contains(floor)) && touches(floor, x, y)) return true;
                }
        return false;
    }

    /** Whether the player touches this tile, standing on this floor or in a jump straight up. */
    private boolean touches(JumpMap.Floor floor, int x, int y) {
        if(floor.row > y || floor.row < y - REACH || floor.from >= (x + 1) * JumpMap.PER_TILE || floor.to + JumpMap.BODY <= x * JumpMap.PER_TILE) return false;
        for(int row = floor.row; row < y; row++)
            if(Tile.isSolid(tiles[row][x])) return false;
        return true;
    }

    /** Whether it's plain ground, open on one side only.
     *  @param inRows whether it may be a pipe too, and have other gold beside it that's open on the same side, which
     *                leaves a shallow hollow. That's for branches, where many blocks have to fit into little space */
    private boolean canBeGold(int x, int y, boolean inRows) {
        if(x < 1 || y < 1 || x >= columns - 1 || y >= rows - 1) return false;
        if(!Character.isDigit(tiles[y][x]) && tiles[y][x] != Wildcards.WILDCARD && !(inRows && "-|".indexOf(tiles[y][x]) >= 0)) return false;
        int[] open = null;
        for(int[] side : SIDES) {
            if(isDoor(x + side[0], y + side[1])) return false;
            if(Tile.isSolid(tiles[y + side[1]][x + side[0]])) continue;
            if(open != null) return false;
            open = side;
        }
        if(open == null) return false;
        for(int[] side : SIDES) {
            int nextX = x + side[0], nextY = y + side[1];
            if(side == open || !JumpMap.isFragile(tiles[nextY][nextX])) continue;
            boolean behind = side[0] == -open[0] && side[1] == -open[1];
            if(!inRows || behind || tiles[nextY][nextX] != '@' || !isPlainGold(nextX, nextY, open)) return false;
        }
        return true;
    }

    /** Whether this gold is open on that side, with solid ground behind it. */
    private boolean isPlainGold(int x, int y, int[] open) {
        return x > 0 && y > 0 && x < columns - 1 && y < rows - 1
                && !Tile.isSolid(tiles[y + open[1]][x + open[0]]) && isWall(x - open[0], y - open[1]);
    }

    // ---- the map ---------------------------------------------------------

    private Sector getSector(int x, int y) {
        return world.getSector(x / Sector.WIDTH, y / Sector.HEIGHT);
    }

    private void setTile(int x, int y, char c) {
        tiles[y][x] = c;
        getSector(x, y).setChar(c, x % Sector.WIDTH, y % Sector.HEIGHT);
    }

    private void restore(char[][] before, JumpMap mapBefore) {
        for(int y = 0; y < rows; y++)
            for(int x = 0; x < columns; x++)
                if(tiles[y][x] != before[y][x]) setTile(x, y, before[y][x]);
        map = mapBefore;
    }

    private static char[][] copy(char[][] tiles) {
        char[][] copy = new char[tiles.length][];
        for(int y = 0; y < copy.length; y++) copy[y] = tiles[y].clone();
        return copy;
    }

    private int find(char c) {
        for(int y = 0; y < rows; y++)
            for(int x = 0; x < columns; x++)
                if(tiles[y][x] == c) return y * columns + x;
        return -1;
    }

    private ArrayList<JumpMap.Floor> getStart(JumpMap map) {
        ArrayList<JumpMap.Floor> start = new ArrayList<JumpMap.Floor>();
        int at = find(Letter.START);
        JumpMap.Floor floor = at < 0 ? null : map.getFloorUnder(at % columns, at / columns);
        if(floor != null) start.add(floor);
        return start;
    }

    private boolean isPassable(int x, int y) {
        if(x < 0 || y < 0 || x >= columns || y >= rows) return false;
        return JumpMap.isFragile(tiles[y][x]) || !Tile.isSolid(tiles[y][x]);
    }

    /** True if there's space for the player, with their feet here. */
    private boolean isOpen(int x, int y) {
        return isPassable(x, y) && isPassable(x, y + 1);
    }

    private boolean isWall(int x, int y) {
        return x < 0 || x >= columns || (Tile.isSolid(tiles[y][x]) && !JumpMap.isFragile(tiles[y][x]));
    }

    private boolean canHoldLedge(int x, int y) {
        return x >= 0 && x < columns && Character.isWhitespace(tiles[y][x]) && isOpen(x, y + 1)
                && tiles[y - 1][x] != Letter.DOOR && tiles[y + 1][x] != Letter.DOOR && !isDoor(x, y);
    }

    /** Doors cover the tiles above and to the right of their letter as well. */
    private boolean isDoor(int x, int y) {
        for(int dy = 0; dy < 3; dy++)
            for(int dx = 0; dx < 3; dx++)
                if(x - dx >= 0 && y - dy >= 0 && tiles[y - dy][x - dx] == Letter.DOOR) return true;
        return false;
    }

    private int getRoom(int x, int y) {
        return y / Sector.HEIGHT * world.getWidth() + x / Sector.WIDTH;
    }

    private int getRoom(JumpMap.Floor floor) {
        return getRoom(getMiddle(floor), floor.row);
    }

    private static int getMiddle(JumpMap.Floor floor) {
        return (floor.from + floor.to + JumpMap.BODY) / 2 / JumpMap.PER_TILE;
    }

    private int getKey(JumpMap.Floor floor) {
        return floor.row * columns * JumpMap.PER_TILE + floor.from;
    }

    private boolean isItemRoom(int x, int y) {
        return getSector(x, y).isKind("item");
    }

    /** In the rooms of the ball, the bombs, the wall jump and the double jump. The others don't help anyone out of a pit. */
    private boolean isItemWayOut(int x, int y) {
        return "CBWJ".indexOf(getSector(x, y).getItem()) >= 0;
    }

    private int countRooms(ArrayList<JumpMap.Floor> floors) {
        HashSet<Integer> rooms = new HashSet<Integer>();
        for(JumpMap.Floor floor : floors) rooms.add(getRoom(floor));
        return rooms.size();
    }

    private boolean isRoomReached(ArrayList<JumpMap.Floor> floors, int tile) {
        for(JumpMap.Floor floor : floors)
            if(getRoom(floor) == getRoom(tile % columns, tile / columns)) return true;
        return false;
    }

    /** Of these floors, the ones from which a goal can be reached. */
    private static HashSet<JumpMap.Floor> leadingTo(JumpMap map, ArrayList<JumpMap.Floor> floors, HashSet<JumpMap.Floor> goals) {
        HashMap<JumpMap.Floor, ArrayList<JumpMap.Floor>> back = new HashMap<JumpMap.Floor, ArrayList<JumpMap.Floor>>();
        for(JumpMap.Floor floor : floors)
            for(JumpMap.Floor next : map.explore(floor)) {
                if(!back.containsKey(next)) back.put(next, new ArrayList<JumpMap.Floor>());
                back.get(next).add(floor);
            }
        HashSet<JumpMap.Floor> fine = new HashSet<JumpMap.Floor>(goals);
        ArrayList<JumpMap.Floor> todo = new ArrayList<JumpMap.Floor>(goals);
        for(int i = 0; i < todo.size(); i++)
            if(back.containsKey(todo.get(i)))
                for(JumpMap.Floor floor : back.get(todo.get(i)))
                    if(fine.add(floor)) todo.add(floor);
        return fine;
    }

    // ---- how far it is ---------------------------------------------------

    private int[][] createDistance() {
        int[][] distance = new int[rows][columns];
        for(int[] row : distance) Arrays.fill(row, FAR);
        return distance;
    }

    /** Fills in how far it is from everywhere to the places that are 0, through space that's high enough. The middle of
     *  a wide space is better for jumping than along a wall, so it counts as shorter. */
    private void spread(int[][] distance) {
        boolean[][] open = new boolean[rows][columns + 2]; //with a closed column on both sides
        for(int y = 0; y < rows; y++)
            for(int x = 0; x < columns; x++) open[y][x + 1] = isOpen(x, y);
        ArrayList<IntArray> todo = new ArrayList<IntArray>(); //the places at each distance
        todo.add(new IntArray());
        for(int y = 0; y < rows; y++)
            for(int x = 0; x < columns; x++)
                if(distance[y][x] == 0) todo.get(0).add(y * columns + x);
        for(int steps = 0; steps < todo.size(); steps++)
            for(int i = 0; i < todo.get(steps).size; i++) {
                int fromX = todo.get(steps).get(i) % columns, fromY = todo.get(steps).get(i) / columns;
                if(distance[fromY][fromX] != steps) continue;
                for(int side = 0; side < 4; side++) {
                    int x = fromX + (side == 0 ? 1 : side == 1 ? -1 : 0), y = fromY + (side == 2 ? 1 : side == 3 ? -1 : 0);
                    if(y < 0 || y >= rows || !open[y][x + 1]) continue;
                    int total = steps + 1 + (open[y][x] ? 0 : 1) + (open[y][x + 2] ? 0 : 1);
                    if(total >= distance[y][x]) continue;
                    distance[y][x] = total;
                    while(todo.size() <= total) todo.add(new IntArray());
                    todo.get(total).add(y * columns + x);
                }
            }
    }

    /** The same after some tiles were changed. */
    private int[][] respread(int[][] old) {
        int[][] distance = createDistance();
        for(int y = 0; y < rows; y++)
            for(int x = 0; x < columns; x++)
                //the boss may hang from a ceiling, where the player wouldn't fit
                if(old[y][x] == 0 && (isOpen(x, y) || tiles[y][x] == Letter.BOSS)) distance[y][x] = 0;
        spread(distance);
        return distance;
    }

    private int getDistance(ArrayList<JumpMap.Floor> floors, int[][] distance) {
        int nearest = FAR;
        for(JumpMap.Floor floor : floors)
            for(int x = floor.from / JumpMap.PER_TILE; x <= (floor.to + JumpMap.BODY) / JumpMap.PER_TILE && x < columns; x++)
                if(Tile.isSolid(tiles[floor.row - 1][x])) //not where only a foot sticks out
                    nearest = Math.min(nearest, distance[floor.row][x]);
        return nearest;
    }
}
