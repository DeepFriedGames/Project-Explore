package com.shdwfghtr.entity;

import com.shdwfghtr.FakeGdx;
import com.shdwfghtr.asset.AssetManagerService;
import com.shdwfghtr.asset.AudioService;
import com.shdwfghtr.asset.TimeService;
import com.shdwfghtr.explore.GameCamera;
import com.shdwfghtr.explore.GdxGame;
import com.shdwfghtr.explore.World;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;

/** A nest makes one wasp at a time, and a while after that one is beaten or has left the screen, another. */
public class WaspNestTest {
    private final List<Runnable> posted = new ArrayList<Runnable>(); //for the next frame
    private Application app;
    private WaspNest nest;

    @Before
    public void meet() throws Exception {
        FakeGdx.installWithPictures();
        Field audio = GdxGame.class.getDeclaredField("audioService");
        audio.setAccessible(true);
        audio.set(Gdx.app.getApplicationListener(), new AudioService(new AssetManagerService() {
            @Override
            public boolean isLoaded(String fileName, Class type) {
                return false; //no sound
            }
        }));
        app = Gdx.app;
        Gdx.app = (Application) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{Application.class},
                new InvocationHandler() {
                    @Override
                    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
                        if(!method.getName().equals("postRunnable")) return method.invoke(app, args);
                        posted.add((Runnable) args[0]);
                        return null;
                    }
                });
        World.CURRENT = new World(1, 1);
        GameCamera.CURRENT.position.set(100, 100, 0);
        Player.CURRENT = new Player(100, 40);
        nest = new WaspNest(100, 100);
    }

    @After
    public void restore() {
        Gdx.app = app;
    }

    private Wasp wasp() throws Exception {
        Field field = WaspNest.class.getDeclaredField("wasp");
        field.setAccessible(true);
        return (Wasp) field.get(nest);
    }

    private Wasp makeWasp() throws Exception {
        TimeService.updatePlanet(2.1f);
        nest.update(GdxGame.STEP);
        return wasp();
    }

    private void assertFreedOnce() {
        int free = Wasp.POOL.getFree();
        for(Runnable runnable : posted) runnable.run();
        posted.clear();
        assertEquals(free + 1, Wasp.POOL.getFree());
    }

    @Test
    public void oneThatLeavesTheScreenIsGone() throws Exception {
        Wasp wasp = makeWasp();
        wasp.setPosition(1000, 100);
        wasp.update(GdxGame.STEP); //the nest isn't updated, as if it were far away
        assertEquals(true, wasp.isDead());
        assertEquals(null, wasp());
        wasp.destroy(); //something else gets to it in the same step
        assertFreedOnce();
    }

    @Test
    public void aBeatenOneIsGoneAndTheNextWaits() throws Exception {
        Wasp wasp = makeWasp();
        wasp.dropsAs = "rock"; //nothing, as there's no screen to drop anything into
        wasp.destroy();
        wasp.destroy();
        assertFreedOnce();
        TimeService.updatePlanet(1.9f);
        nest.update(GdxGame.STEP);
        assertEquals(null, wasp());
        TimeService.updatePlanet(0.2f);
        nest.update(GdxGame.STEP);
        assertEquals(false, wasp().isDead());
    }
}
