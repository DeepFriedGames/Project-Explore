package com.shdwfghtr.explore;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.ParticleEffectPool;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import com.shdwfghtr.asset.OptionsService;
import com.shdwfghtr.asset.ParticleService;
import com.shdwfghtr.entity.Player;
import com.shdwfghtr.asset.Text;

/** The player's oxygen, and what a planet's air does to them. Everything is counted in game steps, so it's the same
 *  at any frame rate and stands still while the game is paused. Each World has its own, so landing starts afresh.
 *  The numbers are in Atmosphere. */
public class Air {
    private static final int CELL = 16; //the size of the squares that the dust is drawn in

    private final World world;
    private double breath; //how much of the next unit of oxygen has been used
    private int leakLeft, leakSteps, stormSteps, pressureSteps;
    private boolean toldOfLeak, toldOfPressure;
    private Texture white; //made when the first storm is drawn
    private final float[] vertices = new float[20];
    private final ArmorSparks sparks = new ArmorSparks(); //when the pressure takes armor
    private Array<TextureAtlas.AtlasRegion> sparkPictures;

    Air(World world) {
        this.world = world;
    }

    /** Called once for each step of play. */
    public void step(Player player) {
        sparks.step();

        Atmosphere air = world.getAtmosphere();
        if(air.drainsOxygen()) breathe(player);
        boolean sealed = isSealed(player);
        if(air == Atmosphere.NONE && !sealed) leak(player);
        else leakLeft = leakSteps = 0;

        if(air == Atmosphere.THIN) stormSteps = (stormSteps + 1) % Atmosphere.STORM_EVERY;

        if(air == Atmosphere.CRUSHING && !sealed && !Cheats.noDamage && player.armor > 0) press(player);
        else pressureSteps = 0; //armor that's just been picked up lasts the full time
    }

    /** The Bell Jar keeps out leaks, dust and pressure. It doesn't help with water, or make oxygen last longer. */
    private boolean isSealed(Player player) {
        return player.itemActive("bell_jar");
    }

    private void breathe(Player player) {
        //a part of a unit each step, so a change of armor neither skips a unit nor uses two
        breath += 1.0 / (Atmosphere.DRAIN_STEPS + Atmosphere.DRAIN_STEPS_PER_ARMOR * Math.max(player.armor, 0));
        if(breath < 1 - 1e-9) return;
        breath -= 1;
        if(!Cheats.noDamage) player.loseHealth(1, DeathCause.OXYGEN);
        player.oxygenEffect = GdxGame.getParticleService().obtain("oxygen", true);
    }

    /** A hit that reaches the player's armor or oxygen. Where there is no air, it tears the suit. */
    public void hit(Player player) {
        if(world.getAtmosphere() != Atmosphere.NONE || isSealed(player)) return;
        leakLeft = Atmosphere.LEAK_STEPS; //a new hit starts the time again
        puff(player);
        if(!toldOfLeak) GdxGame.getUiService().addMessage(Text.get("message.suit_leak"));
        toldOfLeak = true;
    }

    /** Whether extra oxygen is escaping through a torn suit. */
    public boolean isLeaking() {
        return leakLeft > 0;
    }

    private void leak(Player player) {
        if(leakLeft <= 0) return;
        leakLeft--;
        if(++leakSteps >= Atmosphere.LEAK_STEPS_PER_UNIT) {
            leakSteps = 0;
            if(!Cheats.noDamage) player.loseHealth(1, DeathCause.SUIT_LEAK);
            player.oxygenEffect = GdxGame.getParticleService().obtain("oxygen", true);
            puff(player);
        }
        if(leakLeft == 0) leakSteps = 0;
    }

    private void puff(Player player) {
        if(!OptionsService.areParticlesEnabled()) return;
        ParticleEffectPool.PooledEffect effect = GdxGame.getParticleService().obtain("dust", true);
        ParticleService.colorEffect(effect, Color.WHITE);
        effect.setPosition(player.getCenterX(), player.getCenterY());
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

    /** A haze over the view, clear around the player. Its color changes smoothly from corner to corner of each square. */
    void drawHaze(Batch batch, Color color, float storm, float blend) {
        if(white == null) {
            Pixmap pixel = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
            pixel.setColor(Color.WHITE);
            pixel.fill();
            white = new Texture(pixel);
            pixel.dispose();
        }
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
                batch.draw(white, vertices, 0, vertices.length);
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
