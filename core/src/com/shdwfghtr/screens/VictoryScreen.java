package com.shdwfghtr.screens;

import com.badlogic.gdx.Screen;
import com.shdwfghtr.asset.DataService;
import com.shdwfghtr.explore.RunText;

/** Shown once in a run, after both bosses are beaten. The player can go on, or start again. */
public class VictoryScreen extends RunEndScreen {
    private boolean confirming; //whether to erase the run

    /** Where to go from a planet, or when the game starts: here if the player hasn't been told yet. */
    public static Screen orStarMap() {
        return DataService.isVictoryOwed() ? new VictoryScreen() : new TravelScreen();
    }

    @Override
    public void show() {
        super.show();
        DataService.setVictoryShown();
        showResult();
    }

    private void showResult() {
        confirming = false;
        addHeading(RunText.VICTORY_TITLE, RunText.VICTORY_MESSAGE);
        addStatistics(new Summary());
        addButtons(new String[]{RunText.KEEP_EXPLORING, RunText.NEW_RUN}, new Runnable() {
            @Override
            public void run() {
                goToScreen(new TravelScreen());
            }
        }, new Runnable() {
            @Override
            public void run() {
                confirm();
            }
        });
    }

    private void confirm() {
        confirming = true;
        addHeading(RunText.CONFIRM_TITLE, RunText.CONFIRM_MESSAGE);
        addButtons(new String[]{RunText.CANCEL, RunText.ERASE}, new Runnable() {
            @Override
            public void run() {
                showResult();
            }
        }, new Runnable() {
            @Override
            public void run() {
                eraseRun();
                goToScreen(new TravelScreen());
            }
        });
    }

    @Override
    void goToPreviousScreen() {
        if(!isReady()) return;
        if(confirming) showResult();
        else goToScreen(new TravelScreen());
    }
}
