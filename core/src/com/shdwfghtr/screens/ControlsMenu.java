package com.shdwfghtr.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Input.Peripheral;
import com.badlogic.gdx.controllers.Controller;
import com.badlogic.gdx.controllers.ControllerAdapter;
import com.badlogic.gdx.controllers.Controllers;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.CheckBox;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.SelectBox;
import com.badlogic.gdx.scenes.scene2d.ui.Slider;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.Touchpad;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Array;
import com.shdwfghtr.explore.Asset;
import com.shdwfghtr.input.GamepadHandler;
import com.shdwfghtr.input.TouchHandler;

import java.util.HashMap;

public class ControlsMenu extends Menu {
	private final Table touchTable = new Table(Asset.getSkin());
	private final HashMap<String, TextButton> inputButtons = new HashMap<String, TextButton>();
	private final Array<Button> touchButtons = new Array<Button>(TouchHandler.BUTTONS);
	private final Array<Slider> touchSliders = new Array<Slider>(5);
	private final Touchpad touchPad = new Touchpad(0, Asset.getSkin());
	private final Dialog inputDialog = new Dialog("Reset Input", Asset.getSkin());
	private String inputKey = null;
	private CheckBox checkBox, swapBox;
	private ControllerAdapter adapter;
	private final InputListener touchListener = new InputListener() {
		@Override
		public boolean touchDown(InputEvent event, float screenX, float screenY, int pointer, int button) {
			int keycode;
			if(touchButtons.contains((Button) event.getTarget(), true)) {
				keycode = touchButtons.indexOf((Button) event.getTarget(), true);
				inputDialog.removeActor(touchTable);
				inputDialog.remove();
				table.addActorAt(0, touchTable);
				layoutControls();
				return replaceInput(keycode);
			}
			return false;
		}
	};

	ControlsMenu() {
		super("Controls");
	}

	@Override
	public void render(float delta) {
		if(inputButtons.size() > 0) {
			inputButtons.get("up").setDisabled(Asset.CONTROLS.getBoolean("use_axis"));
			inputButtons.get("down").setDisabled(Asset.CONTROLS.getBoolean("use_axis"));
			inputButtons.get("left").setDisabled(Asset.CONTROLS.getBoolean("use_axis"));
			inputButtons.get("right").setDisabled(Asset.CONTROLS.getBoolean("use_axis"));
			inputButtons.get("x-axis").setDisabled(!Asset.CONTROLS.getBoolean("use_axis")
					|| Asset.CONTROLS.getString("controller").matches("touch"));
			inputButtons.get("y-axis").setDisabled(!Asset.CONTROLS.getBoolean("use_axis")
					|| Asset.CONTROLS.getString("controller").matches("touch"));

			//the pause and back buttons on the screen can't be changed, because their symbols say what they do
			inputButtons.get("start").setDisabled(Asset.CONTROLS.getString("controller").matches("touch"));
			inputButtons.get("back").setDisabled(Asset.CONTROLS.getString("controller").matches("touch"));

			for(TextButton b : inputButtons.values()) {
				if(b.isDisabled())
					b.setTouchable(Touchable.disabled);
				else
					b.setTouchable(Touchable.enabled);
				b.setVisible(!b.isDisabled());
				table.findActor(b.getName() + " label").setVisible(!b.isDisabled());
			}
		}
		if(touchSliders.size > 0) {
			Slider[] sliders = touchSliders.toArray(Slider.class);
			for(Slider slider : sliders)
				slider.setVisible(Asset.CONTROLS.getString("controller").matches("touch"));
		}
		if(checkBox != null)
			if(Asset.CONTROLS.getString("controller").matches("gamepad")
					|| Asset.CONTROLS.getString("controller").matches("touch")) {
				checkBox.setVisible(true);
				checkBox.setDisabled(false);
				checkBox.setTouchable(Touchable.enabled);
			} else {
				checkBox.setVisible(false);
				checkBox.setChecked(false);
				checkBox.setDisabled(true);
				checkBox.setTouchable(Touchable.disabled);
			}
		if(swapBox != null) swapBox.setVisible(Asset.CONTROLS.getString("controller").matches("touch"));
		if(touchTable.hasParent())
			touchTable.setVisible(Asset.CONTROLS.getString("controller").matches("touch"));

		super.render(delta);
	}

	@Override
	public void show() {
		super.show();
		addBackButton();
		int pad = 5;

		//creates a table with a list of possible inputs to choose from, button names, and current values
		//values can be customized by clicking buttons.

		//first the table
		table.setName("Controls Table");
		if(Asset.CONTROLS.getString("controller").matches("touch")) TouchHandler.resetBars();
		adapter = new ControllerAdapter() {
			@Override
			public boolean buttonDown(Controller controller, int button) {
				return replaceInput(button);
			}

			@Override
			public boolean axisMoved (Controller controller, int axisCode, float value) {
				return Asset.CONTROLS.getBoolean("use_axis") && replaceInput(axisCode);
			}
		};

		//a Table for the input selections
		Table selectionTable = new Table(Asset.getSkin());

		//first a list of possible input devices to choose from
		Label selectLabel = new Label("Choose Input Device:", Asset.getSkin());
		final SelectBox<String> selectBox = new SelectBox<String>(Asset.getSkin());
		Array<String> items = new Array<String>();
		if(Gdx.input.isPeripheralAvailable(Peripheral.HardwareKeyboard)) items.add(" Keyboard");
		if(Gdx.input.isPeripheralAvailable(Peripheral.MultitouchScreen)) items.add(" Touch Screen");
		Controller[] controllers = Controllers.getControllers().toArray(Controller.class);
		for(Controller controller : controllers) {
			String name = controller.getName();
			if(name != null) {
				if(name.length() > 13) name = " " + name.substring(0, 13);
				items.add(name);
			}
		}
		selectBox.setItems(items);
		if(Asset.CONTROLS.getString("controller").matches("keyboard")) selectBox.setSelected(" Keyboard");
		if(Asset.CONTROLS.getString("controller").matches("touch")) selectBox.setSelected(" Touch Screen");
		if(Asset.CONTROLS.getString("controller").matches("gamepad")) selectBox.setSelected(items.peek());
		selectBox.addListener(new ChangeListener() {
			@Override
			public void changed(ChangeEvent event, Actor actor) {
				if(selectBox.getSelected().contains("Keyboard"))
					Asset.CONTROLS.putString("controller", "keyboard");
				else if(selectBox.getSelected().contains("Touch Screen"))
					Asset.CONTROLS.putString("controller", "touch");
				else {
					Controller[] controllers = Controllers.getControllers().toArray(Controller.class);
					for(Controller controller : controllers)
						if(controller.getName().contains(selectBox.getSelected().substring(1, selectBox.getSelected().length() -  1))) {
							Asset.CONTROLS.putString("controller", "gamepad");
							GamepadHandler.GAMEPAD = controller;
						}
				}

				Asset.CONTROLS.flush();
				for(String key : inputButtons.keySet())
					showInput(inputButtons.get(key), Asset.CONTROLS.getInteger(key));
			}
		});
		selectBox.setName("Select Box");

		//a checkbox allowing users to use a controller's axis
		checkBox = new CheckBox(" XY Axis", Asset.getSkin());
		checkBox.setChecked(Asset.CONTROLS.getBoolean("use_axis"));
		checkBox.addListener(new ChangeListener() {
			@Override
			public void changed(ChangeEvent event, Actor actor) {
				Asset.CONTROLS.putBoolean("use_axis", !Asset.CONTROLS.getBoolean("use_axis"));
				Asset.CONTROLS.flush();
				layoutControls();
			}
		});
		checkBox.setName("Check Box");

		//trades the places of the pause and back buttons on the screen
		swapBox = new CheckBox(" Swap pause and back", Asset.getSkin());
		swapBox.setChecked(Asset.CONTROLS.getBoolean("swap_bars", false));
		swapBox.addListener(new ChangeListener() {
			@Override
			public void changed(ChangeEvent event, Actor actor) {
				Asset.CONTROLS.putBoolean("swap_bars", swapBox.isChecked());
				Asset.CONTROLS.flush();
				layoutControls();
			}
		});
		swapBox.setName("Swap Box");

		//creates touchscreen options, such as use XYaxis, button padding, button size, button position
		float size = Asset.CONTROLS.getFloat("touch_size", 64f),
				padding = Asset.CONTROLS.getFloat("touch_padding", 1f),
				border = Asset.CONTROLS.getFloat("touch_border", 5f),
				position = Asset.CONTROLS.getFloat("touch_position", 5f);

		//a more sensitive stick needs less of a push
		final Slider sensitivitySlider = new Slider(0.1f, 0.9f, 0.1f, false, Asset.getSkin());
		sensitivitySlider.setValue(1 - TouchHandler.getStickThreshold());
		sensitivitySlider.addListener(new ChangeListener() {
			@Override
			public void changed(ChangeEvent event, Actor actor) {
				Asset.CONTROLS.putFloat("touch_sensitivity", 1 - sensitivitySlider.getValue());
				Asset.CONTROLS.flush();
			}
		});
		sensitivitySlider.setName("Sensitivity Slider");

		final Slider paddingSlider = new Slider(0, 32, 1, false, Asset.getSkin());
		paddingSlider.addListener(new ChangeListener() {
			@Override
			public void changed(ChangeEvent event, Actor actor) {
				Asset.CONTROLS.putFloat("touch_padding", paddingSlider.getValue());
				Asset.CONTROLS.flush();
				layoutControls();
			}
		});
		paddingSlider.setValue(padding);
		paddingSlider.setName("Padding Slider");

		final Slider sizeSlider = new Slider(TouchHandler.MIN_SIZE, TouchHandler.MAX_SIZE, 2, false, Asset.getSkin());
		sizeSlider.addListener(new ChangeListener() {
			@Override
			public void changed(ChangeEvent event, Actor actor) {
				Asset.CONTROLS.putFloat("touch_size", sizeSlider.getValue());
				Asset.CONTROLS.flush();
				layoutControls();
			}
		});
		sizeSlider.setValue(size);
		sizeSlider.setName("Size Slider");

		final Slider borderSlider = new Slider(0, Asset.UI_WIDTH / 3,
				1, false, Asset.getSkin());
		borderSlider.addListener(new ChangeListener() {
			@Override
			public void changed(ChangeEvent event, Actor actor) {
				Asset.CONTROLS.putFloat("touch_border", borderSlider.getValue());
				Asset.CONTROLS.flush();
				layoutControls();
			}
		});
		borderSlider.setValue(border);
		borderSlider.setName("Border Slider");

		final Slider positionSlider = new Slider(0, Asset.UI_HEIGHT - 150,
				2, true, Asset.getSkin());
		positionSlider.addListener(new ChangeListener() {
			@Override
			public void changed(ChangeEvent event, Actor actor) {
				Asset.CONTROLS.putFloat("touch_position", positionSlider.getValue());
				Asset.CONTROLS.flush();
				layoutControls();
			}
		});
		positionSlider.setValue(position);
		positionSlider.setName("Position Slider");

		touchSliders.addAll(sensitivitySlider, sizeSlider, paddingSlider, borderSlider, positionSlider);

		selectionTable.add(selectLabel).right().pad(pad);
		selectionTable.add(selectBox).pad(pad).row();
		selectionTable.add();
		selectionTable.add(checkBox).pad(pad).row();
		selectionTable.add(swapBox).colspan(2).pad(pad).row();

		Slider[] sliders = touchSliders.toArray(Slider.class);
		for(Slider slider : sliders) {
			selectionTable.add(slider.getName().replace(" Slider", ": "));
			selectionTable.add(slider).pad(pad).row();
		}

		//creates a table with touchScreen input representations
		for(int i=0; i<touchButtons.size; i++) {
			touchButtons.get(i).addAction(Actions.alpha(0.7f));
			touchButtons.get(i).setName("Touch Button " + i);
			touchButtons.get(i).addListener(touchListener);
		}

		touchPad.addAction(Actions.alpha(0.7f));
		touchTable.setName("Touch Table");

		//finally, all of the inputs received by the game
		//these buttons have their own Table as well
		final Table inputTable = new Table(Asset.getSkin());

		for(final String key : Asset.INPUT_LIST) {
			//along with all of the buttons used to change the input values
			Label buttonLabel = new Label(key.toUpperCase().concat(": "), Asset.getSkin());
			buttonLabel.setName(key + " label");
			final TextButton button = new TextButton("", Asset.getSkin());
			showInput(button, Asset.CONTROLS.getInteger(key));
			button.addListener(new ClickListener() {
				@Override
				public void clicked(InputEvent event, float x, float y) {
					if(inputKey == null) {
						button.clearChildren();
						button.add("--");
						inputKey = key;

						inputDialog.clear();
						inputDialog.getContentTable().clearChildren();
						inputDialog.add(inputDialog.getContentTable()).row();
						inputDialog.text("Press the desired input \nfor " + key.toUpperCase() + " now.");
						table.addActor(inputDialog);

						if(Asset.CONTROLS.getString("controller").matches("keyboard")) {
							inputDialog.addListener(new InputListener() {
								@Override
								public boolean keyUp(InputEvent event, int keycode) {
									event.stop();  //or the menu would also take Escape as going back
									return replaceInput(keycode);
								}
							});
							Asset.getStage().setKeyboardFocus(inputDialog);
						} else if(Asset.CONTROLS.getString("controller").matches("gamepad"))
							Controllers.addListener(adapter);
						else if(Asset.CONTROLS.getString("controller").matches("touch")) {
							inputDialog.add(touchTable).expandX();
							TouchHandler.setBarsVisible(false);
						}

						//the window blocks everything outside of it, so it needs its own way out
						TextButton buttonCancel = new TextButton("Cancel", Asset.getSkin());
						buttonCancel.addListener(new ChangeListener() {
							@Override
							public void changed(ChangeEvent event, Actor actor) {
								backButtonPressed = true;
							}
						});
						inputDialog.row();
						inputDialog.add(buttonCancel).size(96, 40).pad(5);
						placeInputDialog();
					}
				}
			});
			button.setName(key);
			inputTable.add(buttonLabel).expandX().right().pad(pad);
			inputTable.add(button).width(100).pad(pad).row();
			inputButtons.put(key, button);

		}

		table.add(selectionTable).pad(pad);
		table.add(inputTable).pad(pad).row();
		//shows the touch controls behind the settings, just where they will be during play
		table.addActorAt(0, touchTable);
		Asset.getStage().addActor(table);
	}

	@Override
	public void resize(int width, int height) {
		super.resize(width, height);
		layoutControls();
		if(inputDialog.hasParent()) placeInputDialog();
	}

	private void layoutControls() {
		TouchHandler.layoutControls(touchTable, touchPad);
	}

	private void placeInputDialog() {
		float width = Asset.getStage().getWidth(), height = Asset.getStage().getHeight();
		if(touchTable.isDescendantOf(inputDialog))
			inputDialog.setSize(width, Math.min(height, touchTable.getHeight() * 2));
		else
			inputDialog.setSize(width / 3, height / 3);
		inputDialog.setPosition((width - inputDialog.getWidth()) / 2, (height - inputDialog.getHeight()) / 2);
	}

	/** Shows which input a setting uses: the same symbol as on the touch button, the name of a key, or a gamepad's number. */
	private void showInput(TextButton button, int code) {
		String controller = Asset.CONTROLS.getString("controller");
		Actor symbol = controller.equals("touch") ? TouchHandler.createSymbol(code) : null;
		button.clearChildren();
		if(symbol != null)
			button.add(symbol);
		else {
			String name = controller.equals("keyboard") ? Input.Keys.toString(code) : null;
			button.add(name != null ? name : String.valueOf(code));
		}
	}

	private boolean replaceInput(int keycode) {
		if(inputKey != null) {
			//swaps with the action that already uses this input, because sharing it would disable one of them
			if(!inputKey.endsWith("axis"))
				for(String key : inputButtons.keySet())
					if(!key.equals(inputKey) && !key.endsWith("axis") && Asset.CONTROLS.getInteger(key) == keycode) {
						Asset.CONTROLS.putInteger(key, Asset.CONTROLS.getInteger(inputKey));
						showInput(inputButtons.get(key), Asset.CONTROLS.getInteger(key));
					}
			Asset.CONTROLS.putInteger(inputKey, keycode);
			Asset.CONTROLS.flush();
			showInput(inputButtons.get(inputKey), keycode);
			closeInputDialog();
			return true;
		}
		return false;
	}

	private void closeInputDialog() {
		inputKey = null;
		Asset.getStage().setKeyboardFocus(table);
		inputDialog.remove();
		Controllers.removeListener(adapter);
		TouchHandler.setBarsVisible(true);
		if(touchTable.isDescendantOf(inputDialog)) {
			table.addActorAt(0, touchTable);
			layoutControls();
		}
	}

	@Override
	public void dispose() {
		//the touch buttons are shared, so they would keep telling this page about touches
		for(Button button : TouchHandler.BUTTONS)
			button.removeListener(touchListener);
		TouchHandler.setBarsVisible(true);
		super.dispose();
	}
	
	@Override
	void goToPreviousScreen() {
		if(inputKey != null) {
			//only stops waiting for a new input
			showInput(inputButtons.get(inputKey), Asset.CONTROLS.getInteger(inputKey));
			closeInputDialog();
		} else goToScreen(new OptionsMenu());
	}
}

