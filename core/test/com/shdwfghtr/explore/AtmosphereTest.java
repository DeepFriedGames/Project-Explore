package com.shdwfghtr.explore;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class AtmosphereTest {
    @Test
    public void oxygenOnlyRunsOutWhereTheAirCantBeBreathed() {
        for(Atmosphere air : Atmosphere.values())
            assertEquals(air.name(), air != Atmosphere.STANDARD, air.drainsOxygen());
    }

    @Test
    public void terranAirCanBeBreathedAndRingedCant() {
        assertEquals(Atmosphere.STANDARD, Atmosphere.of(0));
        assertEquals(Atmosphere.CRUSHING, Atmosphere.of(2));
    }
}
