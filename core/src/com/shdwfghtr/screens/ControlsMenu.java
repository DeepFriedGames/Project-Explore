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
import com.shdwfghtr.asset.ControllerService;
import com.shdwfghtr.asset.UserInterfaceService;
import com.shdwfghtr.explore.GdxGame;
import com.shdwfghtr.input.GamepadHandler;
import com.shdwfghtr.input.TouchHandler;

import java.util.HashMap;

public class ControlsMenu extends Menu {
	private final Table touchTable = new Table(GdxGame.getUiService().getSkin());
	private final HashMap<String, TextButton> inputButtons = new HashMap<String, TextButton>();
	private final Array<Button> touchButtons = new Array<Button>(TouchHandler.BUTTONS);
	private final Array<Slider> touchSliders = new Array<Slider>(5);
	private final Touchpad touchPad = new Touchpad(0, GdxGame.getUiService().getSkin());
	private final Dialog inputDialog = new Dialog("Reset Input", GdxGame.getUiService().getSkin());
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
			inputButtons.get("up").setDisabled(ControllerService.isUsingAxis());
			inputButtons.get("down").setDisabled(ControllerService.isUsingAxis());
			inputButtons.get("left").setDisabled(ControllerService.isUsingAxis());
			inputButtons.get("right").setDisabled(ControllerService.isUsingAxis());
			inputButtons.get("x-axis").setDisabled(!ControllerService.isUsingAxis()
					|| ControllerService.isTouch());
			inputButtons.get("y-axis").setDisabled(!ControllerService.isUsingAxis()
					|| ControllerService.isTouch());

			//the pause and back buttons on the screen can't be changed, because their symbols say what they do
			inputButtons.get("start").setDisabled(ControllerService.isTouch());
			inputButtons.get("back").setDisabled(ControllerService.isTouch());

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
				slider.setVisible(ControllerService.isTouch());
		}
		if(checkBox != null)
			if(ControllerService.isGamepad()
					|| ControllerService.isTouch()) {
				checkBox.setVisible(true);
				checkBox.setDisabled(false);
				checkBox.setTouchable(Touchable.enabled);
			} else {
				checkBox.setVisible(false);
				checkBox.setChecked(false);
				checkBox.setDisabled(true);
				checkBox.setTouchable(Touchable.disabled);
			}
		if(swapBox != null) swapBox.setVisible(ControllerService.isTouch());
		if(touchTable.hasParent())
			touchTable.setVisible(ControllerService.isTouch());

		super.render(delta);
	}

	@Override
	public void show() {
		super.show();
		addBackButton();
		int pad = 5;
		//a gamepad can get here from the options, so it needs a way back
		Controllers.addListener(new ControllerAdapter() {
			@Override
			public boolean buttonDown(Controller controller, int button) {
				if(inputKey != null) return false; //it's the new button for an action
				boolean own = ControllerService.isGamepad();
				if(button != (own ? ControllerService.getInput("back") : controller.getMapping().buttonBack)
						&& button != (own ? ControllerService.getInput("shoot") : controller.getMapping().buttonB))
					return false;
				backButtonPressed = true;
				return true;
			}
		}); //dispose clears it

		//creates a table with a list of possible inputs to choose from, button names, and current values
		//values can be customized by clicking buttons.

		//first the table
		table.setName("Controls Table");
		if(ControllerService.isTouch()) TouchHandler.repairButtons();
		adapter = new ControllerAdapter() {
			@Override
			public boolean buttonDown(Controller controller, int button) {
				return replaceInput(button);
			}

			@Override
			public boolean axisMoved (Controller controller, int axisCode, float value) {
				return ControllerService.isUsingAxis() && replaceInput(axisCode);
			}
		};

		//a Table for the input selections
		Table selectionTable = new Table(GdxGame.getUiService().getSkin());

		//first a list of possible input devices to choose from
		Label selectLabel = new Label("Choose Input Device:", GdxGame.getUiService().getSkin());
		final SelectBox<String> selectBox = new SelectBox<String>(GdxGame.getUiService().getSkin());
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
		if(ControllerService.isKeyboard()) selectBox.setSelected(" Keyboard");
		if(ControllerService.isTouch()) selectBox.setSelected(" Touch Screen");
		if(ControllerService.isGamepad()) selectBox.setSelected(items.peek());
		selectBox.addListener(new ChangeListener() {
			@Override
			public void changed(ChangeEvent event, Actor actor) {
				if(selectBox.getSelected().contains("Keyboard"))
					ControllerService.setController("keyboard");
				else if(selectBox.getSelected().contains("Touch Screen"))
					ControllerService.setController("touch");
				else {
					Controller[] controllers = Controllers.getControllers().toArray(Controller.class);
					for(Controller controller : controllers)
						if(controller.getName().contains(selectBox.getSelected().substring(1, selectBox.getSelected().length() -  1))) {
							GamepadHandler.GAMEPAD = controller;
							ControllerService.setController("gamepad");
						}
				}

				checkBox.setChecked(ControllerService.isUsingAxis());
				layoutControls();
				for(String key : inputButtons.keySet())
					showInput(inputButtons.get(key), ControllerService.getInput(key));
			}
		});
		selectBox.setName("Select Box");

		//a checkbox allowing users to use a controller's axis
		checkBox = new CheckBox(" XY Axis", GdxGame.getUiService().getSkin());
		checkBox.setChecked(ControllerService.isUsingAxis());
		checkBox.addListener(new ChangeListener() {
			@Override
			public void changed(ChangeEvent event, Actor actor) {
				ControllerService.setUsingAxis(checkBox.isChecked());
				layoutControls();
			}
		});
		checkBox.setName("Check Box");

		//trades the places of the pause and back buttons on the screen
		swapBox = new CheckBox(" Swap pause and back", GdxGame.getUiService().getSkin());
		swapBox.setChecked(ControllerService.areBarsSwapped());
		swapBox.addListener(new ChangeListener() {
			@Override
			public void changed(ChangeEvent event, Actor actor) {
				ControllerService.setBarsSwapped(swapBox.isChecked());
				layoutControls();
			}
		});
		swapBox.setName("Swap Box");

		//creates touchscreen options, such as use XYaxis, button padding, button size, button position
		float size = ControllerService.getTouchSize(),
				padding = ControllerService.getTouchPadding(),
				border = ControllerService.getTouchBorder(),
				position = ControllerService.getTouchPosition();

		//a more sensitive stick needs less of a push
		final Slider sensitivitySlider = new Slider(0.1f, 0.9f, 0.1f, false, GdxGame.getUiService().getSkin());
		sensitivitySlider.setValue(1 - TouchHandler.getStickThreshold());
		sensitivitySlider.addListener(new ChangeListener() {
			@Override
			public void changed(ChangeEvent event, Actor actor) {
				ControllerService.setTouchSensitivity(1 - sensitivitySlider.getValue());
			}
		});
		sensitivitySlider.setName("Sensitivity Slider");

		final Slider paddingSlider = new Slider(0, 32, 1, false, GdxGame.getUiService().getSkin());
		paddingSlider.addListener(new ChangeListener() {
			@Override
			public void changed(ChangeEvent event, Actor actor) {
				ControllerService.setTouchPadding(paddingSlider.getValue());
				layoutControls();
			}
		});
		paddingSlider.setValue(padding);
		paddingSlider.setName("Padding Slider");

		final Slider sizeSlider = new Slider(TouchHandler.MIN_SIZE, TouchHandler.MAX_SIZE, 2, false, GdxGame.getUiService().getSkin());
		sizeSlider.addListener(new ChangeListener() {
			@Override
			public void changed(ChangeEvent event, Actor actor) {
				ControllerService.setTouchSize(sizeSlider.getValue());
				layoutControls();
			}
		});
		sizeSlider.setValue(size);
		sizeSlider.setName("Size Slider");

		final Slider borderSlider = new Slider(0, UserInterfaceService.UI_WIDTH / 3,
				1, false, GdxGame.getUiService().getSkin());
		borderSlider.addListener(new ChangeListener() {
			@Override
			public void changed(ChangeEvent event, Actor actor) {
				ControllerService.setTouchBorder(borderSlider.getValue());
				layoutControls();
			}
		});
		borderSlider.setValue(border);
		borderSlider.setName("Border Slider");

		final Slider positionSlider = new Slider(0, UserInterfaceService.UI_HEIGHT - 150,
				2, true, GdxGame.getUiService().getSkin());
		positionSlider.addListener(new ChangeListener() {
			@Override
			public void changed(ChangeEvent event, Actor actor) {
				ControllerService.setTouchPosition(positionSlider.getValue());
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
		final Table inputTable = new Table(GdxGame.getUiService().getSkin());

		for(final String key : ControllerService.INPUT_LIST) {
			//along with all of the buttons used to change the input values
			Label buttonLabel = new Label(key.toUpperCase().concat(": "), GdxGame.getUiService().getSkin());
			buttonLabel.setName(key + " label");
			final TextButton button = new TextButton("", GdxGame.getUiService().getSkin());
			showInput(button, ControllerService.getInput(key));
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

						if(ControllerService.isKeyboard()) {
							inputDialog.addListener(new InputListener() {
								@Override
								public boolean keyUp(InputEvent event, int keycode) {
									event.stop();  //or the menu would also take Escape as going back
									return replaceInput(keycode);
								}
							});
							GdxGame.getUiService().getStage().setKeyboardFocus(inputDialog);
						} else if(ControllerService.isGamepad())
							Controllers.addListener(adapter);
						else if(ControllerService.isTouch()) {
							inputDialog.add(touchTable).expandX();
							TouchHandler.setBarsVisible(false);
						}

						//the window blocks everything outside of it, so it needs its own way out
						TextButton buttonCancel = new TextButton("Cancel", GdxGame.getUiService().getSkin());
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
		GdxGame.getUiService().getStage().addActor(table);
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
		float width = GdxGame.getUiService().getStage().getWidth(), height = GdxGame.getUiService().getStage().getHeight();
		if(touchTable.isDescendantOf(inputDialog))
			inputDialog.setSize(width, Math.min(height, touchTable.getHeight() * 2));
		else
			inputDialog.setSize(width / 3, height / 3);
		inputDialog.setPosition((width - inputDialog.getWidth()) / 2, (height - inputDialog.getHeight()) / 2);
	}

	/** Shows which input a setting uses: the same symbol as on the touch button, the name of a key, or a gamepad's number. */
	private void showInput(TextButton button, int code) {
		String controller = ControllerService.getController();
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
					if(!key.equals(inputKey) && !key.endsWith("axis") && ControllerService.getInput(key) == keycode) {
						ControllerService.setInput(key, ControllerService.getInput(inputKey));
						showInput(inputButtons.get(key), ControllerService.getInput(key));
					}
			ControllerService.setInput(inputKey, keycode);
			ControllerService.save();
			showInput(inputButtons.get(inputKey), keycode);
			closeInputDialog();
			return true;
		}
		return false;
	}

	private void closeInputDialog() {
		inputKey = null;
		GdxGame.getUiService().getStage().setKeyboardFocus(table);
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
			showInput(inputButtons.get(inputKey), ControllerService.getInput(inputKey));
			closeInputDialog();
		} else goToScreen(new OptionsMenu());
	}
}

