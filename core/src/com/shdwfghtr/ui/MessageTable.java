package com.shdwfghtr.ui;

import com.badlogic.gdx.graphics.g2d.NinePatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.NinePatchDrawable;
import com.badlogic.gdx.utils.Align;
import com.shdwfghtr.asset.UserInterfaceService;
import com.shdwfghtr.explore.GdxGame;

/** Waits just above the screen, and slides down with each message that UserInterfaceService has. */
class MessageTable extends Table {
    private static final int PAD_X = 10, PAD_TOP = 5, PAD_BOTTOM = 6; //around the text
    //where the darker gray body starts in the dialogs' picture: the black line under their header
    private static final int BODY_TOP = 29;

    private final MessageSlide slide = new MessageSlide();
    private String text;

    MessageTable() {
        super(GdxGame.getUiService().getSkin());
        //the body of a window without its header, so the top corners are square and the bottom ones round
        TextureRegion window = getSkin().getRegion("window");
        TextureRegion body = new TextureRegion(window, 0, BODY_TOP,
                window.getRegionWidth(), window.getRegionHeight() - BODY_TOP);
        setBackground(new NinePatchDrawable(new NinePatch(body, 5, 5, 5, 4)));
        setTouchable(Touchable.disabled);
        setVisible(false);
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        UserInterfaceService ui = GdxGame.getUiService();
        MessageSlide.Change change = slide.step(delta, ui.getMessageCount());
        if(change == MessageSlide.Change.NEXT || change == MessageSlide.Change.DONE) ui.removeMessage();
        if(change == MessageSlide.Change.SHOW || change == MessageSlide.Change.NEXT) {
            text = ui.getMessage();
            fit();
        }
        setVisible(slide.getShown() > 0);
        //its top stays on the top of the screen once it's all in view
        setPosition(Math.round((getParent().getWidth() - getWidth()) / 2),
                HUDTable.HEIGHT - Math.round(slide.getShown() * getHeight()));
    }

    /** Sizes the box to its text. It has to be called again when the screen changes size. */
    void fit() {
        if(text == null) return;
        clearChildren();
        Label label = new Label(text, getSkin());
        label.setAlignment(Align.center);
        //a third of the screen at most, but on a small one the messages still need their usual room
        float room = Math.max(getParent().getWidth() / 3, UserInterfaceService.UI_WIDTH / 3) - 2 * PAD_X;
        float width = (float) Math.ceil(label.getPrefWidth());
        if(width > room) { //only something like the long name of a gamepad
            label.setWrap(true);
            width = (float) Math.floor(room);
            label.setWidth(width); //so that it knows how tall its lines are
        }
        pad(PAD_TOP, PAD_X, PAD_BOTTOM, PAD_X);
        add(label).width(width);
        setSize(width + 2 * PAD_X, (float) Math.ceil(getPrefHeight()));
    }
}
