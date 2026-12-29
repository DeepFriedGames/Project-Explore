package com.shdwfghtr.explore;

import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.IntArray;
import com.shdwfghtr.FakeGdx;

import org.junit.BeforeClass;
import org.junit.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

/** The signs that hint at the way (#138). The soak-worlds skill checks them on whole planets, with doors and switches. */
public class SignPlanTest {
    private static final int SEEDS = 60, MAX_GAP = 8;

    private char[][] tiles;
    private int start, boss, item;

    @BeforeClass
    public static void fakeGdx() {
        FakeGdx.install();
    }

    /** Makes a planet, without its entities, and the signs for it. No door is locked. */
    private SignPlan plan(long seed, int type, SignStyle style) {
        World world = WorldLoaderTest.make(seed * 7919, type);
        int columns = world.getWidth() * Sector.WIDTH;
        tiles = new char[world.getHeight() * Sector.HEIGHT][columns];
        start = boss = item = -1;
        for(int y = 0; y < tiles.length; y++)
            for(int x = 0; x < columns; x++) {
                Sector sector = world.getSector(x / Sector.WIDTH, y / Sector.HEIGHT);
                char c = tiles[y][x] = sector.getChar(x % Sector.WIDTH, y % Sector.HEIGHT);
                if(c == 'S') start = y * columns + x;
                if(c == '$') boss = y * columns + x;
                if(sector.getName().startsWith("item" + c) && "CBWJP".indexOf(c) >= 0) item = y * columns + x;
            }
        SignPlan plan = new SignPlan(tiles, new Array<RoutePlanner.Lock>(), start, item, boss, type == 0 ? 4 : 3, style, seed);
        plan.make();
        return plan;
    }

    private static String describe(SignPlan plan) {
        StringBuilder text = new StringBuilder();
        for(Array<Trail> rooms : plan.trails)
            for(Trail trail : rooms)
                for(Array<Trail.Sign> signs : Arrays.asList(trail.line, trail.flowers, trail.shoots))
                    for(Trail.Sign sign : signs)
                        text.append(sign.place).append(' ').append(sign.kind).append(sign.in).append(sign.out).append(sign.flipped).append('\n');
        return text.toString();
    }

    @Test
    public void theSameSeedGivesTheSameSigns() {
        for(int seed = 1; seed <= 10; seed++)
            for(int type : World.TYPES)
                assertEquals(describe(plan(seed, type, SignStyle.of(type))), describe(plan(seed, type, SignStyle.of(type))));
        assertNotEquals(describe(plan(1, 0, SignStyle.EARLY)), describe(plan(2, 0, SignStyle.EARLY)));
    }

    @Test
    public void planningChangesNoTile() {
        SignPlan plan = plan(3, 0, SignStyle.EARLY);
        String before = Arrays.deepToString(tiles);
        plan.make();
        assertEquals(before, Arrays.deepToString(tiles));
    }

    @Test
    public void earlyLinesReachTheirGoalWithShortGaps() {
        int gaps = 0, shoots = 0, offPath = 0, all = 0;
        for(int seed = 1; seed <= SEEDS; seed++) {
            SignPlan plan = plan(seed, 0, SignStyle.EARLY);
            assertTrue("seed " + seed, plan.legs.size > 0);
            Set<Integer> signs = new HashSet<Integer>();
            for(Array<Trail> rooms : plan.trails)
                for(Trail trail : rooms) {
                    for(Trail.Sign sign : trail.line) signs.add(sign.place);
                    for(Trail.Sign sign : trail.shoots) if(sign.kind == Trail.END) shoots++;
                }
            int columns = tiles[0].length;
            for(int i = 0; i < plan.legs.size; i++) {
                IntArray way = plan.ways.get(i);
                Set<Integer> path = new HashSet<Integer>();
                for(int place : plan.legs.get(i).path.toArray()) path.add(place);
                int gap = 0;
                for(int n = 0; n < way.size; n++) {
                    if(n > 0) assertEquals("seed " + seed, 1, distance(way.get(n - 1), way.get(n), columns));
                    if(signs.contains(way.get(n))) gap = 0;
                    else if(++gap == 1) gaps++;
                    //one more is hidden by a door
                    assertTrue("seed " + seed + ", a gap of " + gap, gap <= MAX_GAP + 1);
                    all++;
                    if(!path.contains(way.get(n))) offPath++;
                }
                RoutePlanner.Leg leg = plan.legs.get(i);
                if(leg.kind == RoutePlanner.ITEM && way.size > 0)
                    assertTrue("seed " + seed, distance(way.peek(), leg.goal, columns) <= 4);
            }
        }
        assertTrue(gaps + " gaps", gaps > SEEDS);
        assertTrue(shoots + " side shoots", shoots > SEEDS);
        assertTrue("the line is the path", offPath > all / 4);
    }

    private static int distance(int a, int b, int columns) {
        return Math.abs(a % columns - b % columns) + Math.abs(a / columns - b / columns);
    }

    @Test
    public void midSignsLieOnSurfacesAndAreFurtherApart() {
        int early = 0, mid = 0, earlyLength = 0, midLength = 0;
        for(int seed = 1; seed <= SEEDS / 2; seed++) {
            SignPlan plan = plan(seed, 2, SignStyle.MID);
            for(Array<Trail> rooms : plan.trails)
                for(Trail trail : rooms) {
                    mid += trail.line.size + trail.flowers.size;
                    for(Trail.Sign sign : trail.line) assertOnSurface(sign);
                    for(Trail.Sign sign : trail.flowers) assertOnSurface(sign);
                }
            for(IntArray way : plan.ways) midLength += way.size;
            plan = plan(seed, 2, SignStyle.EARLY);
            for(Array<Trail> rooms : plan.trails) for(Trail trail : rooms) early += trail.line.size;
            for(IntArray way : plan.ways) earlyLength += way.size;
        }
        assertTrue(mid > 0);
        assertTrue((float) mid / midLength < 0.6f * early / earlyLength);
    }

    private void assertOnSurface(Trail.Sign sign) {
        int columns = tiles[0].length, x = sign.place % columns, y = sign.place / columns;
        if(sign.surface == RoutePlanner.RIGHT) x++;
        if(sign.surface == RoutePlanner.LEFT) x--;
        if(sign.surface == RoutePlanner.UP) y++;
        if(sign.surface == RoutePlanner.DOWN) y--;
        assertTrue(sign.surface >= 0 && (y < 0 || x < 0 || y >= tiles.length || x >= columns || Tile.isSolid(tiles[y][x])));
    }

    @Test
    public void onlyLateSignsLie() {
        int lies = 0, truths = 0;
        for(int seed = 1; seed <= SEEDS / 2; seed++) {
            for(RoutePlanner.Leg leg : plan(seed, 2, SignStyle.MID).legs) assertNotEquals(RoutePlanner.NOWHERE, leg.kind);
            for(RoutePlanner.Leg leg : plan(seed, 2, SignStyle.LATE).legs)
                if(leg.kind == RoutePlanner.NOWHERE) lies++;
                else truths++;
        }
        assertTrue(lies + " false goals and " + truths + " real ones", lies > 5 && truths > 5);
    }
}
