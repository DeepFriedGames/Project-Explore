package com.shdwfghtr.explore;

import com.badlogic.gdx.utils.Array;
import com.shdwfghtr.FakeGdx;

import org.junit.BeforeClass;
import org.junit.Test;

import java.util.Random;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** The rules for ways that lead nowhere (#153). */
public class BranchesTest {
    @BeforeClass
    public static void fakeGdx() {
        FakeGdx.install();
    }

    private static char[][] plan(String... rows) {
        char[][] plan = new char[rows.length][];
        for(int y = 0; y < rows.length; y++) plan[y] = rows[y].toCharArray();
        return plan;
    }

    @Test
    public void onlyWaysToTheBossAreLeft() {
        //one long way to nowhere at the top right, and two ways round to the boss
        char[][] plan = plan(
                "%%%%%%%%%%%%",
                "%S=|===|====",
                "%%%|%%%|%%%%",
                "%%%|===|=$%%",
                "%%%|%%%%%%%%",
                "%%%%%%%%%%%%");
        assertEquals(16, new Branches(plan).trim());
        assertArrayEquals(plan(
                "%%%%%%%%%%%%",
                "%S=|===|%%%%",
                "%%%|%%%|%%%%",
                "%%%|===|=$%%",
                "%%%%%%%%%%%%",
                "%%%%%%%%%%%%"), plan);
    }

    @Test
    public void aPlanWithNoWayToTheBossIsRefused() {
        assertEquals(0, new Branches(plan("%%%%%%", "%S=%=$", "%%%%%%")).trim());
    }

    @Test
    public void planetsHaveFewAndShortBranchesWithTheirUpgradesAtTheEnds() {
        Upgrade[] few = {Upgrade.BALL, Upgrade.ARMOR}, many = {Upgrade.BALL, Upgrade.BOMBS, Upgrade.ARMOR, Upgrade.MISSILES, Upgrade.MISSILES};
        for(long seed = 1; seed <= 15; seed++)
            for(Upgrade[] upgrades : new Upgrade[][]{few, many}) {
                WorldLoaderTest.make(seed * 7919, World.TYPES[(int) seed % 2], upgrades);
                char[][] plan = WorldLoaderTest.plan;
                String about = "seed " + seed * 7919 + " with " + upgrades.length;
                char[][] trimmed = copy(plan);
                int all = count(plan), needed = new Branches(trimmed).trim(), ends = Math.max(Branches.COUNT, upgrades.length);
                assertTrue(about, all - needed <= ends * Branches.LONGEST);
                assertTrue(about, all - needed >= ends * 2); //each has a hall before its end
                for(char[] row : trimmed)
                    for(char room : row) assertTrue(about + ": an upgrade is on the way", !Character.isLetter(room) || room == Room.START);
                Array<Character> missing = new Array<Character>();
                for(Upgrade upgrade : upgrades) missing.add(upgrade.room);
                for(char[] row : plan)
                    for(char room : row) missing.removeValue(room, false);
                assertEquals(about + ": not every upgrade is there", 0, missing.size);
            }
    }

    @Test
    public void theSameNumbersGiveTheSameBranches() {
        char[][] first = plan("%%%%%%%%%%%%", "%%%%%%%%%%%%", "%%%%%%%%%%%%", "%S=|===|=$%%", "%%%%%%%%%%%%", "%%%%%%%%%%%%", "%%%%%%%%%%%%");
        char[][] second = copy(first);
        Array<Character> rooms = Array.with(Room.BALL, Room.ARMOR);
        new Branches(first).add(rooms, new Random(5));
        new Branches(second).add(rooms, new Random(5));
        assertArrayEquals(first, second);
    }

    private static int count(char[][] plan) {
        int count = 0;
        for(char[] row : plan)
            for(char room : row)
                if(room != Room.NONE) count++;
        return count;
    }

    private static char[][] copy(char[][] plan) {
        char[][] copy = new char[plan.length][];
        for(int y = 0; y < plan.length; y++) copy[y] = plan[y].clone();
        return copy;
    }
}
