package com.shdwfghtr.entity;

import com.shdwfghtr.FakeGdx;
import com.shdwfghtr.asset.AssetManagerService;
import com.shdwfghtr.asset.AudioService;
import com.shdwfghtr.asset.ParticleService;
import com.shdwfghtr.explore.GdxGame;
import com.shdwfghtr.explore.World;

import com.badlogic.gdx.Gdx;

import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** The planet tells both of two things that touch, in whichever order they're in its list. */
public class GnatBiteTest {
    private Player player;
    private Gnats gnats;

    @Before
    public void meet() throws Exception {
        FakeGdx.installWithPictures();
        set("audioService", new AudioService(new AssetManagerService() {
            @Override
            public boolean isLoaded(String fileName, Class type) {
                return false; //no sound
            }
        }));
        set("particleService", new ParticleService());
        World.CURRENT = new World(1, 1);
        player = new Player(100, 100);
        gnats = new Gnats(104, 110);
        Player.CURRENT = player;
    }

    private static void set(String name, Object service) throws Exception {
        Field field = GdxGame.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(Gdx.app.getApplicationListener(), service);
    }

    private void assertOneBiteAndNoThrow() {
        assertFalse("a bite leaves the player open to other hits", player.hurt);
        assertEquals(0, player.d.x, 0);
        assertEquals(0, player.d.y, 0);
        assertTrue(World.CURRENT.air.isLeaking());
    }

    @Test
    public void whenThePlayerIsToldFirst() {
        player.collideWith(gnats);
        gnats.collideWith(player);
        assertOneBiteAndNoThrow();
    }

    @Test
    public void whenTheGnatsAreToldFirst() {
        gnats.collideWith(player);
        player.collideWith(gnats);
        assertOneBiteAndNoThrow();
    }

    @Test
    public void allCloudsShareOneBiteEvery48Steps() {
        Gnats more = new Gnats(104, 110);
        assertTrue(player.bite(Damage.GNATS, "gnats", gnats));
        for(int step = 1; step < 48; step++) {
            World.CURRENT.air.step(player);
            assertFalse("step " + step, player.bite(Damage.GNATS, "gnats", more));
        }
        World.CURRENT.air.step(player);
        assertTrue(player.bite(Damage.GNATS, "gnats", more));
    }

    @Test
    public void anotherEnemyStillHitsAfterABite() {
        gnats.collideWith(player);
        player.hit(new Gnats(90, 100), Damage.WASP, "wasp");
        assertTrue(player.hurt);
        assertTrue(player.d.y > 0); //thrown
    }

    @Test
    public void gnatsDoNotBiteWhileSomethingElseHasHurtThePlayer() {
        player.hurt = true;
        gnats.collideWith(player);
        assertFalse(World.CURRENT.air.isLeaking());
    }
}
