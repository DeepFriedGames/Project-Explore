package com.shdwfghtr.explore;

import com.shdwfghtr.FakeGdx;

import org.junit.BeforeClass;
import org.junit.Test;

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
        plan = loader.charMap;
        loader.run();
        return world;
    }

    /** Every room's name and tiles. */
    private static String describe(World world) {
        StringBuilder text = new StringBuilder();
        for(Sector[] row : world.sectorMap)
            for(Sector sector : row) {
                text.append(sector.getName()).append(' ');
                for(int y = 0; y < Sector.HEIGHT; y++)
                    for(int x = 0; x < Sector.WIDTH; x++)
                        text.append(sector.getChar(x, y));
                text.append('\n');
            }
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
                        if(!room.getName().matches("(hall|shaft)[0-9]+")) continue;
                        int doors = (isDoor(room, 0, 5) ? RoomFile.LEFT : 0) | (isDoor(room, Sector.WIDTH - 1, 5) ? RoomFile.RIGHT : 0)
                                | (isDoor(room, 7, Sector.HEIGHT - 1) ? RoomFile.UP : 0) | (isDoor(room, 7, 0) ? RoomFile.DOWN : 0);
                        RoomFile file = RoomFile.get(room.getName());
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
