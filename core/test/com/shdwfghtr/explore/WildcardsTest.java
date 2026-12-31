package com.shdwfghtr.explore;

import com.shdwfghtr.FakeGdx;

import org.junit.BeforeClass;
import org.junit.Test;

import java.util.Arrays;
import java.util.Random;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

public class WildcardsTest {
    @BeforeClass
    public static void fakeGdx() {
        FakeGdx.install();
    }

    /** One room, with its top row first. */
    private static char[][] room(String... rows) {
        char[][] tiles = new char[Sector.HEIGHT][Sector.WIDTH];
        for(char[] row : tiles) Arrays.fill(row, ' ');
        for(int y = 0; y < rows.length; y++) rows[y].getChars(0, rows[y].length(), tiles[Sector.HEIGHT - 1 - y], 0);
        return tiles;
    }

    private static char[][] copy(char[][] tiles) {
        char[][] copy = new char[tiles.length][];
        for(int y = 0; y < tiles.length; y++) copy[y] = tiles[y].clone();
        return copy;
    }

    private static char[][] fill(char[][] tiles, int type, long seed) {
        char[][] filled = copy(tiles);
        assertTrue(new Wildcards(filled, type, seed).fillRoom(0, 0));
        return filled;
    }

    /** What a wildcard becomes never changes where the player can go. */
    @Test
    public void onlyLooksChange() {
        Random random = new Random(1);
        for(int i = 0; i < 300; i++) {
            char[][] drawn = new char[Sector.HEIGHT][Sector.WIDTH];
            for(char[] row : drawn)
                for(int x = 0; x < row.length; x++) row[x] = " ***7|-1#^cD".charAt(random.nextInt(12));
            char[][] filled = fill(drawn, i % World.NUM_INDICES, i);
            for(int y = 0; y < Sector.HEIGHT; y++)
                for(int x = 0; x < Sector.WIDTH; x++)
                    if(drawn[y][x] != '*') assertEquals(drawn[y][x], filled[y][x]);
                    else assertTrue(filled[y][x] != '*' && Tile.isSolid(filled[y][x])
                            && !Tile.isBreakable(filled[y][x]) && !Tile.isDisruptable(filled[y][x]));
        }
    }

    @Test
    public void neighboursAgree() {
        char[][] drawn = room("*****************", "*****************", "", "  *****   *   ***", "          *   ***",
                "    ***   *", "          *", "", "*****************");
        for(int seed = 0; seed < 200; seed++) {
            char[][] filled = fill(drawn, 0, seed);
            for(int y = 0; y < Sector.HEIGHT; y++)
                for(int x = 0; x < Sector.WIDTH; x++) {
                    if(drawn[y][x] != '*') continue;
                    if(x + 1 < Sector.WIDTH) assertTrue(Legend.agree(filled[y][x], filled[y][x + 1], 3));
                    if(y + 1 < Sector.HEIGHT) assertTrue(Legend.agree(filled[y][x], filled[y + 1][x], 0));
                }
        }
    }

    @Test
    public void theSameSeedGivesTheSameLooks() {
        char[][] drawn = room("*****************", "", "  *******  ***** ");
        assertArrayEquals(fill(drawn, 0, 5), fill(drawn, 0, 5));
        String all = "";
        for(int seed = 0; seed < 20; seed++) all += new String(fill(drawn, 0, seed)[Sector.HEIGHT - 3]);
        assertNotEquals(-1, all.indexOf("7-"));
        assertNotEquals(-1, all.indexOf("1"));
    }

    @Test
    public void everyTileAWildcardCanBecomeIsPlainGround() {
        for(char c = 0; c < Legend.SIZE; c++)
            if(Legend.getFill(c) != null)
                assertTrue(Legend.get(c).tile, Legend.getFill(c).weight > 0 && Tile.isSolid(c) && !Tile.isBreakable(c) && !Tile.isDisruptable(c) && Legend.get(c).thing == null);
    }
}
