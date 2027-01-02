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
import com.shdwfghtr.asset.Text;

/** A few short messages on the first planet of a run, one after the other, where messages always appear. The one about
 *  oxygen may come on a later planet, and does even if the player left the first before seeing the others. After them comes the way back to the ship, for a player who never saw the loading screen say it. */
public class StartHints {
    private static final int COUNT = 4;
    private static final int WAIT = 60; //steps of quiet before each one
    private static final String[] TOUCH_BUTTONS = {"arrow_up", "arrow_down", "arrow_left", "arrow_right",
            "y", "a", "x", "b", "pause", "back"}; //in the order of TouchHandler.BUTTONS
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
        int next = nextHint(DataService.getHintsShown(), DataService.getPlanetsVisited(),
                world.getAtmosphere().drainsOxygen());
        boolean starting = next >= 0;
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
            GdxGame.getUiService().addMessage(Text.get("hint.return_to_ship", getName("back")));
            returnTold = true;
            returnDue = false;
        }
    }

    /** Which hint comes next, or -1 for none.
     *  @param shown how far through them this run has got
     *  @param planets how many planets the run has been to, counting this one
     *  @param drains whether oxygen runs out here */
    static int nextHint(int shown, int planets, boolean drains) {
        //the ones about the controls are only for the first planet. Any that were missed there are skipped
        if(shown < COUNT - 1 && planets <= 1) return shown;
        //the last one says that oxygen is running out, so it waits for the first planet where that's so
        return shown < COUNT && drains ? COUNT - 1 : -1;
    }

    private static boolean isBossNear(World world) {
        if(world.getSector(Player.CURRENT.getCenterX(), Player.CURRENT.getCenterY()).isKind("boss")) return true;
        for(Entity e : world.getActiveEntities())
            if(e instanceof Boss && !e.isDead()) return true;
        return false;
    }

    private static String getText(int index) {
        switch(index) {
            case 0: return Text.get("hint.move_and_aim", getMoveName(), getAimName());
            case 1: return Text.get("hint.jump", getName("jump"));
            case 2: return Text.get("hint.shoot", getName("shoot"));
            default: return Text.get("hint.oxygen");
        }
    }

    private static String getMoveName() {
        if(ControllerService.isTouch())
            return Text.get(ControllerService.isUsingAxis() ? "hint_input.stick" : "hint_input.arrows");
        if(ControllerService.isGamepad()) {
            if(ControllerService.isUsingAxis()) return Text.get("hint_input.stick");
            ControllerMapping mapping = GamepadHandler.GAMEPAD.getMapping();
            if(ControllerService.getInput("left") == mapping.buttonDpadLeft
                    && ControllerService.getInput("right") == mapping.buttonDpadRight) return Text.get("hint_input.dpad");
        } else if(ControllerService.getInput("left") == Input.Keys.LEFT
                && ControllerService.getInput("right") == Input.Keys.RIGHT) return Text.get("hint_input.arrow_keys");
        return getName("left") + " / " + getName("right");
    }

    private static String getAimName() {
        //a stick or the arrows on the screen are already named on the line above
        if(ControllerService.isUsingAxis() && !ControllerService.isKeyboard()) return Text.get("hint_input.stick_aim");
        if(ControllerService.isTouch()) return Text.get("hint_input.arrows_aim");
        if(ControllerService.isGamepad()) {
            ControllerMapping mapping = GamepadHandler.GAMEPAD.getMapping();
            if(ControllerService.getInput("up") == mapping.buttonDpadUp
                    && ControllerService.getInput("down") == mapping.buttonDpadDown) return Text.get("hint_input.dpad_aim");
        }
        return getName("up") + " / " + getName("down");
    }

    /** What the player's button for this is called. */
    public static String getName(String input) {
        int code = ControllerService.getInput(input);
        if(ControllerService.isTouch()) {
            //the number is a place among the buttons on the screen
            if(code < 0 || code >= TOUCH_BUTTONS.length) return Text.get("hint_pad.other", code);
            return Text.get("hint_touch." + TOUCH_BUTTONS[code]);
        }
        if(ControllerService.isGamepad()) return GamepadButtons.getHintName(GamepadHandler.GAMEPAD.getMapping(), code);
        String key = Input.Keys.toString(code);
        return key != null ? key.toUpperCase() : Text.get("hint_pad.other", code);
    }
}
