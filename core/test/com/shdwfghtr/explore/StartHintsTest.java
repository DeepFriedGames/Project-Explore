package com.shdwfghtr.explore;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class StartHintsTest {
    private static final int OXYGEN = 3, ALL = 4, NONE = -1;

    @Test
    public void theFirstPlanetGivesThemInOrder() {
        for(int shown = 0; shown < OXYGEN; shown++) assertEquals(shown, StartHints.nextHint(shown, 1, true));
        assertEquals(OXYGEN, StartHints.nextHint(OXYGEN, 1, true));
        assertEquals(NONE, StartHints.nextHint(ALL, 1, true));
    }

    @Test
    public void whereAirCanBeBreathedThereIsNoneAboutOxygen() {
        assertEquals(2, StartHints.nextHint(2, 1, false));
        assertEquals(NONE, StartHints.nextHint(OXYGEN, 1, false));
        assertEquals(NONE, StartHints.nextHint(OXYGEN, 2, false));
    }

    @Test
    public void aPlayerWhoLeftEarlyStillHearsAboutOxygenOnce() {
        for(int shown = 0; shown <= OXYGEN; shown++) {
            assertEquals(NONE, StartHints.nextHint(shown, 2, false)); //no controls hints either
            assertEquals(OXYGEN, StartHints.nextHint(shown, 2, true));
        }
        assertEquals(NONE, StartHints.nextHint(ALL, 3, true));
    }
}
