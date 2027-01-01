package com.shdwfghtr.explore;

import com.shdwfghtr.FakeGdx;

import org.junit.BeforeClass;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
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
            char[][] filled = fill(drawn, seed % World.NUM_INDICES, seed);
            for(int y = 0; y < Sector.HEIGHT; y++)
                for(int x = 0; x < Sector.WIDTH; x++) {
                    if(drawn[y][x] != '*') continue;
                    if(y + 1 < Sector.HEIGHT) assertTrue(Legend.agree(filled[y][x], filled[y + 1][x], 0));
                    if(y > 0) assertTrue(Legend.agree(filled[y][x], filled[y - 1][x], 1));
                    if(x > 0) assertTrue(Legend.agree(filled[y][x], filled[y][x - 1], 2));
                    if(x + 1 < Sector.WIDTH) assertTrue(Legend.agree(filled[y][x], filled[y][x + 1], 3));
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

    /** A planet drawn with wildcards in place of rock is the same planet, with the same gold. Only its looks differ. */
    @Test
    public void rockAndWildcardsMakeTheSamePlanet() {
        String[] kinds = {"start", "hall", "shaft", "itemA", "itemI", "itemM", "itemO", "doorL", "doorR", "doorU", "doorD", "deadR", "deadD"};
        List<char[]> rows = new ArrayList<char[]>(), drawn = new ArrayList<char[]>();
        for(String kind : kinds)
            for(int i = 0; RoomFile.exists(kind + i); i++)
                for(char[] row : RoomFile.get(kind + i).tiles) {
                    rows.add(row);
                    drawn.add(row.clone());
                }
        assertTrue(rows.size() > 60 * Sector.HEIGHT);
        for(int seed = 1; seed <= 5; seed++) {
            World rock = WorldLoaderTest.make(seed, 0), wild;
            try {
                for(char[] row : rows)
                    for(int x = 0; x < row.length; x++) if("123".indexOf(row[x]) >= 0) row[x] = Wildcards.WILDCARD;
                wild = WorldLoaderTest.make(seed, 0);
            } finally {
                for(int i = 0; i < rows.size(); i++) System.arraycopy(drawn.get(i), 0, rows.get(i), 0, drawn.get(i).length);
            }
            for(int y = 0; y < rock.getHeight(); y++)
                for(int x = 0; x < rock.getWidth(); x++)
                    assertEquals(plain(rock.getSector(x, y)), plain(wild.getSector(x, y)));
        }
    }

    /** The room's tiles, with one symbol for all the ground that a wildcard can become. */
    private static String plain(Sector sector) {
        StringBuilder text = new StringBuilder(sector.getName());
        for(int y = 0; y < Sector.HEIGHT; y++)
            for(int x = 0; x < Sector.WIDTH; x++) {
                char c = sector.getChar(x, y);
                assertNotEquals(Wildcards.WILDCARD, c);
                text.append(Legend.getFill(c) != null ? '1' : c);
            }
        return text.toString();
    }
}
