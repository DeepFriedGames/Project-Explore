package com.shdwfghtr.explore;

import com.shdwfghtr.FakeGdx;

import org.junit.BeforeClass;
import org.junit.Test;

import java.util.Random;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.fail;

public class WorldLoaderTest {
    private static final int SEEDS = 300;

    @BeforeClass
    public static void fakeGdx() {
        FakeGdx.install();
    }

    /** Sets a planet up as TravelScreen does, and makes it. */
    private static World make(long seed, int type) {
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
        loader.world = world;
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
            for(int type = 0; type < World.NUM_INDICES; type++)
                assertEquals("seed " + seed + ", type " + type,
                        describe(make(seed * 7919, type)), describe(make(seed * 7919, type)));
        assertNotEquals(describe(make(7919, 0)), describe(make(2 * 7919, 0)));
    }

    @Test
    public void everyBossPlanetHasABossRoom() {
        for(long seed = 1; seed <= SEEDS; seed++)
            for(int type : World.BOSS_TYPES)
                if(!hasBossRoom(make(seed * 104729, type)))
                    fail("no boss room on seed " + seed * 104729 + ", type " + type);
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
