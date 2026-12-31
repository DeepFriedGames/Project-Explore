package com.shdwfghtr.input;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.shdwfghtr.asset.ControllerService;

public class KeyboardHandler extends InputHandler {

    @Override
    public boolean isInputDown(String input) {
        try {
            return Gdx.input.isKeyPressed(ControllerService.getInput(input));
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    @Override
    boolean isHeld(String input) {
        return isInputDown(input) || input.equals("back") && isBackKeyDown();
    }

	@Override
	public boolean keyDown(InputEvent event, int keycode) {		
		//in a menu Escape only cancels, when it's let go of. The back key may be one that chooses or clicks there
		if(isEscape(keycode) && player != null && isMenuOpen()) return true;
		return super.inputDown(event, getCode(keycode));
	}

	@Override
	public boolean keyUp(InputEvent event, int keycode) {
		return super.inputUp(event, getCode(keycode));
	}

	/** Whether this is Escape or a phone's own Back key, unless it's the one that pauses. */
	private static boolean isEscape(int keycode) {
		return (keycode == Input.Keys.BACK || keycode == Input.Keys.ESCAPE) && keycode != ControllerService.getInput("start");
	}

	/** Escape does what the back key does. */
	private static int getCode(int keycode) {
		return isEscape(keycode) ? ControllerService.getInput("back") : keycode;
	}

}
