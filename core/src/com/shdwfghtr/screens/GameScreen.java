package com.shdwfghtr.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Array;
import com.shdwfghtr.asset.ControllerService;
import com.shdwfghtr.asset.DataService;
import com.shdwfghtr.asset.InventoryService;
import com.shdwfghtr.asset.OptionsService;
import com.shdwfghtr.asset.PaletteService;
import com.shdwfghtr.asset.TimeService.Timer;
import com.shdwfghtr.asset.TimeService;
import com.shdwfghtr.entity.ChainEnemy;
import com.shdwfghtr.entity.Entity;
import com.shdwfghtr.entity.Player;
import com.shdwfghtr.explore.Cheats;
import com.shdwfghtr.explore.GameCamera;
import com.shdwfghtr.explore.GameState;
import com.shdwfghtr.explore.GdxGame;
import com.shdwfghtr.explore.Sector;
import com.shdwfghtr.explore.Tile;
import com.shdwfghtr.explore.World;
import com.shdwfghtr.input.GamepadHandler;
import com.shdwfghtr.input.InputHandler;
import com.shdwfghtr.input.KeyboardHandler;
import com.shdwfghtr.input.TouchHandler;


public class GameScreen implements Screen {
    private static final int HUD_HEIGHT = Sector.HEIGHT * 3;
    private InputHandler input;
    private final TextureRegion msgBox = GdxGame.getTextureAtlasService().findUIRegion("message_box");
    private final SpriteBatch batch = new SpriteBatch();
    private final Array<Actor> items = new Array<Actor>();
    private final ShapeRenderer sr = new ShapeRenderer();
    private final Table menu = new Table(), hudTable = new Table();
    private Table msgTable;
    private GameState state;
    private Image[][] mapImages;
    public final World world;
    public float blend = 1; //the part of the last step that has passed, for drawing a picture between two steps


    GameScreen(World world) { this.world = world;}

    @Override
    public void show() {
        //this takes a moment, so it's done here, while the display is black
        PaletteService.recolorAtlasByRegion(PaletteService.getPalette("environment"), world.palette, world.entityAtlas,
                "bossSheet", "enemySheet");
        world.generateTileRegions();
        world.sectorAtlas = GdxGame.getTextureAtlasService().generateSectorAtlas(world);
        world.createEntities();

        GdxGame.getAudioService().setMusic("World" + world.index);
        GdxGame.getAudioService().fadeIn(5);
        GdxGame.getUiService().getStage().clear();
        if(ControllerService.isTouch())
            input = new TouchHandler();
        else if(ControllerService.isKeyboard())
            input = new KeyboardHandler();
        else if(ControllerService.isGamepad())
            input = new GamepadHandler();

        createHUD();
        createPauseMenu();
        if(ControllerService.isTouch())
            menu.addListener(new InputListener() {
                @Override
                public void	touchUp(InputEvent event, float x, float y, int pointer, int button) {
                    setState(GameState.PLAY);
                }
            });

        input.setGameScreen(this);
        input.setPlayer(Player.CURRENT);
        input.toStage(GdxGame.getUiService().getStage());
        GameCamera.CURRENT.position.set(Player.CURRENT.getCenterX(), Player.CURRENT.getY() + Tile.HEIGHT, 0);
        setState(GameState.PLAY);

        GdxGame.getUiService().getStage().addListener(new InputListener() {
            ChainEnemy entity;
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

    /** Moves the game on by GdxGame.STEP seconds. Everything in the game that moves, does so here. */
    public void step() {
        Player player = Player.CURRENT;
        GameCamera.CURRENT.rememberPosition();
        world.rememberPositions();

        if(getState() == GameState.CUTSCENE) {

            GameCamera.CURRENT.update();
            world.update(GdxGame.STEP);

            if(Player.CURRENT.d.x < 0) Player.CURRENT.d.x = -Player.CURRENT.speed;
            Player.CURRENT.getBox().setPosition(Player.CURRENT.getBox().getPosition(World.VECTOR2).add(Player.CURRENT.d));
            Player.CURRENT.checkCollisions();

        } else if(getState() == GameState.PLAY) {
            //Oxygen is running out slowly
            if(TimeService.getTime() % (Player.CURRENT.armor/2 + world.atmosphere + 0.5f) < 0.017f) {
                if(!Cheats.noDamage) Player.CURRENT.health--;
                Player.CURRENT.oxygenEffect = GdxGame.getParticleService().obtain("oxygen", true);
            }


            TimeService.updateTimers();

            GameCamera.CURRENT.update();
            world.update(GdxGame.STEP);
            if(OptionsService.areParticlesEnabled()) GdxGame.getParticleService().update(GdxGame.STEP);
        }

        if(player.health > 0) player.pose();
        input.act(GdxGame.STEP);
    }

    /** Draws the game as it is now, and doesn't change it: at 120 fps this happens twice for each step. */
    @Override
    public void render(float delta) {
        GameCamera.CURRENT.beginDraw(blend);
        GameCamera.CURRENT.beginView();
        batch.setProjectionMatrix(GameCamera.CURRENT.combined);
        batch.begin();
        world.draw(batch, blend);
        if(getState() == GameState.PLAY && OptionsService.areParticlesEnabled()) GdxGame.getParticleService().draw(batch);
        batch.end();
        GameCamera.CURRENT.endView();
        GameCamera.CURRENT.endDraw();

//			debugRender();

        GdxGame.getUiService().getStage().act(delta);
        GdxGame.getUiService().getStage().draw();
        GdxGame.getUiService().getStage().getBatch().setColor(Color.WHITE);
    }

    private void createHUD() {
        Table ammoTable = new Table();
        ammoTable.add(new Image(GdxGame.getTextureAtlasService().findUIRegion("hud_missile"))).left();
        ammoTable.add(new Label(": " + Player.CURRENT.missiles, GdxGame.getUiService().getSkin()) {
            @Override
            public void act(float delta) {
                super.act(delta);
                setText(": " + Player.CURRENT.missiles);
            }
        }).left().expandX();

        Table healthTable = new Table();
        healthTable.add(new Table() {
            int nTanks = 0;
            TextureRegionDrawable full = new TextureRegionDrawable(GdxGame.getTextureAtlasService().findUIRegion("hud_O2_full"));
            TextureRegionDrawable empty = new TextureRegionDrawable(GdxGame.getTextureAtlasService().findUIRegion("hud_O2_empty"));

            @Override
            public void act(float delta) {
                int tanks = (int) Math.floor(Player.CURRENT.maxHealth / 100);
                while(nTanks < tanks) {
                    add(new Image(full));
                    nTanks++;
                }
                Cell<Image>[] cells = getCells().toArray(Cell.class);
                for(int i=0; i < cells.length; i++) {
                    Image image = cells[i].getActor();
                    if(image.getDrawable() == full && Player.CURRENT.health < (i + 1) * 100)
                        image.setDrawable(empty);
                    if(image.getDrawable() == empty && Player.CURRENT.health >= (i + 1) * 100)
                        image.setDrawable(full);

                }
            }
        }).expand().bottom().left();
        healthTable.row();
        healthTable.add(new Label("O2: ", GdxGame.getUiService().getSkin()) {
            @Override
            public void act(float delta) {
                super.act(delta);
                setText("O2: " + String.valueOf((int) Math.floor(Player.CURRENT.health % 100)));
            }
        }).left();
        healthTable.row();
        healthTable.add(new Table() {
            int nArmor = 0;
            TextureRegionDrawable armor = new TextureRegionDrawable(GdxGame.getTextureAtlasService().findUIRegion("hud_armor"));

            @Override
            public void act(float delta) {
                int number = Player.CURRENT.maxArmor / 2;
                while(nArmor < number) {
                    add(new Image(armor));
                    nArmor++;
                }
                Cell<Image>[] cells = getCells().toArray(Cell.class);
                for(int i=0; i < cells.length; i++) {
                    Image image = cells[i].getActor();
                    if(image.getScaleX() != 1.0f && Player.CURRENT.armor >= (i + 1) * 2)
                        image.setScale(1.0f);
                    if(image.getScaleX() != 0.75f && Player.CURRENT.armor - i * 2 == 1)
                        image.setScale(0.75f);
                    if(image.getScaleX() != 0.0f && Player.CURRENT.armor < (i + 1) * 2)
                        image.setScale(0.0f);

                }
            }
        }).expandX().height(12).left().bottom();

        msgTable = new Table() {
            private final Timer msgTimer = new Timer(3) {
                @Override
                public boolean onCompletion() {
                    clearChildren();
                    GdxGame.getUiService().removeMessage();
                    addAction(Actions.moveBy(0, HUD_HEIGHT, 0.5f));
                    return true;
                }
            };
            @Override
            public void act(float delta) {
                if(GdxGame.getUiService().hasMessage() && msgTimer.isComplete()) {
                    addAction(Actions.moveBy(0, - HUD_HEIGHT, 0.5f));
                    add(new Label(GdxGame.getUiService().getMessage(), GdxGame.getUiService().getSkin(), "font", PaletteService.getPalette("ui")[17]));
                    msgTimer.reset();
                }
                super.act(delta);
            }
        };
        msgTable.setBackground(new TextureRegionDrawable(new TextureRegion(msgBox)));
        msgTable.setBounds(0, HUD_HEIGHT, 0, HUD_HEIGHT);	//waits just above the screen
        msgTable.setTouchable(Touchable.disabled);
        hudTable.addActor(msgTable);

        Table miniMap = new Table() {
            @Override
            public void draw(Batch batch, float parentAlpha) {
                int width = Sector.WIDTH,
                        height = Sector.HEIGHT;
                Sector center = world.getSector(Player.CURRENT.getCenterX(), Player.CURRENT.getCenterY());
                int yi = center.getYi(),
                        xi = center.getXi();
                for(int y= yi -1; y<= yi +1; y++) {
                    for(int x= xi -2; x<= xi +2; x++) {
                        int col = x - xi + 2;
                        int row = y - yi + 1;
                        if(x >= 0 && y >= 0 && x < world.getWidth() && y < world.getHeight()) {
                            Sector sector = world.getSector(x, y);
                            if(world.sectorAtlas.findRegion(sector.name) != null)
                                batch.draw(world.sectorAtlas.findRegion(sector.isExplored() ? sector.name : "dead0"),
                                        getX() + col*width, getY() + row*height, width, height);
                        }
                    }
                }
            }
        };

        hudTable.pad(2.0f);
        hudTable.add(healthTable).expandY().width(80).left().bottom();
        hudTable.add(ammoTable).expand().left().bottom();
        hudTable.add(miniMap).width(Sector.WIDTH * 5).height(Sector.HEIGHT * 3).left();
        GdxGame.getUiService().getStage().addActor(hudTable);
    }

    private void createPauseMenu() {
        menu.clearChildren();
        items.clear();
        menu.setBackground(new TextureRegionDrawable(GdxGame.getTextureAtlasService().findUIRegion("pauseMenu")));
        menu.setBounds(0, 0, GdxGame.getUiService().getStage().getWidth(), GdxGame.getUiService().getStage().getHeight() - HUD_HEIGHT - 1);
        menu.setName("Pause Menu");
        final float menuBorder =  15f;
        final float menuBreak = menu.getWidth() /4f;
        final float mapWidth = menu.getWidth() - menuBreak;

        final String head = "Planet " + world.getName();
        Label menuHeader = new Label(head, GdxGame.getUiService().getSkin(), "title", PaletteService.getPalette("ui")[1]);
        menuHeader.setPosition(menuBreak + menuBorder*2, menu.getHeight() - menuHeader.getHeight() - menuBorder);
        menu.addActor(menuHeader);

        //the pause menu covers the touch controls, so it needs its own way out
        TextButton buttonResume = new TextButton("Resume", GdxGame.getUiService().getSkin());
        buttonResume.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                setState(GameState.PLAY);
            }
        });
        buttonResume.setSize(96, 48);
        buttonResume.setPosition(menu.getWidth() - buttonResume.getWidth() - menuBorder,
                menu.getHeight() - buttonResume.getHeight() - menuBorder);
        menu.addActor(buttonResume);
        if(Cheats.available) addCheats(buttonResume);

        Label.LabelStyle style = new Label.LabelStyle(GdxGame.getUiService().getBodyFont(), Color.WHITE);
        Label label = new Label("  Type: " + World.getType(world.index).toUpperCase() + '\n' +
                "  Gravity: " + world.getGravityLabel() + '\n' +
                "  Atmosphere: " + Math.round(world.atmosphere * 100) + '%', style);
        label.setPosition(menuHeader.getX(), menuHeader.getY() - GdxGame.getUiService().getBodyFont().getLineHeight()*4);
        menu.addActor(label);

        //adds an image representations of each sector to the pause menu
        mapImages = new Image[world.getHeight()][world.getWidth()];
        for(Sector[] array : world.sectorMap)
            for(Sector sector : array) {
                int xi = sector.getXi(),
                        yi = sector.getYi();
                if(sector.isExplored() && world.sectorAtlas.findRegion(sector.name) != null)
					mapImages[yi][xi] = new Image(world.sectorAtlas.findRegion(sector.name));
                else mapImages[yi][xi] = new Image(world.sectorAtlas.findRegion("dead0"));
                int width = Sector.WIDTH;
                int height = Sector.HEIGHT;
                mapImages[yi][xi].setPosition(menuBreak + mapWidth/2 + (xi - world.getWidth()/2) * width,
                        menu.getY() + menu.getHeight() / 2 + (yi - world.getHeight() / 2) * height);
                mapImages[yi][xi].setTouchable(Touchable.disabled);
                menu.addActor(mapImages[yi][xi]);
                sector.setExplored(DataService.isExplored(sector));

            }

        //adds an image of the player
        TextureRegion tr = GdxGame.getTextureAtlasService().findEntityRegion("player_stand_front");
        Image player = new Image(tr);
        player.setSize(tr.getRegionWidth() * 3, tr.getRegionHeight() * 3);
        player.setPosition(menuBreak/2 - player.getWidth()/2, menu.getHeight() - player.getHeight() - menuBorder);
        player.setTouchable(Touchable.disabled);
        menu.addActor(player);

        //also adds the player's stats to the pause menu
        Actor stats = new Actor() {
            @Override
            public void draw(Batch batch, float parentAlpha) {
                GdxGame.getUiService().getBodyFont().setColor(1, 1, 1, parentAlpha);
                GdxGame.getUiService().getBodyFont().draw(batch, "Statistics", getX(), getY());
                float power = Player.CURRENT.power;
                float range = Player.calculateBulletRange(Player.CURRENT.bullet_life);
                float speed = Player.calculateSpeed(Player.CURRENT.speed);
                float jumpHeight = Player.calculateJumpHeight(Player.CURRENT.jump_speed);
                power *= 100; //round power to the nearest 100th
                power = Math.round(power);
                power /= 100;
                GdxGame.getUiService().getBodyFont().draw(batch, "Power: " + power + " k", getX() + menuBorder, getY() - GdxGame.getUiService().getBodyFont().getLineHeight());
                GdxGame.getUiService().getBodyFont().draw(batch, "Range: " + range + " m", getX() + menuBorder, getY() - GdxGame.getUiService().getBodyFont().getLineHeight() * 2);
                GdxGame.getUiService().getBodyFont().draw(batch, "Speed: " + speed + " m/s", getX() + menuBorder, getY() - GdxGame.getUiService().getBodyFont().getLineHeight() * 3);
                GdxGame.getUiService().getBodyFont().draw(batch, "Jump:  " + jumpHeight + " m", getX() + menuBorder, getY() - GdxGame.getUiService().getBodyFont().getLineHeight() * 4);
                GdxGame.getUiService().getBodyFont().setColor(Color.WHITE);
            }
        };
        stats.setPosition(menuBorder, player.getY() - menuBorder);
        stats.setTouchable(Touchable.disabled);
        menu.addActor(stats);

        //adds a table to display the player's inventory
        Actor inv = new Actor() {
            @Override
            public void draw(Batch batch, float parentAlpha) {
                GdxGame.getUiService().getBodyFont().setColor(1, 1, 1, parentAlpha);
                GdxGame.getUiService().getBodyFont().draw(batch, "Inventory", getX(), getY());
                GdxGame.getUiService().getBodyFont().setColor(Color.WHITE);
            }
        };
        inv.setName("Inventory Label");
        inv.setPosition(menuBorder, stats.getY() - GdxGame.getUiService().getBodyFont().getLineHeight() * 5);
        inv.setTouchable(Touchable.disabled);
        menu.addActor(inv);

        for(String key : InventoryService.getItems()) {
            addItemActor(key);
        }

    }

    /** Adds a button below the given one, which opens and closes a panel of cheats. */
    private void addCheats(Actor above) {
        final Table panel = new Table();
        final TextButton buttonCheats = new TextButton("", GdxGame.getUiService().getSkin()) {
            @Override
            public void act(float delta) {
                super.act(delta);
                setText(Cheats.anyActive() ? "Cheats: ON" : "Cheats");
            }
        };
        buttonCheats.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if(!panel.remove()) menu.addActor(panel);
            }
        });
        buttonCheats.setBounds(above.getX(), above.getY() - above.getHeight() - 8, above.getWidth(), above.getHeight());
        menu.addActor(buttonCheats);

        panel.setBackground(new TextureRegionDrawable(GdxGame.getTextureAtlasService().findUIRegion("window_background")));
        panel.setTouchable(Touchable.enabled);
        panel.defaults().size(180, 48).pad(4);
        panel.add(new CheatButton("No damage") {
            @Override
            boolean isOn() { return Cheats.noDamage; }

            @Override
            void switchCheat() {
                Cheats.noDamage = !Cheats.noDamage;
                Player.CURRENT.health = Player.CURRENT.maxHealth;
            }
        });
        panel.add(new CheatButton("Strong shots") {
            @Override
            boolean isOn() { return Cheats.strongShots; }

            @Override
            void switchCheat() { Cheats.strongShots = !Cheats.strongShots; }
        }).row();
        panel.add(new CheatButton("Endless missiles") {
            @Override
            boolean isOn() { return Cheats.endlessMissiles; }

            @Override
            void switchCheat() { Cheats.endlessMissiles = !Cheats.endlessMissiles; }
        });
        panel.add(new CheatButton("All items") {
            @Override
            boolean isOn() { return Cheats.allItems; }

            @Override
            void switchCheat() { Cheats.allItems = !Cheats.allItems; }
        }).row();

        TextButton buttonBoss = new TextButton("Go to boss", GdxGame.getUiService().getSkin());
        buttonBoss.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                panel.remove();
                setState(GameState.PLAY);
                if(!Cheats.goToBoss(world)) GdxGame.getUiService().addMessage("No boss here");
            }
        });
        panel.add(buttonBoss);
        TextButton buttonDoors = new TextButton("Unlock doors", GdxGame.getUiService().getSkin());
        buttonDoors.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                panel.remove();
                setState(GameState.PLAY);
                GdxGame.getUiService().addMessage("Doors unlocked: " + Cheats.unlockDoors(world));
            }
        });
        panel.add(buttonDoors);
        panel.pack();
        panel.setPosition(Math.round((menu.getWidth() - panel.getWidth()) / 2), Math.round((menu.getHeight() - panel.getHeight()) / 2));
    }

    private abstract static class CheatButton extends TextButton {
        private final String title;

        CheatButton(String title) {
            super("", GdxGame.getUiService().getSkin());
            this.title = title;
            addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    switchCheat();
                    showState();
                }
            });
            showState();
        }

        private void showState() {
            setText(title + (isOn() ? ": ON" : ": off"));
        }

        abstract boolean isOn();
        abstract void switchCheat();
    }

    public void addItemActor(final String key) {
        final String[] id = key.split(",");
        if(id[0].contains("_up") || id[0].contains("ammo")
                || id[0].contains("missiles") || id[0].contains("oxygen")
                || id[0].contains("armor") || id[0].contains("small")
                || id[0].contains("large") || id[0].length() <= 0)
            return;
        Actor item = new Actor() {
            @Override
            public void draw(Batch batch, float parentAlpha) {
                Color c = new Color();
                if(InventoryService.isSwitchedOn(key))
                    c.set(1, 1, 1, parentAlpha);
                else
                    c.set(0.3f, 0.3f, 0.3f, parentAlpha);
                GdxGame.getUiService().getBodyFont().setColor(c);
                GdxGame.getUiService().getBodyFont().draw(batch, getName(), getX(), getY() + getHeight());
                GdxGame.getUiService().getBodyFont().setColor(Color.WHITE);
            }
        };
        item.addListener(new ClickListener() {
            @Override
            public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                InventoryService.toggle(key);
                return super.touchDown(event, x, y, pointer, button);
            }
        });
        item.setName(id[0].replace("item", "").replace("_", " ").toUpperCase());
        item.setSize(menu.getWidth() / 4, GdxGame.getUiService().getBodyFont().getLineHeight());
        item.setTouchable(Touchable.enabled);
        items.add(item);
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
        hudTable.setBounds(0, stageHeight - HUD_HEIGHT, stageWidth, HUD_HEIGHT);
        msgTable.setX(stageWidth / 3);
        msgTable.setWidth(stageWidth / 3);
        createPauseMenu();
        if(getState() == GameState.PAUSE) fillPauseMenu();
        input.resize();
    }

    @Override
    public void pause() {
    }

    @Override
    public void resume() { }

    @Override
    public void hide() {
        dispose();
    }

    @Override
    public void dispose() {
        GdxGame.getUiService().getStage().getRoot().clearChildren();
        GdxGame.getUiService().getStage().removeListener(input);
        world.dispose();
        TimeService.clearTimers();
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

    public void setState(final GameState gameState) {
        if(gameState == GameState.PLAY) {
            //if the new state is play
            GdxGame.getAudioService().playSound("select");
            GdxGame.getAudioService().setVolume(1f);
            menu.setTouchable(Touchable.disabled);
            menu.clearActions();
            menu.addAction(Actions.fadeOut(0.6f));
            TimeService.addTimer(new Timer(0.6f){
                @Override
                public boolean onCompletion() {
                    if(state != GameState.PAUSE) menu.remove(); //the player may have paused again already
                    return true;
                }
            });
            state = gameState;
            Sector sector = world.getSector(Player.CURRENT.getCenter());
            mapImages[sector.getYi()][sector.getXi()].clear();
            mapImages[sector.getYi()][sector.getXi()].setColor(Color.WHITE);
        } else if(gameState == GameState.PAUSE) {
            // if the new state is pause
            menu.setTouchable(Touchable.childrenOnly);
            menu.clearActions();
            menu.addAction(Actions.sequence(Actions.alpha(0), Actions.fadeIn(0.6f)));
            GdxGame.getUiService().getStage().addActor(menu);
            GdxGame.getAudioService().playSound("select");
            GdxGame.getAudioService().setVolume(0.5f);
            fillPauseMenu();
            Player.CURRENT.save();
            state = gameState;
        } else state = gameState;
    }

    private void fillPauseMenu() {
        //the player's place on the map blinks
        Sector sector = world.getSector(Player.CURRENT.getCenter());
        mapImages[sector.getYi()][sector.getXi()].addAction(Actions.forever(Actions.sequence(Actions.fadeOut(0.3f), Actions.fadeIn(0.2f))));

        int size = items.size;
        for(int n=0; n<size; n++) {
            Actor item = items.get(n);
            if(item.hasParent()) continue;
            Actor inv = menu.findActor("Inventory Label");
            item.setPosition(inv.getX(), inv.getY() - item.getHeight() * (n+2));
            menu.addActor(item);
        }
    }

    public void setMapImage(String name, int xi, int yi) {
        TextureRegion region = world.sectorAtlas.findRegion(name);
        if(region != null) {
            float menuBreak = menu.getWidth() / 4;
            float mapWidth = menu.getWidth() - menuBreak;
            mapImages[yi][xi].remove();
            mapImages[yi][xi] = new Image(region);
            int width = Sector.WIDTH;
            int height = Sector.HEIGHT;
            mapImages[yi][xi].setPosition(menuBreak + +mapWidth/2 + (xi - world.getWidth()/2) * width,
                    menu.getY() + menu.getHeight() / 2 + (yi - world.getHeight() / 2) * height);
            mapImages[yi][xi].setTouchable(Touchable.enabled);
            menu.addActor(mapImages[yi][xi]);
        }
    }
}
