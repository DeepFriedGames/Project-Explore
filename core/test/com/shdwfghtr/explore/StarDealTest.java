package com.shdwfghtr.explore;

import com.shdwfghtr.FakeGdx;

import org.junit.BeforeClass;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class StarDealTest {
    @BeforeClass
    public static void fakeGdx() {
        FakeGdx.install();
    }

    private static Upgrade.Stage[] pickStages(Random random) {
        Upgrade.Stage[] stages = new Upgrade.Stage[3 + random.nextInt(4)];
        for(int i = 0; i < stages.length; i++) stages[i] = Upgrade.Stage.values()[random.nextInt(2)];
        stages[0] = Upgrade.Stage.EARLY; //a star system has both
        stages[1] = Upgrade.Stage.MID;
        return stages;
    }

    /** Whatever the player has already, from nothing to everything. */
    @Test
    public void everyStarSystemKeepsTheRules() {
        for(long seed = 0; seed < 20000; seed++) {
            Random random = new Random(seed * 7919);
            Upgrade.Stage[] stages = pickStages(random);
            Set<Upgrade> owned = EnumSet.noneOf(Upgrade.class);
            float share = random.nextInt(5) / 4f;
            for(Upgrade upgrade : Upgrade.values()) if(random.nextFloat() < share) owned.add(upgrade);

            Upgrade[][] deal = StarDeal.deal(seed, stages, owned);
            List<Upgrade> major = new ArrayList<Upgrade>(), all = new ArrayList<Upgrade>();
            for(Upgrade[] planet : deal) {
                int here = 0;
                for(Upgrade upgrade : planet) {
                    all.add(upgrade);
                    if(!upgrade.isMajor()) continue;
                    major.add(upgrade);
                    here++;
                }
                assertTrue("major ones on a planet, seed " + seed, here == 1 || here == 2);
                int small = planet.length - here;
                assertTrue("small ones, seed " + seed, small >= 1 && small <= StarDeal.MAX_SMALL);
            }
            assertEquals("seed " + seed, Math.max(StarDeal.MIN_MAJOR, stages.length), major.size());
            assertEquals("no repeats, seed " + seed, major.size(), EnumSet.copyOf(major).size());
            for(Upgrade upgrade : major)
                assertTrue(upgrade + " is of use, seed " + seed, upgrade.getNeeded() == null
                        || owned.contains(upgrade.getNeeded()) || all.contains(upgrade.getNeeded()));

            int left = 0, fresh = 0;
            for(Upgrade upgrade : Upgrade.values())
                if(upgrade.isMajor() && !owned.contains(upgrade)) left++;
            for(Upgrade upgrade : major) if(!owned.contains(upgrade)) fresh++;
            if(left >= 8) assertTrue("new ones, seed " + seed, fresh >= StarDeal.MIN_NEW);
            assertArrayEquals(deal, StarDeal.read(StarDeal.write(deal)));
            assertArrayEquals("repeats, seed " + seed, deal, StarDeal.deal(seed, stages, owned));
        }
    }

    /** Every upgrade gets its room on the planet's plan, and nothing else does. */
    @Test
    public void planetsHoldWhatTheyWereDealt() {
        for(long seed = 1; seed <= 120; seed++) {
            int type = World.TYPES[(int) (seed % 2)];
            Upgrade.Stage[] stages = {Economy.getStage(type), Upgrade.Stage.EARLY, Upgrade.Stage.MID};
            Upgrade[] dealt = StarDeal.deal(seed, stages, EnumSet.noneOf(Upgrade.class))[0];
            World world = WorldLoaderTest.make(seed * 1000003, type, dealt);
            List<String> wanted = new ArrayList<String>(), found = new ArrayList<String>();
            for(Upgrade upgrade : dealt) wanted.add("item" + upgrade.room);
            for(Sector[] row : world.sectorMap)
                for(Sector sector : row)
                    if(sector.getName().startsWith("item")) found.add(sector.getName().substring(0, 5));
            java.util.Collections.sort(wanted);
            java.util.Collections.sort(found);
            assertEquals("seed " + seed + " " + Arrays.toString(dealt), wanted, found);
        }
    }
}
