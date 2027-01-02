package com.shdwfghtr.entity;

import com.shdwfghtr.FakeGdx;
import com.shdwfghtr.asset.AssetManagerService;
import com.shdwfghtr.asset.ParticleService;
import com.shdwfghtr.explore.Air;
import com.shdwfghtr.explore.GdxGame;
import com.shdwfghtr.explore.World;

import com.badlogic.gdx.Gdx;

import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;

import static org.junit.Assert.assertTrue;

/** Gnats hover at the leak on a player who stands still, and trail behind one who runs. */
public class GnatFlightTest {
    private Player player;
    private Gnats gnats;

    @Before
    public void meet() throws Exception {
        FakeGdx.installWithPictures();
        Field field = GdxGame.class.getDeclaredField("particleService");
        field.setAccessible(true);
        field.set(Gdx.app.getApplicationListener(), new ParticleService());
        World.CURRENT = new World(1, 1);
        player = Player.CURRENT = new Player(100, 100);
        gnats = new Gnats(160, 110);
    }

    private void fly(int steps) {
        for(int i = 0; i < steps; i++) gnats.fly(GdxGame.STEP);
    }

    /** From the middle of the cloud to the leak. */
    private double away() {
        return Math.hypot(gnats.getCenterX() - player.getCenterX(),
                gnats.getCenterY() - player.getY() - Air.getHoleHeight(player.getRegionHeight()));
    }

    @Test
    public void theySettleOnAPlayerWhoStandsStill() {
        fly(240);
        double least = 100, most = 0;
        for(int i = 0; i < 600; i++) {
            fly(1);
            least = Math.min(least, away());
            most = Math.max(most, away());
        }
        assertTrue("they got " + most + " away", most < 4);
        assertTrue("they froze", most - least > 1);
    }

    @Test
    public void oneWhoRunsLeavesThemBehind() {
        fly(240);
        for(int i = 1; i <= 240; i++) {
            player.translate(Player.WALK_SPEED, 0);
            fly(1);
            float behind = player.getCenterX() - gnats.getCenterX();
            if(i >= 60) assertTrue("only " + behind + " behind after " + i + " steps", behind > 35);
            assertTrue("they gave up, " + behind + " behind", behind < 75);
        }
    }
}
