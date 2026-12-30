package com.shdwfghtr.input;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.controllers.ControllerMapping;
import com.shdwfghtr.explore.Messages;

/** What a gamepad's buttons are called, and what they do in menus. The numbers differ between Android and computers,
 *  but the mapping gives every gamepad's buttons the same names, whoever made it. */
public class GamepadButtons {
    /** START is apart from CONFIRM because it closes the pause page. */
    public enum MenuAction {CONFIRM, START, CANCEL, LEFT, RIGHT, UP, DOWN}

    /** Android has its own Back key, which isn't on the gamepad and always goes back. Select is a button of its own there.
     *  The mapping calls that key the gamepad's back button, so this tells the two kinds of mapping apart. */
    public static boolean isAndroid(ControllerMapping mapping) {
        return mapping.buttonA == Input.Keys.BUTTON_A;
    }

    /** The button that leaves a planet in a new game: Select on Android, and Back on a computer. */
    public static int getLeaveButton(ControllerMapping mapping) {
        return isAndroid(mapping) ? Input.Keys.BUTTON_SELECT : mapping.buttonBack;
    }

    /** What a button does in every menu, or null for nothing. The player's own controls never change this, so that
     *  there's always a way to choose something and to go back. */
    public static MenuAction getMenuAction(ControllerMapping mapping, int button) {
        if(button == ControllerMapping.UNDEFINED) return null;
        if(button == mapping.buttonA) return MenuAction.CONFIRM;
        if(button == mapping.buttonStart) return MenuAction.START;
        //both Back and Select, whichever the gamepad has
        if(button == mapping.buttonB || button == mapping.buttonBack || button == Input.Keys.BUTTON_SELECT)
            return MenuAction.CANCEL;
        if(button == mapping.buttonDpadLeft) return MenuAction.LEFT;
        if(button == mapping.buttonDpadRight) return MenuAction.RIGHT;
        if(button == mapping.buttonDpadUp) return MenuAction.UP;
        if(button == mapping.buttonDpadDown) return MenuAction.DOWN;
        return null;
    }

    /** A short name, such as "A" or "Left bumper", for the controls page. */
    public static String getName(ControllerMapping mapping, int button) {
        return getName(mapping, button, Messages.PAD_BUTTONS, Messages.PAD_SELECT, Messages.PAD_BUTTON);
    }

    /** The name to use in a sentence in capitals, such as "A BUTTON". */
    public static String getHintName(ControllerMapping mapping, int button) {
        return getName(mapping, button, Messages.HINT_PAD_BUTTONS, Messages.HINT_PAD_SELECT, Messages.HINT_BUTTON);
    }

    public static String getAxisName(ControllerMapping mapping, int axis) {
        int[] axes = {mapping.axisLeftX, mapping.axisLeftY, mapping.axisRightX, mapping.axisRightY};
        for(int i = 0; i < axes.length; i++)
            if(axes[i] == axis && axis != ControllerMapping.UNDEFINED) return Messages.PAD_AXES[i];
        return Messages.PAD_AXIS + axis;
    }

    private static String getName(ControllerMapping mapping, int button, String[] names, String select, String other) {
        if(button == Input.Keys.BUTTON_SELECT) return select;
        int[] codes = {mapping.buttonA, mapping.buttonB, mapping.buttonX, mapping.buttonY,
                mapping.buttonL1, mapping.buttonR1, mapping.buttonL2, mapping.buttonR2,
                mapping.buttonLeftStick, mapping.buttonRightStick, mapping.buttonStart, mapping.buttonBack,
                mapping.buttonDpadUp, mapping.buttonDpadDown, mapping.buttonDpadLeft, mapping.buttonDpadRight};
        for(int i = 0; i < codes.length; i++)
            if(codes[i] == button && button != ControllerMapping.UNDEFINED) return names[i];
        return other + button;
    }
}
