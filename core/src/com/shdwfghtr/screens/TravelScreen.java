package com.shdwfghtr.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.ImageButton;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Array;
import com.shdwfghtr.asset.ControllerService;
import com.shdwfghtr.asset.ConversionService;
import com.shdwfghtr.asset.DataService;
import com.shdwfghtr.asset.InventoryService;
import com.shdwfghtr.asset.PaletteService;
import com.shdwfghtr.asset.TimeService;
import com.shdwfghtr.asset.UserInterfaceService;
import com.shdwfghtr.entity.Player;
import com.shdwfghtr.explore.GdxGame;
import com.shdwfghtr.explore.World;
import com.shdwfghtr.explore.WorldLoader;

import java.util.Comparator;
import java.util.Random;

/**
 * This screen allows the player to move a ship about a galaxy and chose star systems to explore.
 * These star systems will have loaders to explore which will take the player to the game screen.
 */
public class TravelScreen extends Menu {
    private static final Random RANDOM = new Random(DataService.getSeed());
    private static final float DIALOG_WIDTH = 240, DIALOG_HEIGHT = 144;

    private final Table menu = new Table();
    private final Array<Actor> items = new Array<Actor>();
    private final Array<Texture> planetTextures = new Array<Texture>();

    private final Group system = new Group(); //the star and its planets, which are always behind the rest
    private Actor star;
    private Label title;
    private Table buttonBar;
    private ImageButton buttonNew, buttonSettings, buttonStats;
    private WorldLoader[] loaders;
    private WorldLoader loading;
    private static final int BUTTON_WIDTH = 150, BUTTON_HEIGHT = 48, BAR_HEIGHT = BUTTON_HEIGHT + 8, TITLE_HEIGHT = 40;
    private static final int STAR_SIZE = 256;

    public TravelScreen() {
        super("Destination");
    }

    @Override
    public void show() {
        //reset the random number generator, then reload the star system seeds
        if(DataService.hasSeed())
            RANDOM.setSeed(DataService.getSeed());
        else {
            long seed = World.RANDOM.nextLong();
            RANDOM.setSeed(seed);
            DataService.setSeed(seed);
        }

        GdxGame.getAudioService().setMusic("Intro");

        headerText = "";
        super.show();
        table.addActor(system);

        title = new Label("Choose a Destination", new Label.LabelStyle(GdxGame.getUiService().getHeaderFont(), Color.WHITE));
        title.setTouchable(Touchable.disabled);
        table.addActor(title);

        createStarSystem();
        createButtons();
    }

    @Override
    public void resize(int width, int height) {
        super.resize(width, height);

        star.setPosition((table.getWidth() - star.getWidth()) / 2, getSystemY() - star.getHeight() / 2);
        title.setPosition(Math.round((table.getWidth() - title.getWidth()) / 2),
                Math.round(table.getHeight() - (TITLE_HEIGHT + title.getHeight()) / 2));
        buttonBar.setBounds(0, 0, table.getWidth(), BAR_HEIGHT);

        createPauseMenu();
    }

    /** The middle of the space between the buttons and the title. */
    private float getSystemY() {
        return BAR_HEIGHT + getSystemHeight() / 2;
    }

    private float getSystemHeight() {
        return table.getHeight() - BAR_HEIGHT - TITLE_HEIGHT;
    }

    private void createStarSystem() {
        int num_worlds = RANDOM.nextInt(4) + 3;
        loaders = new WorldLoader[num_worlds];
        for(int i = 0; i < num_worlds; i++) {
            final WorldLoader loader = new WorldLoader();

            loader.seed = Math.abs(RANDOM.nextLong());
            loader.width = RANDOM.nextInt(World.MAX_WIDTH - World.MIN_WIDTH) + World.MIN_WIDTH;
            loader.height = Math.round(World.AVG_AREA / loader.width);
            loader.area = loader.width * loader.height;
            loader.charMap = new char[loader.height][loader.width];
            loader.maxSectors = Math.round(loader.area * World.DENSITY);

            World world = new World(loader.width, loader.height);
            world.index = RANDOM.nextInt(World.NUM_INDICES);
            world.palette = PaletteService.generatePalette(RANDOM.nextFloat());
            world.gravity = World.pickGravity(RANDOM.nextFloat());
            while(world.atmosphere <= 0)
                world.atmosphere = (float) RANDOM.nextGaussian() * 0.5f + 1.0f;
            loader.world = world;
            loaders[i] = loader;

            final int r = RANDOM.nextInt(Math.round(UserInterfaceService.UI_HEIGHT/2)) + STAR_SIZE/2; //radius of rotation
            final double a = RANDOM.nextFloat() * 2 * Math.PI; //starting angle
            final float s = RANDOM.nextFloat() / 50; //speed at which planets orbit

            //a copy, so that the recolored texture doesn't end up in the shared atlas
            TextureRegion tr = new TextureRegion(GdxGame.getTextureAtlasService()
                    .findEnvironmentRegion(World.getType(world.index)));

            PaletteService.recolorTextureRegion(tr, PaletteService.getPalette("environment"), world.palette);
            planetTextures.add(tr.getTexture());

            final Image planet = new Image(tr) {
                @Override
                public void act(float delta) {
                    super.act(delta);
                    //the widest orbit just fits between the edges of the screen, the title and the buttons
                    float widest = UserInterfaceService.UI_HEIGHT / 2 + STAR_SIZE / 2;
                    float stretchX = Math.min(1, (table.getWidth() - getWidth()) / 2 / widest),
                            stretchY = Math.min(0.5f, (getSystemHeight() - getHeight()) / 2 / widest);
                    float cX = table.getWidth() / 2 + r * stretchX * (float) Math.cos(TimeService.getTime() * s + a),
                            cY = getSystemY() + r * stretchY * (float) Math.sin(TimeService.getTime() * s + a);
                    setPosition(Math.round(cX - getWidth() / 2), Math.round(cY - getHeight() / 2));
                }
            };
            planet.addListener(new ClickListener() {
                @Override
                public void clicked(InputEvent event, float x, float y) {
                    super.clicked(event, x, y);
                    Dialog dialog = new Dialog(planet.getName(), GdxGame.getUiService().getSkin()) {
                        @Override
                        protected void result(Object object) {
                            if(object.equals(0)){
                                //Travel to the destination
                                World.CURRENT = loader.world;
                                loading = loader;
                                GdxGame.getAudioService().fadeOut(0.5f);
                                Thread thread = new Thread(loading);
                                thread.start();
                                title.setText("Please wait...");
                                title.pack();
                                title.setX(Math.round((table.getWidth() - title.getWidth()) / 2));
                            }
                            //remove dialog
                            remove();
                        }
                    };
                    dialog.setBounds(
                            MathUtils.clamp(planet.getX() + planet.getWidth() / 2, 0, table.getWidth() - DIALOG_WIDTH),
                            Math.max(planet.getY() + planet.getHeight() / 2 - DIALOG_HEIGHT, 0),
                            DIALOG_WIDTH, DIALOG_HEIGHT);

                    String text =
                            "Type:  " + World.getType(loader.world.index).replace("planet_", "").toUpperCase() + '\n' +
                                    "Gravity:  " + loader.world.getGravityLabel() + '\n' +
                                    "Atmosphere:  " + Math.round(loader.world.atmosphere * 100) + '%';
                    dialog.text(text).button("Travel", 0).button("Return", 1);
                    GdxGame.getUiService().getStage().addActor(dialog);
                }
            });
            float variance = 1 - loader.area / World.AVG_AREA;
            variance *= 32;
            float planetSize = planet.getDrawable().getMinWidth() * (2.25f + variance);
            planet.setSize(planetSize, planetSize);
            world.setName(ConversionService.toString(loader.seed));
            planet.setName("Planet " + world.getName());
            system.addActor(planet);
        }

        //a paler shade of the first planet's sky, so that the planets stand out
        float[] hsv = loaders[0].world.palette[7].toHsv(new float[3]);
        hsv[1] = 0.2f;
        final Color color = new Color(1, 1, 1, 1).fromHsv(hsv);
        star = new Actor() {
            final Animation<TextureRegion> animation = getStarAnimation();

            @Override
            public void draw(Batch batch, float parentAlpha) {
                batch.setColor(color);
                batch.draw(animation.getKeyFrame(TimeService.getTime()), getX(), getY(), getWidth(), getHeight());
                batch.setColor(Color.WHITE);
            }
        };
        star.setSize(STAR_SIZE, STAR_SIZE);
        star.setTouchable(Touchable.disabled);
        star.setName("Star");
        system.addActor(star);

        GdxGame.fadeColor = loaders[0].world.palette[7];
    }

    private void createButtons() {
        //Adds the listeners to each button so that they take the player to the proper menu
        buttonNew = new ImageButton(GdxGame.getUiService().getSkin());
        buttonNew.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                GdxGame.getAudioService().playSound("select");
                DataService.clearSeed();
                goToScreen(new TravelScreen());
            }
        });
        buttonNew.add(new Image(new TextureRegionDrawable(GdxGame.getTextureAtlasService().findUIRegion("icon_new"))));
        buttonNew.add("New System").padLeft(6);
        buttonNew.setName("New Button");

        buttonSettings = new ImageButton(GdxGame.getUiService().getSkin());
        buttonSettings.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                GdxGame.getAudioService().playSound("select");
                goToScreen(new OptionsMenu());
            }
        });
        buttonSettings.add(new Image(new TextureRegionDrawable(GdxGame.getTextureAtlasService().findUIRegion("icon_settings"))));
        buttonSettings.add("Options").padLeft(6);
        buttonSettings.setName("Settings Button");

        buttonStats = new ImageButton(GdxGame.getUiService().getSkin());
        buttonStats.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if(menu.hasParent()) {
                    GdxGame.getAudioService().playSound("select");
                    GdxGame.getAudioService().setVolume(1f);
                    menu.remove();
                    GdxGame.getUiService().getStage().setKeyboardFocus(table);
                } else {
                    menu.setTouchable(Touchable.childrenOnly);
                    menu.addAction(Actions.fadeIn(0.6f));
                    table.addActor(menu);
                    GdxGame.getUiService().getStage().setKeyboardFocus(menu);
                }
            }
        });
        buttonStats.add(new Image(new TextureRegionDrawable(GdxGame.getTextureAtlasService().findUIRegion("icon_stats"))));
        buttonStats.add("Information").padLeft(6);
        buttonStats.setName("Stats Button");

        menu.addListener(new InputListener() {
            @Override
            public boolean keyUp(InputEvent event, int keycode) {
                if(keycode == Input.Keys.BACK || keycode == Input.Keys.ESCAPE
                        || keycode == ControllerService.getInput("back") || keycode == ControllerService.getInput("start"))
                    buttonStats.toggle();
                event.stop();   //otherwise the star map would also ask to exit the game
                return true;
            }
        });

        buttonBar = new Table();
        for(ImageButton b : new ImageButton[]{buttonNew, buttonSettings, buttonStats})
            buttonBar.add(b).size(BUTTON_WIDTH, BUTTON_HEIGHT).expandX();
        table.addActor(buttonBar);
    }

    @Override
    public void render(float delta) {
        //sort the actors based on y-position
        system.getChildren().sort(new PlanetComparator());
        super.render(delta);

        if(loading != null) {
            table.setTouchable(Touchable.disabled);
            if(loading.getProgress() >= 1 && !GdxGame.isLeaving()) goToScreen(new GameScreen(loading.world));
        }
    }

    @Override
    public void dispose() {
        super.dispose();
        for(Texture texture : planetTextures)
            texture.dispose();
        planetTextures.clear();
        //the planet that the player lands on belongs to the game screen from here on
        for(WorldLoader loader : loaders)
            if(loader != loading) loader.world.entityAtlas.dispose();
    }

    private Animation<TextureRegion> getStarAnimation() {
        return new Animation<TextureRegion>(0.2f, GdxGame.getTextureAtlasService().findEnvironmentRegions("star"), Animation.PlayMode.LOOP);
    }

    private void createPauseMenu() {
        menu.clearChildren();
        items.clear();
        menu.setBackground(new TextureRegionDrawable(new TextureRegion(GdxGame.getTextureAtlasService().findUIRegion("pauseMenu"))));
        menu.setBounds(8, BAR_HEIGHT, GdxGame.getUiService().getStage().getWidth() - 16, GdxGame.getUiService().getStage().getHeight() - BAR_HEIGHT);
        menu.setName("Pause Menu");
        menu.setLayoutEnabled(false);
        if(!menu.hasParent()) menu.setTouchable(Touchable.disabled); //it may be open when the screen folds
        final float menuBorder =  15f;
        final float menuBreak = menu.getWidth() / 4f;

        String head = "System " + ConversionService.toString(DataService.getSeed());
        Label menuHeader = new Label(head, GdxGame.getUiService().getSkin(), "title", PaletteService.getPalette("ui")[1]);
        menuHeader.setPosition(menuBreak + menuBorder*2, menu.getHeight() - menuHeader.getHeight() - menuBorder);
        menuHeader.setTouchable(Touchable.disabled);
        menu.addActor(menuHeader);

        TextButton buttonBack = new TextButton("Back", GdxGame.getUiService().getSkin());
        buttonBack.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                buttonStats.toggle();
            }
        });
        buttonBack.setSize(96, 48);
        buttonBack.setPosition(menu.getWidth() - buttonBack.getWidth() - menuBorder,
                menu.getHeight() - buttonBack.getHeight() - menuBorder);
        menu.addActor(buttonBack);

        Label.LabelStyle style = new Label.LabelStyle(GdxGame.getUiService().getBodyFont(), Color.WHITE);
        final int lines = 5;
        final float labelHeight = GdxGame.getUiService().getBodyFont().getLineHeight() * lines;
        final int rows = Math.max(1, (int) (menuHeader.getY() / labelHeight)); //the rest goes into the next column
        for(int i = 0; i< loaders.length; i++) {
            WorldLoader loader = loaders[i];
            final String name = "Planet " + loader.world.getName();
            Label label = new Label(name + '\n' +
                    "  Type: " + World.getType(loader.world.index).replace("planet_", "").toUpperCase() + '\n' +
                    "  Gravity: " + loader.world.getGravityLabel() + '\n' +
                    "  Atmosphere: " + Math.round(loader.world.atmosphere * 100) + '%', style);
            float x = menuHeader.getX() + i / rows * (menuBreak + 2 * menuBorder),
                    y = menuHeader.getY() - labelHeight * (i % rows + 1);
            label.addListener(new ClickListener(){
                @Override
                public void clicked(InputEvent event, float x, float y) {
                    super.clicked(event, x, y);
                    ((ImageButton) GdxGame.getUiService().getStage().getRoot().findActor("Stats Button")).toggle();
                    Image planet = GdxGame.getUiService().getStage().getRoot().findActor(name);
                    Vector2 center = GdxGame.getUiService().getStage().stageToScreenCoordinates(
                            new Vector2(planet.getX() + planet.getWidth()/2, planet.getY() + planet.getHeight()/2));
                    Gdx.input.setCursorPosition(Math.round(center.x), Math.round(center.y));
                }

            });
            label.setPosition(x, y);
            menu.addActor(label);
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
        for (int n = 0; n < items.size; n++) {
            Actor item = items.get(n);
            item.setPosition(inv.getX(), inv.getY() - item.getHeight() * (n + 2));
            menu.addActor(item);
        }

    }

    private void addItemActor(final String key) {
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
	
	@Override
	void goToPreviousScreen() {
		Dialog exitDialog = new Dialog("Exit Game", GdxGame.getUiService().getSkin()) {
			@Override
			protected void result(Object object) {
				if(object.equals(0))
					Gdx.app.exit();
				remove();
			}
			
		};
		exitDialog.text("Are you sure you want \n to exit the game?").button("Yes", 0).button("No", 1);
		exitDialog.setSize(DIALOG_WIDTH, DIALOG_HEIGHT);
		exitDialog.setPosition((GdxGame.getUiService().getStage().getWidth() - exitDialog.getWidth()) / 2,
                (GdxGame.getUiService().getStage().getHeight() - exitDialog.getHeight()) /2);
		GdxGame.getUiService().getStage().addActor(exitDialog);
	}

    private class PlanetComparator implements Comparator<Actor> {
        @Override
        public int compare(Actor a1, Actor a2) {
            float cY1 = a1.getY() + a1.getHeight() / 2,
                    cY2 = a2.getY() + a2.getHeight() / 2;
            if(cY1 < cY2) return 1;
            else if(cY1 == cY2) return 0;
            else return -1;
        }
    }
}
