package com.shdwfghtr.screens;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.controllers.Controller;
import com.badlogic.gdx.controllers.ControllerAdapter;
import com.badlogic.gdx.controllers.Controllers;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.ui.CheckBox;
import com.badlogic.gdx.scenes.scene2d.ui.Slider;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.shdwfghtr.asset.ControllerService;
import com.shdwfghtr.asset.ConversionService;
import com.shdwfghtr.asset.DataService;
import com.shdwfghtr.asset.InventoryService;
import com.shdwfghtr.asset.OptionsService;
import com.shdwfghtr.asset.UserInterfaceService;
import com.shdwfghtr.explore.GdxGame;

public class OptionsMenu extends Menu {
    private static final int MAX_SEED_LENGTH = 12; //a minus sign and the 11 characters of the largest number

    OptionsMenu() {
        super("Options");
    }

    @Override
	public void show() {
		super.show();
		addBackButton();
        //the star map's buttons can be used with a gamepad, so this needs a way back for one
        Controllers.addListener(new ControllerAdapter() {
            @Override
            public boolean buttonDown(Controller controller, int button) {
                boolean own = ControllerService.isGamepad();
                if(button != (own ? ControllerService.getInput("back") : controller.getMapping().buttonBack)
                        && button != (own ? ControllerService.getInput("shoot") : controller.getMapping().buttonB))
                    return false;
                backButtonPressed = true;
                return true;
            }
        }); //dispose clears it

        //creates a checkbox to turn particle effects on and off
        final CheckBox checkParticles = new CheckBox(" Particles", GdxGame.getUiService().getSkin());
        checkParticles.setChecked(OptionsService.areParticlesEnabled());
        checkParticles.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                OptionsService.setParticlesEnabled(checkParticles.isChecked());
            }
        });

        //creates a checkbox to turn screen shake on and off
        final CheckBox checkShake = new CheckBox(" Screen shake", GdxGame.getUiService().getSkin());
        checkShake.setChecked(OptionsService.isShakeEnabled());
        checkShake.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                OptionsService.setShakeEnabled(checkShake.isChecked());
            }
        });

        //creates a checkbox to turn the hints at the start of a run on and off
        final CheckBox checkHints = new CheckBox(" Hints", GdxGame.getUiService().getSkin());
        checkHints.setChecked(OptionsService.areHintsEnabled());
        checkHints.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                OptionsService.setHintsEnabled(checkHints.isChecked());
            }
        });

        //creates a checkbox to turn fullscreen on and off
        final CheckBox checkFullscreen = new CheckBox(" Fullscreen", GdxGame.getUiService().getSkin());
        checkFullscreen.setChecked(OptionsService.isFullscreen());
        checkFullscreen.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if(checkFullscreen.isChecked())
                    Gdx.graphics.setFullscreenMode(Gdx.graphics.getDisplayMode());
                else
                    Gdx.graphics.setWindowedMode(UserInterfaceService.CAM_WIDTH * 3, UserInterfaceService.CAM_HEIGHT * 3);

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
        final long oldSeed = DataService.getSeed();
        final TextField fieldSeed = new TextField(
                DataService.hasSeed() ? ConversionService.toString(oldSeed) : "",
                GdxGame.getUiService().getSkin());
        fieldSeed.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                String text = fieldSeed.getText();
                //clearing the box goes back to the seed it started with
                boolean empty = text.replace("-", "").isEmpty();
                DataService.setSeed(empty ? oldSeed : ConversionService.toLong(text));
            }
        });
        fieldSeed.setTextFieldFilter(new TextField.TextFieldFilter() {
            @Override
            public boolean acceptChar(TextField textField, char c) {
                return c == '-' || ConversionService.isDigit(c);
            }
        });
        fieldSeed.setMaxLength(MAX_SEED_LENGTH);

        //creates buttons for going back to the travel screen, to the controls screen, and to reset the player
        TextButton buttonControls, buttonReset, buttonExit;
        buttonControls = new TextButton("Controls", GdxGame.getUiService().getSkin());
        buttonControls.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                goToScreen(new ControlsMenu());

            }
        });
        buttonReset = new TextButton("New Player", GdxGame.getUiService().getSkin());
        buttonReset.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                DataService.reset();
                InventoryService.reset();
                backButtonPressed = true;

            }
        });
        buttonExit = new TextButton("Exit Game", GdxGame.getUiService().getSkin());
        buttonExit.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                Gdx.app.exit();

            }
        });
        table.add("Seed: ").right().pad(10);
        table.add(fieldSeed).pad(10).row();
        table.add("Music: ").right().pad(10);
        table.add(sliderMusic).pad(10).row();
        table.add("Effects: ").right().pad(10);
        table.add(sliderEffects).pad(10).row();
        if(Gdx.app.getType() == Application.ApplicationType.Desktop)
            table.add(checkFullscreen).pad(10).colspan(2).row();
        table.add(checkParticles).pad(10).colspan(2).row();
        table.add(checkShake).pad(10).colspan(2).row();
        table.add(checkHints).pad(10).colspan(2).row();
        table.add(buttonControls).fill().pad(10).colspan(2).left().row();
        table.add(buttonReset).fill().pad(10).colspan(2).left().row();
        table.add(buttonExit).fill().pad(10).padTop(40).colspan(2).left();
    }
	
	@Override
	void goToPreviousScreen() {
		goToScreen(new TravelScreen());
	}
	
}
