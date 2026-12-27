package com.shdwfghtr.screens;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.controllers.Controller;
import com.badlogic.gdx.controllers.ControllerAdapter;
import com.badlogic.gdx.controllers.Controllers;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Array;
import com.shdwfghtr.asset.ControllerService;
import com.shdwfghtr.asset.ConversionService;
import com.shdwfghtr.asset.DataService;
import com.shdwfghtr.asset.InventoryService;
import com.shdwfghtr.entity.Player;
import com.shdwfghtr.explore.GdxGame;
import com.shdwfghtr.explore.RunText;
import com.shdwfghtr.explore.World;

/** What the death and victory screens share: the run's statistics, and buttons that work with a mouse, touch,
 *  keyboard and gamepad. */
abstract class RunEndScreen extends Menu {
    /** Buttons do nothing at first, so that someone still pressing jump doesn't skip the screen unread. */
    private static final float DELAY = 1;
    private static final float STICK_ZONE = 0.5f;

    private final Table content = new Table();
    private final Array<TextButton> buttons = new Array<TextButton>();
    private final Array<Runnable> actions = new Array<Runnable>();
    private final Array<String> labels = new Array<String>();
    private int selected;
    private float age;
    private boolean stickPushed;

    private final ControllerAdapter gamepad = new ControllerAdapter() {
        @Override
        public boolean buttonDown(Controller controller, int button) {
            if(button == getButton(controller, "jump", controller.getMapping().buttonA)
                    || button == getButton(controller, "start", controller.getMapping().buttonStart))
                press(selected);
            else if(button == getButton(controller, "left", controller.getMapping().buttonDpadLeft)
                    || button == getButton(controller, "up", controller.getMapping().buttonDpadUp))
                select(selected - 1);
            else if(button == getButton(controller, "right", controller.getMapping().buttonDpadRight)
                    || button == getButton(controller, "down", controller.getMapping().buttonDpadDown))
                select(selected + 1);
            else return false;
            return true;
        }

        @Override
        public boolean axisMoved(Controller controller, int axis, float value) {
            if(axis != controller.getMapping().axisLeftX) return false;
            if(Math.abs(value) < STICK_ZONE) stickPushed = false;
            else if(!stickPushed) {
                stickPushed = true;
                select(selected + (value < 0 ? -1 : 1));
            }
            return true;
        }
    };

    RunEndScreen() {
        super("");
    }

    /** The statistics, as they are when this is made. */
    static class Summary {
        final long steps = DataService.getPlaySteps();
        final int planets = DataService.getPlanetsVisited();
        final String seed = ConversionService.toString(DataService.getSeed());
        final String bosses;

        Summary() {
            StringBuilder names = new StringBuilder();
            for(int type = 0; type < World.NUM_INDICES; type++)
                if(DataService.isBossTypeBeaten(type)) {
                    String name = World.getType(type).replace("planet_", "");
                    if(names.length() > 0) names.append(", ");
                    names.append(Character.toUpperCase(name.charAt(0))).append(name.substring(1));
                }
            bosses = names.length() > 0 ? names.toString() : RunText.NO_BOSSES;
        }

        String getTime() {
            long seconds = Math.round(steps * (double) GdxGame.STEP);
            long hours = seconds / 3600, minutes = seconds / 60 % 60;
            return (hours > 0 ? hours + ":" + twoDigits(minutes) : "" + minutes) + ":" + twoDigits(seconds % 60);
        }

        private static String twoDigits(long n) {
            return n < 10 ? "0" + n : "" + n;
        }
    }

    /** Erases everything about this run, so the next landing starts from nothing. */
    static void eraseRun() {
        DataService.reset();
        InventoryService.reset();
        Player.CURRENT = new Player(); //the star map shows the player's strength
    }

    @Override
    public void show() {
        super.show();
        GdxGame.getAudioService().setMusic("Intro");
        GdxGame.getAudioService().setVolume(1); //a beaten boss may have been fading it out
        table.add(content);
        table.addListener(new InputListener() {
            @Override
            public boolean keyDown(InputEvent event, int keycode) {
                if(keycode == Input.Keys.ENTER || keycode == Input.Keys.SPACE
                        || (ControllerService.isKeyboard() && keycode == ControllerService.getInput("jump")))
                    press(selected);
                else if(keycode == Input.Keys.LEFT || keycode == Input.Keys.UP) select(selected - 1);
                else if(keycode == Input.Keys.RIGHT || keycode == Input.Keys.DOWN) select(selected + 1);
                else return false;
                return true;
            }
        });
        Controllers.addListener(gamepad); //dispose clears it
    }

    /** The player's own button for this, if they play with a gamepad. */
    private static int getButton(Controller controller, String input, int usual) {
        return ControllerService.isGamepad() ? ControllerService.getInput(input) : usual;
    }

    @Override
    public void render(float delta) {
        age += delta;
        super.render(delta);
    }

    /** Empties the screen and starts it again with a title and a message. */
    void addHeading(String title, String message) {
        content.clearChildren();
        buttons.clear();
        actions.clear();
        labels.clear();
        content.add(new Label(title, GdxGame.getUiService().getSkin(), "title", Color.WHITE)).colspan(2).padBottom(16).row();
        Label text = new Label(message, GdxGame.getUiService().getSkin(), "font", Color.WHITE);
        text.setAlignment(Align.center);
        content.add(text).colspan(2).padBottom(24).row();
    }

    void addLine(String name, String value) {
        content.add(new Label(name + ":", GdxGame.getUiService().getSkin(), "font", Color.LIGHT_GRAY)).right().padRight(12).padBottom(6);
        content.add(new Label(value, GdxGame.getUiService().getSkin(), "font", Color.WHITE)).left().padBottom(6).row();
    }

    void addStatistics(Summary summary) {
        addLine(RunText.TIME, summary.getTime());
        addLine(RunText.PLANETS, String.valueOf(summary.planets));
        addLine(RunText.BOSSES, summary.bosses);
        addLine(RunText.SEED, summary.seed);
    }

    /** Adds the buttons in a row. The first is the one that's chosen to begin with. */
    void addButtons(String[] names, Runnable... results) {
        Table row = new Table();
        for(int i = 0; i < names.length; i++) {
            final int index = i;
            TextButton button = new TextButton(names[i], GdxGame.getUiService().getSkin());
            button.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    press(index);
                }
            });
            row.add(button).size(192, 48).pad(0, 12, 0, 12);
            buttons.add(button);
            labels.add(names[i]);
            actions.add(results[i]);
        }
        content.add(row).colspan(2).padTop(24);
        select(0);
    }

    private void select(int index) {
        selected = (index + buttons.size) % buttons.size;
        for(int i = 0; i < buttons.size; i++)
            buttons.get(i).setText(i == selected ? "> " + labels.get(i) + " <" : labels.get(i));
    }

    boolean isReady() {
        return age >= DELAY && !GdxGame.isLeaving();
    }

    private void press(int index) {
        if(!isReady()) return;
        GdxGame.getAudioService().playSound("select");
        actions.get(index).run();
    }
}
