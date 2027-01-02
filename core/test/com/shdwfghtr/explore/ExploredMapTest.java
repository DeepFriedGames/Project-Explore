package com.shdwfghtr.explore;

import com.badlogic.gdx.Preferences;
import com.shdwfghtr.FakeGdx;
import com.shdwfghtr.asset.DataService;
import com.shdwfghtr.asset.InventoryService;
import com.shdwfghtr.entity.Door;
import com.shdwfghtr.entity.Midasium;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Which rooms the map shows as explored. Each planet has its own. */
public class ExploredMapTest {
    @Before
    public void emptySave() throws Exception {
        FakeGdx.installWithPictures();
        DataService.reset();
        InventoryService.reset();
    }

    private static World planet(String name) {
        World world = new World(1, 1);
        world.setName(name);
        return world;
    }

    private static Sector room() {
        return new Sector("hall21", 9 * Sector.pWIDTH, 6 * Sector.pHEIGHT, false, false);
    }

    @Test
    public void anotherPlanetDoesNotShareTheMark() {
        World here = planet("here"), there = planet("there");
        World.CURRENT = there; //the answer goes by the planet asked about
        DataService.setExplored(here, room(), true);

        assertTrue(DataService.isExplored(here, room()));
        assertFalse(DataService.isExplored(there, room()));
    }

    @Test
    public void theMarkIsThereAfterLandingAgain() {
        DataService.setExplored(planet("here"), room(), true);

        assertTrue(DataService.isExplored(planet("here"), room()));
    }

    @Test
    public void landingWritesNothingForAnUnexploredRoom() {
        World world = planet("here");
        Preferences data = FakeGdx.preferences("data");
        int entries = data.get().size(), flushes = FakeGdx.flushes;
        Sector room = room();

        room.setExplored(world, DataService.isExplored(world, room)); //as building the planet's map does

        assertEquals(entries, data.get().size());
        assertEquals(flushes, FakeGdx.flushes);
    }

    @Test
    public void aMarkIsWrittenOnceAndCanBeTakenBack() {
        World world = planet("here");
        DataService.setExplored(world, room(), true);
        int flushes = FakeGdx.flushes;

        DataService.setExplored(world, room(), true);
        assertEquals(flushes, FakeGdx.flushes);

        DataService.setExplored(world, room(), false);
        assertFalse(DataService.isExplored(world, room()));
        assertEquals(flushes + 1, FakeGdx.flushes);
    }

    @Test
    public void anOldMarkIsNotRead() {
        Preferences data = FakeGdx.preferences("data");
        data.putBoolean("hall21,9,6", true);
        data.flush();

        assertFalse(DataService.isExplored(planet("here"), room()));
    }

    @Test
    public void anOldSaveLosesOnlyItsOldMarks() {
        World world = planet("here");
        World.CURRENT = world;
        Preferences data = FakeGdx.preferences("data");
        data.putBoolean("hall21,9,6", true);
        data.putBoolean("generated_rock,0,0", false);
        data.flush();
        DataService.setSeed(5);
        DataService.goToNextStar();
        DataService.addMidasium(40);
        DataService.emptyBlock(world, new Midasium(10, 32, 48), 10);
        DataService.setGoldBroken(world, 3, 4);
        new Door("door_horizontal", 32, 48).setLocked(false);
        DataService.setBossBeaten(world, 16, 32, 100);
        DataService.visitPlanet("here");
        InventoryService.add(InventoryService.BELL_JAR);
        int entries = data.get().size();

        int flushes = FakeGdx.flushes;

        DataService.checkVersion(); //as the game does when it starts
        assertEquals(flushes + 1, FakeGdx.flushes);
        DataService.checkVersion(); //and the next time, with nothing left to remove
        assertEquals(flushes + 1, FakeGdx.flushes);

        assertEquals(entries - 2, data.get().size());
        assertFalse(data.contains("hall21,9,6"));
        assertFalse(data.contains("generated_rock,0,0"));
        assertEquals(5, DataService.getSeed());
        assertEquals(1, DataService.getStar());
        assertEquals(50, DataService.getMidasium());
        assertTrue(DataService.isGoldBroken(world, 3, 4));
        assertFalse(DataService.isLocked(world, new Door("door_horizontal", 32, 48), true));
        assertTrue(DataService.isBossBeaten(world));
        assertEquals(100, DataService.getBossMidasium(world));
        assertEquals(1, DataService.getPlanetsVisited());
        assertTrue(InventoryService.has(InventoryService.BELL_JAR));
        assertFalse(DataService.hasSaveNotice());
    }
}
