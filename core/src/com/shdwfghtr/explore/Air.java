package com.shdwfghtr.explore;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import com.shdwfghtr.entity.Armor;
import com.shdwfghtr.entity.Entity;
import com.shdwfghtr.entity.Player;
import com.shdwfghtr.asset.Text;

/** The player's oxygen, and what a planet's air does to them. Everything is counted in game steps, so it's the same
 *  at any frame rate and stands still while the game is paused. Each World has its own, so landing starts afresh.
 *  The numbers are in Atmosphere. */
public class Air {
    private static final int CELL = 16; //the size of the squares that the dust is drawn in
    private static final int BITE_STEPS = 48; //from one gnat bite to the next, however many clouds there are
    private static final double ROUNDING = 1e-5; //parts of a unit don't always add up to quite a whole one

    private final World world;
    private double breath; //how much of the next unit of oxygen has been used
    private double leaking; //how much oxygen the last hits still cost
    private String leakCause;
    private int leakSteps, stormSteps, pressureSteps;
    private int biteSteps; //until gnats can bite again
    private boolean toldOfPressure;
    private Texture white; //one white pixel, made when it's first drawn with
    private final float[] vertices = new float[20];
    private final ArmorSparks sparks = new ArmorSparks(); //when the pressure takes armor
    private Array<TextureAtlas.AtlasRegion> sparkPictures;
    final LeakBubbles bubbles = new LeakBubbles(); //the air escaping after a hit

    Air(World world) {
        this.world = world;
    }

    /** Called once for each step of play. */
    public void step(Player player) {
        sparks.step();
        if(biteSteps > 0) biteSteps--;

        Atmosphere air = world.getAtmosphere();
        boolean sealed = isSealed(player);
        if(air.drainsOxygen() && !(air == Atmosphere.NONE && sealed)) breathe(player, air);
        leak(player);

        if(air == Atmosphere.THIN) stormSteps = (stormSteps + 1) % Atmosphere.STORM_EVERY;

        if(air == Atmosphere.CRUSHING && !sealed && !Cheats.noDamage && player.armor > 0) press(player);
        else pressureSteps = 0; //armor that's just been picked up lasts the full time
    }

    /** The Bell Jar keeps oxygen in where there is no air, and dust and pressure out. It doesn't help with water, or
     *  with hits. */
    private boolean isSealed(Player player) {
        return player.itemActive("bell_jar");
    }

    private void breathe(Player player, Atmosphere air) {
        //a part of a unit each step, so a change of armor neither skips a unit nor uses two
        breath += Armor.getShare(player.armor) / air.drainSteps;
        if(breath < 1 - ROUNDING) return;
        breath -= 1;
        if(!Cheats.noDamage) player.loseHealth(1, DeathCause.OXYGEN);
        player.oxygenEffect = GdxGame.getParticleService().obtain("oxygen", true);
    }

    /** Asked by gnats that have reached the player. All clouds share the wait between bites.
     *  @return whether they may bite in this step */
    public boolean bite() {
        if(biteSteps > 0) return false;
        biteSteps = BITE_STEPS;
        return true;
    }

    /** A hit tears the suit. This much oxygen leaks out, after what's still leaking from earlier hits.
     *  @param cause what did it, from DeathCause */
    public void leak(float oxygen, String cause) {
        if(oxygen <= 0) return;
        leaking += oxygen;
        leakCause = cause;
    }

    /** How far above the player's feet the air comes out, for a picture this tall. Gnats make for it. */
    public static float getHoleHeight(float tall) {
        return LeakBubbles.holeUp(tall);
    }

    /** Where the air comes out after a hit.
     *  @param from what hit the player, or null if it wasn't a creature */
    public void tearSuit(Player player, Entity from) {
        bubbles.tear(from == null ? 0 : Math.signum(player.getCenterX() - from.getCenterX()), player.left);
    }

    /** Whether oxygen is escaping from the last hits. */
    public boolean isLeaking() {
        return leaking >= 1 - ROUNDING;
    }

    private void leak(Player player) {
        if(leakStep()) player.loseHealth(1, leakCause);
    }

    /** Lets out whole units only, as that's what the screen shows. What's left of one waits for the next hit.
     *  @return whether a unit of oxygen went in this step */
    boolean leakStep() {
        if(Cheats.noDamage) leaking = 0;
        if(!isLeaking()) {
            leakSteps = 0;
            return false;
        }
        if(++leakSteps < Atmosphere.LEAK_STEPS_PER_UNIT) return false;
        leakSteps = 0;
        leaking -= 1;
        bubbles.lose();
        return true;
    }

    /** Called once for each step of play, after the player has moved, so that the bubbles leave from where they are. */
    public void stepBubbles(Player player) {
        Vector2 lag = player.getLag(); //back to where they were
        bubbles.step(player.getCenterX(), player.getY(), player.getWidth(), player.getRegionHeight(), player.left,
                -lag.x, -lag.y, player.isSteering());
    }

    /** The particles from a leak, in front of the player. */
    public void drawBubbles(Batch batch, float blend) {
        bubbles.draw(batch, getWhite(), blend);
    }

    private void press(Player player) {
        if(++pressureSteps < Atmosphere.PRESSURE_STEPS) return;
        pressureSteps = 0;
        player.armor--;
        GdxGame.getAudioService().playSound("armor");
        sparks.crackle();
        if(!toldOfPressure) GdxGame.getUiService().addMessage(Text.get("message.pressure"));
        toldOfPressure = true;
    }

    /** The electricity over the armor that the pressure damages, in front of the player. */
    public void drawSparks(Batch batch, float blend, TextureAtlas atlas) {
        if(sparkPictures == null) sparkPictures = atlas.findRegions("suit_spark");
        sparks.draw(batch, Player.CURRENT, sparkPictures, blend);
    }

    /** How strong the dust storm is, from 0 to 1. */
    public float getStorm() {
        if(world.getAtmosphere() != Atmosphere.THIN || isSealed(Player.CURRENT)) return 0;
        int into = stormSteps - (Atmosphere.STORM_EVERY - Atmosphere.STORM_STEPS);
        if(into <= 0) return 0;
        return Math.min(1, Math.min(into, Atmosphere.STORM_STEPS - into) / (float) Atmosphere.STORM_FADE);
    }

    private Texture getWhite() {
        if(white == null) {
            Pixmap pixel = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
            pixel.setColor(Color.WHITE);
            pixel.fill();
            white = new Texture(pixel);
            pixel.dispose();
        }
        return white;
    }

    /** A haze over the view, clear around the player. Its color changes smoothly from corner to corner of each square. */
    void drawHaze(Batch batch, Color color, float storm, float blend) {
        Texture pixel = getWhite();
        //the middle of the player, where they are drawn
        Vector2 lag = Player.CURRENT.getLag().scl(1 - blend);
        float x0 = Player.CURRENT.getCenterX() + lag.x, y0 = Player.CURRENT.getCenterY() + lag.y;
        float left = GameCamera.CURRENT.getX() - CELL, bottom = GameCamera.CURRENT.getY() - CELL;
        for(float y = bottom; y < GameCamera.CURRENT.getTop() + CELL; y += CELL)
            for(float x = left; x < GameCamera.CURRENT.getRight() + CELL; x += CELL) {
                corner(0, x, y, x0, y0, color, storm);
                corner(5, x, y + CELL, x0, y0, color, storm);
                corner(10, x + CELL, y + CELL, x0, y0, color, storm);
                corner(15, x + CELL, y, x0, y0, color, storm);
                batch.draw(pixel, vertices, 0, vertices.length);
            }
    }

    private void corner(int i, float x, float y, float x0, float y0, Color color, float storm) {
        float distance = Vector2.dst(x, y, x0, y0);
        float thickness = MathUtils.clamp((distance - Atmosphere.STORM_CLEAR)
                / (Atmosphere.STORM_THICK - Atmosphere.STORM_CLEAR), 0, 1);
        vertices[i] = x;
        vertices[i + 1] = y;
        vertices[i + 2] = Color.toFloatBits(color.r, color.g, color.b, Atmosphere.STORM_HAZE * storm * thickness);
        vertices[i + 3] = 0;
        vertices[i + 4] = 0;
    }

    void dispose() {
        if(white != null) white.dispose();
    }
}
