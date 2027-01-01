package com.shdwfghtr.explore;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.controllers.ControllerMapping;
import com.shdwfghtr.asset.ControllerService;
import com.shdwfghtr.asset.DataService;
import com.shdwfghtr.asset.OptionsService;
import com.shdwfghtr.entity.Boss;
import com.shdwfghtr.entity.Entity;
import com.shdwfghtr.entity.Player;
import com.shdwfghtr.input.GamepadButtons;
import com.shdwfghtr.input.GamepadHandler;

/** A few short messages on the first planet of a run, one after the other, where messages always appear. After them
 *  comes the way back to the ship, for a player who never saw the loading screen say it. */
public class StartHints {
    private static final int COUNT = 4;
    private static final int WAIT = 60; //steps of quiet before each one
    private int wait = WAIT;
    private static boolean returnTold; //once while the program runs is enough
    private boolean returnDue;

    /** The loading screen has said how to get back to the ship. */
    public static void setReturnTold() {
        returnTold = true;
    }

    public void remindOfReturn() {
        returnDue = !returnTold;
    }

    /** Called once a step while playing. */
    public void step(World world) {
        int next = DataService.getHintsShown();
        boolean starting = next < COUNT && DataService.getPlanetsVisited() <= 1;
        if(!starting && !returnDue || !OptionsService.areHintsEnabled()) return;
        //other messages go first
        if(GdxGame.getUiService().hasMessage() || isBossNear(world)) {
            wait = WAIT;
            return;
        }
        if(--wait > 0) return;
        wait = WAIT;
        if(starting) {
            GdxGame.getUiService().addMessage(getText(next));
            DataService.setHintsShown(next + 1);
        } else {
            GdxGame.getUiService().addMessage(Messages.LOADING_BACK + getName("back") + Messages.LOADING_BACK_END);
            returnTold = true;
            returnDue = false;
        }
    }

    private static boolean isBossNear(World world) {
        if(world.getSector(Player.CURRENT.getCenterX(), Player.CURRENT.getCenterY()).isKind("boss")) return true;
        for(Entity e : world.getActiveEntities())
            if(e instanceof Boss && !e.isDead()) return true;
        return false;
    }

    private static String getText(int index) {
        switch(index) {
            case 0: return Messages.HINT_MOVE + getMoveName() + "\n" + Messages.HINT_AIM + getAimName();
            case 1: return Messages.HINT_JUMP + getName("jump") + "\n" + Messages.HINT_JUMP_HIGHER;
            case 2: return Messages.HINT_SHOOT + getName("shoot");
            default: return Messages.HINT_OXYGEN;
        }
    }

    private static String getMoveName() {
        if(ControllerService.isTouch())
            return ControllerService.isUsingAxis() ? Messages.HINT_STICK : Messages.HINT_ARROWS;
        if(ControllerService.isGamepad()) {
            if(ControllerService.isUsingAxis()) return Messages.HINT_STICK;
            ControllerMapping mapping = GamepadHandler.GAMEPAD.getMapping();
            if(ControllerService.getInput("left") == mapping.buttonDpadLeft
                    && ControllerService.getInput("right") == mapping.buttonDpadRight) return Messages.HINT_DPAD;
        } else if(ControllerService.getInput("left") == Input.Keys.LEFT
                && ControllerService.getInput("right") == Input.Keys.RIGHT) return Messages.HINT_ARROW_KEYS;
        return getName("left") + " / " + getName("right");
    }

    private static String getAimName() {
        //a stick or the arrows on the screen are already named on the line above
        if(ControllerService.isUsingAxis() && !ControllerService.isKeyboard()) return Messages.HINT_STICK_AIM;
        if(ControllerService.isTouch()) return Messages.HINT_ARROWS_AIM;
        if(ControllerService.isGamepad()) {
            ControllerMapping mapping = GamepadHandler.GAMEPAD.getMapping();
            if(ControllerService.getInput("up") == mapping.buttonDpadUp
                    && ControllerService.getInput("down") == mapping.buttonDpadDown) return Messages.HINT_DPAD_AIM;
        }
        return getName("up") + " / " + getName("down");
    }

    /** What the player's button for this is called. */
    public static String getName(String input) {
        int code = ControllerService.getInput(input);
        if(ControllerService.isTouch()) {
            //the number is a place among the buttons on the screen
            String[] buttons = Messages.HINT_TOUCH_BUTTONS;
            return code >= 0 && code < buttons.length ? buttons[code] : Messages.HINT_BUTTON + code;
        }
        if(ControllerService.isGamepad()) return GamepadButtons.getHintName(GamepadHandler.GAMEPAD.getMapping(), code);
        String key = Input.Keys.toString(code);
        return key != null ? key.toUpperCase() : Messages.HINT_BUTTON + code;
    }
}
