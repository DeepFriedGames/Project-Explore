package com.shdwfghtr.screens;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.controllers.Controller;
import com.badlogic.gdx.controllers.ControllerAdapter;
import com.badlogic.gdx.controllers.Controllers;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import com.shdwfghtr.asset.ControllerService;
import com.shdwfghtr.explore.GdxGame;
import com.shdwfghtr.explore.Messages;
import com.shdwfghtr.explore.StartHints;
import com.shdwfghtr.explore.WorldLoader;

/** Shown between the star map and a planet that isn't made yet. There's no way back from it: the loader can't be
 *  stopped. Any button but back skips the wait for reading, even one pressed before the planet is ready. */
public class LoadingScreen extends Menu {
    /** The least time this is on screen, in seconds of game time, so that it can be read. */
    private static final float MIN_SECONDS = 1;
    private static int lastHint = -1; //so that the next landing gets another one

    private final WorldLoader loader;
    private final Table content = new Table();
    private float age;
    private boolean skipped;

    private final ControllerAdapter gamepad = new ControllerAdapter() {
        @Override
        public boolean buttonDown(Controller controller, int button) {
            int back = controller.getMapping().buttonBack;
            if(ControllerService.isGamepad()) {
                back = ControllerService.getInput("back");
            }
            if(button != back) skip();
            return true;
        }
    };

    LoadingScreen(WorldLoader loader) {
        super("");
        this.loader = loader;
    }

    @Override
    public void show() {
        super.show();

        lastHint = pickHint(lastHint, Messages.LOADING_HINTS.length, MathUtils.random);
        BitmapFont header = GdxGame.getUiService().getHeaderFont(), body = GdxGame.getUiService().getBodyFont();
        content.setFillParent(true);
        content.pad(16);
        addLine(Messages.LOADING_TITLE, header, Color.WHITE).padBottom(24).row();
        addLine(loader.world.getDesignation(), header, Color.WHITE).padBottom(48).row();
        addLine(Messages.LOADING_HINTS[lastHint], body, Color.WHITE).padBottom(48).row();
        addLine(Messages.LOADING_BACK + StartHints.getName("back") + Messages.LOADING_BACK_END, body, Color.LIGHT_GRAY);
        StartHints.setReturnTold();
        table.addActor(content);

        table.setTouchable(Touchable.enabled); //so that a tap anywhere reaches it
        table.addListener(new InputListener() {
            @Override
            public boolean keyDown(InputEvent event, int keycode) {
                if(keycode != Input.Keys.BACK && keycode != Input.Keys.ESCAPE
                        && !(ControllerService.isKeyboard() && keycode == ControllerService.getInput("back"))) skip();
                return true;
            }

            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                skip();
                return true;
            }
        });
        Controllers.addListener(gamepad);
    }

    private Cell<Label> addLine(String text, BitmapFont font, Color color) {
        Label label = new Label(text, new Label.LabelStyle(font, color));
        label.setAlignment(Align.center);
        label.setWrap(true);
        return content.add(label).growX();
    }

    /** A hint other than the last one. -1 means there was none yet. */
    static int pickHint(int last, int count, java.util.Random random) {
        if(last < 0) return random.nextInt(count);
        int pick = random.nextInt(count - 1);
        return pick < last ? pick : pick + 1;
    }

    private void skip() {
        skipped = true;
    }

    @Override
    public void render(float delta) {
        super.render(delta);
        //or this screen would stay for good
        if(loader.getFailure() != null) throw new IllegalStateException("the planet couldn't be made", loader.getFailure());
        age += Math.min(delta, 1/30f); //a moment's hitch shouldn't use up the time for reading
        if(loader.getProgress() >= 1 && (skipped || age >= MIN_SECONDS) && !GdxGame.isLeaving())
            goToScreen(new GameScreen(loader.world));
    }

    @Override
    void goToPreviousScreen() {
        //there's no going back while the planet is being made
    }
}
