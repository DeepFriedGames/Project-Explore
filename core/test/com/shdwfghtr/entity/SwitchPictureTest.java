package com.shdwfghtr.entity;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.shdwfghtr.FakeGdx;
import com.shdwfghtr.asset.DataService;
import com.shdwfghtr.asset.InventoryService;
import com.shdwfghtr.explore.World;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** The picture of a door's switch, when the player lands on its planet. */
public class SwitchPictureTest {
    private World world;

    @Before
    public void emptySave() throws Exception {
        FakeGdx.installWithPictures();
        DataService.reset();
        InventoryService.reset();
        world = new World(1, 1);
        world.setName("test");
        World.CURRENT = world;
    }

    @Test
    public void aSwitchWhoseDoorIsUnlockedLooksShot() {
        Switch target = new Switch() {};
        target.name = target.name.replace("_locked", ""); //as createEntities does for an unlocked door
        world.addEntity(target);
        assertShows("door_switch", target);
    }

    @Test
    public void aSwitchWhoseDoorIsLockedLooksUnshot() {
        Switch target = new Switch() {};
        world.addEntity(target);
        assertShows("door_switch_locked", target);
    }

    private void assertShows(String picture, Switch target) {
        TextureRegion expected = world.entityAtlas.findRegion(picture), shown = target.getAnimation().getKeyFrame(0);
        assertEquals(expected.getRegionX(), shown.getRegionX());
        assertEquals(expected.getRegionY(), shown.getRegionY());
    }
}
