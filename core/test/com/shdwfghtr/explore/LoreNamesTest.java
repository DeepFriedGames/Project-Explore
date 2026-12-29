package com.shdwfghtr.explore;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class LoreNamesTest {
    @Test
    public void planetTypesAreCalledWhatTheLoreCallsThem() {
        assertEquals("Terran", LoreNames.planetType(0));
        assertEquals("Ringed", LoreNames.planetType(2));
        assertEquals("Artificial", LoreNames.planetType(5));
        assertEquals("planet_station", World.getType(5)); //the art and the economy still go by this
    }

    @Test
    public void bossesAreCalledByTheirNewNames() {
        assertEquals("Lashed by Gorgebloom", RunText.cause("boss_bergamot_body"));
        assertEquals("Splashed by Ocullet", RunText.cause("boss_glibber_piece"));
        assertEquals("Engulfed by Ocullet", RunText.cause("boss_glibber_eye"));
    }
}
