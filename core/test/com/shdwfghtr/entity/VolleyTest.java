package com.shdwfghtr.entity;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class VolleyTest {
    @Test
    public void onlyTheFirstBulletOfAShotHitsAThing() {
        Bullet.Volley volley = new Bullet.Volley();
        Object door = new Object(), otherDoor = new Object();
        assertTrue(volley.strikes(door));
        assertFalse(volley.strikes(door));
        assertTrue(volley.strikes(otherDoor));
    }

    @Test
    public void aBrokenBlockIsRememberedByItsTileOnly() {
        Bullet.Volley volley = new Bullet.Volley();
        volley.addHole(33, 17);
        assertTrue(volley.hasHole(47, 31));
        assertFalse(volley.hasHole(48, 17));
        assertFalse(volley.hasHole(33, 32));
    }
}
