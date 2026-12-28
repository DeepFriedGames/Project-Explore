package com.shdwfghtr.explore;

import com.badlogic.gdx.utils.IntArray;

import org.junit.Test;

import java.util.Random;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class PlanetTypeTest {
    @Test
    public void eachTypeHasItsOwnGravity() {
        assertEquals(World.STANDARD_GRAVITY, World.getGravity(0), 0); //terran
        assertEquals(World.LIGHT_GRAVITY, World.getGravity(1), 0);    //rocky
        assertEquals(World.HEAVY_GRAVITY, World.getGravity(2), 0);    //ringed
        assertEquals(World.HEAVY_GRAVITY, World.getGravity(3), 0);    //gaseous
        assertEquals(World.LIGHT_GRAVITY, World.getGravity(4), 0);    //living
        assertEquals(World.STANDARD_GRAVITY, World.getGravity(5), 0); //station
        assertEquals(World.LIGHT_GRAVITY, World.getGravity(6), 0);    //aquatic
    }

    @Test
    public void everyStarSystemHasEveryTypeInTheGame() {
        Random random = new Random(1);
        for(int system = 0; system < 2000; system++) {
            int planets = 3 + random.nextInt(4);
            IntArray types = new IntArray();
            for(int i = 0; i < planets; i++)
                types.add(World.pickType(random.nextInt(World.NUM_INDICES), types, planets - i));

            for(int type : World.TYPES)
                assertTrue("system " + system + " lacks type " + type + ": " + types, types.contains(type));
            for(int i = 0; i < types.size; i++)
                assertTrue("system " + system + " has a type that isn't in the game: " + types, isInTheGame(types.get(i)));
        }
    }

    private static boolean isInTheGame(int type) {
        for(int t : World.TYPES)
            if(t == type) return true;
        return false;
    }
}
