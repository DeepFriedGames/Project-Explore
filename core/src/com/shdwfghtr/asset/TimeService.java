package com.shdwfghtr.asset;

import java.util.ArrayList;

/** The game's two clocks, and everything that waits for them. The planet's clock stands still while the game on a
 *  planet does. The other never stops, and is for menus, messages and pictures that only decorate. */
public class TimeService {
    private static float time, planetTime; //in seconds
    private static final ArrayList<Timer> TIMERS = new ArrayList<Timer>();

    public static float getTime() {
        return time;
    }

    /** For whatever a planet's timers start from, and everything that pauses with them. */
    public static float getPlanetTime() {
        return planetTime;
    }

    /** Moves the clock that never stops, and finishes the timers that are due. */
    public static void update(float seconds) {
        time += seconds;
        updateTimers();
    }

    /** Moves the planet's clock, which only happens while the planet is being played. */
    public static void updatePlanet(float seconds) {
        planetTime += seconds;
        updateTimers();
    }

    private static void updateTimers() {
        //goes through a copy, because a timer can start or stop others
        for(Timer t : TIMERS.toArray(new Timer[0]))
            if(t.update()) TIMERS.remove(t);
    }

    public static void addTimer(Timer timer) {
        TIMERS.add(timer);
    }

    public static void removeTimer(Timer timer) {
        TIMERS.remove(timer);
    }

    /** Whether this timer is still running. */
    public static boolean contains(Timer timer) {
        return TIMERS.contains(timer);
    }

    public static void clearTimers() {
        TIMERS.clear();
    }

    /** Does something after a while on the planet's clock. If onCompletion returns false, the timer stays, and tries
     *  again. */
    public static class Timer {
        public float start, duration;

        public Timer(float duration) {
            this.start = now();
            this.duration = duration;
        }

        /** The clock that this timer goes by. */
        float now() {
            return planetTime;
        }

        public boolean onCompletion() { return true; }

        public boolean isComplete() {
            return now() > start + duration;
        }

        public boolean update() {
            return isComplete() && onCompletion();
        }

        public void reset() {
            start = now();
            if(!TIMERS.contains(this)) TIMERS.add(this);
        }

        public void reset(float duration) {
            this.start = now();
            this.duration = duration;
            if(!TIMERS.contains(this)) TIMERS.add(this);
        }
    }

    /** A timer for a menu or a message, which carries on while the planet stands still. */
    public static class MenuTimer extends Timer {
        public MenuTimer(float duration) {
            super(duration);
        }

        @Override
        float now() {
            return time;
        }
    }
}
