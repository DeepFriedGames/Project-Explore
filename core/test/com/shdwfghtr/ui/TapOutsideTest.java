package com.shdwfghtr.ui;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class TapOutsideTest {
    private final Group window = new Group();

    public TapOutsideTest() {
        window.setBounds(100, 100, 50, 40);
    }

    @Test
    public void besideTheWindowIsOutsideEvenIfTheWindowIsTheTarget() {
        assertTrue(TapOutside.isOutside(window, window, 99, 120));
        assertTrue(TapOutside.isOutside(window, null, 160, 120));
        assertFalse(TapOutside.isOutside(window, window, 120, 120));
    }

    @Test
    public void partsOfTheWindowAreInsideWhereverTheyReach() {
        Actor part = new Actor();
        window.addActor(part);
        assertFalse(TapOutside.isOutside(window, part, 20, 20));
    }
}
