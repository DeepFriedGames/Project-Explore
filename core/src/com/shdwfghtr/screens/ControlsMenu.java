package com.shdwfghtr.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Input.Peripheral;
import com.badlogic.gdx.controllers.Controller;
import com.badlogic.gdx.controllers.ControllerAdapter;
import com.badlogic.gdx.controllers.ControllerMapping;
import com.badlogic.gdx.controllers.Controllers;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Button;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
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
import com.shdwfghtr.ui.TapOutside;
import com.shdwfghtr.input.GamepadButtons;
import com.shdwfghtr.input.GamepadHandler;
import com.shdwfghtr.input.TouchHandler;

import java.util.HashMap;
import com.shdwfghtr.asset.Text;

public class ControlsMenu extends Menu {
	private final Table touchTable = new Table(GdxGame.getUiService().getSkin());
	private final HashMap<String, TextButton> inputButtons = new HashMap<String, TextButton>();
	private final Array<Button> touchButtons = new Array<Button>(TouchHandler.BUTTONS);
	private final Array<Slider> touchSliders = new Array<Slider>(5);
	private final Touchpad touchPad = new Touchpad(0, GdxGame.getUiService().getSkin());
	private final Dialog inputDialog = new Dialog(Text.get("controls.change_title"), GdxGame.getUiService().getSkin());
	private String inputKey = null;
	private CheckBox checkBox, swapBox;
	private ControllerAdapter adapter;
	private Selector selector;
	private boolean listening; //whether a gamepad's next press is the new setting
	private Table selectionTable, inputTable; //the two columns of settings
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
		super(Text.get("controls.title"));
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
			for(Slider slider : sliders) {
				slider.setVisible(ControllerService.isTouch());
				((Label) slider.getUserObject()).setVisible(ControllerService.isTouch());
			}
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
		final TextButton buttonBack = addBackButton();
		int pad = 5;
		//creates a table with a list of possible inputs to choose from, button names, and current values
		//values can be customized by clicking buttons.

		//first the table
		table.setName("Controls Table");
		if(ControllerService.isTouch()) TouchHandler.repairButtons();
		adapter = new ControllerAdapter() {
			@Override
			public boolean buttonDown(Controller controller, int button) {
				if(!listening) return false;
				//waiting for a key or a touch, the pad can still get out. It may be the only thing in the player's hands
				if(!ControllerService.isGamepad()) {
					if(GamepadButtons.getMenuAction(controller.getMapping(), button) != GamepadButtons.MenuAction.CANCEL) return false;
					return backButtonPressed = true;
				}
				//the pad's own Back button is its way out, as Escape is on a keyboard
				if(button == controller.getMapping().buttonBack && !inputKey.equals("back"))
					return backButtonPressed = true;
				return !inputKey.endsWith("axis") && replaceInput(button);
			}

			@Override
			public boolean axisMoved (Controller controller, int axisCode, float value) {
				//a stick never rests at exactly 0, and it can't be one of the buttons
				return listening && ControllerService.isGamepad() && inputKey.endsWith("axis") && Math.abs(value) > 0.5f && replaceInput(axisCode);
			}
		};

		//a Table for the input selections
		selectionTable = new Table(GdxGame.getUiService().getSkin());

		//first a list of possible input devices to choose from
		Label selectLabel = new Label(Text.get("controls.choose_device"), GdxGame.getUiService().getSkin());
		final SelectBox<String> selectBox = new SelectBox<String>(GdxGame.getUiService().getSkin());
		Array<String> items = new Array<String>();
		//for each item, its kind of device, and which gamepad
		final Array<String> kinds = new Array<String>();
		final Array<Controller> pads = new Array<Controller>();
		final String keyboard = " " + Text.get("controls.keyboard"), touch = " " + Text.get("controls.touch");
		if(Gdx.input.isPeripheralAvailable(Peripheral.HardwareKeyboard)) {
			items.add(keyboard);
			kinds.add("keyboard");
			pads.add(null);
		}
		if(Gdx.input.isPeripheralAvailable(Peripheral.MultitouchScreen)) {
			items.add(touch);
			kinds.add("touch");
			pads.add(null);
		}
		Controller[] controllers = Controllers.getControllers().toArray(Controller.class);
		for(Controller controller : controllers) {
			String name = controller.getName();
			if(name != null) {
				if(name.length() > 13) name = " " + name.substring(0, 13);
				items.add(name);
				kinds.add("gamepad");
				pads.add(controller);
			}
		}
		selectBox.setItems(items);
		if(ControllerService.isKeyboard()) selectBox.setSelected(keyboard);
		if(ControllerService.isTouch()) selectBox.setSelected(touch);
		if(ControllerService.isGamepad()) selectBox.setSelected(items.peek());
		selectBox.addListener(new ChangeListener() {
			@Override
			public void changed(ChangeEvent event, Actor actor) {
				String kind = kinds.get(selectBox.getSelectedIndex());
				if(!kind.equals("gamepad"))
					ControllerService.setController(kind);
				else {
					Controller pad = pads.get(selectBox.getSelectedIndex());
					if(Controllers.getControllers().contains(pad, true)) { //it may have been unplugged
						GamepadHandler.GAMEPAD = pad;
						ControllerService.setController(kind);
					}
				}

				checkBox.setChecked(ControllerService.isUsingAxis());
				layoutControls();
				showInputs();
			}
		});
		selectBox.setName("Select Box");

		//a checkbox allowing users to use a controller's axis
		checkBox = new CheckBox(" " + Text.get("controls.xy_axis"), GdxGame.getUiService().getSkin());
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
		swapBox = new CheckBox(" " + Text.get("controls.swap_bars"), GdxGame.getUiService().getSkin());
		swapBox.setChecked(ControllerService.areBarsSwapped());
		swapBox.addListener(new ChangeListener() {
			@Override
			public void changed(ChangeEvent event, Actor actor) {
				ControllerService.setBarsSwapped(swapBox.isChecked());
				layoutControls();
			}
		});
		swapBox.setName("Swap Box");

		//puts back the usual buttons of the device that's chosen
		TextButton buttonReset = new TextButton(Text.get("controls.reset_buttons"), GdxGame.getUiService().getSkin());
		buttonReset.addListener(new ChangeListener() {
			@Override
			public void changed(ChangeEvent event, Actor actor) {
				ControllerService.restoreDefaults();
				if(ControllerService.isTouch()) TouchHandler.repairButtons();
				showInputs();
			}
		});
		buttonReset.setName("Reset Button");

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
		selectionTable.add(buttonReset).colspan(2).pad(pad).row();

		Slider[] sliders = touchSliders.toArray(Slider.class);
		String[] sliderLabels = {Text.get("controls.sensitivity"), Text.get("controls.size"),
				Text.get("controls.padding"), Text.get("controls.border"), Text.get("controls.position")};
		for(int i = 0; i < sliders.length; i++) {
			sliders[i].setUserObject(selectionTable.add(sliderLabels[i] + " ").getActor());
			selectionTable.add(sliders[i]).pad(pad).row();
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
		inputTable = new Table(GdxGame.getUiService().getSkin());

		for(final String key : ControllerService.INPUT_LIST) {
			//along with all of the buttons used to change the input values
			Label buttonLabel = new Label(getLabel(key).concat(": "), GdxGame.getUiService().getSkin());
			buttonLabel.setName(key + " label");
			final TextButton button = new TextButton("", GdxGame.getUiService().getSkin());
			showInput(button, key);
			button.addListener(new ClickListener() {
				@Override
				public void clicked(InputEvent event, float x, float y) {
					if(inputKey == null) {
						button.clearChildren();
						button.add("--");
						inputKey = key;
						selector.paused = true; //every key and button is for the new setting now
						//not before the next frame, or the press that chose this row would become the setting
						Gdx.app.postRunnable(new Runnable() {
							@Override
							public void run() {
								listening = inputKey != null;
							}
						});

						inputDialog.clear();
						inputDialog.getContentTable().clearChildren();
						inputDialog.add(inputDialog.getContentTable()).row();
						boolean onlyFree = ControllerService.isKeyboard() && ControllerService.getInput(key) == Input.Keys.ESCAPE;
						inputDialog.text(Text.get(onlyFree ? "controls.change_question_unused" : "controls.change_question",
								getLabel(key)));
						table.addActor(inputDialog);
						Controllers.addListener(adapter); //for every device, so that a pad can always cancel

						if(ControllerService.isKeyboard()) {
							inputDialog.addListener(new InputListener() {
								@Override
								public boolean keyDown(InputEvent event, int keycode) {
									//Escape is the way out: the menu sees it come up, and stops waiting
									if(keycode == Input.Keys.ESCAPE || keycode == Input.Keys.BACK) return false;
									event.stop();
									//swapping would hand Escape to another action, so only a free key will do
									if(ControllerService.getInput(inputKey) == Input.Keys.ESCAPE)
										for(String other : inputButtons.keySet())
											if(!other.equals(inputKey) && !other.endsWith("axis")
													&& ControllerService.getInput(other) == keycode) return true;
									return replaceInput(keycode);
								}
							});
							GdxGame.getUiService().getStage().setKeyboardFocus(inputDialog);
						} else if(ControllerService.isTouch()) {
							inputDialog.add(touchTable).expandX();
							TouchHandler.setBarsVisible(false);
						}

						//the window blocks everything outside of it, so it needs its own way out
						TextButton buttonCancel = new TextButton(Text.get("common.cancel"), GdxGame.getUiService().getSkin());
						buttonCancel.addListener(new ChangeListener() {
							@Override
							public void changed(ChangeEvent event, Actor actor) {
								backButtonPressed = true;
							}
						});
						inputDialog.row();
						inputDialog.add(buttonCancel).size(96, 40).pad(5);
						TapOutside.closes(inputDialog, buttonCancel);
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

		//for a keyboard or gamepad. In the order they're chosen
		final Array<Actor> choices = new Array<Actor>();
		choices.addAll(selectBox, checkBox, swapBox, buttonReset);
		choices.addAll(touchSliders);
		for(String key : ControllerService.INPUT_LIST)
			choices.add(inputButtons.get(key));
		choices.add(buttonBack);
		selector = new Selector(new Selector.Screen() {
			@Override
			public void addChoices(Array<Actor> list) {
				if(inputKey != null) return;
				for(Actor actor : choices)
					if(actor.isVisible()) list.add(actor); //each device has some of them hidden
			}

			@Override
			public void goBack() {
				backButtonPressed = true;
			}
		});
	}

	@Override
	public void resize(int width, int height) {
		super.resize(width, height);
		fitRows();
		layoutControls();
		if(inputDialog.hasParent()) placeInputDialog();
	}

	/** On a short screen the rows move closer together and start below the Back button. */
	private void fitRows() {
		boolean isShort = GdxGame.getUiService().getStage().getHeight() < UserInterfaceService.UI_HEIGHT;
		for(Table column : new Table[]{selectionTable, inputTable}) {
			for(Cell<?> cell : column.getCells())
				cell.pad(isShort ? 2 : 5);
			column.invalidate();
		}
		if(isShort) table.top().padTop(56);
		else table.center().padTop(0);
		table.invalidate();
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

	/** What an action is called here. */
	private static String getLabel(String key) {
		return Text.get("action." + key);
	}

	/** Shows the button of every action, since a change can move more than one. */
	private void showInputs() {
		for(String key : inputButtons.keySet())
			showInput(inputButtons.get(key), key);
	}

	/** Shows which input an action uses: the same symbol as on the touch button, or the name of a key or gamepad button. */
	private void showInput(TextButton button, String key) {
		int code = ControllerService.getInput(key);
		String controller = ControllerService.getController();
		Actor symbol = controller.equals("touch") ? TouchHandler.createSymbol(code) : null;
		button.clearChildren();
		if(symbol != null)
			button.add(symbol);
		else {
			String name = null;
			if(controller.equals("keyboard")) name = Input.Keys.toString(code);
			else if(controller.equals("gamepad") && GamepadHandler.GAMEPAD != null) {
				ControllerMapping mapping = GamepadHandler.GAMEPAD.getMapping();
				name = key.endsWith("axis") ? GamepadButtons.getAxisName(mapping, code) : GamepadButtons.getName(mapping, code);
			}
			button.add(name != null ? name : String.valueOf(code));
		}
	}

	private boolean replaceInput(int keycode) {
		if(inputKey != null) {
			ControllerService.swapInput(inputKey, keycode);
			showInputs();
			closeInputDialog();
			return true;
		}
		return false;
	}

	private void closeInputDialog() {
		inputKey = null;
		listening = false;
		selector.paused = false;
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
		selector.close();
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
			showInput(inputButtons.get(inputKey), inputKey);
			closeInputDialog();
		} else goToScreen(new OptionsMenu());
	}
}

