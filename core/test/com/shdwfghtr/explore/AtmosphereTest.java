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

    @Test
    public void oxygenLastsAsLongAsDesigned() {
        assertEquals(36, Atmosphere.NONE.drainSteps);      //600 milliseconds, in steps of a sixtieth of a second
        assertEquals(90, Atmosphere.THIN.drainSteps);      //1500
        assertEquals(90, Atmosphere.CRUSHING.drainSteps);
        assertEquals(36, Atmosphere.LIQUID.drainSteps);
    }
}
