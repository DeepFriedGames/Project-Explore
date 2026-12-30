package com.shdwfghtr.asset;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.Input.Peripheral;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.controllers.ControllerMapping;
import com.badlogic.gdx.controllers.Controllers;
import com.shdwfghtr.input.GamepadButtons;
import com.shdwfghtr.input.GamepadHandler;

/** Which device the player uses, and which button does what. On Android a setting can't be read back until it's flushed,
 *  so everything here flushes what it changed before anything reads it. */
public class ControllerService {
    public static final String[] INPUT_LIST = {"up", "down", "left", "right", "jump", "shoot", "dash", "switch", "start", "back", "x-axis", "y-axis"};
    private static final int BUTTON_INPUTS = 10;    //the inputs before the axes, which each need their own button
    public static final float DEFAULT_THRESHOLD = 0.5f; //how far the stick on the screen has to be pushed
    private static final Preferences CONTROLS = Gdx.app.getPreferences("controls");

    /** Keeps the saved device if it's connected, or else picks another. */
    public static void initialize() {
        String controller = CONTROLS.getString("controller");
        if(!CONTROLS.getBoolean("separate_controls")) {
            removeMixedControls(controller);
            CONTROLS.putBoolean("separate_controls", true);
            CONTROLS.flush();
        }
        if((controller.equals("gamepad") && Controllers.getControllers().size > 0)
                || (controller.equals("keyboard") && Gdx.input.isPeripheralAvailable(Peripheral.HardwareKeyboard))
                || (controller.equals("touch") && Gdx.input.isPeripheralAvailable(Peripheral.MultitouchScreen)))
            fillControls(controller);
        else resetControls();
    }

    //the device

    public static boolean isKeyboard() {
        return getController().equals("keyboard");
    }

    public static boolean isTouch() {
        return getController().equals("touch");
    }

    public static boolean isGamepad() {
        return getController().equals("gamepad");
    }

    /** The name of the device in use: "keyboard", "touch" or "gamepad". */
    public static String getController() {
        return CONTROLS.getString("controller");
    }

    /** Picks an input device that is connected, with the controls that were saved for it. */
    public static void resetControls() {
        System.out.println("resetting controls");
        if(Controllers.getControllers().size > 0) {
            GamepadHandler.GAMEPAD = Controllers.getControllers().first();
            setController("gamepad");
        } else if(Gdx.input.isPeripheralAvailable(Peripheral.HardwareKeyboard))
            setController("keyboard");
        else if(Gdx.input.isPeripheralAvailable(Peripheral.MultitouchScreen))
            setController("touch");
    }

    /** Changes the input device. The controls in use are saved under their own names, such as "jump",
     *  while those of the other devices are kept under names such as "touch.jump". */
    public static void setController(String controller) {
        String previous = CONTROLS.getString("controller");
        if(controller.equals(previous)) return;

        for(String input : INPUT_LIST) {
            if(CONTROLS.contains(input) && !previous.isEmpty())
                CONTROLS.putInteger(previous + "." + input, CONTROLS.getInteger(input));
            if(CONTROLS.contains(controller + "." + input))
                CONTROLS.putInteger(input, CONTROLS.getInteger(controller + "." + input));
            else CONTROLS.remove(input);
        }
        if(!previous.isEmpty()) CONTROLS.putBoolean(previous + ".use_axis", CONTROLS.getBoolean("use_axis"));
        CONTROLS.putBoolean("use_axis", CONTROLS.getBoolean(controller + ".use_axis"));
        CONTROLS.putString("controller", controller);
        CONTROLS.flush();
        fillControls(controller);
    }

    /** Gives every action the button that it has in a new game, on the device in use. */
    public static void restoreDefaults() {
        int[] defaults = getDefaultControls(getController());
        for(int i=0; i<INPUT_LIST.length; i++)
            CONTROLS.putInteger(INPUT_LIST[i], defaults[i]);
        CONTROLS.flush();
    }

    /** The buttons that a device starts with, in the order of the INPUT_LIST. */
    private static int[] getDefaultControls(String controller) {
        if(controller.equals("gamepad")) {
            if(GamepadHandler.GAMEPAD == null) GamepadHandler.GAMEPAD = Controllers.getControllers().first();
            ControllerMapping mapping = GamepadHandler.GAMEPAD.getMapping();
            return new int[]{mapping.buttonDpadUp, mapping.buttonDpadDown, mapping.buttonDpadLeft, mapping.buttonDpadRight,
                    mapping.buttonA, mapping.buttonB, mapping.buttonX, mapping.buttonY,
                    mapping.buttonStart, mapping.buttonBack, mapping.axisLeftX, mapping.axisLeftY};
        } else if(controller.equals("keyboard"))
            return new int[]{Keys.UP, Keys.DOWN, Keys.LEFT, Keys.RIGHT, Keys.Z, Keys.X, Keys.CONTROL_LEFT, Keys.ALT_LEFT,
                    Keys.ENTER, Keys.ESCAPE, 0, 0};

        //The touchscreen controls are in an ordered list called buttons
        //each button gets it's name from the corresponding items in the INPUT_LIST
        //these names are then used to pass on commands
        return new int[]{0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 0, 0};
    }

    /** Gives every action without a button its usual one, or a free one if that's taken. An action that shares its
     *  button with another counts as having none, unless it's the button's usual action. */
    private static void fillControls(String controller) {
        int[] defaults = getDefaultControls(controller), buttons = new int[INPUT_LIST.length];
        boolean[] filled = new boolean[INPUT_LIST.length];
        for(int i=0; i<INPUT_LIST.length; i++) {
            filled[i] = CONTROLS.contains(INPUT_LIST[i]);
            buttons[i] = CONTROLS.getInteger(INPUT_LIST[i]);
            if(controller.equals("gamepad") && i < BUTTON_INPUTS && filled[i] && buttons[i] != getGamepadButton(buttons[i])) {
                buttons[i] = getGamepadButton(buttons[i]);
                CONTROLS.putInteger(INPUT_LIST[i], buttons[i]);
            }
        }
        for(int i=0; i<BUTTON_INPUTS; i++)
            for(int j=0; j<i; j++)
                if(filled[i] && filled[j] && buttons[i] == buttons[j])
                    filled[buttons[i] == defaults[i] ? j : i] = false;

        for(int i=0; i<INPUT_LIST.length; i++) {
            if(filled[i]) continue;
            buttons[i] = defaults[i];
            for(int j=0; j<BUTTON_INPUTS && i<BUTTON_INPUTS && isTaken(buttons[i], buttons, filled); j++)
                buttons[i] = defaults[j];
            filled[i] = true;
            CONTROLS.putInteger(INPUT_LIST[i], buttons[i]);
        }
        CONTROLS.flush();
    }

    private static boolean isTaken(int button, int[] buttons, boolean[] filled) {
        for(int i=0; i<BUTTON_INPUTS; i++)
            if(filled[i] && buttons[i] == button) return true;
        return false;
    }

    /** Earlier versions had one set of controls, which stayed the same when the player chose another device.
     *  Removes numbers that came from another device. Touch controls are repaired by the TouchHandler. */
    private static void removeMixedControls(String controller) {
        boolean mixed = false, fromTouch = true, fromKeyboard = true;
        for(int i=0; i<BUTTON_INPUTS; i++) {
            int button = CONTROLS.getInteger(INPUT_LIST[i]);
            //no keyboard has keys with these numbers
            if(CONTROLS.contains(INPUT_LIST[i]) && (button < Keys.NUM_0 && button != Keys.BACK || isGamepadKey(button))) mixed = true;
            //the first four are the directions
            if(i < 4 && button > 9) fromTouch = false;
            if(i < 4 && (button < Keys.UP || button > Keys.RIGHT)) fromKeyboard = false;
        }

        int[] keys = getDefaultControls("keyboard");
        for(int i=0; i<BUTTON_INPUTS; i++) {
            int button = CONTROLS.getInteger(INPUT_LIST[i]);
            if((controller.equals("keyboard") && mixed && (button < Keys.UP || isGamepadKey(button)))
                    || (controller.equals("gamepad") && fromTouch && button <= 9)
                    || (controller.equals("gamepad") && fromKeyboard && button == keys[i]))
                CONTROLS.remove(INPUT_LIST[i]);
        }
    }

    private static boolean isGamepadKey(int button) {
        return button >= Keys.BUTTON_A && button <= Keys.BUTTON_MODE;
    }

    //which button does what

    /** The button, key or axis for one of the INPUT_LIST. */
    public static int getInput(String input) {
        return CONTROLS.getInteger(input);
    }

    /** The number that a gamepad's button is saved under. Select and Android's own Back key share one, or two actions
     *  could be on what the player sees as the same button. */
    public static int getGamepadButton(int button) {
        ControllerMapping mapping = GamepadHandler.GAMEPAD.getMapping();
        return GamepadButtons.isBack(mapping, button) ? mapping.buttonBack : button;
    }

    public static boolean hasInput(String input) {
        return CONTROLS.contains(input);
    }

    /** Gives this action the button, and the action that had it gets this one's old button, because sharing it would
     *  disable one of them. */
    public static void swapInput(String input, int button) {
        int old = getInput(input);
        if(isGamepad() && !input.endsWith("axis")) button = getGamepadButton(button);
        if(!input.endsWith("axis"))
            for(int i=0; i<BUTTON_INPUTS; i++)
                if(!INPUT_LIST[i].equals(input) && getInput(INPUT_LIST[i]) == button)
                    CONTROLS.putInteger(INPUT_LIST[i], old);
        CONTROLS.putInteger(input, button);
        CONTROLS.flush();
    }

    /** Use save() after the last change, and before reading any of them. */
    public static void setInput(String input, int button) {
        CONTROLS.putInteger(input, button);
    }

    public static void save() {
        CONTROLS.flush();
    }

    /** Whether the player moves with a stick instead of four buttons. */
    public static boolean isUsingAxis() {
        return CONTROLS.getBoolean("use_axis");
    }

    public static void setUsingAxis(boolean use) {
        CONTROLS.putBoolean("use_axis", use);
        CONTROLS.flush();
    }

    //the controls on a touch screen

    /** Whether the pause and back buttons have changed places. */
    public static boolean areBarsSwapped() {
        return CONTROLS.getBoolean("swap_bars", false);
    }

    public static void setBarsSwapped(boolean swapped) {
        CONTROLS.putBoolean("swap_bars", swapped);
        CONTROLS.flush();
    }

    public static float getTouchSize() {
        return CONTROLS.getFloat("touch_size", 64f);
    }

    public static void setTouchSize(float size) {
        CONTROLS.putFloat("touch_size", size);
        CONTROLS.flush();
    }

    public static float getTouchPadding() {
        return CONTROLS.getFloat("touch_padding", 1f);
    }

    public static void setTouchPadding(float padding) {
        CONTROLS.putFloat("touch_padding", padding);
        CONTROLS.flush();
    }

    public static float getTouchBorder() {
        return CONTROLS.getFloat("touch_border", 5f);
    }

    public static void setTouchBorder(float border) {
        CONTROLS.putFloat("touch_border", border);
        CONTROLS.flush();
    }

    public static float getTouchPosition() {
        return CONTROLS.getFloat("touch_position", 5f);
    }

    public static void setTouchPosition(float position) {
        CONTROLS.putFloat("touch_position", position);
        CONTROLS.flush();
    }

    public static float getTouchSensitivity() {
        return CONTROLS.getFloat("touch_sensitivity", DEFAULT_THRESHOLD);
    }

    public static void setTouchSensitivity(float sensitivity) {
        CONTROLS.putFloat("touch_sensitivity", sensitivity);
        CONTROLS.flush();
    }
}
