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
import com.shdwfghtr.asset.UserInterfaceService;
import com.shdwfghtr.explore.GdxGame;
import com.shdwfghtr.asset.Text;

class Menu implements Screen {
	private final SpriteBatch BATCH = new SpriteBatch();
	private ParticleEffectPool.PooledEffect STARS;
	final Table table = new Table(GdxGame.getUiService().getSkin());
	private Actor header;
	private float starScale;
	String headerText = "";
	boolean backButtonPressed = false;

	Menu(String headerText) {
		this.headerText = headerText;
	}

	@Override
	public void show() {
		GdxGame.getUiService().getStage().addActor(table);
		GdxGame.getUiService().getStage().setKeyboardFocus(table);
		table.setBounds(0, 0, GdxGame.getUiService().getStage().getWidth(), GdxGame.getUiService().getStage().getHeight());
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
		UserInterfaceService.GLYPH.setText(GdxGame.getUiService().getHeaderFont(), headerText);
		header = new Actor() {
			@Override
			public void draw(Batch batch, float parentAlpha) {
				GdxGame.getUiService().getHeaderFont().draw(batch, headerText, getX(), getY());
			}
		};
		header.setHeight(UserInterfaceService.GLYPH.height);
		table.addActor(header);

		STARS = GdxGame.getParticleService().obtain("stars", false);
		starScale = 1;
	}

	@Override
	public void render(float delta) {
		GdxGame.getUiService().getStage().act(delta);
		GdxGame.getParticleService().update(delta);

		BATCH.setProjectionMatrix(GdxGame.getUiService().getStage().getCamera().combined);
		BATCH.begin();
		GdxGame.getParticleService().draw(BATCH);
		BATCH.end();

		GdxGame.getUiService().getStage().draw();

		if(backButtonPressed) {
			backButtonPressed = false;
			if(!GdxGame.isLeaving()) goToPreviousScreen();
		}
	}

	void goToScreen(Screen screen) {
		GdxGame.goToScreen(screen);
	}

	/** Adds a button to the top right corner, for players who don't have or know about a back key. */
	TextButton addBackButton() {
		TextButton buttonBack = new TextButton(Text.get("common.back"), GdxGame.getUiService().getSkin());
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
		return buttonBack;
	}

	void goToPreviousScreen() {
		System.out.println("goToPreviousScreen needs to be overridden");
	}

	@Override
	public void resize(int width, int height) {
		//this is also called right after show()
		float stageWidth = GdxGame.getUiService().getStage().getWidth(), stageHeight = GdxGame.getUiService().getStage().getHeight();
		table.setBounds(0, 0, stageWidth, stageHeight);
		header.setPosition(0, stageHeight);
		header.setWidth(stageWidth);

		//scale the stars to the right size
		float scale = Math.max(stageWidth / UserInterfaceService.CAM_WIDTH, stageHeight / UserInterfaceService.CAM_HEIGHT);
		STARS.setPosition(stageWidth / 2, stageHeight / 2);
		STARS.scaleEffect(scale / starScale);
		starScale = scale;
		GdxGame.getParticleService().add(STARS);	//starts them, so it has to come after scaling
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
		GdxGame.getParticleService().remove(STARS);
		table.clear();
		table.remove();
		GdxGame.getUiService().getStage().getRoot().clearChildren();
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
			GdxGame.getAudioService().playSound("select");
		}

	}
}
