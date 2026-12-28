package com.shdwfghtr.ui;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.shdwfghtr.asset.PaletteService;
import com.shdwfghtr.asset.TimeService.MenuTimer;
import com.shdwfghtr.asset.TimeService.Timer;
import com.shdwfghtr.explore.GdxGame;

/** Waits just above the screen, and slides down with each message that UserInterfaceService has. */
class MessageTable extends Table {
    private static final float DURATION = 3, SLIDE = 0.5f;

    private final Timer timer = new MenuTimer(DURATION) {
        @Override
        public boolean onCompletion() {
            clearChildren();
            GdxGame.getUiService().removeMessage();
            addAction(Actions.moveBy(0, HUDTable.HEIGHT, SLIDE));
            return true;
        }
    };

    MessageTable() {
        super(GdxGame.getUiService().getSkin());
        setBackground(new TextureRegionDrawable(GdxGame.getTextureAtlasService().findUIRegion("message_box")));
        setBounds(0, HUDTable.HEIGHT, 0, HUDTable.HEIGHT);
        setTouchable(Touchable.disabled);
    }

    @Override
    public void act(float delta) {
        if(GdxGame.getUiService().hasMessage() && timer.isComplete()) {
            addAction(Actions.moveBy(0, - HUDTable.HEIGHT, SLIDE));
            add(new Label(GdxGame.getUiService().getMessage(), getSkin(), "font", PaletteService.getPalette("ui")[17]));
            timer.reset();
        }
        super.act(delta);
    }
}
