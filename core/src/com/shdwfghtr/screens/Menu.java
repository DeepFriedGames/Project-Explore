package com.shdwfghtr.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.controllers.Controllers;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.ParticleEffectPool;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.shdwfghtr.explore.Asset;
import com.shdwfghtr.explore.GdxGame;

class Menu implements Screen {
	private final SpriteBatch BATCH = new SpriteBatch();
	private ParticleEffectPool.PooledEffect STARS;
	final Table table = new Table(Asset.getSkin());
	private Actor header;
	private float starScale;
	String headerText = "";
	boolean backButtonPressed = false;

	Menu(String headerText) {
		this.headerText = headerText;
	}

	@Override
	public void show() {
		Asset.getStage().addActor(table);
		Asset.getStage().setKeyboardFocus(table);
		table.setBounds(0, 0, Asset.getStage().getWidth(), Asset.getStage().getHeight());
		table.addListener(new InputListener() {
			@Override
			public boolean keyUp(InputEvent event, int keycode) {
				if(keycode == Input.Keys.BACK || keycode == Input.Keys.ESCAPE) {
					backButtonPressed = true;
					return true;
				}

				return false;
			}
		});

		//adds the header to the stage
		Asset.GLYPH.setText(Asset.getHeaderFont(), headerText);
		header = new Actor() {
			@Override
			public void draw(Batch batch, float parentAlpha) {
				Asset.getHeaderFont().draw(batch, headerText, getX(), getY());
			}
		};
		header.setHeight(Asset.GLYPH.height);
		table.addActor(header);

		STARS = Asset.getParticles().obtain("stars", false);
		starScale = 1;
	}

	@Override
	public void render(float delta) {
		Asset.getStage().act(delta);
		Asset.getParticles().update(delta);

		BATCH.setProjectionMatrix(Asset.getStage().getCamera().combined);
		BATCH.begin();
		Asset.getParticles().draw(BATCH);
		BATCH.end();

		Asset.getStage().draw();

		if(backButtonPressed) {
			backButtonPressed = false;
			goToPreviousScreen();
		}
	}

	void goToScreen(Screen screen) {
		try {
			((GdxGame) Gdx.app.getApplicationListener()).setScreen(screen);
			Asset.getParticles().remove(STARS);
		} catch(Exception e) {
			e.printStackTrace();
		}
	}

	/** Adds a button to the top right corner, for players who don't have or know about a back key. */
	void addBackButton() {
		TextButton buttonBack = new TextButton("Back", Asset.getSkin());
		buttonBack.addListener(new ChangeListener() {
			@Override
			public void changed(ChangeEvent event, Actor actor) {
				backButtonPressed = true;
			}
		});
		Table corner = new Table();
		corner.setFillParent(true);
		corner.top().right().add(buttonBack).size(96, 48).pad(5);
		table.addActor(corner);
	}

	void goToPreviousScreen() {
		System.out.println("goToPreviousScreen needs to be overridden");
	}

	@Override
	public void resize(int width, int height) {
		//this is also called right after show()
		float stageWidth = Asset.getStage().getWidth(), stageHeight = Asset.getStage().getHeight();
		table.setBounds(0, 0, stageWidth, stageHeight);
		header.setPosition(0, stageHeight);
		header.setWidth(stageWidth);

		//scale the stars to the right size
		float scale = Math.max(stageWidth / Asset.CAM_WIDTH, stageHeight / Asset.CAM_HEIGHT);
		STARS.setPosition(stageWidth / 2, stageHeight / 2);
		STARS.scaleEffect(scale / starScale);
		starScale = scale;
		Asset.getParticles().add(STARS);	//starts them, so it has to come after scaling
	}

	@Override
	public void pause() {
		// TODO Auto-generated method stub

	}

	@Override
	public void resume() {
		// TODO Auto-generated method stub

	}

	@Override
	public void hide() {
		dispose();

	}

	@Override
	public void dispose() {
		Controllers.clearListeners();
		table.clear();
		table.remove();
		Asset.getStage().getRoot().clearChildren();
		//the screen can change while this one is still drawing, so its batch is freed after the frame
		Gdx.app.postRunnable(new Runnable() {
			@Override
			public void run() {
				BATCH.dispose();
			}
		});
	}

	public class MenuButton extends TextButton {
		Drawable icon;

		MenuButton(String text, Skin skin) {
			super(text, skin);
		}

		@Override
		public void draw(Batch batch, float parentAlpha) {
			super.draw(batch, parentAlpha);
			if(icon != null)
				icon.draw(batch, getX() + (getWidth() - icon.getMinWidth())/2, getY() + (getHeight() - icon.getMinHeight())/2,
						icon.getMinWidth(), icon.getMinHeight());
		}

		@Override
		public void toggle() {
			Asset.getMusicHandler().playSound("select");
		}

	}
}
