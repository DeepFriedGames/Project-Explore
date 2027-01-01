package com.shdwfghtr.explore;

import com.shdwfghtr.FakeGdx;

import org.junit.BeforeClass;
import org.junit.Test;

import java.util.List;
import java.util.Random;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class WorldLoaderTest {
    private static final int SEEDS = 300;

    @BeforeClass
    public static void fakeGdx() {
        FakeGdx.install();
    }

    /** Of the planet that was made last. */
    static char[][] plan;

    /** Sets a planet up as TravelScreen does, and makes it. */
    static World make(long seed, int type) {
        return make(seed, type, null);
    }

    static World make(long seed, int type, Upgrade[] upgrades) {
        WorldLoader loader = prepare(seed, type, upgrades);
        plan = loader.charMap;
        loader.run();
        return loader.world;
    }

    /** The same, without making it yet. */
    static WorldLoader prepare(long seed, int type, Upgrade[] upgrades) {
        Random random = new Random(seed);
        WorldLoader loader = new WorldLoader();
        loader.seed = seed;
        loader.width = random.nextInt(World.MAX_WIDTH - World.MIN_WIDTH) + World.MIN_WIDTH;
        loader.height = Math.round(World.AVG_AREA / loader.width);
        loader.area = loader.width * loader.height;
        loader.charMap = new char[loader.height][loader.width];
        loader.maxSectors = Math.round(loader.area * World.DENSITY);
        World world = new World(loader.width, loader.height);
        world.index = type;
        world.upgrades = upgrades;
        loader.world = world;
        return loader;
    }

    /** Every room's name and tiles. */
    static String describe(World world) {
        StringBuilder text = new StringBuilder();
        for(Sector[] row : world.sectorMap)
            for(Sector sector : row) text.append(describe(sector)).append('\n');
        return text.toString();
    }

    private static String describe(Sector sector) {
        StringBuilder text = new StringBuilder(sector.getName()).append(' ');
        for(int y = 0; y < Sector.HEIGHT; y++)
            for(int x = 0; x < Sector.WIDTH; x++)
                text.append(sector.getChar(x, y));
        return text.toString();
    }

    @Test
    public void theSameSeedGivesTheSameMap() {
        for(long seed = 1; seed <= 50; seed++)
            for(int type : World.TYPES)
                assertEquals("seed " + seed + ", type " + type,
                        describe(make(seed * 7919, type)), describe(make(seed * 7919, type)));
        assertNotEquals(describe(make(7919, 0)), describe(make(2 * 7919, 0)));
    }

    /** Taking a hall away is the same as adding it, seen the other way round. */
    @Test
    public void aNewHallLeavesTheOtherRoomsAsTheyWere() {
        List<RoomFile> halls = RoomFile.getGroup("", "hall");
        int rooms = 0, same = 0, places = 0;
        for(long seed = 1; seed <= 60; seed++) {
            RoomFile added = halls.get((int) seed % halls.size());
            World after = make(seed * 7919, World.TYPES[(int) seed % World.TYPES.length]), before;
            halls.remove(added);
            try {
                before = make(seed * 7919, after.index);
            } finally {
                halls.add(added);
            }
            for(int y = 0; y < after.getHeight(); y++)
                for(int x = 0; x < after.getWidth(); x++) {
                    Sector is = after.getSector(x, y), was = before.getSector(x, y);
                    if(is.isKind("dead")) continue;
                    rooms++;
                    if(is.getName().equals(added.name)) {
                        assertNotEquals("seed " + seed * 7919, was.getName(), is.getName());
                        places++;
                        continue;
                    }
                    assertEquals("seed " + seed * 7919, was.getName(), is.getName());
                    if(describe(is).equals(describe(was))) same++;
                }
        }
        assertTrue(same + " of " + (rooms - places), same >= 0.97 * (rooms - places));
    }

    /** A room is what its file says, whatever its name looks like. */
    @Test
    public void everyRoomKnowsItsKind() {
        for(int type : World.TYPES) {
            World world = make(7919, type);
            for(int y = 0; y < world.getHeight(); y++)
                for(int x = 0; x < world.getWidth(); x++) {
                    Sector sector = world.getSector(x, y);
                    if(!sector.getName().startsWith("generated_")) assertEquals(sector.getName(), RoomFile.get(sector.getName()).kind, sector.kind);
                    else assertTrue(sector.getName(), sector.isKind("hall") || sector.isKind("shaft") || sector.isKind("dead"));
                    assertEquals(sector.getName(), sector.isKind("item"), sector.getItem() != Room.NONE);
                }
        }
        Sector shaft = new Sector(RoomFileTest.pick("shaft"), 0, 0, false, false), item = new Sector(RoomFileTest.pick("itemA"), 0, 0, false, false);
        assertTrue(shaft.isKind("shaft"));
        assertEquals('A', item.getItem());
    }

    /** Whoever changes how rooms are picked changes every planet, on purpose or not. Then SAVE_VERSION has to go up. */
    @Test
    public void everyDeviceDrawsTheSameNumbers() {
        assertEquals(4881989150975352996L, PlaceSeed.at(7919, 3, 5));
        assertEquals(6463521736006907395L, PlaceSeed.of(7919, "acid-crumble"));
    }

    @Test
    public void everyPlanetHasABossRoom() {
        for(long seed = 1; seed <= SEEDS; seed++)
            for(int type : World.TYPES)
                if(!hasBossRoom(make(seed * 104729, type)))
                    fail("no boss room on seed " + seed * 104729 + ", type " + type);
    }

    /** No door is on a side that its room leaves out. */
    @Test
    public void doorsGoWhereRoomsAllowThem() {
        for(long seed = 1; seed <= 100; seed++)
            for(int type : World.TYPES)
                for(Sector[] row : make(seed * 7919, type).sectorMap)
                    for(Sector room : row) {
                        if(room.getName().startsWith("generated_")) continue; //made by the game
                        RoomFile file = RoomFile.get(room.getName());
                        if(!file.kind.equals("hall") && !file.kind.equals("shaft")) continue;
                        int doors = (isDoor(room, 0, 5) ? RoomFile.LEFT : 0) | (isDoor(room, Sector.WIDTH - 1, 5) ? RoomFile.RIGHT : 0)
                                | (isDoor(room, 7, Sector.HEIGHT - 1) ? RoomFile.UP : 0) | (isDoor(room, 7, 0) ? RoomFile.DOWN : 0);
                        assertTrue(room.getName() + ", doors " + doors + ", seed " + seed * 7919,
                                file.takesDoors(doors, false) || file.takesDoors(doors, true));
                    }
    }

    private static boolean isDoor(Sector room, int x, int y) {
        return room.getChar(x, y) == Letter.DOOR;
    }

    private static boolean hasBossRoom(World world) {
        for(Sector[] row : world.sectorMap)
            for(Sector sector : row) {
                if(!sector.getName().startsWith("boss" + world.index)) continue;
                for(int y = 0; y < Sector.HEIGHT; y++)
                    for(int x = 0; x < Sector.WIDTH; x++)
                        if(sector.getChar(x, y) == '$') return true;
            }
        return false;
    }
}
