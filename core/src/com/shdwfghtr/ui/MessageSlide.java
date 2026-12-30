package com.shdwfghtr.ui;

/** When the message box comes down, how long it holds, and when it goes back up. It counts the stage's own time. */
class MessageSlide {
    //in seconds. HOLD is the time in full view, and the slides are on top of it
    static final float SLIDE = 0.5f, HOLD = 3;
    private static final float LONGEST_FRAME = 4 / 60f; //a freeze isn't time to read in. The game's steps have the same limit

    /** SHOW: put the first message in the box. NEXT: drop the first message, and put the one after it in the box.
     *  DONE: drop the first message. The box takes its text away with it. */
    enum Change { NONE, SHOW, NEXT, DONE }

    private enum Phase { AWAY, COMING, HELD, LEAVING }

    private Phase phase = Phase.AWAY;
    private float time; //spent in this phase

    Change step(float seconds, int messages) {
        time += Math.min(seconds, LONGEST_FRAME);
        switch(phase) {
            case AWAY:
                if(messages == 0) break;
                start(Phase.COMING);
                return Change.SHOW;
            case COMING:
                if(time >= SLIDE) start(Phase.HELD);
                break;
            case HELD:
                if(time < HOLD) break;
                //one that's already waiting takes its place where it is, without the box moving
                start(messages > 1 ? Phase.HELD : Phase.LEAVING);
                return messages > 1 ? Change.NEXT : Change.DONE;
            case LEAVING:
                //one that arrives now waits until the box is away
                if(time >= SLIDE) start(Phase.AWAY);
                break;
        }
        return Change.NONE;
    }

    private void start(Phase next) {
        phase = next;
        time = 0;
    }

    /** How much of the box is in view, from 0 to 1. */
    float getShown() {
        switch(phase) {
            case COMING: return Math.min(1, time / SLIDE);
            case HELD: return 1;
            case LEAVING: return Math.max(0, 1 - time / SLIDE);
            default: return 0;
        }
    }
}
