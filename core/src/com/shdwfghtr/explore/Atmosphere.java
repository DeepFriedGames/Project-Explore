package com.shdwfghtr.explore;

import com.shdwfghtr.asset.Text;

import java.util.Locale;

/** The five kinds of air, and every number to tune them with. A planet's kind comes from its type, and is looked up
 *  each time it's needed, never stored. The effects are in Air. See "Air for each planet type" in docs/WORLDS.md. */
public enum Atmosphere {
    NONE(0),
    THIN(0.08f),
    STANDARD(0.25f),
    CRUSHING(0.45f),
    LIQUID(0.25f);

    //oxygen, wherever the air can't be breathed: one unit every 1.5 seconds, plus half a second for each point of armor
    static final int DRAIN_STEPS = seconds(1.5f), DRAIN_STEPS_PER_ARMOR = seconds(0.5f);
    //NONE: after a hit, one extra unit every half second, for 3 seconds
    static final int LEAK_STEPS = seconds(3), LEAK_STEPS_PER_UNIT = seconds(0.5f);
    //THIN: a dust storm at the end of every minute on the planet. It takes 2 seconds to fade in, and to fade out
    static final int STORM_EVERY = seconds(60), STORM_STEPS = seconds(12), STORM_FADE = seconds(2);
    /** How thick the dust gets, from 0 to 1, and how far from the player it starts and is at its thickest, in pixels. */
    static final float STORM_HAZE = 0.93f, STORM_STREAKS = 0.6f, STORM_CLEAR = 32, STORM_THICK = 88;
    //CRUSHING: one point of armor every 30 seconds
    static final int PRESSURE_STEPS = seconds(30);

    /** How solid the fog layer is drawn. */
    public final float fog;

    Atmosphere(float fog) {
        this.fog = fog;
    }

    public String getName() {
        return Text.get("atmosphere." + name().toLowerCase(Locale.ROOT));
    }

    /** Whether oxygen runs out all the time. Where the air can be breathed, only hits cost any. */
    public boolean drainsOxygen() {
        return this != STANDARD;
    }

    /** What the player is told it does. Null for STANDARD, which does nothing. */
    public String getEffect() {
        return this == STANDARD ? null : Text.get("atmosphere_effect." + name().toLowerCase(Locale.ROOT));
    }

    private static int seconds(float seconds) {
        return Math.round(seconds / GdxGame.STEP);
    }

    public static Atmosphere of(int planetType) {
        switch(planetType) {
            case 1: return NONE;                //rocky
            case 7: return THIN;                //barren
            case 2: case 3: return CRUSHING;    //ringed, gaseous
            case 6: return LIQUID;              //aquatic
            default: return STANDARD;           //terran, living, station
        }
    }
}
