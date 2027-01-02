package com.shdwfghtr.entity;

import com.shdwfghtr.FakeGdx;
import com.shdwfghtr.explore.World;

import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Walking into a wall shows the player standing. */
public class PushingWallTest {
    private Player player;

    @Before
    public void meet() throws Exception {
        FakeGdx.installWithPictures();
        World.CURRENT = new World(1, 1) {
            @Override
            public boolean isBlocked(float x, float y) {
                return y < 96 || x >= 160; //a floor, and a wall to the right
            }

            @Override
            public float getGravity() {
                return World.GRAVITY; //or nothing would count as standing on the floor
            }
        };
        player = new Player(100, 96);
    }

    private boolean pushing(float right, float push) {
        player.setPosition(right - player.getWidth(), 96);
        player.push = push;
        return player.isPushingWall();
    }

    @Test
    public void onlyIntoSomethingSolid() {
        assertTrue(pushing(159, 1)); //as far as stopping at the wall leaves them
        assertTrue(pushing(159.8f, 1));
        assertFalse(pushing(150, 1));
        assertFalse(pushing(159, -1));
        assertFalse(pushing(159, 0));
    }

    @Test
    public void notInTheAir() {
        player.setPosition(149, 120);
        player.push = 1;
        assertFalse(player.isPushingWall());
    }
}
