package com.shdwfghtr.input;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.Touchpad;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Array;
import com.shdwfghtr.asset.ControllerService;
import com.shdwfghtr.asset.Text;
import com.shdwfghtr.asset.UserInterfaceService;
import com.shdwfghtr.explore.GdxGame;

import java.util.HashMap;

public class TouchHandler extends InputHandler {
    private static final Button ARROW_UP = new TouchButton("button_arrow_up"), ARROW_DOWN = new TouchButton("button_arrow_down"),
            ARROW_LEFT = new TouchButton("button_arrow_left"), ARROW_RIGHT = new TouchButton("button_arrow_right"),
            CIRCLE_UP = new TouchButton("button_circle", "pad.y"), CIRCLE_DOWN = new TouchButton("button_circle", "pad.a"),
            CIRCLE_LEFT = new TouchButton("button_circle", "pad.x"), CIRCLE_RIGHT = new TouchButton("button_circle", "pad.b"),
            BAR_LEFT = new TouchButton("button_bar", "icon_pause"), BAR_RIGHT = new TouchButton("button_bar", "icon_back");

    public static final float MIN_SIZE = 8, MAX_SIZE = 96;
    private static final float WALK_THRESHOLD = 0.4f;  //part of the threshold that is enough for walking

    private final HashMap<Integer, String> pointers = new HashMap<Integer, String>(5);
    private final HashMap<Integer, String> walkers = new HashMap<Integer, String>(5); //left or right, for fingers that slid on to up
    private final Table table = new Table();
    private final Touchpad touchpad = new Touchpad(0, GdxGame.getUiService().getSkin());

    public static final Array<Button> BUTTONS = new Array<Button>(new Button[]{ARROW_UP, ARROW_DOWN, ARROW_LEFT, ARROW_RIGHT, CIRCLE_UP, CIRCLE_DOWN, CIRCLE_LEFT, CIRCLE_RIGHT, BAR_LEFT, BAR_RIGHT});

    @Override
    public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
        //the menu covers the buttons for playing, and they mustn't answer from under it. It has buttons of its own
        if(isMenuOpen()) return false;
        String name = event.getTarget().getName();
        if(name != null && ControllerService.hasInput(name)) {
            pointers.put(pointer, name);
            return inputDown(event, ControllerService.getInput(name));
        }
        return false;
    }

    @Override
    public void touchUp(InputEvent event, float x, float y, int pointer, int button) {
        if(pointers.containsKey(pointer)) {
            inputUp(event, ControllerService.getInput(pointers.remove(pointer)));
            if(walkers.containsKey(pointer)) inputUp(event, ControllerService.getInput(walkers.remove(pointer)));
        }
    }

    /** A thumb can slide from one arrow to another. From left or right to up, the player keeps walking. */
    @Override
    public void touchDragged(InputEvent event, float x, float y, int pointer) {
        String from = pointers.get(pointer), to = getDirectionAt(event.getStageX(), event.getStageY());
        if(!isDirection(from) || to == null || to.equals(from)) return;

        String walker = walkers.remove(pointer);
        if(to.equals("up") && !from.equals("down")) walkers.put(pointer, from);
        else {
            inputUp(event, ControllerService.getInput(from));
            if(walker != null && !walker.equals(to)) inputUp(event, ControllerService.getInput(walker));
        }
        pointers.put(pointer, to);
        inputDown(event, ControllerService.getInput(to));
    }

    private static boolean isDirection(String input) {
        for(String direction : DIRECTIONS)
            if(direction.equals(input)) return true;
        return false;
    }

    /** The direction of the button at this place on the stage, or null if there's none. */
    private static String getDirectionAt(float stageX, float stageY) {
        for(Button button : BUTTONS) {
            if(button.getStage() == null || !isDirection(button.getName())) continue;
            Vector2 place = button.stageToLocalCoordinates(new Vector2(stageX, stageY));
            if(button.hit(place.x, place.y, true) != null) return button.getName();
        }
        return null;
    }

    /** The phone's own back button pauses and resumes. It doesn't leave the planet, because it's easy to swipe by mistake. */
    @Override
    public boolean keyDown(InputEvent event, int keycode) {
        if(keycode == Input.Keys.BACK) return isMenuOpen() || inputDown(event, ControllerService.getInput("start"));
        return super.keyDown(event, keycode);
    }

    @Override
    public boolean keyUp(InputEvent event, int keycode) {
        if(keycode == Input.Keys.BACK)
            return inputUp(event, ControllerService.getInput(isDialogOpen() ? "back" : "start"));
        return super.keyUp(event, keycode);
    }

    /** The phone's own back button pauses, see keyUp. */
    @Override
    boolean isHeld(String input) {
        return input.equals("start") && Gdx.input.isKeyPressed(Input.Keys.BACK);
    }

    @Override
    public boolean isInputDown(String input) {
        if(ControllerService.isUsingAxis() && stick.isPushed(input)) return true;
        return pointers.containsValue(input) || walkers.containsValue(input);
    }

    @Override
    float getPace() {
        return ControllerService.isUsingAxis() ? getStickPace(touchpad.getKnobPercentX(), touchpad.getKnobPercentY()) : 1;
    }

    /** How far the stick has to be pushed before it counts, where 1 is all the way. */
    public static float getStickThreshold() {
        float threshold = ControllerService.getTouchSensitivity();
        //the controls menu used to save whole numbers: the stick always passes 0 and never passes the rest
        return threshold > 0 && threshold < 1 ? threshold : ControllerService.DEFAULT_THRESHOLD;
    }

    @Override
    public void toStage(Stage stage) {
        repairButtons();
        for(int i=0; i<BUTTONS.size; i++) {
            BUTTONS.get(i).clearListeners();
            BUTTONS.get(i).addAction(Actions.alpha(0.7f));

            //setting the button's input value to be that of the controller mapping
            BUTTONS.get(ControllerService.getInput(ControllerService.INPUT_LIST[i])).setName(ControllerService.INPUT_LIST[i]);
            stage.addActor(BUTTONS.get(i));
        }

        touchpad.addAction(Actions.alpha(0.7f));
        touchpad.setName("touchpad");
        touchpad.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                //a light push is enough to walk slowly
                float threshold = getStickThreshold();
                moveStick(touchpad.getKnobPercentX(), touchpad.getKnobPercentY(), threshold * WALK_THRESHOLD, threshold);
            }
        });

        layoutControls(table, touchpad);
        stage.addActor(table);
        super.toStage(stage);

    }

    @Override
    public void resize() {
        layoutControls(table, touchpad);
    }

    /** Fills the table with the touch controls, placed along the bottom of the screen using the player's settings.
     *  The same layout is used in play and as a preview in the controls menu. */
    public static void layoutControls(Table table, Touchpad touchpad) {
        float width = GdxGame.getUiService().getStage().getWidth(), height = GdxGame.getUiService().getStage().getHeight();

        //the controls are 6 buttons wide and 3 high. Settings may have been saved on a screen
        //with another shape, so they are limited to what fits this one.
        float size = MathUtils.clamp(ControllerService.getTouchSize(), MIN_SIZE, Math.min(MAX_SIZE, width / 6)),
                padding = MathUtils.clamp(ControllerService.getTouchPadding(), 0, (width / 6 - size) / 2),
                cell = size + 2 * padding,
                border = MathUtils.clamp(ControllerService.getTouchBorder(), 0, (width - 6 * cell) / 2),
                //the controls are raised by half of the position setting
                bottom = MathUtils.clamp(ControllerService.getTouchPosition() / 2, 0, height - 3 * cell);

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

        //the arrows can't be left lying around when the stick replaces them
        if(ControllerService.isUsingAxis())
            for(Button arrow : new Button[]{ARROW_UP, ARROW_DOWN, ARROW_LEFT, ARROW_RIGHT}) arrow.remove();

        if(ControllerService.isUsingAxis())
            table.add(touchpad).size(size * 2).pad(padding).center();
        else
            table.add(dPadTable);

        boolean swapped = ControllerService.areBarsSwapped();
        table.add(swapped ? BAR_RIGHT : BAR_LEFT).size(size).pad(padding).expandX().center().bottom();
        table.add(swapped ? BAR_LEFT : BAR_RIGHT).size(size).pad(padding).expandX().center().bottom();
        table.add(circleTable);

        table.padRight(border);
        table.padLeft(border);
        table.padBottom(bottom);
    }

    private static boolean isButton(int number) {
        return number >= 0 && number < BUTTONS.size;
    }

    /** Gives every action its own button, which playing on touch can't do without.
     *  The symbols on the bars say what they do, so they always do that, and only their places can be swapped.
     *  Earlier versions let the player change them, or put two actions on one button. This repairs such settings. */
    public static void repairButtons() {
        //actions keep their buttons, unless it's missing, a bar or already taken
        boolean[] used = new boolean[BUTTONS.size];
        Array<String> homeless = new Array<String>();
        for(int i=0; i<BUTTONS.size; i++) {
            String input = ControllerService.INPUT_LIST[i];
            if(input.equals("start") || input.equals("back")) continue;

            int button = ControllerService.getInput(input);
            if(!isButton(button) || isBar(button) || used[button]) homeless.add(input);
            else used[button] = true;
        }
        for(String input : homeless)
            for(int button=0; button<BUTTONS.size; button++)
                if(!isBar(button) && !used[button]) {
                    used[button] = true;
                    ControllerService.setInput(input, button);
                    break;
                }
        ControllerService.setInput("start", BUTTONS.indexOf(BAR_LEFT, true));
        ControllerService.setInput("back", BUTTONS.indexOf(BAR_RIGHT, true));
        ControllerService.save();
    }

    private static boolean isBar(int button) {
        return BUTTONS.get(button) == BAR_LEFT || BUTTONS.get(button) == BAR_RIGHT;
    }

    /** Hides the bars while the player picks a button for something else. */
    public static void setBarsVisible(boolean visible) {
        BAR_LEFT.setVisible(visible);
        BAR_RIGHT.setVisible(visible);
    }

    /** What's drawn on a touch button, to show which one it is in the controls menu. Null if there's no such button. */
    public static Actor createSymbol(int button) {
        return button >= 0 && button < BUTTONS.size ? ((TouchButton) BUTTONS.get(button)).createSymbol() : null;
    }

    /** A button with a picture, and a letter or an icon on top of it. */
    private static class TouchButton extends Button {
        private static final float ART_SIZE = 64;  //the pictures were drawn for buttons of this size
        private final String picture, symbol;

        TouchButton(String picture) {
            this(picture, null);
        }

        TouchButton(String picture, String symbol) {
            this.picture = picture;
            this.symbol = symbol;
            TextureRegionDrawable up = new TextureRegionDrawable(GdxGame.getTextureAtlasService().findUIRegion(picture));
            setStyle(new ButtonStyle(up, up.tint(Color.GRAY), null));
        }

        Actor createSymbol() {
            if(symbol == null) {
                //an arrow, which is easier to see in white on the grey menu buttons
                Image arrow = new Image(GdxGame.getTextureAtlasService().findUIRegion("icon_arrow_up"));
                arrow.setOrigin(Align.center);
                arrow.setRotation(this == ARROW_LEFT ? 90 : this == ARROW_DOWN ? 180 : this == ARROW_RIGHT ? 270 : 0);
                return arrow;
            }
            if(symbol.startsWith("icon")) return new Image(GdxGame.getTextureAtlasService().findUIRegion(symbol));
            return new Label(Text.get(symbol), GdxGame.getUiService().getSkin());
        }

        @Override
        public void draw(Batch batch, float parentAlpha) {
            super.draw(batch, parentAlpha);
            if(symbol == null) return;

            float scale = getWidth() / ART_SIZE;
            if(symbol.startsWith("icon")) {
                TextureRegion icon = GdxGame.getTextureAtlasService().findUIRegion(symbol);
                float width = icon.getRegionWidth() * scale, height = icon.getRegionHeight() * scale;
                batch.setColor(1, 1, 1, getColor().a * parentAlpha);
                batch.draw(icon, getX() + (getWidth() - width) / 2, getY() + (getHeight() - height) / 2, width, height);
            } else {
                BitmapFont font = GdxGame.getUiService().getBodyFont();
                font.getData().setScale(1.6f * scale);
                UserInterfaceService.GLYPH.setText(font, Text.get(symbol), new Color(1, 1, 1, getColor().a * parentAlpha), 0, Align.left, false);
                font.draw(batch, UserInterfaceService.GLYPH, getX() + (getWidth() - UserInterfaceService.GLYPH.width) / 2, getY() + (getHeight() + UserInterfaceService.GLYPH.height) / 2);
                font.getData().setScale(1);
            }
        }
    }
}
