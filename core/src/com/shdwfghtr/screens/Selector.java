package com.shdwfghtr.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.controllers.Controller;
import com.badlogic.gdx.controllers.ControllerAdapter;
import com.badlogic.gdx.controllers.Controllers;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.SelectBox;
import com.badlogic.gdx.scenes.scene2d.ui.Slider;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.utils.Array;
import com.shdwfghtr.asset.ControllerService;
import com.shdwfghtr.explore.GdxGame;
import com.shdwfghtr.ui.ExitGameDialog;
import com.shdwfghtr.ui.LeavePlanetDialog;

/** Lets a keyboard or gamepad use a menu: the directions choose between things that can be clicked, and jump or
 *  Enter clicks the chosen one. A frame shows which that is. On a slider, left and right move it instead. While a dialog
 *  is open, it chooses between the dialog's buttons. It's added to the stage, and has to be closed when the screen is. */
class Selector extends Actor {
    /** What a screen has to say about itself. */
    interface Screen {
        /** Adds what can be chosen, in order. The first is chosen to begin with. */
        void addChoices(Array<Actor> choices);

        /** The gamepad's way out. A keyboard's is the screen's own business. */
        void goBack();
    }

    private static final float STICK_ZONE = 0.5f, LINE = 3, GAP = 2, LOW = 20;
    private static final float SLIDER_STEP = 0.1f; //the part of a slider that one press moves it

    private final Screen screen;
    private final Stage stage;
    private final Texture white;
    private final Array<Actor> choices = new Array<Actor>();
    private Actor choice, dialogChoice, lastSpreadOut;
    private Dialog dialog, answered;
    //a mouse or touch screen has no use for the frame. This is remembered from one screen to the next
    private static boolean shown;
    private boolean stickX, stickY;
    private final Actor home; //what had the keyboard when this was made, such as the menu itself
    private boolean swallow; //the character of a key that was used for clicking
    boolean paused; //while the screen is waiting for any key or button at all

    private final InputListener keys = new InputListener() {
        @Override
        public boolean keyDown(InputEvent event, int keycode) {
            swallow = false;
            if(paused) return false;
            //while a box is being typed in, left and right move its cursor, and jump and Space are just keys
            if(isTyping() && (keycode == Input.Keys.LEFT || keycode == Input.Keys.RIGHT)) return false;
            if(isTyping() && isConfirm(keycode)) {
                if(keycode != Input.Keys.ENTER) return false;
                stopTyping(); //Enter is done with it, and clicks nothing
                event.stop();
                return true;
            }
            //arrows come first: with jump on an arrow, that arrow still has to move, and never click
            if(keycode == Input.Keys.LEFT) side(-1);
            else if(keycode == Input.Keys.RIGHT) side(1);
            else if(keycode == Input.Keys.UP) upOrDown(-1);
            else if(keycode == Input.Keys.DOWN) upOrDown(1);
            else if(isConfirm(keycode)) {
                swallow = true; //or it would be typed into a box that this click opens
                confirm();
            } else return false;
            event.stop(); //a dialog has its own keys, which would answer it a second time
            return true;
        }

        @Override
        public boolean keyTyped(InputEvent event, char character) {
            if(!swallow) return false;
            event.stop();
            return true;
        }

        @Override
        public boolean keyUp(InputEvent event, int keycode) {
            swallow = false;
            if(paused) return false;
            //without a dialog, the screen itself sees to this
            if((keycode == Input.Keys.BACK || keycode == Input.Keys.ESCAPE) && findDialog() != null) {
                cancel();
                event.stop();
                return true;
            }
            //what was clicked on the way down mustn't also see the key come up: Enter would close the page it opened
            if(isConfirm(keycode)) {
                event.stop();
                return true;
            }
            return false;
        }
    };

    private final InputListener touches = new InputListener() {
        @Override
        public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
            if(!clicking) {
                shown = false;
                //touching anything else is done with a box
                if(event.getTarget() != stage.getKeyboardFocus()) stopTyping();
            }
            return false;
        }
    };

    private boolean clicking; //so that our own clicks don't look like the mouse's

    private final ControllerAdapter gamepad = new ControllerAdapter() {
        @Override
        public boolean buttonDown(Controller controller, int pressed) {
            if(paused) return false;
            int button = ControllerService.isGamepad() ? ControllerService.getGamepadButton(pressed) : pressed;
            if(button == getButton(controller, "jump", controller.getMapping().buttonA)
                    || button == getButton(controller, "start", controller.getMapping().buttonStart))
                confirm();
            else if(button == getButton(controller, "back", controller.getMapping().buttonBack)
                    || button == getButton(controller, "shoot", controller.getMapping().buttonB))
                cancel();
            else if(button == getButton(controller, "left", controller.getMapping().buttonDpadLeft))
                side(-1);
            else if(button == getButton(controller, "right", controller.getMapping().buttonDpadRight))
                side(1);
            else if(button == getButton(controller, "up", controller.getMapping().buttonDpadUp))
                upOrDown(-1);
            else if(button == getButton(controller, "down", controller.getMapping().buttonDpadDown))
                upOrDown(1);
            else return false;
            return true;
        }

        @Override
        public boolean axisMoved(Controller controller, int axis, float value) {
            if(paused) return false;
            if(axis == controller.getMapping().axisLeftX) stickX = push(stickX, value, true);
            else if(axis == controller.getMapping().axisLeftY) stickY = push(stickY, value, false);
            else return false;
            return true;
        }

        /** One push of the stick is one step. */
        private boolean push(boolean pushed, float value, boolean sideways) {
            if(Math.abs(value) < STICK_ZONE) return false;
            if(!pushed) {
                if(sideways) side(value < 0 ? -1 : 1);
                else upOrDown(value < 0 ? -1 : 1);
            }
            return true;
        }
    };

    Selector(Screen screen) {
        this(screen, true);
    }

    /** @param listens whether it reads the keys and the gamepad itself. During play the InputHandler reads them, and
     *  passes on those that are meant for a menu, so that no press can also move the player. */
    Selector(Screen screen, boolean listens) {
        this.screen = screen;
        this.stage = GdxGame.getUiService().getStage();
        this.home = stage.getKeyboardFocus();

        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(Color.WHITE);
        pixmap.fill();
        white = new Texture(pixmap);
        pixmap.dispose();

        if(ControllerService.isGamepad()) shown = true;
        setTouchable(Touchable.disabled);
        stage.addActor(this);
        stage.getRoot().addCaptureListener(touches);
        if(listens) {
            stage.getRoot().addCaptureListener(keys);
            Controllers.addListener(gamepad);
        }
    }

    void close() {
        stopTyping();
        remove();
        stage.getRoot().removeCaptureListener(touches);
        stage.getRoot().removeCaptureListener(keys);
        Controllers.removeListener(gamepad);
        //the screen can change while this one is still being drawn
        Gdx.app.postRunnable(new Runnable() {
            @Override
            public void run() {
                white.dispose();
            }
        });
    }

    private boolean isTyping() {
        return stage.getKeyboardFocus() instanceof TextField;
    }

    /** Takes the keyboard away from a box that's being typed in, and puts the one on the screen away. */
    private void stopTyping() {
        if(!isTyping()) return;
        ((TextField) stage.getKeyboardFocus()).getOnscreenKeyboard().show(false);
        stage.setKeyboardFocus(home);
    }

    /** Goes back to choosing the first one. */
    void reset() {
        choice = null;
    }

    /** Chooses this one on the screen itself, as when a page over it closes. */
    void choose(Actor actor) {
        choice = actor;
    }

    /** Chooses this one in the dialog that was just opened, instead of its first button. */
    void chooseInDialog(Actor button) {
        dialog = findDialog();
        dialogChoice = button;
    }

    private static boolean isConfirm(int keycode) {
        return keycode == Input.Keys.ENTER || keycode == Input.Keys.SPACE
                || (ControllerService.isKeyboard() && keycode == ControllerService.getInput("jump"));
    }

    /** The player's own button for this, if they play with a gamepad. */
    private static int getButton(Controller controller, String input, int usual) {
        return ControllerService.isGamepad() ? ControllerService.getInput(input) : usual;
    }

    /** The dialog on top, if there's one that hasn't been answered. */
    private Dialog findDialog() {
        Array<Actor> actors = stage.getRoot().getChildren();
        for(int i = actors.size - 1; i >= 0; i--) {
            Actor actor = actors.get(i);
            if(actor instanceof Dialog && actor != answered) return (Dialog) actor;
        }
        return null;
    }

    /** What's chosen now, after filling in the choices there are. Null if there are none. */
    private Actor update() {
        choices.clear();
        Dialog top = findDialog();
        if(top != dialog) {
            dialog = top;
            dialogChoice = null;
        }
        if(top != null) choices.addAll(top.getButtonTable().getChildren());
        else screen.addChoices(choices);
        if(choices.size == 0) return null;

        Actor current = top != null ? dialogChoice : choice;
        if(current == null || !choices.contains(current, true))
            current = top instanceof ExitGameDialog || top instanceof LeavePlanetDialog ? choices.peek() : choices.first();
        //while a page hides the chosen one, it's remembered for when the page closes
        if(top != null) dialogChoice = current;
        else if(choice == null || choices.size > 1) choice = current;
        return current;
    }

    void move(int step) {
        Actor current = update();
        if(current == null || GdxGame.isLeaving()) return;
        if(!shown) shown = true; //the first press only shows where the player is
        else if(choices.size > 1)
            current = take(choices.get((choices.indexOf(current, true) + step + choices.size) % choices.size));
        //a box keeps the keyboard only while it's the one that's framed
        if(current != stage.getKeyboardFocus()) stopTyping();
    }

    private Actor take(Actor actor) {
        if(dialog != null) dialogChoice = actor;
        else choice = actor;
        //one that's out of sight in a list that scrolls is brought into view
        if(actor.getParent() != null && actor.getParent().getParent() instanceof ScrollPane)
            ((ScrollPane) actor.getParent().getParent()).scrollTo(actor.getX(), actor.getY(), actor.getWidth(), actor.getHeight());
        return actor;
    }

    /** Whether this is one of the things spread out over the screen, above a row of buttons. Left and right go through
     *  those from one side of the screen to the other, down goes to the buttons, and up from there goes back. */
    boolean isSpreadOut(Actor actor) {
        return false;
    }

    private boolean hasSpreadOut() {
        if(dialog != null) return false;
        for(Actor actor : choices)
            if(isSpreadOut(actor)) return true;
        return false;
    }

    /** Moves over a screen with things spread out over it. With nothing that way it stays put. */
    private void moveOver(int x, int y) {
        Actor current = update();
        if(current == null || GdxGame.isLeaving()) return;
        if(!shown) {
            shown = true; //the first press only shows where the player is
            return;
        }
        boolean above = isSpreadOut(current);
        if(above) lastSpreadOut = current;
        if(y > 0 && above || y < 0 && !above) return;
        if(y > 0 && choices.contains(lastSpreadOut, true)) {
            take(lastSpreadOut);
            return;
        }
        Vector2 from = getMiddle(current);
        Actor best = null;
        float least = 0;
        for(Actor other : choices) {
            if(other == current || isSpreadOut(other) != (y == 0 ? above : !above)) continue;
            Vector2 way = getMiddle(other).sub(from);
            //one straight above another counts as a little further right, or it would be skipped
            float far = y != 0 ? Math.abs(way.x) : (way.x + way.y / 10000) * x;
            if((y != 0 || far > 0) && (best == null || far < least)) {
                best = other;
                least = far;
            }
        }
        if(best != null) take(best);
    }

    private static Vector2 getMiddle(Actor actor) {
        return actor.localToStageCoordinates(new Vector2(actor.getWidth() / 2, actor.getHeight() / 2));
    }

    /** -1 is up. */
    private void upOrDown(int step) {
        update();
        if(hasSpreadOut()) moveOver(0, -step);
        else move(step);
    }

    /** Left or right: moves the chosen slider, or else chooses like up or down. */
    private void side(int step) {
        Actor current = update();
        if(shown && current instanceof Slider && !GdxGame.isLeaving()) {
            Slider slider = (Slider) current;
            slider.setValue(slider.getValue() + step * SLIDER_STEP * (slider.getMaxValue() - slider.getMinValue()));
        } else if(hasSpreadOut()) moveOver(step, 0);
        else move(step);
    }

    void confirm() {
        Actor current = update();
        if(current == null || GdxGame.isLeaving()) return;
        //nothing is clicked unseen, unless there's only one thing it could be
        boolean seen = shown || choices.size == 1;
        shown = true;
        if(!seen || current instanceof Slider) return; //a click would move a slider to its middle
        answered = dialog;
        //a list to pick from would open where these keys can't reach, so each press takes the next one
        if(current instanceof SelectBox) {
            SelectBox<?> box = (SelectBox<?>) current;
            box.setSelectedIndex((box.getSelectedIndex() + 1) % box.getItems().size);
        } else click(current);
    }

    void cancel() {
        if(GdxGame.isLeaving()) return;
        update();
        if(dialog == null) screen.goBack();
        else if(choices.size > 0) {   //the last button of every dialog is the way out
            answered = dialog;
            click(choices.peek());
        }
    }

    /** Presses and lets go in the middle of it, just as a finger would. */
    private void click(Actor actor) {
        Vector2 middle = actor.localToStageCoordinates(new Vector2(actor.getWidth() / 2, actor.getHeight() / 2));
        clicking = true;
        for(InputEvent.Type type : new InputEvent.Type[]{InputEvent.Type.touchDown, InputEvent.Type.touchUp}) {
            InputEvent event = new InputEvent();
            event.setType(type);
            event.setStage(stage);
            event.setStageX(middle.x);
            event.setStageY(middle.y);
            event.setPointer(0);
            event.setButton(Input.Buttons.LEFT);
            actor.fire(event);
        }
        clicking = false;
    }

    @Override
    public void act(float delta) {
        toFront();
        //a dialog that's still fading out is still answered
        if(answered != null && answered.getStage() == null) answered = null;
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        if(!shown) return;
        Actor current = update();
        if(current == null) return;
        Vector2 corner = current.localToStageCoordinates(new Vector2());
        //a single line of text, such as an item on the pause page, gets a thin frame that stays off its neighbors
        boolean low = current.getHeight() < LOW;
        float gap = low ? 1 : GAP, line = low ? 1 : LINE;
        float x = Math.round(corner.x) - gap - line, y = Math.round(corner.y) - gap - line,
                width = current.getWidth() + 2 * (gap + line), height = current.getHeight() + 2 * (gap + line);
        batch.setColor(Color.WHITE);
        batch.draw(white, x, y, width, line);
        batch.draw(white, x, y + height - line, width, line);
        batch.draw(white, x, y, line, height);
        batch.draw(white, x + width - line, y, line, height);
    }
}
