package com.shdwfghtr.ui;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.shdwfghtr.explore.GdxGame;
import com.shdwfghtr.screens.TravelScreen;
import com.shdwfghtr.asset.Text;

public class LeavePlanetDialog extends Dialog {
    public LeavePlanetDialog() {
        super(Text.get("leave_planet.title"), GdxGame.getUiService().getSkin());
        text(Text.get("leave_planet.question"))
                .button(Text.get("common.yes"), 1)
                .button(Text.get("common.no"), 0);
    }

    @Override
    public Dialog show(Stage stage) {
        super.show(stage);
        TapOutside.closes(this);
        return this;
    }

    @Override
    protected void result(Object object) {
        if(object.equals(1)) GdxGame.goToScreen(new TravelScreen());
        remove();
    }
}
