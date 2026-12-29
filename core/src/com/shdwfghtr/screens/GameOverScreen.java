package com.shdwfghtr.screens;

import com.badlogic.gdx.graphics.Color;
import com.shdwfghtr.explore.RunText;

/** Says how the run ended. The save is already gone by now, so closing the game here can't bring the player back. */
public class GameOverScreen extends RunEndScreen {
    private final Summary summary;
    private final String cause;

    private GameOverScreen(Summary summary, String cause) {
        this.summary = summary;
        this.cause = cause;
    }

    /** Permadeath!!! Remembers the statistics for the screen, and erases the save at once. */
    static GameOverScreen endRun(String cause) {
        Summary summary = new Summary();
        eraseRun();
        return new GameOverScreen(summary, cause == null ? RunText.CAUSE_UNKNOWN : cause);
    }

    @Override
    public void show() {
        super.show();
        addHeading(RunText.DEATH_TITLE, Color.WHITE, RunText.DEATH_MESSAGE);
        addLine(RunText.CAUSE, cause);
        addStatistics(summary);
        addButtons(new String[]{RunText.NEW_RUN}, new Runnable() {
            @Override
            public void run() {
                goToScreen(new TravelScreen());
            }
        });
    }

    @Override
    void goToPreviousScreen() {
        //there's nothing to go back to
    }
}
