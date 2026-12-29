package com.shdwfghtr.ui;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.shdwfghtr.explore.GdxGame;
import com.shdwfghtr.screens.VictoryScreen;

public class LeavePlanetDialog extends Dialog {
    public LeavePlanetDialog() {
        super("Leave Planet?", GdxGame.getUiService().getSkin());
        text("Are you sure you want\nto leave this Planet?")
                .button("Yes", 1)
                .button("No", 0);
    }

    @Override
    public Dialog show(Stage stage) {
        super.show(stage);
        TapOutside.closes(this);
        return this;
    }

    @Override
    protected void result(Object object) {
        if(object.equals(1)) GdxGame.goToScreen(VictoryScreen.orStarMap());
        remove();
    }
}
