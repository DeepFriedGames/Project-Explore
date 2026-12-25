package com.shdwfghtr.asset;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;

/** The player's choices in the options menu, except for the controls. */
public class OptionsService {
    private static final float DEFAULT_VOLUME = 0.7f; //until the player moves the slider
    private static final Preferences options = Gdx.app.getPreferences("options");
    //all options but the volume have always been saved together with the controls
    private static final Preferences controls = Gdx.app.getPreferences("controls");

    public static void initialize() {
        //particles are on until the player turns them off
        if(!controls.contains("particles")) setParticlesEnabled(true);
    }

    public static float getVolume() {
        return options.getFloat("volume", DEFAULT_VOLUME);
    }

    public static void setVolume(float volume) {
        options.putFloat("volume", volume);
        options.flush();
    }

    public static boolean isFullscreen() {
        return controls.getBoolean("fullscreen", false);
    }

    public static void toggleFullscreen() {
        controls.putBoolean("fullscreen", !isFullscreen());
        controls.flush();
    }

    public static boolean areParticlesEnabled() {
        return controls.getBoolean("particles");
    }

    public static void setParticlesEnabled(boolean enabled) {
        controls.putBoolean("particles", enabled);
        controls.flush();
    }

    public static boolean isShakeEnabled() {
        return controls.getBoolean("shake", true);
    }

    public static void setShakeEnabled(boolean enabled) {
        controls.putBoolean("shake", enabled);
        controls.flush();
    }
}
