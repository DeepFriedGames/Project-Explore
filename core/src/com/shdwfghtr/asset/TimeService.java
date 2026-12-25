package com.shdwfghtr.asset;

import java.util.ArrayList;

/** The game's clock, and everything that waits for it. */
public class TimeService {
    private static float time; //in seconds
    private static final ArrayList<Timer> TIMERS = new ArrayList<Timer>();

    public static float getTime() {
        return time;
    }

    /** Moves the clock on, and finishes the timers that are due. */
    public static void update(float seconds) {
        time += seconds;
        updateTimers();
    }

    public static void updateTimers() {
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

    /** Does something after a while. If onCompletion returns false, the timer stays, and tries again. */
    public static class Timer {
        public float start, duration;

        public Timer(float duration) {
            this.start = time;
            this.duration = duration;
        }

        public boolean onCompletion() { return true; }

        public boolean isComplete() {
            return time > start + duration;
        }

        public boolean update() {
            return (time > start + duration) && onCompletion();
        }

        public void reset() {
            start = time;
            if(!TIMERS.contains(this)) TIMERS.add(this);
        }

        public void reset(float duration) {
            this.start = time;
            this.duration = duration;
            if(!TIMERS.contains(this)) TIMERS.add(this);
        }
    }
}
