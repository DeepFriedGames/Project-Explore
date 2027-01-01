package com.shdwfghtr.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.shdwfghtr.asset.ControllerService;
import com.shdwfghtr.asset.DataService;
import com.shdwfghtr.asset.InventoryService;
import com.shdwfghtr.asset.OptionsService;
import com.shdwfghtr.asset.UserInterfaceService;
import com.shdwfghtr.entity.Player;
import com.shdwfghtr.explore.GdxGame;
import com.shdwfghtr.asset.Text;

public class Splash implements Screen{
	private int numDots;
	private final BitmapFont font = new BitmapFont(Gdx.files.internal("skin/font-export.fnt"));
	private final SpriteBatch batch = new SpriteBatch();
	
	@Override
	public void render(float delta) {
		if(GdxGame.getAssetService().update()) {
			((GdxGame) Gdx.app.getApplicationListener()).finishLoading();
			startGame();
            numDots++;

			//Changes the screen to be the main menu
            ((GdxGame) Gdx.app.getApplicationListener()).setScreen(new TravelScreen());
		}

		String loading = Text.get("game.loading");
		UserInterfaceService.GLYPH.setText(font, loading);
		numDots = Math.round(GdxGame.getAssetService().getProgress() * 3);
		batch.setProjectionMatrix(GdxGame.getUiService().getStage().getCamera().combined);
		batch.begin();
		font.draw(batch, loading, 10, UserInterfaceService.GLYPH.height + 10);
		for(int i=0; i<numDots; i++)
			font.draw(batch, ".", (UserInterfaceService.GLYPH.width + 4) + i*10, UserInterfaceService.GLYPH.height + 10);
		batch.end();
	}

	/** Reads what was saved. */
	private void startGame() {
		DataService.checkVersion();
		Player.CURRENT = new Player();
		Player.load(Player.CURRENT);

		OptionsService.initialize();
		InventoryService.initialize();
		ControllerService.initialize();
	}

	@Override
	public void resize(int width, int height) {	
	}

	@Override
	public void show() {
		Gdx.input.setCatchKey(Input.Keys.MENU, true);
		Gdx.input.setCatchKey(Input.Keys.BACK, true);
	}

	@Override
	public void hide() {
		dispose();
	}

	@Override
	public void pause() { }

	@Override
	public void resume() { }

	@Override
	public void dispose() {	}

}
