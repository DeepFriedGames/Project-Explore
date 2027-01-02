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
        assertTrue(player.hurt);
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
}
