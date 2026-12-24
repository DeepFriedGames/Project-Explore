import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.shdwfghtr.entity.*;
import com.shdwfghtr.explore.*;

/**
 * Fights the boss with real key presses, reacting to its state: "run Fight SECONDS" through the run-game driver.
 * It knows StarterBoss's states. If yours differ, change the two marked lines in a copy of this file.
 */
public class Fight {
    static int left, startFrames; static float startOxygen; static String last; static boolean met;

    public static void run(String[] a) {
        left = startFrames = (a.length > 0 ? Integer.parseInt(a[0]) : 40) * 60; last = ""; met = false; startOxygen = Player.CURRENT.health;
        Gdx.app.postRunnable(Fight::frame);
    }

    static void frame() {
        try { if (fight() && --left > 0) Gdx.app.postRunnable(Fight::frame); else keys(false); if (left == 0) GameDriver.say("BOSS fight ran out of time"); }
        catch (Exception e) { keys(false); GameDriver.say("ERROR the fight script stopped: " + e); }
    }

    static void keys(boolean down) { for (int k : new int[]{Keys.X, Keys.LEFT, Keys.RIGHT}) GameDriver.press(k, down); }

    static boolean fight() throws Exception {
        keys(false);
        Boss boss = null; Player p = Player.CURRENT;
        for (Entity e : World.CURRENT.getActiveEntities()) if (e instanceof Boss) boss = (Boss) e;
        if (boss == null || boss.isDead()) {
            if (!met) return true; // still walking in
            GameDriver.say("BOSS beaten in " + (startFrames - left) / 60 + "s, oxygen " + Math.round(startOxygen) + " to " + Math.round(p.health)); return false;
        }
        if (p.isDead() || p.health <= 0) { GameDriver.say("BOSS won: the player died"); return false; }
        met = true; String state = GameDriver.get(boss, "state").toString();
        if (!state.equals(last)) { last = state; GameDriver.say("BOSS " + state + " health=" + Math.round(boss.health) + " player oxygen=" + Math.round(p.health)); }
        boolean dodge = state.equals("WARNING") || state.equals("FALLING"); // <- when to get out of the way
        boolean attack = state.equals("RESTING");                           // <- when to hit back
        float gap = p.getCenterX() - boss.getCenterX(), distance = Math.abs(gap); boolean goRight = gap >= 0;
        Sector room = World.CURRENT.getSector(p.getCenterX(), p.getCenterY());
        if (dodge && distance < 45) {
            if (distance < 15 && room.getRight() - p.getCenterX() < 60) goRight = false;
            if (distance < 15 && p.getCenterX() - room.getX() < 60) goRight = true;
            GameDriver.press(goRight ? Keys.RIGHT : Keys.LEFT, true);
        } else if (attack) {
            if (distance > 70 || p.left != goRight) GameDriver.press(goRight ? Keys.LEFT : Keys.RIGHT, true); // close in, or turn to face it
            else if (distance < 34) GameDriver.press(goRight ? Keys.RIGHT : Keys.LEFT, true);
            if (left % 2 == 0) GameDriver.press(Keys.X, true);
        }
        return true;
    }
}
