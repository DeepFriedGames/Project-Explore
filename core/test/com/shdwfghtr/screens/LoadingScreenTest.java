package com.shdwfghtr.screens;

import org.junit.Test;

import java.util.Random;

import static org.junit.Assert.*;

public class LoadingScreenTest {
    @Test
    public void hintNeverRepeatsAndAllTurnUp() {
        Random random = new Random(1);
        boolean[] seen = new boolean[5];
        int last = -1;
        for(int i = 0; i < 1000; i++) {
            int pick = LoadingScreen.pickHint(last, seen.length, random);
            assertTrue(pick >= 0 && pick < seen.length);
            assertNotEquals(last, pick);
            seen[pick] = true;
            last = pick;
        }
        for(boolean s : seen) assertTrue(s);
    }
}
