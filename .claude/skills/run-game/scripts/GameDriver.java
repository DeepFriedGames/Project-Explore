import com.badlogic.gdx.*;
import com.badlogic.gdx.backends.lwjgl3.*;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.utils.ScreenUtils;
import com.shdwfghtr.entity.*;
import com.shdwfghtr.explore.*;
import java.io.*;
import java.lang.reflect.*;
import java.util.*;
import java.util.concurrent.LinkedBlockingQueue;

/**
 * Runs the real game and obeys commands appended to a text file, one per line.
 * Uses reflection where main and refactor differ, so one driver works on both.
 * Commands are documented in ../SKILL.md. Each reply is printed on its own line.
 */
public class GameDriver {
    static final int ROOM_W = 17 * 16, ROOM_H = 14 * 16;
    static final Set<Integer> held = new HashSet<>();
    static final List<Integer> pressed = new ArrayList<>();
    static final LinkedBlockingQueue<String> queue = new LinkedBlockingQueue<>();
    static int wait, frame, landing, auto, stuck;
    static String dir = "Right", lastRoom = "";
    static float lastX;
    static float[] enter;

    // ---- helpers -------------------------------------------------------
    static void say(String s) { System.out.println(s); System.out.flush(); }
    static Object screen() { return ((Game) Gdx.app.getApplicationListener()).getScreen(); }
    static String screenName() { return screen() == null ? "none" : screen().getClass().getSimpleName(); }
    static boolean playing() { return screenName().equals("GameScreen") && Player.CURRENT != null && World.CURRENT != null; }

    static Field field(Class<?> c, String... names) {
        for (; c != null; c = c.getSuperclass())
            for (Field f : c.getDeclaredFields())
                for (String n : names) if (f.getName().equals(n)) { f.setAccessible(true); return f; }
        return null;
    }
    static Object get(Object o, String... names) throws Exception {
        Field f = field(o.getClass(), names);
        return f == null ? null : f.get(o);
    }
    static int key(String name) {
        for (int c = 0; c < 256; c++) { String s = Input.Keys.toString(c); if (s != null && s.equalsIgnoreCase(name.replace('_', ' '))) return c; }
        throw new IllegalArgumentException("unknown key '" + name + "' (try Left, Right, Up, Down, Z, X, Enter, Escape)");
    }
    static void press(int c, boolean down) {
        if (down) { if (held.add(c)) Gdx.input.getInputProcessor().keyDown(c); }
        else if (held.remove(c)) Gdx.input.getInputProcessor().keyUp(c);
    }

    /** The star map's planet loaders: WorldLoader[] on main, WorldUIGroup[] on refactor. */
    static List<WorldLoader> planets() throws Exception {
        List<WorldLoader> out = new ArrayList<>();
        Object a = get(screen(), "loaders", "worldUIGroups");
        if (a != null) for (int i = 0; i < Array.getLength(a); i++) {
            Object e = Array.get(a, i);
            out.add(e instanceof WorldLoader ? (WorldLoader) e : (WorldLoader) get(e, "worldLoader"));
        }
        if (out.isEmpty()) throw new IllegalStateException("not on the star map (screen is " + screenName() + ")");
        return out;
    }
    static String type(int index) { return World.getType(index).replace("planet_", ""); }

    /** Gives a planet the gravity of its type. False on older code, where the two have nothing to do with each other. */
    static boolean typeGravity(World w) throws Exception {
        try { field(World.class, "gravity").setFloat(w, (Float) World.class.getMethod("getGravity", int.class).invoke(null, w.index)); return true; }
        catch (NoSuchMethodException old) { return false; }
    }

    /** Gives a planet forced to another type that type's colours, in this system's star light. Planets with an even
     *  number get the first of the type's two palettes and odd ones the second. Older code has no such palettes. */
    static void typeColours(World w, int planet) throws Exception {
        try {
            Class<?> star = Class.forName("com.shdwfghtr.explore.StarType"), data = Class.forName("com.shdwfghtr.asset.DataService");
            Object light = star.getMethod("of", long.class).invoke(null, data.getMethod("getSeed").invoke(null));
            w.palette = (Color[]) Class.forName("com.shdwfghtr.asset.PaletteService").getMethod("planetPalette", String.class, float.class, star)
                    .invoke(null, World.getType(w.index), planet % 2 * 0.5f, light);
        } catch (ClassNotFoundException | NoSuchMethodException old) { }
    }

    static void land(int i, Integer type) throws Exception {
        WorldLoader l = planets().get(i);
        if (type != null) { l.world.index = type; typeGravity(l.world); typeColours(l.world, i); }
        landing = 1800;
        for (Method m : screen().getClass().getDeclaredMethods()) if (m.getName().equals("travel")) {
            m.setAccessible(true); m.invoke(screen(), l); return; // as the Travel button does, loading screen and all
        }
        World.CURRENT = l.world;
        Field f = field(screen().getClass(), "loading");
        if (f != null) { // older code won't leave the map until its curtain is on the stage
            try {
                Class<?> asset = Class.forName("com.shdwfghtr.explore.Asset");
                com.badlogic.gdx.scenes.scene2d.Stage stage = (com.badlogic.gdx.scenes.scene2d.Stage) asset.getMethod("getStage").invoke(null);
                com.badlogic.gdx.scenes.scene2d.Actor curtain = (com.badlogic.gdx.scenes.scene2d.Actor) asset.getMethod("getCurtain").invoke(null);
                curtain.setBounds(0, 0, stage.getWidth(), stage.getHeight()); curtain.clearActions(); stage.addActor(curtain);
            } catch (NoSuchMethodException | ClassNotFoundException noCurtain) { } // newer code: the game itself does the fading
            f.set(screen(), l);
        }
        Thread t = new Thread(l); t.setDaemon(true); t.start();
    }

    static float[] doorway(String prefix) {
        World w = World.CURRENT;
        for (int y = 0; y < w.getHeight(); y++) for (int x = 0; x < w.getWidth(); x++) {
            Sector s = w.getSector(x, y);
            if (s == null || !s.name.startsWith(prefix)) continue;
            Sector r = x + 1 < w.getWidth() ? w.getSector(x + 1, y) : null;
            boolean right = r != null && !r.name.startsWith("dead");
            float edge = right ? (x + 1) * ROOM_W : x * ROOM_W, in = right ? -50 : 36, out = right ? 20 : -34;
            return new float[]{edge + out, edge + in, y * ROOM_H + 90, x, y};
        }
        return null;
    }

    static void state() {
        StringBuilder b = new StringBuilder("STATE frame=" + frame + " fps=" + Gdx.graphics.getFramesPerSecond() + " screen=" + screenName());
        if (playing()) {
            Player p = Player.CURRENT; World w = World.CURRENT; Sector s = w.getSector(p.getX(), p.getY());
            b.append(String.format(Locale.ROOT, " x=%.1f y=%.1f dx=%.2f dy=%.2f oxygen=%.0f/%d missiles=%d planet=%s type=%d(%s) room=%s",
                    p.getX(), p.getY(), p.d.x, p.d.y, p.health, p.maxHealth, p.missiles, w.getName(), w.index, type(w.index), s == null ? "none" : s.name));
        }
        say(b.toString());
    }

    static void map() {
        Player p = Player.CURRENT; World w = World.CURRENT;
        for (int dy = 8; dy >= -6; dy--) {
            StringBuilder b = new StringBuilder("MAP ");
            for (int dx = -18; dx <= 18; dx++) {
                char c; try { c = w.getChar(p.getCenterX() + dx * 16, p.getCenterY() + dy * 16); } catch (Exception e) { c = '~'; }
                if (c == 0) c = '!';
                for (Entity e : w.getActiveEntities())
                    if (e != p && Math.abs(e.getCenterX() - p.getCenterX() - dx * 16) < 8 && Math.abs(e.getCenterY() - p.getCenterY() - dy * 16) < 8)
                        c = e instanceof Enemy ? 'E' : e instanceof Door ? 'D' : e instanceof Item ? 'i' : 'o';
                b.append(dx == 0 && dy == 0 ? 'P' : c);
            }
            say(b.toString());
        }
    }

    static void world() {
        World w = World.CURRENT; Player p = Player.CURRENT;
        for (int y = w.getHeight() - 1; y >= 0; y--) {
            StringBuilder b = new StringBuilder("WORLD ");
            for (int x = 0; x < w.getWidth(); x++) {
                Sector s = w.getSector(x, y); String n = s == null ? "dead" : s.name;
                boolean here = (int) (p.getX() / ROOM_W) == x && (int) (p.getY() / ROOM_H) == y;
                b.append(here ? 'P' : n.startsWith("dead") ? '.' : n.contains("hall") ? '=' : n.contains("shaft") ? '|'
                        : n.startsWith("start") ? 'S' : n.startsWith("boss") ? '$' : n.startsWith("item") ? n.charAt(4) : '?');
            }
            say(b.toString());
        }
    }

    static void doors() throws Exception {
        int normal = 0, stuckShut = 0, marked = 0, markedLocked = 0;
        Set<Object> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Field g : World.class.getDeclaredFields()) {
            g.setAccessible(true);
            Object o = Modifier.isStatic(g.getModifiers()) ? null : g.get(World.CURRENT);
            if (!(o instanceof Iterable)) continue;
            List<Object> copy = new ArrayList<>(); for (Object e : (Iterable<?>) o) copy.add(e);
            for (Object e : copy) if (e instanceof Door && seen.add(e)) {
                Door d = (Door) e;
                if (d.getName().contains("locked")) { marked++; if (d.isLocked()) markedLocked++; }
                else { normal++; if (d.isLocked()) stuckShut++; }
            }
        }
        say("DOORS ordinary=" + normal + " ordinary_but_locked=" + stuckShut + " switch_doors=" + marked + " switch_doors_locked=" + markedLocked);
    }

    /** Lists visible on-screen elements, with the point to pass to 'click'. */
    static void ui() throws Exception {
        Object service; // main has the interface behind GdxGame.getUiService(), refactor in a field, and older code in Asset
        try { service = GdxGame.class.getMethod("getUiService").invoke(null); }
        catch (NoSuchMethodException e) { Field f = field(GdxGame.class, "uiService"); service = f == null ? null : f.get(null); }
        com.badlogic.gdx.scenes.scene2d.Stage stage = (com.badlogic.gdx.scenes.scene2d.Stage)
                (service == null ? Class.forName("com.shdwfghtr.explore.Asset") : service.getClass()).getMethod("getStage").invoke(service);
        list(stage, stage.getRoot());
    }
    static void list(com.badlogic.gdx.scenes.scene2d.Stage stage, com.badlogic.gdx.scenes.scene2d.Group g) {
        for (com.badlogic.gdx.scenes.scene2d.Actor a : new ArrayList<>(Arrays.asList(g.getChildren().toArray(com.badlogic.gdx.scenes.scene2d.Actor.class)))) {
            if (!a.isVisible()) continue;
            com.badlogic.gdx.math.Vector2 v = stage.stageToScreenCoordinates(a.localToStageCoordinates(new com.badlogic.gdx.math.Vector2(a.getWidth() / 2, a.getHeight() / 2)));
            String kind = a.getClass().getSimpleName(); if (kind.isEmpty()) kind = a.getClass().getSuperclass().getSimpleName();
            String text = a instanceof com.badlogic.gdx.scenes.scene2d.ui.Label ? " text=\"" + ((com.badlogic.gdx.scenes.scene2d.ui.Label) a).getText().toString().replace('\n', ' ') + "\"" : "";
            boolean off = v.x < 0 || v.y < 0 || v.x > Gdx.graphics.getWidth() || v.y > Gdx.graphics.getHeight() || a.getWidth() <= 0 || a.getHeight() <= 0;
            say("UI " + kind + (a.getName() == null ? "" : " '" + a.getName() + "'") + text + " click=" + Math.round(v.x) + "," + Math.round(v.y)
                    + " size=" + Math.round(a.getWidth()) + "x" + Math.round(a.getHeight()) + (off ? " OFFSCREEN_OR_EMPTY" : ""));
            if (a instanceof com.badlogic.gdx.scenes.scene2d.Group) list(stage, (com.badlogic.gdx.scenes.scene2d.Group) a);
        }
    }

    static void killBoss() throws Exception {
        boolean found = false;
        for (Entity e : World.CURRENT.getActiveEntities()) if (e instanceof Boss && !((Boss) e).isDead()) {
            found = true; Method m = null;
            for (Class<?> c = e.getClass(); m == null; c = c.getSuperclass())
                try { m = c.getDeclaredMethod("takeDamage", float.class); } catch (NoSuchMethodException x) { /* look in parent */ }
            m.setAccessible(true); say("BOSS killing " + e.getName());
            try { m.invoke(e, 9999f); say("BOSS dead=" + ((Boss) e).isDead()); }
            catch (InvocationTargetException x) { say("ERROR killing the boss threw an exception (a crash in normal play)"); x.getCause().printStackTrace(System.out); }
        }
        if (!found) say("ERROR no living boss is active (use: goto boss)");
    }

    /** Walks one way, jumping when stuck, shooting, and turning round at dead ends. */
    static void autopilot() {
        int keyDir = key(dir);
        if (--auto == 0 || !playing()) {
            for (String k : new String[]{"Left", "Right", "Z", "X", "Up"}) press(key(k), false);
            if (!playing()) say("AUTO stopped: screen is " + screenName());
            auto = 0; return;
        }
        Player p = Player.CURRENT; press(keyDir, true);
        stuck = Math.abs(p.getX() - lastX) < 0.2f ? stuck + 1 : Math.max(0, stuck - 2); lastX = p.getX();
        press(key("Z"), stuck > 4 && frame % 50 < 30); press(key("X"), frame % 14 < 3); press(key("Up"), stuck > 80 && frame % 100 < 50);
        if (stuck > 260) { press(keyDir, false); dir = dir.equalsIgnoreCase("Left") ? "Right" : "Left"; stuck = 0; }
        Sector s = World.CURRENT.getSector(p.getX(), p.getY());
        String n = s == null ? "none" : s.name + "@" + (int) (p.getX() / ROOM_W) + "," + (int) (p.getY() / ROOM_H);
        if (!n.equals(lastRoom)) { lastRoom = n; say("ROOM " + n + " frame=" + frame + " oxygen=" + Math.round(p.health)); }
    }

    // ---- command loop --------------------------------------------------
    static void step() throws Exception {
        frame++;
        if (auto > 0) { autopilot(); return; }
        if (landing > 0) {
            if (playing()) { landing = 0; wait = 30; say("LANDED"); }
            else if (--landing == 0) say("ERROR landing timed out on " + screenName());
            return;
        }
        if (wait > 0) { if (--wait == 0) { for (int c : pressed) press(c, false); pressed.clear(); } return; }
        if (enter != null) {
            float[] d = enter; enter = null; wait = 5;
            Player.CURRENT.setPosition(d[1], d[2]); Player.CURRENT.d.set(0, 0); say("GOTO room " + (int) d[3] + "," + (int) d[4]); return;
        }
        String line;
        while (wait == 0 && landing == 0 && auto == 0 && (line = queue.poll()) != null) {
            String[] a = line.trim().split("\\s+");
            if (a[0].isEmpty()) continue;
            try { run(a); } catch (Throwable t) {
                Throwable c = t instanceof InvocationTargetException ? t.getCause() : t;
                say("ERROR " + line + " -> " + c); if (!(c instanceof IllegalArgumentException || c instanceof IllegalStateException)) c.printStackTrace(System.out);
            }
        }
    }

    static void needPlay() { if (!playing()) throw new IllegalStateException("needs a planet: use 'land 0' first (screen is " + screenName() + ")"); }

    static void run(String[] a) throws Exception {
        switch (a[0]) {
            case "mark": say("DONE " + a[1]); break;
            case "wait": wait = Integer.parseInt(a[1]); break;
            case "hold": for (String k : a[1].split(",")) { int c = key(k); pressed.add(c); press(c, true); } wait = Integer.parseInt(a[2]); break;
            case "click": { int x = Integer.parseInt(a[1]), y = Integer.parseInt(a[2]); InputProcessor p = Gdx.input.getInputProcessor();
                p.mouseMoved(x, y); p.touchDown(x, y, 0, 0); p.touchUp(x, y, 0, 0); break; }
            case "shot": { Pixmap p = ScreenUtils.getFrameBufferPixmap(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
                for (int i = 3; i < p.getWidth() * p.getHeight() * 4; i += 4) p.getPixels().put(i, (byte) 255);
                PixmapIO.writePNG(Gdx.files.absolute(a[1]), p, 6, true); p.dispose(); say("SHOT " + a[1]); break; }
            case "planets": { int i = 0; for (WorldLoader l : planets()) {
                Field g = field(World.class, "gravity"); say("PLANET " + i++ + " type=" + l.world.index + "(" + type(l.world.index) + ") gravity=" + Math.round(g.getFloat(l.world) * 100) + "%"); } break; }
            case "land": land(Integer.parseInt(a[1]), a.length > 2 ? Integer.valueOf(a[2]) : null); break;
            case "state": state(); break;
            case "ui": ui(); break;
            case "map": needPlay(); map(); break;
            case "world": needPlay(); world(); break;
            case "doors": needPlay(); doors(); break;
            case "entities": needPlay(); for (Entity e : World.CURRENT.getActiveEntities())
                say(String.format(Locale.ROOT, "ENTITY %s %s x=%.0f y=%.0f", e.getClass().getSimpleName(), e.getName(), e.getX(), e.getY())); break;
            case "goto": { needPlay(); float[] d = doorway(a[1]); if (d == null) throw new IllegalArgumentException("no room starts with '" + a[1] + "' on this planet");
                // wait outside the door first so it loads: bosses crash if they wake before their door does
                Player.CURRENT.setPosition(d[0], d[2]); Player.CURRENT.d.set(0, 0); enter = d; wait = 15; break; }
            case "auto": needPlay(); dir = a[1]; auto = Integer.parseInt(a[2]); stuck = 0; lastRoom = ""; break;
            case "oxygen": needPlay(); Player.CURRENT.health = Float.parseFloat(a[1]); break;
            case "god": needPlay(); Player.CURRENT.maxHealth = 99999; Player.CURRENT.health = 99999; break;
            case "gravity": needPlay(); field(World.class, "gravity").setFloat(World.CURRENT, Float.parseFloat(a[1]) / 100f); break;
            case "kill-boss": needPlay(); killBoss(); break;
            case "run": Class.forName(a[1]).getMethod("run", String[].class).invoke(null, (Object) Arrays.copyOfRange(a, 2, a.length)); break;
            case "quit": Gdx.app.exit(); break;
            default: throw new IllegalArgumentException("unknown command (see the run-game SKILL.md)");
        }
    }

    static void follow(File f) {
        try (RandomAccessFile r = new RandomAccessFile(f, "r")) {
            while (true) { String s = r.readLine(); if (s == null) Thread.sleep(20); else queue.add(s); }
        } catch (Exception e) { say("ERROR reading commands: " + e); }
    }

    public static void main(String[] x) {
        File commands = new File(x[0]);
        Thread t = new Thread(() -> follow(commands)); t.setDaemon(true); t.start();
        com.badlogic.gdx.controllers.Controllers.preferredManager = "com.badlogic.gdx.controllers.ControllerManagerStub";
        Lwjgl3ApplicationConfiguration c = new Lwjgl3ApplicationConfiguration();
        c.setWindowedMode(Integer.parseInt(x[1]), Integer.parseInt(x[2]));
        c.useVsync(false); c.setForegroundFPS(Integer.parseInt(x[3])); c.disableAudio(true);
        new Lwjgl3Application(new GdxGame(new DesktopServices()) {
            boolean ready;
            @Override public void render() {
                // LWJGL3 restores Gdx.input every frame, so wrap it again whenever that happens
                if (!Proxy.isProxyClass(Gdx.input.getClass())) {
                    final Input in = Gdx.input;
                    Gdx.input = (Input) Proxy.newProxyInstance(GameDriver.class.getClassLoader(), new Class[]{Input.class}, (p, m, a) -> {
                        if (m.getName().equals("isKeyPressed") && held.contains(a[0])) return true;
                        try { return m.invoke(in, a); } catch (InvocationTargetException e) { throw e.getCause(); }
                    });
                }
                if (!ready && screenName().equals("TravelScreen")) { ready = true; say("READY"); }
                if (ready) try { step(); } catch (Exception e) { say("ERROR " + e); }
                super.render();
            }
        }, c);
    }
}
