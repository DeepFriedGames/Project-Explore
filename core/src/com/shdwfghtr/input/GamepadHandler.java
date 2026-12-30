package com.shdwfghtr.input;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.controllers.Controller;
import com.badlogic.gdx.controllers.ControllerListener;
import com.badlogic.gdx.controllers.Controllers;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.shdwfghtr.asset.ControllerService;
import com.shdwfghtr.entity.Player;
import com.shdwfghtr.explore.GameState;
import com.shdwfghtr.explore.GdxGame;

public class GamepadHandler extends InputHandler implements ControllerListener {
	private static final float DEAD_ZONE = 0.2f;  //sticks rarely rest at exactly 0
	private static final float AIM_ZONE = 0.5f;  //a push this far can be for aiming or crouching
	public static Controller GAMEPAD;
	private boolean pushedX, pushedY; //the left stick, for menus

    /** Whether the button for this is down. Select is saved as the back button, but goes by its own number here. */
    private static boolean isButtonDown(String input) {
        int button = ControllerService.getInput(input);
        return GAMEPAD.getButton(button)
                || button == GAMEPAD.getMapping().buttonBack && GAMEPAD.getButton(Input.Keys.BUTTON_SELECT);
    }

    @Override
    public boolean isInputDown(String input) {
        if(ControllerService.isUsingAxis()) {
            if(stick.isPushed(input)) return true;
            //the d-pad works too, but at its own pace, so it's looked at separately
            if(input.equals("left") || input.equals("right")) return false;
        }
        return isButtonDown(input);
    }

    @Override
    boolean isHeld(String input) {
        return isButtonDown(input) || input.equals("back") && isBackKeyDown();
    }

	@Override
	int getDirection() {
		int direction = super.getDirection();
		if(direction != 0) return direction;
		//the d-pad, when the stick is at rest
		if(isButtonDown("left")) return -1;
		return isButtonDown("right") ? 1 : 0;
	}

	@Override
	float getPace() {
		if(!ControllerService.isUsingAxis() || !stick.isPushed("left") && !stick.isPushed("right")) return 1;
		return getStickPace(GAMEPAD.getAxis(ControllerService.getInput("x-axis")), GAMEPAD.getAxis(ControllerService.getInput("y-axis")));
	}

	@Override
	public void act(float delta) {
		if(player != null && isDialogOpen()) return; //it's the dialog's turn
		//a gamepad's y-axis points down
		if(player != null && gameScreen.getState() == GameState.PLAY && ControllerService.isUsingAxis())
			moveStick(GAMEPAD.getAxis(ControllerService.getInput("x-axis")), -GAMEPAD.getAxis(ControllerService.getInput("y-axis")), DEAD_ZONE, AIM_ZONE);
		super.act(delta);
		if(player != null && gameScreen.getState() == GameState.PLAY) {
			if(isButtonDown("shoot"))  {	
				if(getPlayer().charge >= Player.MAX_CHARGE) 	
					getPlayer().charge = Player.MAX_CHARGE;
				else if((getPlayer().MISSILE && !getPlayer().MORPH && getPlayer().itemActive("charge_missile"))
						|| (getPlayer().MORPH && !getPlayer().MISSILE && getPlayer().itemActive("charge_bomb"))
						|| (!getPlayer().MORPH && !getPlayer().MISSILE && getPlayer().itemActive("charge_shot")))
					getPlayer().charge *= Player.CHARGE_RATE;
			} 
		}
	}

	/** A handler stays on the controller's list after its planet is left, until another menu clears the list. */
	private boolean isClosed() {
		return ((Game) Gdx.app.getApplicationListener()).getScreen() != gameScreen;
	}

	@Override
	public boolean buttonDown(Controller controller, int buttonCode) {
		if(isClosed()) return false;
		if(player != null && isMenuOpen()) {
			pressInMenu(GamepadButtons.getMenuAction(controller.getMapping(), buttonCode), ControllerService.getGamepadButton(buttonCode));
			return true;
		}
		return super.inputDown(new InputEvent(), ControllerService.getGamepadButton(buttonCode));
	}

	/** In a menu every button has its usual meaning, whatever the player uses it for during play. */
	private void pressInMenu(GamepadButtons.MenuAction action, int code) {
		//the player's own pause and back buttons still close the menu, when they're let go of
		if(action == null && (code == ControllerService.getInput("start") || code == ControllerService.getInput("back"))) return;
		take(code);
		if(action == null) return;
		switch(action) {
			case CONFIRM: gameScreen.menuConfirm(); break;
			case START: //on the pause page it resumes
				if(isDialogOpen()) gameScreen.menuConfirm();
				else gameScreen.menuCancel();
				break;
			case CANCEL: gameScreen.menuCancel(); break;
			case LEFT: case UP: gameScreen.menuMove(-1); break;
			case RIGHT: case DOWN: gameScreen.menuMove(1); break;
		}
	}

	@Override
	public boolean buttonUp(Controller controller, int buttonCode) {
		return !isClosed() && super.inputUp(new InputEvent(), ControllerService.getGamepadButton(buttonCode));
	}

	/** A phone's own Back key doesn't belong to the gamepad, so it arrives as a key, as Escape does on a computer. */
	@Override
	public boolean keyUp(InputEvent event, int keycode) {
		if(keycode != Input.Keys.BACK && keycode != Input.Keys.ESCAPE) return false;
		return !isClosed() && super.inputUp(event, ControllerService.getInput("back"));
	}

	@Override
	public void connected(Controller controller) {
		// TODO Auto-generated method stub
		
	}

	@Override
	public void disconnected(Controller controller) {
		GdxGame.getUiService().addMessage(controller.getName().toUpperCase() + " DISCONNECTED");
		ControllerService.resetControls();
		GdxGame.getUiService().addMessage("USING: " + ControllerService.getController().toUpperCase());
		
	}

	/** The sticks are read in act, because a direction depends on both axes. This is only for menus, where one push
	 *  of the left stick is one step. */
	@Override
	public boolean axisMoved(Controller controller, int axisCode, float value) {
		boolean x = axisCode == controller.getMapping().axisLeftX;
		if(isClosed() || !x && axisCode != controller.getMapping().axisLeftY) return false;
		boolean pushed = Math.abs(value) >= AIM_ZONE;
		if(pushed && !(x ? pushedX : pushedY) && isMenuOpen()) gameScreen.menuMove(value < 0 ? -1 : 1);
		if(x) pushedX = pushed;
		else pushedY = pushed;
		return false;
	}

	@Override
	public void toStage(Stage stage) {
		if(GAMEPAD == null) GAMEPAD = Controllers.getControllers().first();
		Controllers.addListener(this);
		super.toStage(stage);
	}
}
