package com.shdwfghtr.explore;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.controllers.ControllerMapping;
import com.shdwfghtr.asset.ControllerService;
import com.shdwfghtr.asset.DataService;
import com.shdwfghtr.asset.OptionsService;
import com.shdwfghtr.entity.Boss;
import com.shdwfghtr.entity.Entity;
import com.shdwfghtr.entity.Player;
import com.shdwfghtr.input.GamepadHandler;

/** A few short messages on the first planet of a run, one after the other, where messages always appear. */
public class StartHints {
    private static final int COUNT = 4;
    private static final int WAIT = 60; //steps of quiet before each one
    private int wait = WAIT;
    private String posted; //the last one

    /** Takes a hint that's still up away with the planet, so it can't turn up on another one or in the next run. */
    public void close() {
        if(GdxGame.getUiService().hasMessage() && GdxGame.getUiService().getMessage().equals(posted))
            GdxGame.getUiService().removeMessage();
    }

    /** Called once a step while playing. */
    public void step(World world) {
        int next = DataService.getHintsShown();
        if(next >= COUNT || DataService.getPlanetsVisited() > 1 || !OptionsService.areHintsEnabled()) return;
        //other messages go first
        if(GdxGame.getUiService().hasMessage() || isBossNear(world)) {
            wait = WAIT;
            return;
        }
        if(--wait > 0) return;
        wait = WAIT;
        posted = getText(next);
        GdxGame.getUiService().addMessage(posted);
        DataService.setHintsShown(next + 1);
    }

    private static boolean isBossNear(World world) {
        if(world.getSector(Player.CURRENT.getCenterX(), Player.CURRENT.getCenterY()).name.startsWith("boss")) return true;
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
    private static String getName(String input) {
        int code = ControllerService.getInput(input);
        if(ControllerService.isTouch()) {
            //the number is a place among the buttons on the screen
            String[] buttons = Messages.HINT_TOUCH_BUTTONS;
            return code >= 0 && code < buttons.length ? buttons[code] : Messages.HINT_BUTTON + code;
        }
        if(ControllerService.isGamepad()) {
            ControllerMapping mapping = GamepadHandler.GAMEPAD.getMapping();
            int[] codes = {mapping.buttonA, mapping.buttonB, mapping.buttonX, mapping.buttonY,
                    mapping.buttonL1, mapping.buttonR1, mapping.buttonStart, mapping.buttonBack,
                    mapping.buttonDpadUp, mapping.buttonDpadDown, mapping.buttonDpadLeft, mapping.buttonDpadRight};
            for(int i = 0; i < codes.length; i++)
                if(codes[i] == code) return Messages.HINT_PAD_BUTTONS[i];
            return Messages.HINT_BUTTON + code;
        }
        String key = Input.Keys.toString(code);
        return key != null ? key.toUpperCase() : Messages.HINT_BUTTON + code;
    }
}
