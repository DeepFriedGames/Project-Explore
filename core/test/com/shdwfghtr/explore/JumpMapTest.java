package com.shdwfghtr.explore;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** The generator must not count on a jump that the player can't make. */
public class JumpMapTest {
    private static final int ROWS = 16, COLUMNS = 24;

    /** A floor along the bottom, and a ledge to the right of the start this many tiles above it. */
    private static boolean reaches(int up) {
        char[][] tiles = new char[ROWS][COLUMNS];
        for(char[] row : tiles) Arrays.fill(row, ' ');
        Arrays.fill(tiles[0], '1');
        for(int x = 10; x < 14; x++) tiles[up][x] = '1';
        JumpMap map = new JumpMap(tiles, World.GRAVITY);
        ArrayList<JumpMap.Floor> start = new ArrayList<JumpMap.Floor>();
        start.add(map.getFloor(1, 2 * JumpMap.PER_TILE));
        for(JumpMap.Floor floor : map.reachFrom(start))
            if(floor.row == up + 1) return true;
        return false;
    }

    @Test
    public void aLedgeFourTilesUpCanBeJumpedTo() {
        assertTrue(reaches(4));
    }

    @Test
    public void aLedgeFiveTilesUpIsTooHigh() {
        assertFalse(reaches(5));
    }

    /** Steering from standing is too slow to get across this, so it takes a spin jump as high as a standing one (#174). */
    @Test
    public void aLedgeFourTilesUpAndAcrossAPitCanBeSpunTo() {
        char[][] tiles = new char[ROWS][COLUMNS];
        for(char[] row : tiles) Arrays.fill(row, ' ');
        for(int x = 0; x < 7; x++) tiles[0][x] = '1';
        for(int x = 10; x < 14; x++) tiles[4][x] = '1';
        JumpMap map = new JumpMap(tiles, World.GRAVITY);
        ArrayList<JumpMap.Floor> start = new ArrayList<JumpMap.Floor>();
        start.add(map.getFloor(1, 2 * JumpMap.PER_TILE));
        boolean reached = false;
        for(JumpMap.Floor floor : map.reachFrom(start)) reached |= floor.row == 5;
        assertTrue(reached);
    }
}
