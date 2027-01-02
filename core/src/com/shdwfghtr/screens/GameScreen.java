package com.shdwfghtr.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.utils.Array;
import com.shdwfghtr.asset.ControllerService;
import com.shdwfghtr.asset.DataService;
import com.shdwfghtr.asset.OptionsService;
import com.shdwfghtr.asset.PaletteService;
import com.shdwfghtr.asset.TimeService;
import com.shdwfghtr.entity.Door;
import com.shdwfghtr.entity.Entity;
import com.shdwfghtr.entity.Player;
import com.shdwfghtr.explore.DoorCrossing;
import com.shdwfghtr.explore.GameCamera;
import com.shdwfghtr.explore.GameState;
import com.shdwfghtr.explore.GdxGame;
import com.shdwfghtr.explore.Sector;
import com.shdwfghtr.explore.StartHints;
import com.shdwfghtr.explore.Tile;
import com.shdwfghtr.explore.World;
import com.shdwfghtr.input.GamepadHandler;
import com.shdwfghtr.input.InputHandler;
import com.shdwfghtr.input.KeyboardHandler;
import com.shdwfghtr.input.TouchHandler;
import com.shdwfghtr.ui.HUDTable;
import com.shdwfghtr.ui.PlanetMenuTable;


public class GameScreen implements Screen {
    private InputHandler input;
    private final SpriteBatch batch = new SpriteBatch();
    private final ShapeRenderer sr = new ShapeRenderer();
    private final PlanetMenuTable menu;
    private HUDTable hud;
    private final StartHints hints = new StartHints();
    private Selector selector; //for keyboard and gamepad, in the menus that open during play
    private GameState state;
    public final World world;
    private DoorCrossing crossing; //while the game is frozen for the view to move through a door
    private boolean shotLetGo; //meanwhile
    private Door crossed;
    public float blend = 1; //the part of the last step that has passed, for drawing a picture between two steps


    GameScreen(World world) {
        this.world = world;
        menu = new PlanetMenuTable(this);
    }

    @Override
    public void show() {
        //this takes a moment, so it's done here, while the display is black
        PaletteService.recolorAtlasByRegion(PaletteService.getPalette("environment"), world.palette, world.entityAtlas,
                "bossSheet", "enemySheet");
        world.generateTileRegions();
        world.sectorAtlas = GdxGame.getTextureAtlasService().generateSectorAtlas(world);
        world.createEntities();
        world.signs.loadArt();
        DataService.visitPlanet(world.getName());

        GdxGame.getAudioService().setMusic("World" + world.index);
        GdxGame.getAudioService().fadeIn(5);
        GdxGame.getUiService().getStage().clear();
        if(ControllerService.isTouch())
            input = new TouchHandler();
        else if(ControllerService.isKeyboard())
            input = new KeyboardHandler();
        else if(ControllerService.isGamepad())
            input = new GamepadHandler();

        hud = new HUDTable(world);
        GdxGame.getUiService().getStage().addActor(hud);
        menu.build(GdxGame.getUiService().getStage());

        input.setGameScreen(this);
        input.setPlayer(Player.CURRENT);
        input.toStage(GdxGame.getUiService().getStage());
        input.ignoreHeldButtons();
        selector = new Selector(new Selector.Screen() {
            @Override
            public void addChoices(Array<Actor> choices) {
                //dialogs have their own, so otherwise this is for the pause page
                if(getState() == GameState.PAUSE) menu.addChoices(choices);
            }

            @Override
            public void goBack() {
                if(getState() == GameState.PAUSE) setState(GameState.PLAY);
            }
        }, false);
        GameCamera.CURRENT.position.set(Player.CURRENT.getCenterX(), Player.CURRENT.getY() + Tile.HEIGHT, 0);
        setState(GameState.PLAY);

        GdxGame.getUiService().getStage().addListener(new InputListener() {
            @Override
            public boolean keyDown(InputEvent event, int keycode) {
                if(7 <= keycode && keycode <= 16) {
					float amount = (keycode - 6) * 0.1f;
                    GameCamera.CURRENT.addTrauma(amount);
                return true;
                }
				return false;
            }
        });
    }

    /** Has the player told how to get back to the ship, if they haven't been yet. */
    void remindOfReturn() {
        hints.remindOfReturn();
    }

    /** Moves the game on by GdxGame.STEP seconds. Everything in the game that moves, does so here. */
    public void step() {
        Player player = Player.CURRENT;
        //the planet stands still on the pause page, behind a dialog, and while fading out to leave it
        boolean stopped = getState() == GameState.PAUSE || InputHandler.isDialogOpen() || GdxGame.isLeaving();
        //first, so what's due happens before anything moves. Its clock stands still in a door too
        if(!stopped && crossing == null) TimeService.updatePlanet(GdxGame.STEP);
        else if(stopped) Player.stopSounds(); //the razor spin would be heard behind the menu. The player starts it again after
        GameCamera.CURRENT.rememberPosition();
        world.rememberPositions();

        if(getState() == GameState.CUTSCENE) {

            GameCamera.CURRENT.update();
            world.update(GdxGame.STEP);

            if(Player.CURRENT.d.x < 0) Player.CURRENT.d.x = -Player.CURRENT.speed;
            Player.CURRENT.getBox().setPosition(Player.CURRENT.getBox().getPosition(World.VECTOR2).add(Player.CURRENT.d));
            Player.CURRENT.checkCollisions();

        } else if(getState() == GameState.PLAY && !stopped && crossing != null) {
            //nothing drains, moves or counts down meanwhile
            stepCrossing();
            return;

        } else if(getState() == GameState.PLAY && !stopped) {
            Sector room = world.getSector(player.getCenterX(), player.getCenterY());
            //oxygen runs out slowly on most planets, and the air does what it does
            world.air.step(player);


            hints.step(world);

            GameCamera.CURRENT.update();
            world.update(GdxGame.STEP);
            world.air.stepBubbles(player);
            if(OptionsService.areParticlesEnabled()) GdxGame.getParticleService().update(GdxGame.STEP);
            if(!player.hasFallen()) startCrossing(room);
        } else if(getState() == GameState.PLAY && crossing == null) {
            GameCamera.CURRENT.update(); //behind a dialog, a shaking view still settles
        }

        if(!stopped && getState() != GameState.PAUSE) countStep();

        //after everything has moved, so nothing can write to the save once it's erased
        if(player.hasFallen()) {
            ((GdxGame) Gdx.app.getApplicationListener()).setScreen(GameOverScreen.endRun(player.getDeathCause()));
            return;
        }

        //behind a dialog the player keeps their picture, and can't kick up more dust. The pause page has its own
        if(!stopped || getState() == GameState.PAUSE) player.pose();
        input.act(GdxGame.STEP);
    }

    /** Freezes the game if the player has just gone from one room into the next through a door. */
    private void startCrossing(Sector from) {
        Player player = Player.CURRENT;
        Sector to = world.getSector(player.getCenterX(), player.getCenterY());
        if(from == null || to == null || from == to) return;
        for(Entity e : world.getActiveEntities())
            if(e instanceof Door && ((Door) e).isDoorway(from, to)) {
                crossed = (Door) e;
                Vector3 view = GameCamera.CURRENT.position, aim = GameCamera.CURRENT.aim();
                crossing = new DoorCrossing(crossed.isSideways(), view.x, view.y, aim.x, aim.y);
                crossed.playSound(false);
                return;
            }
    }

    private void stepCrossing() {
        crossing.step();
        Vector2 view = crossing.getView(World.VECTOR2);
        GameCamera.CURRENT.position.set(view.x, view.y, 0);
        world.wakeView();
        crossed.showOpening(crossing.getOpening());
        if(crossing.isOpening()) crossed.playSound(true);
        if(crossing.isDone()) {
            crossing = null;
            if(shotLetGo) Player.CURRENT.releaseShot();
            shotLetGo = false;
        }
    }

    /** A charged shot that's let go of while the game is frozen in a door flies just after. */
    public void shootAfterCrossing() {
        shotLetGo = true;
    }

    /** Whether the game is frozen while the player goes through a door. */
    public boolean isCrossing() {
        return crossing != null;
    }

    private void countStep() {
        DataService.addPlayStep();
        if(DataService.getPlaySteps() % 1800 == 0) DataService.flush(); //every half minute, in case the game is killed
    }

    /** Draws the game as it is now, and doesn't change it: at 120 fps this happens twice for each step. */
    @Override
    public void render(float delta) {
        GameCamera.CURRENT.beginDraw(blend);
        GameCamera.CURRENT.beginView();
        batch.setProjectionMatrix(GameCamera.CURRENT.combined);
        batch.begin();
        world.draw(batch, blend);
        if(getState() == GameState.PLAY && OptionsService.areParticlesEnabled()) {
            GdxGame.getParticleService().draw(batch);
            world.air.drawSparks(batch, blend, world.entityAtlas);
            world.air.drawBubbles(batch, blend);
        }
        batch.end();
        GameCamera.CURRENT.endView();
        GameCamera.CURRENT.endDraw();

//			debugRender();

        GdxGame.getUiService().getStage().act(delta);
        GdxGame.getUiService().getStage().draw();
        GdxGame.getUiService().getStage().getBatch().setColor(Color.WHITE);
    }

    //the InputHandler passes these on while a menu is open

    public void menuMove(int step) {
        selector.move(step);
    }

    public void menuConfirm() {
        selector.confirm();
    }

    /** Whether menuConfirm would close the pause page or a dialog. */
    public boolean menuConfirmCloses() {
        return selector.confirmCloses();
    }

    public void menuCancel() {
        selector.cancel();
    }

    public void addItemActor(String key) {
        menu.addItem(key);
    }

    public void setMapImage(String name, int xi, int yi) {
        menu.setMapImage(name, xi, yi);
    }

    @SuppressWarnings("unused")
    private void debugRender() {
        sr.setAutoShapeType(true);
        sr.setProjectionMatrix(GameCamera.CURRENT.combined);
        sr.begin();
        sr.setColor(Color.WHITE);
        for(Entity e : world.getActiveEntities())
            sr.rect(e.getX(), e.getY(), e.getWidth(), e.getHeight());

        sr.setColor(Color.BLUE);
        Sector s = world.getSector(Player.CURRENT.getCenterX(), Player.CURRENT.getCenterY());
        for(int y=0; y<Sector.HEIGHT; y++)
            for(int x=0; x<Sector.WIDTH; x++)
                if(!Character.isLetter(s.getChar(x, y)))
                    sr.rect(s.getX() + x * Tile.WIDTH, s.getY() + y * Tile.HEIGHT, Tile.WIDTH, Tile.HEIGHT);
        sr.end();

    }

    @Override
    public void resize(int width, int height) {
        //this is also called right after show()
        float stageWidth = GdxGame.getUiService().getStage().getWidth(), stageHeight = GdxGame.getUiService().getStage().getHeight();
        hud.resize(stageWidth, stageHeight);
        menu.build(GdxGame.getUiService().getStage());
        input.resize();
    }

    @Override
    public void pause() {
        DataService.flush();
    }

    @Override
    public void resume() { }

    @Override
    public void hide() {
        dispose();
    }

    @Override
    public void dispose() {
        DataService.flush(); //for the time played. After a death there's nothing left to write
        selector.close();
        //only planets show messages, so what's still waiting is about this one. It mustn't turn up on another or in the next run
        GdxGame.getUiService().clearMessages();
        GdxGame.getUiService().getStage().getRoot().clearChildren();
        GdxGame.getUiService().getStage().removeListener(input);
        world.dispose();
        TimeService.clearTimers();
        GdxGame.getParticleService().clear();
        Player.stopSounds();
        //the player can die while this screen is still drawing, so these are freed after the frame
        Gdx.app.postRunnable(new Runnable() {
            @Override
            public void run() {
                batch.dispose();
                sr.dispose();
            }
        });
    }

    public GameState getState() {
        return state;
    }

    public void setState(GameState gameState) {
        if(gameState == GameState.PLAY) {
            GdxGame.getAudioService().playSound("select");
            GdxGame.getAudioService().setVolume(1f);
            menu.close();
        } else if(gameState == GameState.PAUSE) {
            menu.open(GdxGame.getUiService().getStage());
            selector.reset(); //it starts on Resume each time
            GdxGame.getAudioService().playSound("select");
            GdxGame.getAudioService().setVolume(0.5f);
            Player.CURRENT.save();
        }
        state = gameState;
        Player.CURRENT.forgetJump(); //a press from before a pause or another planet is too old
    }
}
