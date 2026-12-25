package com.shdwfghtr.screens;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.CheckBox;
import com.badlogic.gdx.scenes.scene2d.ui.Slider;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.shdwfghtr.asset.ConversionService;
import com.shdwfghtr.explore.Asset;

public class OptionsMenu extends Menu {
    private static final int MAX_SEED_LENGTH = 12; //a minus sign and the 11 characters of the largest number

    OptionsMenu() {
        super("Options");
    }

    @Override
	public void show() {
		super.show();
		addBackButton();

        //creates a checkbox to turn particle effects on and off
        final CheckBox checkParticles = new CheckBox(" Particles", Asset.getSkin());
        checkParticles.setChecked(Asset.CONTROLS.getBoolean("particles"));
        checkParticles.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                Asset.CONTROLS.putBoolean("particles", checkParticles.isChecked());
                Asset.CONTROLS.flush();
            }
        });

        //creates a checkbox to turn screen shake on and off
        final CheckBox checkShake = new CheckBox(" Screen shake", Asset.getSkin());
        checkShake.setChecked(Asset.CONTROLS.getBoolean("shake", true));
        checkShake.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                Asset.CONTROLS.putBoolean("shake", checkShake.isChecked());
                Asset.CONTROLS.flush();
            }
        });

        //creates a checkbox to turn fullscreen on and off
        final CheckBox checkFullscreen = new CheckBox(" Fullscreen", Asset.getSkin());
        checkFullscreen.setChecked(Asset.CONTROLS.getBoolean("fullscreen", false));
        checkFullscreen.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if(checkFullscreen.isChecked())
                    Gdx.graphics.setFullscreenMode(Gdx.graphics.getDisplayMode());
                else
                    Gdx.graphics.setWindowedMode(Asset.CAM_WIDTH * 3, Asset.CAM_HEIGHT * 3);

                Asset.CONTROLS.putBoolean("fullscreen", !Asset.CONTROLS.getBoolean("fullscreen"));
                Asset.CONTROLS.flush();
            }
        });

        //creates a slider for volume control
        Slider sliderVolume = new Slider(0, 1.0f, 0.01f, false, Asset.getSkin()) {
            @Override
            public void act(float delta) {
                if(isDragging())
                    Asset.getMusicHandler().setMaxVolume(getValue());
                super.act(delta);
            }
        };
        sliderVolume.setValue(Asset.getMusicHandler().getMaxVolume());
        
        //creates an input box to type a seed. It has letters, digits and maybe a minus sign in front
        final long oldSeed = Asset.DATA.getLong("seed");
        final TextField fieldSeed = new TextField(
                Asset.DATA.contains("seed") ? ConversionService.toString(oldSeed) : "",
                Asset.getSkin());
        fieldSeed.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                String text = fieldSeed.getText();
                //clearing the box goes back to the seed it started with
                boolean empty = text.replace("-", "").isEmpty();
                Asset.DATA.putLong("seed", empty ? oldSeed : ConversionService.toLong(text));
                Asset.DATA.flush();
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
        buttonControls = new TextButton("Controls", Asset.getSkin());
        buttonControls.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                goToScreen(new ControlsMenu());

            }
        });
        buttonReset = new TextButton("New Player", Asset.getSkin());
        buttonReset.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                Asset.resetData();
                backButtonPressed = true;

            }
        });
        buttonExit = new TextButton("Exit Game", Asset.getSkin());
        buttonExit.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                Gdx.app.exit();

            }
        });
        table.add("Seed: ").right().pad(10);
        table.add(fieldSeed).pad(10).row();
        table.add("Volume: ").right().pad(10);
        table.add(sliderVolume).pad(10).row();
        if(Gdx.app.getType() == Application.ApplicationType.Desktop)
            table.add(checkFullscreen).pad(10).colspan(2).row();
        table.add(checkParticles).pad(10).colspan(2).row();
        table.add(checkShake).pad(10).colspan(2).row();
        table.add(buttonControls).fill().pad(10).colspan(2).left().row();
        table.add(buttonReset).fill().pad(10).colspan(2).left().row();
        table.add(buttonExit).fill().pad(10).padTop(40).colspan(2).left();
    }
	
	@Override
	void goToPreviousScreen() {
		goToScreen(new TravelScreen());
	}
	
}
