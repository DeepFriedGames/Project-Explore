package com.shdwfghtr.explore;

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

/** What the save holds about a planet, when the player lands on it again. */
public class SecondVisitTest {
    @Before
    public void emptySave() throws Exception {
        FakeGdx.installWithPictures();
        DataService.reset();
        InventoryService.reset();
    }

    private static World land() {
        World world = new World(1, 1);
        world.setName("test");
        World.CURRENT = world;
        return world;
    }

    @Test
    public void aLockedDoorIsStillThereAndLocked() {
        land();
        new Door("door_horizontal", 32, 48).setLocked(true);

        World again = land();
        Door door = new Door("door_horizontal", 32, 48);
        again.addEntity(door);
        assertEquals(1, again.getInactiveEntities().length);
        assertTrue(door.isLocked());
    }

    @Test
    public void anUnlockedDoorIsStillThereAndUnlocked() {
        land();
        new Door("door_horizontal", 32, 48).setLocked(false);

        World again = land();
        Door door = new Door("door_horizontal", 32, 48);
        again.addEntity(door);
        assertEquals(1, again.getInactiveEntities().length);
        assertFalse(door.isLocked());
    }

    @Test
    public void takenMidasiumStaysGone() {
        World world = land();
        DataService.emptyBlock(world, new Midasium(10, 32, 48), 10);

        World again = land();
        again.addEntity(new Midasium(10, 32, 48));
        assertEquals(0, again.getInactiveEntities().length);
    }
}
