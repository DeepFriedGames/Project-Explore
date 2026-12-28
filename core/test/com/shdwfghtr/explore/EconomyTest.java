package com.shdwfghtr.explore;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** How the numbers must hang together, whatever their values are. */
public class EconomyTest {
    @Test
    public void laterPlanetsPayMore() {
        assertEquals(Economy.EARLY, Economy.getMultiplier(0)); //terran
        assertEquals(Economy.MID, Economy.getMultiplier(2));   //ringed
        assertEquals(Economy.LATE, Economy.getMultiplier(3));  //gaseous
        assertTrue(Economy.MID > Economy.EARLY);
        assertTrue(Economy.LATE >= Economy.MID);
    }

    @Test
    public void aBossPaysInWholePieces() {
        assertEquals(0, Economy.BOSS_MIDASIUM % Economy.BOSS_PIECES);
    }

    @Test
    public void theShopGetsDearer() {
        assertTrue(Economy.GENERATOR_PRICE < Economy.BELL_JAR_PRICE);
        assertTrue(Economy.BELL_JAR_PRICE < Economy.NAUTILUS_PRICE);
        assertTrue(Economy.NAUTILUS_PRICE < Economy.TERRA_FIRMA_PRICE);
    }
}
