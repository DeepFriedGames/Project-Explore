package com.shdwfghtr.ui;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.SnapshotArray;
import com.shdwfghtr.explore.GdxGame;

/** Lets a tap or click beside a window close it, just as its own "no" button would. The tap does nothing else. Give it
 *  only windows with a harmless way out. */
public class TapOutside {
    /** The last button of every dialog is the way out. */
    public static void closes(Dialog dialog) {
        SnapshotArray<Actor> buttons = dialog.getButtonTable().getChildren();
        closes(dialog, (Button) buttons.peek());
    }

    /** Call this each time the window is put on the stage, which it has to be before it's next touched. */
    public static void closes(final Actor window, final Button way) {
        final Stage stage = GdxGame.getUiService().getStage();
        stage.getRoot().addCaptureListener(new InputListener() {
            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                if(window.getStage() == null) { //it was closed some other way
                    stage.getRoot().removeCaptureListener(this);
                    return false;
                }
                if(isCovered(window) || !isOutside(window, event.getTarget(), event.getStageX(), event.getStageY()))
                    return false;
                event.stop(); //what's behind isn't pressed
                return true;
            }

            /** Like every way out, it closes the window when it's let go of. */
            @Override
            public void touchUp(InputEvent event, float x, float y, int pointer, int button) {
                if(event.isTouchFocusCancel()) return;
                stage.getRoot().removeCaptureListener(this);
                if(window.getStage() != null) way.fire(new ChangeListener.ChangeEvent());
            }
        });
    }

    /** Whether another dialog lies on top of this one, and so gets the tap first. */
    static boolean isCovered(Actor window) {
        if(window.getParent() == null) return false;
        Array<Actor> siblings = window.getParent().getChildren();
        for(int i = siblings.indexOf(window, true) + 1; i < siblings.size; i++)
            if(siblings.get(i) instanceof Dialog) return true;
        return false;
    }

    /** A dialog that blocks the screen is itself the target of touches beside it, so this goes by where the touch is.
     *  What's part of the window counts as inside even where it sticks out. */
    static boolean isOutside(Actor window, Actor target, float stageX, float stageY) {
        if(target != window && target != null && target.isDescendantOf(window)) return false;
        Vector2 at = window.stageToLocalCoordinates(new Vector2(stageX, stageY));
        return at.x < 0 || at.y < 0 || at.x >= window.getWidth() || at.y >= window.getHeight();
    }
}
