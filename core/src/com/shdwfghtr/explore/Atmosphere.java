package com.shdwfghtr.explore;

import com.shdwfghtr.asset.Text;

import java.util.Locale;

/** The five kinds of air, and every number to tune them with. A planet's kind comes from its type, and is looked up
 *  each time it's needed, never stored. The effects are in Air. See "Air for each planet type" in docs/WORLDS.md. */
public enum Atmosphere {
    //how thick the fog is, and the seconds in which a unit of oxygen runs out, without armor. 0 for never
    NONE(0, 0.6f),
    THIN(0.08f, 1.5f),
    STANDARD(0.25f, 0),
    CRUSHING(0.45f, 1.5f),
    LIQUID(0.25f, 0.6f);

    //on every planet: what a hit costs leaks out at one unit every 30 milliseconds
    static final int LEAK_STEPS_PER_UNIT = 2;
    //THIN: a dust storm at the end of every minute on the planet. It takes 2 seconds to fade in, and to fade out
    static final int STORM_EVERY = seconds(60), STORM_STEPS = seconds(12), STORM_FADE = seconds(2);
    /** How thick the dust gets, from 0 to 1, and how far from the player it starts and is at its thickest, in pixels. */
    static final float STORM_HAZE = 0.93f, STORM_STREAKS = 0.6f, STORM_CLEAR = 32, STORM_THICK = 88;
    //CRUSHING: one point of armor every 30 seconds
    static final int PRESSURE_STEPS = seconds(30);

    /** How solid the fog layer is drawn. */
    public final float fog;
    /** How many steps of the game a unit of oxygen lasts without armor. 0 if it doesn't run out. */
    final int drainSteps;

    Atmosphere(float fog, float drainSeconds) {
        this.fog = fog;
        this.drainSteps = seconds(drainSeconds);
    }

    public String getName() {
        return Text.get("atmosphere." + name().toLowerCase(Locale.ROOT));
    }

    /** Whether oxygen runs out all the time. Where the air can be breathed, only hits cost any. */
    public boolean drainsOxygen() {
        return drainSteps > 0;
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
