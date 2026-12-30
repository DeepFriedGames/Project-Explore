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
		return super.inputDown(event, getCode(keycode));
	}

	@Override
	public boolean keyUp(InputEvent event, int keycode) {
		return super.inputUp(event, getCode(keycode));
	}

	/** Escape and a phone's own Back key do what the back key does, unless Escape pauses. */
	private static int getCode(int keycode) {
		//only a keyboard sends key codes. Touch and gamepad buttons are numbered from 0, so 4 (Keys.BACK)
		//could be any of their buttons
		if((keycode == Input.Keys.BACK || keycode == Input.Keys.ESCAPE) && keycode != ControllerService.getInput("start"))
			return ControllerService.getInput("back");
		return keycode;
	}

}
