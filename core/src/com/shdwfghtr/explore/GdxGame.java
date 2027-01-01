package com.shdwfghtr.explore;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.profiling.GLProfiler;
import com.shdwfghtr.asset.AssetManagerService;
import com.shdwfghtr.asset.AudioService;
import com.shdwfghtr.asset.OptionsService;
import com.shdwfghtr.asset.ParticleService;
import com.shdwfghtr.asset.TextureAtlasService;
import com.shdwfghtr.asset.TimeService;
import com.shdwfghtr.asset.UserInterfaceService;
import com.shdwfghtr.screens.GameScreen;
import com.shdwfghtr.screens.Splash;

import java.awt.Desktop;
import com.shdwfghtr.asset.Text;

@SuppressWarnings("ALL")
public class GdxGame extends com.badlogic.gdx.Game {
	//each game has its own, because on Android a new one can start before the old one has closed
	private UserInterfaceService uiService;
	private AssetManagerService assetService;
	private AudioService audioService;
	private TextureAtlasService textureAtlasService; //only once everything is loaded
	private ParticleService particleService;
	private static ActionResolver ACTION_RESOLVER;
	private GLProfiler profiler;
	public static Color fadeColor = Color.BLACK;
	/** The game moves on in steps of this many seconds, however often the screen is drawn. All its speeds are per step. */
	public static final float STEP = 1/60f;
	private static final int MAX_STEPS = 4; //in one frame. After a longer pause the game doesn't race to catch up
	private static final float FADE = 0.5f; //seconds to black, and again to the next screen
	private ShapeRenderer shade;
	private float dark = 1; //how black the display is: 0 not at all, 1 completely
	private Screen nextScreen; //waits for the display to be black
	private float behind; //how many steps the clock is ahead of the game. Below 0, the last step isn't over yet

	public GdxGame(ActionResolver actionResolver) {
		ACTION_RESOLVER = actionResolver;
	}

	private static GdxGame get() {
		return (GdxGame) Gdx.app.getApplicationListener();
	}

	public static AssetManagerService getAssetService() {
		return get().assetService;
	}

	public static AudioService getAudioService() {
		return get().audioService;
	}

	public static TextureAtlasService getTextureAtlasService() {
		return get().textureAtlasService;
	}

	public static UserInterfaceService getUiService() {
		return get().uiService;
	}

	public static ParticleService getParticleService() {
		return get().particleService;
	}

	@Override
	public void create () {
		Text.load(); //before anything shows words
		Gdx.graphics.setTitle(Text.get("game.title"));
		//Generates the loading screen which will load all assets asynchronously
		assetService = new AssetManagerService();
		audioService = new AudioService(assetService);
		uiService = new UserInterfaceService();
		particleService = new ParticleService();

		if(OptionsService.isFullscreen())
			Gdx.graphics.setFullscreenMode(Gdx.graphics.getDisplayMode());

		shade = new ShapeRenderer();
		setScreen(new Splash());
		profiler = new GLProfiler(Gdx.graphics);
		profiler.enable();
	}

	@Override
	public void render () {
		float delta = Gdx.graphics.getRawDeltaTime();

		uiService.updateCursor();

		if(getScreen() instanceof GameScreen)
			play((GameScreen) getScreen(), delta);
		else {
			behind = 0;
			advanceClock(delta);
		}

		//clear the display with blackness that slowly fades to world Color
		//why? because it's cool, that's why.
		float r, g, b;
		r = (float) Math.sin(Math.toRadians(TimeService.getTime() * 10)) * fadeColor.r / 10;
		g = (float) Math.sin(Math.toRadians(TimeService.getTime() * 10)) * fadeColor.g / 10;
		b = (float) Math.sin(Math.toRadians(TimeService.getTime() * 10)) * fadeColor.b / 10;
		Gdx.gl.glClearColor(r, g, b, 1);
		Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

		//draws the current screen to the display
		getScreen().render(delta);
		fade(delta);
		audioService.update(delta);
//
//			System.out.println(Gdx.graphics.isContinuousRendering() + ", " + ( 1 / Gdx.graphics.getRawDeltaTime()));
//			System.out.println("texture bindings: " + GLProfiler.textureBindings);
		profiler.reset();
	}

	/** Called once the AssetManagerService is done. */
	public void finishLoading() {
		textureAtlasService = new TextureAtlasService(assetService);
		uiService.loadSkin();
	}

	/** Stands for the next screen until the display is black, and only then picks it. */
	public abstract static class Choice extends ScreenAdapter {
		public abstract Screen choose();
	}

	/** Fades to black, changes the screen, and fades in again. Nothing can be touched until then. */
	public static void goToScreen(Screen screen) {
		GdxGame game = (GdxGame) Gdx.app.getApplicationListener();
		if(game.nextScreen != null) return; //already on the way
		game.nextScreen = screen;
		game.uiService.getStage().getRoot().setTouchable(Touchable.disabled);
	}

	public static boolean isLeaving() {
		return ((GdxGame) Gdx.app.getApplicationListener()).nextScreen != null;
	}

	/** Changes the screen at once, for instance when the player dies. Every screen starts black and fades in. */
	@Override
	public void setScreen(Screen screen) {
		nextScreen = null;
		dark = 1;
		if(uiService != null) uiService.getStage().getRoot().setTouchable(Touchable.enabled);
		super.setScreen(screen);
	}

	private void fade(float delta) {
		float change = Math.min(delta, 1/30f) / FADE; //loading can take a moment, and shouldn't swallow the fade
		dark = MathUtils.clamp(nextScreen != null ? dark + change : dark - change, 0, 1);

		if(dark > 0) {
			Gdx.gl.glEnable(GL20.GL_BLEND);
			Gdx.gl.glBlendFunc(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
			shade.setProjectionMatrix(uiService.getStage().getCamera().combined);
			shade.begin(ShapeRenderer.ShapeType.Filled);
			shade.setColor(0, 0, 0, dark);
			shade.rect(0, 0, uiService.getStage().getWidth(), uiService.getStage().getHeight());
			shade.end();
			Gdx.gl.glDisable(GL20.GL_BLEND);
		}
		if(nextScreen != null && dark == 1)
			setScreen(nextScreen instanceof Choice ? ((Choice) nextScreen).choose() : nextScreen);
	}

	/** Takes the steps that are due: usually one per frame at 60 fps, one every other frame at 120, and two at 30. */
	private void play(GameScreen game, float delta) {
		float steps = delta / STEP;
		if(Math.abs(steps - 1) < 0.02f) steps = 1; //a 60 Hz screen is never exactly 60, but gets one step per frame
		behind = Math.min(behind + steps, MAX_STEPS);
		while(behind > 0.01f) {
			behind--;
			advanceClock(STEP);
			if(getScreen() == game) game.step();
			if(getScreen() != game) return; //the player died or left
		}
		game.blend = Math.min(1 + behind, 1);
	}

	private void advanceClock(float seconds) {
		TimeService.update(seconds);
	}

	@Override
	public void resize(int width, int height) {
		//the interface is resized first, so that each screen can lay itself out for the new size
		uiService.getStage().getViewport().update(width, height, true);
		super.resize(width, height);
	}

	@Override
	public void dispose() {
		super.dispose();
		shade.dispose();
		if(textureAtlasService != null) textureAtlasService.dispose();
		assetService.dispose();
		uiService.dispose();
		particleService.dispose();
	}
}
