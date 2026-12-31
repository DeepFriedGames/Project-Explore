package com.shdwfghtr.asset;

import com.badlogic.gdx.Preferences;
import com.shdwfghtr.FakeGdx;

import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** The rule for a save made by another version of the game: the run is forgotten, and the player is told. */
public class SaveVersionTest {
    @BeforeClass
    public static void fakeGdx() {
        FakeGdx.install();
    }

    private final Preferences data = FakeGdx.preferences("data");
    private final Preferences inventory = FakeGdx.preferences("inventory");

    @Before
    public void emptySaves() {
        data.clear();
        inventory.clear();
        save();
    }

    /** As on Android, nothing can be read back before this. */
    private void save() {
        data.flush();
        inventory.flush();
    }

    @Test
    public void aRunFromThisVersionIsKept() {
        data.putInteger("version", DataService.SAVE_VERSION);
        data.putLong("midasium", 40);
        save();
        DataService.checkVersion();
        assertEquals(40, DataService.getMidasium());
        assertFalse(DataService.hasSaveNotice());
    }

    @Test
    public void aRunFromAnotherVersionIsForgotten() {
        data.putInteger("version", DataService.SAVE_VERSION - 1);
        data.putLong("midasium", 40);
        inventory.putBoolean(InventoryService.BELL_JAR, true);
        save();
        DataService.checkVersion();
        assertEquals(0, DataService.getMidasium());
        assertFalse(InventoryService.has(InventoryService.BELL_JAR));
        assertTrue(DataService.hasSaveNotice());
        assertEquals(DataService.SAVE_VERSION, data.getInteger("version"));
    }

    @Test
    public void aNewPlayerIsNotTold() {
        data.putLong("seed", 5);
        save();
        DataService.checkVersion();
        assertEquals(5, DataService.getSeed());
        assertFalse(DataService.hasSaveNotice());
    }
}
