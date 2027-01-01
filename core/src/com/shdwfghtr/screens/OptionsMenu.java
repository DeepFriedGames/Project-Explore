package com.shdwfghtr.screens;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.ui.CheckBox;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Slider;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.FocusListener;
import com.badlogic.gdx.utils.Array;
import com.shdwfghtr.asset.ConversionService;
import com.shdwfghtr.asset.DataService;
import com.shdwfghtr.asset.OptionsService;
import com.shdwfghtr.asset.UserInterfaceService;
import com.shdwfghtr.explore.GdxGame;
import com.shdwfghtr.ui.TapOutside;
import com.shdwfghtr.asset.Text;

public class OptionsMenu extends Menu {
    private static final int MAX_SEED_LENGTH = 12; //a minus sign and the 11 characters of the largest number
    private Selector selector;
    private TextField fieldSeed;
    private boolean doneTyping;

    OptionsMenu() {
        super(Text.get("options.title"));
    }

    @Override
	public void show() {
		super.show();
		final TextButton buttonBack = addBackButton();

        //creates a checkbox to turn particle effects on and off
        final CheckBox checkParticles = new CheckBox(" " + Text.get("options.particles"), GdxGame.getUiService().getSkin());
        checkParticles.setChecked(OptionsService.areParticlesEnabled());
        checkParticles.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                OptionsService.setParticlesEnabled(checkParticles.isChecked());
            }
        });

        //creates a checkbox to turn screen shake on and off
        final CheckBox checkShake = new CheckBox(" " + Text.get("options.screen_shake"), GdxGame.getUiService().getSkin());
        checkShake.setChecked(OptionsService.isShakeEnabled());
        checkShake.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                OptionsService.setShakeEnabled(checkShake.isChecked());
            }
        });

        //creates a checkbox to turn the hints at the start of a run on and off
        final CheckBox checkHints = new CheckBox(" " + Text.get("options.hints"), GdxGame.getUiService().getSkin());
        checkHints.setChecked(OptionsService.areHintsEnabled());
        checkHints.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                OptionsService.setHintsEnabled(checkHints.isChecked());
            }
        });

        //creates a checkbox to turn fullscreen on and off
        final CheckBox checkFullscreen = new CheckBox(" " + Text.get("options.fullscreen"), GdxGame.getUiService().getSkin());
        checkFullscreen.setChecked(OptionsService.isFullscreen());
        checkFullscreen.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if(checkFullscreen.isChecked())
                    Gdx.graphics.setFullscreenMode(Gdx.graphics.getDisplayMode());
                else
                    Gdx.graphics.setWindowedMode(UserInterfaceService.CAM_WIDTH * UserInterfaceService.windowScale,
                            UserInterfaceService.CAM_HEIGHT * UserInterfaceService.windowScale);

                OptionsService.toggleFullscreen();
            }
        });

        //creates sliders for the volume of the music and of the sound effects
        final Slider sliderMusic = new Slider(0, 1.0f, 0.01f, false, GdxGame.getUiService().getSkin());
        sliderMusic.setValue(GdxGame.getAudioService().getMaxVolume());
        sliderMusic.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                GdxGame.getAudioService().setMaxVolume(sliderMusic.getValue());
            }
        });
        final Slider sliderEffects = new Slider(0, 1.0f, 0.01f, false, GdxGame.getUiService().getSkin());
        sliderEffects.setValue(GdxGame.getAudioService().getSfxVolume());
        sliderEffects.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                GdxGame.getAudioService().setSfxVolume(sliderEffects.getValue());
                if(!sliderEffects.isDragging()) GdxGame.getAudioService().playSound("select");
            }
        });
        //a sound when the slider is let go, to hear how loud the effects are now
        sliderEffects.addListener(new InputListener() {
            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                return true;
            }

            @Override
            public void touchUp(InputEvent event, float x, float y, int pointer, int button) {
                GdxGame.getAudioService().playSound("select");
            }
        });

        //creates an input box to type a seed. It has letters, digits and maybe a minus sign in front
        fieldSeed = new TextField(ConversionService.toString(DataService.getSeed()), GdxGame.getUiService().getSkin());
        fieldSeed.setMessageText(Text.get("options.seed_empty"));
        fieldSeed.addListener(new FocusListener() {
            @Override
            public void keyboardFocusChanged(FocusEvent event, Actor actor, boolean focused) {
                if(!focused) doneTyping = true;
            }
        });
        fieldSeed.setTextFieldFilter(new TextField.TextFieldFilter() {
            @Override
            public boolean acceptChar(TextField textField, char c) {
                return c == '-' || ConversionService.isDigit(c);
            }
        });
        fieldSeed.setMaxLength(MAX_SEED_LENGTH);

        //creates buttons for going back to the travel screen, to the controls screen, and out of the game
        TextButton buttonControls, buttonExit;
        buttonControls = new TextButton(Text.get("options.controls"), GdxGame.getUiService().getSkin());
        buttonControls.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                goToScreen(new ControlsMenu());

            }
        });
        buttonExit = new TextButton(Text.get("options.exit"), GdxGame.getUiService().getSkin());
        buttonExit.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                Gdx.app.exit();

            }
        });
        table.add(Text.get("options.seed") + " ").right().pad(10);
        table.add(fieldSeed).pad(10).row();
        table.add(Text.get("options.music") + " ").right().pad(10);
        table.add(sliderMusic).pad(10).row();
        table.add(Text.get("options.effects") + " ").right().pad(10);
        table.add(sliderEffects).pad(10).row();
        if(Gdx.app.getType() == Application.ApplicationType.Desktop)
            table.add(checkFullscreen).pad(10).colspan(2).row();
        table.add(checkParticles).pad(10).colspan(2).row();
        table.add(checkShake).pad(10).colspan(2).row();
        table.add(checkHints).pad(10).colspan(2).row();
        table.add(buttonControls).fill().pad(10).colspan(2).left().row();
        table.add(buttonExit).fill().pad(10).padTop(40).colspan(2).left();

        //for a keyboard or gamepad. In the order they're chosen
        final Actor[] choices = {fieldSeed, sliderMusic, sliderEffects, checkFullscreen, checkParticles, checkShake,
                checkHints, buttonControls, buttonExit, buttonBack};
        selector = new Selector(new Selector.Screen() {
            @Override
            public void addChoices(Array<Actor> list) {
                for(Actor actor : choices)
                    if(actor.getStage() != null) list.add(actor); //fullscreen is only on the desktop
            }

            @Override
            public void goBack() {
                backButtonPressed = true;
            }
        });
    }

    @Override
    public void render(float delta) {
        super.render(delta);
        if(!doneTyping || GdxGame.isLeaving()) return;
        doneTyping = false;
        if(isSeedChanged()) confirmNewRun();
    }

    private boolean isSeedEmpty() {
        return fieldSeed.getText().replace("-", "").isEmpty();
    }

    private boolean isSeedChanged() {
        return isSeedEmpty() || ConversionService.toLong(fieldSeed.getText()) != DataService.getSeed();
    }

    /** Another seed is another run. That erases this one, so the game asks first. */
    private void confirmNewRun() {
        GdxGame.getUiService().getStage().setKeyboardFocus(table);
        doneTyping = false;
        Dialog dialog = new Dialog(Text.get("new_run.title"), GdxGame.getUiService().getSkin()) {
            @Override
            protected void result(Object object) {
                if(!object.equals(0)) {
                    fieldSeed.setText(ConversionService.toString(DataService.getSeed()));
                    return;
                }
                boolean random = isSeedEmpty();
                long seed = ConversionService.toLong(fieldSeed.getText());
                RunEndScreen.eraseRun();
                if(!random) DataService.setSeed(seed);
                goToScreen(new TravelScreen());
            }
        };
        dialog.text(Text.get("new_run.message"));
        dialog.getContentTable().pad(16);
        TextButton erase = new TextButton(Text.get("new_run.confirm"), GdxGame.getUiService().getSkin()),
                cancel = new TextButton(Text.get("common.cancel"), GdxGame.getUiService().getSkin());
        dialog.button(erase, 0).button(cancel, 1); //the last one is also what Escape and a gamepad's B press
        dialog.getButtonTable().getCell(erase).size(150, 44).pad(8);
        dialog.getButtonTable().getCell(cancel).size(150, 44).pad(8);
        dialog.show(GdxGame.getUiService().getStage());
        TapOutside.closes(dialog);
        selector.chooseInDialog(cancel);
    }

    @Override
    public void dispose() {
        selector.close();
        super.dispose();
    }
	
	@Override
	void goToPreviousScreen() {
		if(isSeedChanged()) confirmNewRun();
		else goToScreen(new TravelScreen());
	}
	
}
