package com.shdwfghtr.explore;

import com.shdwfghtr.FakeGdx;
import com.shdwfghtr.asset.ParticleService;
import com.shdwfghtr.entity.Entity;
import com.shdwfghtr.entity.Gnats;
import com.shdwfghtr.entity.Player;
import com.shdwfghtr.entity.Spawner;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;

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

/** Gnats go when their room leaves the view, and their spawner has to bring them back. */
public class GnatReturnTest {
    private final List<Runnable> posted = new ArrayList<Runnable>(); //for the next frame
    private Application app;

    @Before
    public void install() throws Exception {
        FakeGdx.installWithPictures();
        Field particles = GdxGame.class.getDeclaredField("particleService");
        particles.setAccessible(true);
        particles.set(Gdx.app.getApplicationListener(), new ParticleService());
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
    }

    @After
    public void restore() {
        Gdx.app = app;
    }

    private void frames(World world, float roomX) {
        GameCamera.CURRENT.position.set(roomX + Sector.pWIDTH / 2f, Sector.pHEIGHT / 2f, 0);
        for(int i = 0; i < 5; i++) {
            world.update(GdxGame.STEP);
            for(Runnable runnable : posted.toArray(new Runnable[0])) runnable.run();
            posted.clear();
        }
    }

    @Test
    public void theyAreThereAgainOnEveryReturn() throws Exception {
        World world = World.CURRENT = new World(3, 1);
        Field explored = Sector.class.getDeclaredField("explored");
        explored.setAccessible(true);
        for(int x = 0; x < 3; x++) {
            Sector sector = new Sector("hall21", x * Sector.pWIDTH, 0, false, false);
            explored.set(sector, true); //there's no map screen to draw it on
            world.setSector(sector);
        }
        world.palette = new Color[]{Color.WHITE, Color.WHITE, Color.WHITE, Color.WHITE};
        Player.CURRENT = new Player(40, 40);
        Gnats gnats = new Gnats(100, 100);
        Method add = World.class.getDeclaredMethod("addSpawner", Spawner.class);
        add.setAccessible(true);
        add.invoke(world, new Spawner(gnats));
        world.addEntity(gnats);
        for(int visit = 1; visit <= 3; visit++) {
            frames(world, 0);
            assertEquals("visit " + visit, 1, count(world.getActiveEntities()));
            frames(world, 2 * Sector.pWIDTH);
            assertEquals("away " + visit, 1, count(world.getActiveEntities()) + count(world.getInactiveEntities()));
        }
    }

    private static int count(Entity[] entities) {
        int count = 0;
        for(Entity e : entities) if(e instanceof Gnats) count++;
        return count;
    }
}
