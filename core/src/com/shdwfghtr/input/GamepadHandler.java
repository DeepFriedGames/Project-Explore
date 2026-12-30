package com.shdwfghtr.input;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.controllers.Controller;
import com.badlogic.gdx.controllers.ControllerListener;
import com.badlogic.gdx.controllers.ControllerMapping;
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
	private static final int NONE = -1;
	//Start, Back or Select, pressed to close a menu. That waits until it's let go of, so the player can get ready first
	private int closing = NONE;
	private boolean pushedX, pushedY; //the left stick, for menus

    @Override
    public boolean isInputDown(String input) {
        if(ControllerService.isUsingAxis()) {
            if(stick.isPushed(input)) return true;
            //the d-pad works too, but at its own pace, so it's looked at separately
            if(input.equals("left") || input.equals("right")) return false;
        }
        return GAMEPAD.getButton(ControllerService.getInput(input));
    }

    @Override
    boolean isHeld(String input) {
        return GAMEPAD.getButton(ControllerService.getInput(input)) || input.equals("back") && isBackKeyDown();
    }

	@Override
	int getDirection() {
		int direction = super.getDirection();
		if(direction != 0) return direction;
		//the d-pad, when the stick is at rest
		if(GAMEPAD.getButton(ControllerService.getInput("left"))) return -1;
		return GAMEPAD.getButton(ControllerService.getInput("right")) ? 1 : 0;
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
			if(GAMEPAD.getButton(ControllerService.getInput("shoot")))  {	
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
			pressInMenu(controller.getMapping(), buttonCode);
			return true;
		}
		return super.inputDown(new InputEvent(), buttonCode);
	}

	/** In a menu every button has its usual meaning, whatever the player uses it for during play. */
	private void pressInMenu(ControllerMapping mapping, int button) {
		GamepadButtons.MenuAction action = GamepadButtons.getMenuAction(mapping, button);
		//the player's own pause and back buttons still close the menu, when they're let go of
		if(action == null && (button == ControllerService.getInput("start") || button == ControllerService.getInput("back"))) return;
		take(button);
		if(action == null) return;
		switch(action) {
			case CONFIRM: gameScreen.menuConfirm(); break;
			case START: //on the pause page it resumes
				if(isDialogOpen()) gameScreen.menuConfirm();
				else closing = button;
				break;
			case CANCEL:
				if(button == mapping.buttonB) gameScreen.menuCancel();
				else closing = button;
				break;
			case LEFT: case UP: gameScreen.menuMove(-1); break;
			case RIGHT: case DOWN: gameScreen.menuMove(1); break;
		}
	}

	@Override
	public boolean buttonUp(Controller controller, int buttonCode) {
		if(isClosed()) return false;
		boolean closes = buttonCode == closing;
		if(closes) closing = NONE;
		boolean handled = super.inputUp(new InputEvent(), buttonCode);
		if(closes && isMenuOpen()) gameScreen.menuCancel();
		return handled || closes;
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
