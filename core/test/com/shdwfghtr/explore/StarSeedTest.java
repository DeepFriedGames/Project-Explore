package com.shdwfghtr.explore;

import com.badlogic.gdx.Preferences;
import com.shdwfghtr.FakeGdx;
import com.shdwfghtr.asset.DataService;
import org.junit.Before;
import org.junit.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class StarSeedTest {
    @Before
    public void emptySave() {
        FakeGdx.install();
        Preferences data = FakeGdx.preferences("data");
        data.clear();
        data.flush();
    }

    @Test
    public void theFirstStarHasTheRunsOwnSeed() {
        assertEquals(42, StarSeed.of(42, 0)); //so that saves from before runs had seeds stay where they are
    }

    @Test
    public void neighboringRunsAndStarsAllDiffer() {
        Set<Long> seeds = new HashSet<Long>();
        for(long run = -50; run < 50; run++)
            for(int star = 0; star < 50; star++) seeds.add(StarSeed.of(run, star));
        assertEquals(100 * 50, seeds.size());
    }

    @Test
    public void theNextStarKeepsTheRunsSeed() {
        DataService.setSeed(42);
        DataService.setDeal("BALL");
        DataService.goToNextStar();
        assertEquals(42, DataService.getSeed());
        assertEquals(StarSeed.of(42, 1), DataService.getStarSeed());
        assertTrue(DataService.getDeal().isEmpty());
    }

    @Test
    public void aNewRunStartsAtTheFirstStar() {
        DataService.setSeed(42);
        DataService.goToNextStar();
        DataService.reset();
        DataService.setSeed(7);
        assertEquals(7, DataService.getStarSeed());
    }
}
