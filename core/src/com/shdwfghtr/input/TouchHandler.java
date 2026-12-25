package com.shdwfghtr.input;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.Touchpad;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Array;
import com.shdwfghtr.explore.Asset;

import java.util.HashMap;

public class TouchHandler extends InputHandler {
    private static final Button ARROW_RIGHT = new Button(Asset.getSkin()), ARROW_UP = new Button(Asset.getSkin()),
            ARROW_LEFT = new Button(Asset.getSkin()),	ARROW_DOWN = new Button(Asset.getSkin()),
            CIRCLE_DOWN = new Button(Asset.getSkin()), CIRCLE_RIGHT = new Button(Asset.getSkin()),
            CIRCLE_LEFT = new Button(Asset.getSkin()), CIRCLE_UP = new Button(Asset.getSkin()),
            BAR_RIGHT = new Button(Asset.getSkin()), BAR_LEFT = new Button(Asset.getSkin());
    private static final Touchpad TOUCHPAD = new Touchpad(0, Asset.getSkin());

    public static final float MIN_SIZE = 8, MAX_SIZE = 96;

    private final HashMap<Integer, String> pointers = new HashMap<Integer, String>(5);
    private final Table table = new Table();

    public static final Array<Button> BUTTONS = new Array<Button>(new Button[]{ARROW_UP, ARROW_DOWN, ARROW_LEFT, ARROW_RIGHT, CIRCLE_UP, CIRCLE_DOWN, CIRCLE_LEFT, CIRCLE_RIGHT, BAR_LEFT, BAR_RIGHT});

    @Override
    public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
        String name = event.getTarget().getName();
        if(name != null && Asset.CONTROLS.contains(name)) {
            pointers.put(pointer, name);
            return inputDown(event, Asset.CONTROLS.getInteger(name));
        }
        return false;
    }

    @Override
    public void touchUp(InputEvent event, float x, float y, int pointer, int button) {
        if(pointers.containsKey(pointer)) {
            inputUp(event, Asset.CONTROLS.getInteger(pointers.get(pointer)));
            pointers.remove(pointer);
        }
    }

    /** The phone's own back button pauses and resumes. It doesn't leave the planet, because it's easy to swipe by mistake. */
    @Override
    public boolean keyUp(InputEvent event, int keycode) {
        if(keycode == Input.Keys.BACK)
            return inputUp(event, Asset.CONTROLS.getInteger("start"));
        return super.keyUp(event, keycode);
    }

    @Override
    public boolean isInputDown(String input) {
        float sensitivity = Asset.CONTROLS.getFloat("touch_sensitivity", 0.5f);
        if (input.matches("left"))
            if(Asset.CONTROLS.getBoolean("use_axis"))
                return TOUCHPAD.getKnobPercentX() < -sensitivity;
        if (input.matches("right"))
            if(Asset.CONTROLS.getBoolean("use_axis"))
                return TOUCHPAD.getKnobPercentX() > sensitivity;
        if(input.matches("down"))
            if(Asset.CONTROLS.getBoolean("use_axis"))
                return TOUCHPAD.getKnobPercentY() < -sensitivity;
        if(input.matches("up"))
            if(Asset.CONTROLS.getBoolean("use_axis"))
                return TOUCHPAD.getKnobPercentY() > sensitivity;

        return pointers.containsValue(input);
    }

    @Override
    public void toStage(Stage stage) {
        for(int i=0; i<BUTTONS.size; i++) {
            BUTTONS.get(i).clearListeners();
            BUTTONS.get(i).addAction(Actions.alpha(0.5f));

            //setting the button's input value to be that of the controller mapping
            BUTTONS.get(Asset.CONTROLS.getInteger(Asset.INPUT_LIST[i])).setName(Asset.INPUT_LIST[i]);
            stage.addActor(BUTTONS.get(i));
        }

        TOUCHPAD.addAction(Actions.alpha(0.5f));
        TOUCHPAD.setName("touchpad");
        TOUCHPAD.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                String name = "";
                float sensitivity = Asset.CONTROLS.getFloat("touch_sensitivity", 0.3f);
                if (TOUCHPAD.getKnobPercentX() < -sensitivity)
                    inputDown(new InputEvent(), Asset.CONTROLS.getInteger("left"));
                if (TOUCHPAD.getKnobPercentX() > sensitivity)
                    inputDown(new InputEvent(), Asset.CONTROLS.getInteger("right"));
                if (TOUCHPAD.getKnobPercentY() < -sensitivity)
                    inputDown(new InputEvent(), Asset.CONTROLS.getInteger("down"));
                if (TOUCHPAD.getKnobPercentY() > sensitivity)
                    inputDown(new InputEvent(), Asset.CONTROLS.getInteger("up"));
                if (Math.abs(TOUCHPAD.getKnobPercentX()) < sensitivity) {
                    inputUp(new InputEvent(), Asset.CONTROLS.getInteger("left"));
                    inputUp(new InputEvent(), Asset.CONTROLS.getInteger("right"));
                }
                if (Math.abs(TOUCHPAD.getKnobPercentY()) < sensitivity) {
                    inputUp(new InputEvent(), Asset.CONTROLS.getInteger("up"));
                    inputUp(new InputEvent(), Asset.CONTROLS.getInteger("down"));
                }
            }
        });

        layoutControls(table, TOUCHPAD);
        stage.addActor(table);
        super.toStage(stage);

    }

    @Override
    public void resize() {
        layoutControls(table, TOUCHPAD);
    }

    /** Fills the table with the touch controls, placed along the bottom of the screen using the player's settings.
     *  The same layout is used in play and as a preview in the controls menu. */
    public static void layoutControls(Table table, Touchpad touchpad) {
        float width = Asset.getStage().getWidth(), height = Asset.getStage().getHeight();

        //the controls are 6 buttons wide and 3 high. Settings may have been saved on a screen
        //with another shape, so they are limited to what fits this one.
        float size = MathUtils.clamp(Asset.CONTROLS.getFloat("touch_size", 64f), MIN_SIZE, Math.min(MAX_SIZE, width / 6)),
                padding = MathUtils.clamp(Asset.CONTROLS.getFloat("touch_padding", 1f), 0, (width / 6 - size) / 2),
                cell = size + 2 * padding,
                border = MathUtils.clamp(Asset.CONTROLS.getFloat("touch_border", 5f), 0, (width - 6 * cell) / 2),
                //the controls are raised by half of the position setting
                bottom = MathUtils.clamp(Asset.CONTROLS.getFloat("touch_position", 5f) / 2, 0, height - 3 * cell);

        table.clearChildren();
        table.setBounds(0, 0, width, 3 * cell + bottom);
        touchpad.setSize(size * 2, size * 2);

        Table circleTable = new Table();
        circleTable.add(CIRCLE_UP).size(size).pad(padding).center().colspan(2).row();
        circleTable.add(CIRCLE_LEFT).size(size).pad(padding);
        circleTable.add(CIRCLE_RIGHT).size(size).pad(padding).row();
        circleTable.add(CIRCLE_DOWN).size(size).pad(padding).center().colspan(2);

        Table dPadTable = new Table();
        dPadTable.add(ARROW_UP).size(size).pad(padding).center().colspan(2).row();
        dPadTable.add(ARROW_LEFT).size(size).pad(padding);
        dPadTable.add(ARROW_RIGHT).size(size).pad(padding).row();
        dPadTable.add(ARROW_DOWN).size(size).pad(padding).center().colspan(2);

        if(Asset.CONTROLS.getBoolean("use_axis"))
            table.add(touchpad).size(size * 2).pad(padding).center();
        else
            table.add(dPadTable);

        table.add(BAR_LEFT).size(size).pad(padding).expandX().center().bottom();
        table.add(BAR_RIGHT).size(size).pad(padding).expandX().center().bottom();
        table.add(circleTable);

        table.padRight(border);
        table.padLeft(border);
        table.padBottom(bottom);
    }
}
