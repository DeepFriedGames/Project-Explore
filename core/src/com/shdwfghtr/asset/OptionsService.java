package com.shdwfghtr.asset;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;

/** The player's choices in the options menu, except for the controls. */
public class OptionsService {
    private static final float DEFAULT_VOLUME = 0.7f; //until the player moves the slider
    private static final Preferences options = Gdx.app.getPreferences("options");
    //all options but the volumes have always been saved together with the controls
    private static final Preferences controls = Gdx.app.getPreferences("controls");

    public static void initialize() {
        //particles are on until the player turns them off
        if(!controls.contains("particles")) setParticlesEnabled(true);
    }

    public static float getMusicVolume() {
        return options.getFloat("music_volume", getOldVolume());
    }

    public static void setMusicVolume(float volume) {
        options.putFloat("music_volume", volume);
        options.flush();
    }

    public static float getSfxVolume() {
        return options.getFloat("sfx_volume", getOldVolume());
    }

    public static void setSfxVolume(float volume) {
        options.putFloat("sfx_volume", volume);
        options.flush();
    }

    /** There used to be one volume for everything. Both start from it until they're changed. */
    private static float getOldVolume() {
        return options.getFloat("volume", DEFAULT_VOLUME);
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

    public static boolean areHintsEnabled() {
        return controls.getBoolean("hints", true);
    }

    public static void setHintsEnabled(boolean enabled) {
        controls.putBoolean("hints", enabled);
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
