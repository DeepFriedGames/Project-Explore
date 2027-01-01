package com.shdwfghtr.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.shdwfghtr.explore.GdxGame;
import com.shdwfghtr.asset.Text;

public class ExitGameDialog extends Dialog {
    private static final float WIDTH = 240, HEIGHT = 144;

    public ExitGameDialog() {
        super(Text.get("exit.title"), GdxGame.getUiService().getSkin());
        text(Text.get("exit.question")).button(Text.get("common.yes"), 0).button(Text.get("common.no"), 1);
        setSize(WIDTH, HEIGHT);
    }

    /** Opens it at once in the middle, without the fade of other dialogs. */
    @Override
    public Dialog show(Stage stage) {
        setPosition((stage.getWidth() - getWidth()) / 2, (stage.getHeight() - getHeight()) / 2);
        stage.addActor(this);
        TapOutside.closes(this);
        return this;
    }

    @Override
    protected void result(Object object) {
        if(object.equals(0))
            Gdx.app.exit();
        remove();
    }
}
