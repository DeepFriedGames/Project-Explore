package com.shdwfghtr.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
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
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.IntArray;
import com.shdwfghtr.asset.ControllerService;
import com.shdwfghtr.asset.ConversionService;
import com.shdwfghtr.asset.DataService;
import com.shdwfghtr.asset.PaletteService;
import com.shdwfghtr.asset.TimeService;
import com.shdwfghtr.asset.UserInterfaceService;
import com.shdwfghtr.explore.Atmosphere;
import com.shdwfghtr.explore.GdxGame;
import com.shdwfghtr.explore.PlanetMaker;
import com.shdwfghtr.explore.PlanetNames;
import com.shdwfghtr.explore.StarType;
import com.shdwfghtr.asset.InventoryService;
import com.shdwfghtr.explore.Economy;
import com.shdwfghtr.explore.StarDeal;
import com.shdwfghtr.explore.Upgrade;
import com.shdwfghtr.ui.UpgradeList;
import com.shdwfghtr.explore.World;
import com.shdwfghtr.explore.WorldLoader;
import com.shdwfghtr.ui.ExitGameDialog;
import com.shdwfghtr.ui.PauseMenuTable;
import com.shdwfghtr.ui.TapOutside;
import com.shdwfghtr.ui.TipLabel;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.Random;
import java.util.Set;
import com.shdwfghtr.asset.Text;
import java.util.Locale;

/**
 * This screen allows the player to move a ship about a galaxy and chose star systems to explore.
 * These star systems will have loaders to explore which will take the player to the game screen.
 */
public class TravelScreen extends Menu implements Selector.Screen {
    private static final Random RANDOM = new Random(DataService.getSeed());
    private static final float DIALOG_WIDTH = 240, DIALOG_HEIGHT = 144;
    private static final float COLUMN_WIDTH = 312; //of the Information page
    private static final PlanetMaker MAKER = new PlanetMaker(); //one for every star map, so only one thread is at it

    private final PauseMenuTable menu = new PauseMenuTable();
    private final Array<Texture> planetTextures = new Array<Texture>();

    private final Group system = new Group(); //the star and its planets, which are always behind the rest
    private Actor star;
    private Label title;
    private Table buttonBar;
    private TipLabel tip;
    private Selector selector;
    private Actor menuCloseButton;
    private final Array<Actor> planetLabels = new Array<Actor>(); //on the Information page
    private ImageButton buttonNew, buttonCollective, buttonSettings, buttonStats;
    private WorldLoader[] loaders;
    private WorldLoader[] byOrbit; //the same planets, the closest to the star first
    private WorldLoader loading;
    private boolean newSystem; //made just now
    private static final int BUTTON_WIDTH = 150, BUTTON_HEIGHT = 48, BAR_HEIGHT = BUTTON_HEIGHT + 8, TITLE_HEIGHT = 40;
    private static final int STAR_SIZE = 256;

    public TravelScreen() {
        super("");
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
            newSystem = true;
        }

        GdxGame.getAudioService().setMusic("Intro");
        GdxGame.getAudioService().setVolume(1); //a beaten boss may have been fading it out
        DataService.deliverPurchase(); //in case the game closed while buying

        headerText = "";
        super.show();
        table.addActor(system);

        title = new Label(Text.get("star_map.title"), new Label.LabelStyle(GdxGame.getUiService().getHeaderFont(), Color.WHITE));
        title.setTouchable(Touchable.disabled);
        table.addActor(title);

        createStarSystem();
        MAKER.readRooms(); //every planet needs them
        tip = new TipLabel(); //over the planets, and under the buttons and the Information page
        tip.change();
        table.addActor(tip);
        createButtons();
        selector = new Selector(this) { //for keyboard and gamepad
            @Override
            boolean isSpreadOut(Actor actor) {
                return actor.getParent() == system; //the planets, over the row of buttons
            }
        };
        if(DataService.hasSaveNotice()) showSaveNotice();
    }

    private void showSaveNotice() {
        Dialog dialog = new Dialog(Text.get("old_save.title"), GdxGame.getUiService().getSkin()) {
            @Override
            protected void result(Object object) {
                DataService.clearSaveNotice();
            }
        };
        dialog.text(Text.get("old_save.message")).button(Text.get("common.ok"), 0).key(Input.Keys.ENTER, 0);
        dialog.show(GdxGame.getUiService().getStage());
        TapOutside.closes(dialog);
    }

    @Override
    public void resize(int width, int height) {
        super.resize(width, height);

        star.setPosition((table.getWidth() - star.getWidth()) / 2, getSystemY() - star.getHeight() / 2);
        title.setPosition(Math.round((table.getWidth() - title.getWidth()) / 2),
                Math.round(table.getHeight() - (TITLE_HEIGHT + title.getHeight()) / 2));
        buttonBar.setBounds(0, 0, table.getWidth(), BAR_HEIGHT);
        tip.setWidth(table.getWidth() - 32);
        tip.setBounds(16, BAR_HEIGHT + 12, table.getWidth() - 32, tip.getPrefHeight());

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
        final StarType starType = StarType.of(DataService.getSeed());
        int num_worlds = RANDOM.nextInt(4) + 3;
        loaders = new WorldLoader[num_worlds];
        IntArray types = new IntArray();
        final int[] radii = new int[num_worlds];
        for(int i = 0; i < num_worlds; i++) {
            final WorldLoader loader = new WorldLoader();

            loader.seed = Math.abs(RANDOM.nextLong());
            loader.width = RANDOM.nextInt(World.MAX_WIDTH - World.MIN_WIDTH) + World.MIN_WIDTH;
            loader.height = Math.round(World.AVG_AREA / loader.width);
            loader.area = loader.width * loader.height;
            loader.charMap = new char[loader.height][loader.width];
            loader.maxSectors = Math.round(loader.area * World.DENSITY);

            World world = new World(loader.width, loader.height);
            world.index = World.pickType(RANDOM.nextInt(World.NUM_INDICES), types, num_worlds - i);
            types.add(world.index);
            world.palette = PaletteService.planetPalette(World.getType(world.index), RANDOM.nextFloat(), starType);
            world.gravity = World.getGravity(world.index);
            RANDOM.nextFloat(); //not used any more, but without it the rest of every star system would change
            //the air used to be a percentage made here. It comes from the planet's type now, but the numbers are
            //still drawn, so that star systems stay the same
            float unused = 0;
            while(unused <= 0)
                unused = (float) RANDOM.nextGaussian() * 0.5f + 1.0f;
            loader.world = world;
            loaders[i] = loader;

            final int r = RANDOM.nextInt(Math.round(UserInterfaceService.UI_HEIGHT/2)) + STAR_SIZE/2; //radius of rotation
            radii[i] = r;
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
                    MAKER.make(loader); //so that it's likely ready by the time the player has read about it
                    Dialog dialog = new Dialog(loader.world.getDesignation(), GdxGame.getUiService().getSkin()) {
                        @Override
                        protected void result(Object object) {
                            if(object.equals(0)){
                                travel(loader);
                            }
                            //remove dialog
                            remove();
                        }
                    };

                    Atmosphere air = loader.world.getAtmosphere();
                    String effect = air.getEffect();
                    String text =
                            Text.get("planet.type", World.getTypeName(loader.world.index).toUpperCase(Locale.ROOT)) + '\n' +
                                    Text.get("planet.gravity", loader.world.getGravityLabel()) + '\n' +
                                    Text.get("planet.atmosphere", air.getName()) + (effect == null ? "" : "\n" + effect);
                    dialog.text(text);
                    dialog.getContentTable().add(new UpgradeList(loader.world, true)).top().padLeft(12);
                    dialog.button(Text.get("planet.travel"), 0).button(Text.get("planet.return"), 1);
                    float width = Math.max(DIALOG_WIDTH, dialog.getPrefWidth() + 24), height = Math.max(DIALOG_HEIGHT, dialog.getPrefHeight());
                    dialog.setBounds(
                            MathUtils.clamp(planet.getX() + planet.getWidth() / 2, 0, table.getWidth() - width),
                            Math.max(planet.getY() + planet.getHeight() / 2 - height, 0),
                            width, height);
                    GdxGame.getUiService().getStage().addActor(dialog);
                    TapOutside.closes(dialog);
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

        dealUpgrades();

        //the planets are named after their star, from the inside out
        byOrbit = new WorldLoader[num_worlds];
        String[] designations = PlanetNames.of(DataService.getSeed(), num_worlds);
        int[] places = PlanetNames.places(radii);
        for(int i = 0; i < num_worlds; i++) {
            loaders[i].world.setDesignation(designations[places[i]]);
            byOrbit[places[i]] = loaders[i];
        }

        star = new Actor() {
            final Animation<TextureRegion> animation = getStarAnimation();

            @Override
            public void draw(Batch batch, float parentAlpha) {
                batch.setColor(starType.picture);
                batch.draw(animation.getKeyFrame(TimeService.getTime()), getX(), getY(), getWidth(), getHeight());
                batch.setColor(Color.WHITE);
            }
        };
        star.setSize(STAR_SIZE, STAR_SIZE);
        star.setTouchable(Touchable.disabled);
        star.setName("Star");
        system.addActor(star);

        GdxGame.fadeColor = starType.picture;
    }

    /** Says which upgrades are on which planet. A star system that the player already knew from before they were dealt
     *  stays as it was. */
    private void dealUpgrades() {
        if(DataService.getDeal().isEmpty()) {
            if(!newSystem && DataService.getPlanetsVisited() > 0) return;
            Upgrade.Stage[] stages = new Upgrade.Stage[loaders.length];
            for(int i = 0; i < stages.length; i++) stages[i] = Economy.getStage(loaders[i].world.index);
            Set<Upgrade> owned = EnumSet.noneOf(Upgrade.class);
            for(Upgrade upgrade : Upgrade.values())
                if(InventoryService.knows(upgrade)) owned.add(upgrade);
            DataService.setDeal(StarDeal.write(StarDeal.deal(DataService.getSeed(), stages, owned)));
        }
        Upgrade[][] deal = StarDeal.read(DataService.getDeal());
        for(int i = 0; i < loaders.length && i < deal.length; i++) loaders[i].world.upgrades = deal[i];
    }

    private void travel(final WorldLoader loader) {
        World.CURRENT = loader.world;
        loading = loader;
        GdxGame.getAudioService().fadeOut(0.5f);
        MAKER.make(loader);
        goToScreen(new GdxGame.Choice() {
            @Override
            public Screen choose() {
                if(loader.getProgress() < 1) return new LoadingScreen(loader);
                GameScreen game = new GameScreen(loader.world);
                game.remindOfReturn(); //the loading screen would have said it
                return game;
            }
        });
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
        buttonNew.add(Text.get("star_map.new_system")).padLeft(6);
        buttonNew.setName("New Button");

        buttonCollective = new ImageButton(GdxGame.getUiService().getSkin());
        buttonCollective.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                GdxGame.getAudioService().playSound("select");
                goToScreen(new CollectiveScreen());
            }
        });
        buttonCollective.add(new Image(GdxGame.getTextureAtlasService().getEmblemRegion())).size(16);
        buttonCollective.add(Text.get("star_map.collective")).padLeft(6);
        buttonCollective.setName("Collective Button");

        buttonSettings = new ImageButton(GdxGame.getUiService().getSkin());
        buttonSettings.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                GdxGame.getAudioService().playSound("select");
                goToScreen(new OptionsMenu());
            }
        });
        buttonSettings.add(new Image(new TextureRegionDrawable(GdxGame.getTextureAtlasService().findUIRegion("icon_settings"))));
        buttonSettings.add(Text.get("star_map.options")).padLeft(6);
        buttonSettings.setName("Settings Button");

        buttonStats = new ImageButton(GdxGame.getUiService().getSkin());
        buttonStats.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if(menu.hasParent()) {
                    GdxGame.getAudioService().playSound("select");
                    GdxGame.getAudioService().setVolume(1f);
                    menu.remove();
                    selector.choose(buttonStats); //rather than what was chosen on the page
                    GdxGame.getUiService().getStage().setKeyboardFocus(table);
                } else {
                    menu.setTouchable(Touchable.childrenOnly);
                    menu.addAction(Actions.fadeIn(0.6f));
                    table.addActor(menu);
                    GdxGame.getUiService().getStage().setKeyboardFocus(menu);
                    //so that the mouse wheel moves the list of planets, where it's one that scrolls
                    GdxGame.getUiService().getStage().setScrollFocus(menu.findActor("Planet List"));
                }
            }
        });
        buttonStats.add(new Image(new TextureRegionDrawable(GdxGame.getTextureAtlasService().findUIRegion("icon_stats"))));
        buttonStats.add(Text.get("star_map.information")).padLeft(6);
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
        for(ImageButton b : new ImageButton[]{buttonNew, buttonCollective, buttonSettings, buttonStats})
            buttonBar.add(b).size(BUTTON_WIDTH, BUTTON_HEIGHT).expandX();
        table.addActor(buttonBar);
    }

    @Override
    public void render(float delta) {
        //sort the actors based on y-position
        system.getChildren().sort(new PlanetComparator());
        super.render(delta);
    }

    @Override
    public void addChoices(Array<Actor> choices) {
        if(loading != null) return;
        if(menu.hasParent()) {
            choices.add(menuCloseButton);
            choices.addAll(planetLabels);
            return;
        }
        for(WorldLoader loader : loaders)
            choices.add(system.findActor("Planet " + loader.world.getName()));
        choices.add(buttonNew);
        choices.add(buttonCollective);
        choices.add(buttonSettings);
        choices.add(buttonStats);
    }

    @Override
    public void goBack() {
        if(menu.hasParent()) buttonStats.toggle();
        else if(loading == null) goToPreviousScreen(); //asks whether to exit, as Escape does
    }

    @Override
    public void dispose() {
        selector.close();
        MAKER.tossAllBut(loading);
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
        menu.reset(8, BAR_HEIGHT, GdxGame.getUiService().getStage().getWidth() - 16, GdxGame.getUiService().getStage().getHeight() - BAR_HEIGHT);
        menu.setLayoutEnabled(false);
        planetLabels.clear();
        if(!menu.hasParent()) menu.setTouchable(Touchable.disabled); //it may be open when the screen folds

        Label menuHeader = menu.addHeader(Text.get("star_map.system", ConversionService.toString(DataService.getSeed())));
        menuHeader.setTouchable(Touchable.disabled);

        menuCloseButton = menu.addCloseButton(Text.get("common.back"));
        menuCloseButton.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                buttonStats.toggle();
            }
        });

        Label.LabelStyle style = new Label.LabelStyle(GdxGame.getUiService().getBodyFont(), Color.WHITE);
        int lines = 5;
        for(WorldLoader loader : loaders)
            if(loader.world.upgrades != null) lines = Math.max(lines, loader.world.upgrades.length + 1);
        float factsWidth = 0;
        final float labelHeight = GdxGame.getUiService().getBodyFont().getLineHeight() * lines;
        //the rest goes into the next column. A small screen only has room for one, which scrolls
        boolean narrow = GdxGame.getUiService().getStage().getWidth() < UserInterfaceService.UI_WIDTH;
        final int rows = narrow ? loaders.length : Math.max(1, (int) (menuHeader.getY() / labelHeight));
        Group list = narrow ? new Group() : menu;
        float left = narrow ? 0 : menu.getContentX(), top = narrow ? labelHeight * rows + 4 : menuHeader.getY();
        for(int i = 0; i< loaders.length; i++) {
            WorldLoader loader = byOrbit[i];
            final String name = "Planet " + loader.world.getName(); //what its picture is called
            Label label = new Label(loader.world.getDesignation() + '\n' +
                    "  " + Text.get("planet.type", World.getTypeName(loader.world.index).toUpperCase(Locale.ROOT)) + '\n' +
                    "  " + Text.get("planet.gravity", loader.world.getGravityLabel()) + '\n' +
                    "  " + Text.get("planet.air", loader.world.getAtmosphere().getName()), style); //what it does is in the planet's own window
            float x = left + i / rows * COLUMN_WIDTH,
                    y = top - labelHeight * (i % rows) - 4;
            label.addListener(new ClickListener(){
                @Override
                public void clicked(InputEvent event, float x, float y) {
                    super.clicked(event, x, y);
                    ((ImageButton) GdxGame.getUiService().getStage().getRoot().findActor("Stats Button")).toggle();
                    Image planet = GdxGame.getUiService().getStage().getRoot().findActor(name);
                    Vector2 center = GdxGame.getUiService().getStage().stageToScreenCoordinates(
                            new Vector2(planet.getX() + planet.getWidth()/2, planet.getY() + planet.getHeight()/2));
                    Gdx.input.setCursorPosition(Math.round(center.x), Math.round(center.y));
                    selector.choose(planet); //the frame, for a keyboard or gamepad
                }

            });
            label.setPosition(x, y - label.getHeight());
            list.addActor(label);
            planetLabels.add(label);
            factsWidth = Math.max(factsWidth, label.getWidth());
        }

        for(int i = 0; i < loaders.length; i++) {
            UpgradeList upgrades = new UpgradeList(byOrbit[i].world, false);
            Actor label = planetLabels.get(i);
            upgrades.setPosition(label.getX() + factsWidth + 10, label.getY() + label.getHeight() - upgrades.getHeight());
            list.addActor(upgrades);
        }
        if(narrow) addScrollingList(list, top, menuHeader);

        menu.addPlayer();
        menu.showItems();
    }
	
    /** The planets of the Information page on a small screen, under its title. */
    private void addScrollingList(Group list, float height, Label header) {
        list.setSize(menu.getWidth() - menu.getContentX() - PauseMenuTable.BORDER, height);
        ScrollPane pane = new ScrollPane(list, GdxGame.getUiService().getSkin());
        pane.setFadeScrollBars(false);
        pane.setOverscroll(false, false);
        pane.setScrollingDisabled(true, false);
        float top = header.getY() - 8; //clear of the Back button
        float shown = Math.min(top - PauseMenuTable.BORDER, height);
        pane.setBounds(menu.getContentX(), top - shown, list.getWidth(), shown);
        pane.setName("Planet List");
        menu.addActor(pane);
    }

	@Override
	void goToPreviousScreen() {
		new ExitGameDialog().show(GdxGame.getUiService().getStage());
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
