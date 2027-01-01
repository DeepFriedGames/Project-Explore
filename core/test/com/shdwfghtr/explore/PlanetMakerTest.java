package com.shdwfghtr.explore;

import com.shdwfghtr.FakeGdx;

import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

public class PlanetMakerTest {
    @BeforeClass
    public static void fakeGdx() {
        FakeGdx.install();
    }

    private static void waitFor(WorldLoader loader) throws InterruptedException {
        long end = System.currentTimeMillis() + 20000;
        while(loader.getProgress() < 1 && loader.getFailure() == null) {
            assertTrue("the planet was never made", System.currentTimeMillis() < end);
            Thread.sleep(5);
        }
    }

    @Test
    public void aPlanetMadeEarlyIsTheSamePlanet() throws InterruptedException {
        PlanetMaker maker = new PlanetMaker();
        maker.readRooms();
        for(int type : World.TYPES) {
            WorldLoader early = WorldLoaderTest.prepare(1234567, type, null);
            maker.make(early);
            waitFor(early);
            World usual = WorldLoaderTest.make(1234567, type), made = early.world;
            assertEquals(WorldLoaderTest.describe(usual), WorldLoaderTest.describe(made));
            assertEquals(usual.switchSpots, made.switchSpots);
            assertEquals(usual.addedGold, made.addedGold);
            //what fills the rooms is drawn from this, later
            assertEquals(usual.random.nextLong(), made.random.nextLong());
        }
    }

    @Test
    public void aPlanetIsMadeOnceHoweverOftenItIsAskedFor() throws InterruptedException {
        PlanetMaker maker = new PlanetMaker();
        WorldLoader loader = WorldLoaderTest.prepare(99, 0, null);
        for(int i = 0; i < 50; i++) maker.make(loader);
        waitFor(loader);
        Sector first = loader.world.getSector(0, 0);
        maker.make(loader);
        loader.run();
        WorldLoader next = WorldLoaderTest.prepare(100, 0, null);
        maker.make(next);
        waitFor(next);
        assertSame(first, loader.world.getSector(0, 0));
    }

    @Test
    public void theOneAskedForLastGoesFirstAndTossedOnesAreNeverMade() throws InterruptedException {
        PlanetMaker maker = new PlanetMaker();
        WorldLoader tossed = WorldLoaderTest.prepare(1, 0, null), kept = WorldLoaderTest.prepare(2, 0, null);
        synchronized(maker) { //so that the thread can't take one yet
            maker.make(kept);
            maker.make(tossed);
            maker.tossAllBut(kept);
        }
        waitFor(kept);
        Thread.sleep(200);
        assertTrue(tossed.getProgress() == 0);

        final StringBuilder order = new StringBuilder();
        WorldLoader one = logged(order, "1"), two = logged(order, "2");
        synchronized(maker) {
            maker.make(one);
            maker.make(two);
        }
        waitFor(one);
        waitFor(two);
        assertEquals("21", order.toString());
    }

    private static WorldLoader logged(final StringBuilder order, final String name) {
        WorldLoader loader = new WorldLoader() {
            @Override
            public void run() {
                order.append(name);
                super.run();
            }
        };
        WorldLoader like = WorldLoaderTest.prepare(5, 0, null);
        loader.seed = like.seed;
        loader.width = like.width;
        loader.height = like.height;
        loader.area = like.area;
        loader.charMap = like.charMap;
        loader.maxSectors = like.maxSectors;
        loader.world = like.world;
        return loader;
    }

    @Test
    public void aFailureIsKeptAndTheNextPlanetIsStillMade() throws InterruptedException {
        PlanetMaker maker = new PlanetMaker();
        WorldLoader broken = new WorldLoader(); //it has no world
        maker.make(broken);
        waitFor(broken);
        assertNotNull(broken.getFailure());
        assertFalse(broken.getProgress() >= 1);
        WorldLoader fine = WorldLoaderTest.prepare(7, 0, null);
        maker.make(fine);
        waitFor(fine);
        assertTrue(fine.getProgress() >= 1);
    }

    @Test
    public void twoThreadsCanReadTheRoomsAtOnce() throws Exception {
        ExecutorService threads = Executors.newFixedThreadPool(2);
        try {
            for(int round = 0; round < 20; round++) {
                forgetRooms(); //so that both find nothing read yet
                final CyclicBarrier together = new CyclicBarrier(2);
                Callable<List<RoomFile>> read = new Callable<List<RoomFile>>() {
                    @Override
                    public List<RoomFile> call() throws Exception {
                        together.await();
                        return RoomFile.getGroup("", "hall");
                    }
                };
                Future<List<RoomFile>> one = threads.submit(read), other = threads.submit(read);
                assertFalse(one.get().isEmpty());
                assertSame(one.get(), other.get());
                for(RoomFile room : one.get()) assertSame(room, RoomFile.get(room.name));
            }
        } finally {
            threads.shutdown();
        }
    }

    private static void forgetRooms() throws Exception {
        for(String name : new String[]{"ROOMS", "GROUPS"}) {
            Field field = RoomFile.class.getDeclaredField(name);
            field.setAccessible(true);
            ((Map<?, ?>) field.get(null)).clear();
        }
    }
}
