package com.shdwfghtr.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Array;
import com.shdwfghtr.asset.DataService;
import com.shdwfghtr.asset.TextureAtlasService;
import com.shdwfghtr.asset.TimeService;
import com.shdwfghtr.asset.TimeService.MenuTimer;
import com.shdwfghtr.asset.UserInterfaceService;
import com.shdwfghtr.entity.Player;
import com.shdwfghtr.explore.Atmosphere;
import com.shdwfghtr.explore.Cheats;
import com.shdwfghtr.explore.GameState;
import com.shdwfghtr.explore.GdxGame;
import com.shdwfghtr.explore.Sector;
import com.shdwfghtr.explore.World;
import com.shdwfghtr.screens.GameScreen;
import com.shdwfghtr.asset.Text;
import java.util.Locale;

/** The pause menu on a planet: the player, the planet, and a map of the rooms that have been explored. */
public class PlanetMenuTable extends PauseMenuTable {
    private static final float FADE = 0.6f,
            TIP_GAP = 6; //over and under the tip

    private final GameScreen gameScreen;
    private final World world;
    private Image[][] mapImages;
    private UpgradeList upgrades;
    private final TipLabel tip = new TipLabel(); //another one each time the player pauses
    private Label title, facts; //the planet's name, and what it's like
    private float listLift; //how far the map has to be up to clear the list under it
    private float mapLift; //how far it is moved up, which can be further for the tip
    private Actor route; //only in a test build
    private boolean open = false;
    private TextButton buttonResume, buttonCheats; //no cheats button unless this is a test build
    private CheatTable cheats;

    public PlanetMenuTable(GameScreen gameScreen) {
        this.gameScreen = gameScreen;
        this.world = gameScreen.world;
    }

    /** Makes the menu again for the size of the stage. */
    public void build(Stage stage) {
        reset(0, 0, stage.getWidth(), stage.getHeight() - HUDTable.HEIGHT - 1);
        Label header = addHeader(world.getDesignation());
        title = header;

        buttonResume = addCloseButton(Text.get("pause.resume"));
        buttonResume.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                gameScreen.setState(GameState.PLAY);
            }
        });
        if(Cheats.available) addCheats(buttonResume);

        Atmosphere air = world.getAtmosphere();
        String effect = air.getEffect();
        facts = new Label("  " + Text.get("planet.type", World.getTypeName(world.index).toUpperCase(Locale.ROOT)) + '\n' +
                "  " + Text.get("planet.gravity", world.getGravityLabel()) + '\n' +
                "  " + Text.get("planet.atmosphere", air.getName()) + (effect == null ? "" : "\n  " + effect),
                new Label.LabelStyle(GdxGame.getUiService().getBodyFont(), Color.WHITE));
        //at the bottom, because a tall planet's map reaches up to where there's room for only three lines
        //a short screen has less room under the map, so the text sits lower there
        boolean isShort = stage.getHeight() < UserInterfaceService.UI_HEIGHT;
        facts.setPosition(header.getX(), getY() + (isShort ? 6 : BORDER));
        addActor(facts);
        upgrades = new UpgradeList(world, true);
        upgrades.setPosition(header.getX() + 215, facts.getY()); //low, so that it's under the map
        addActor(upgrades);
        //there, the map also moves up if the list would cover it, but never over the title
        mapLift = 0;
        listLift = 0;
        if(isShort)
            listLift = Math.max(0, Math.min(upgrades.getTop() - getMapY(0), header.getY() - getMapY(world.getHeight())));

        //adds an image representation of each sector
        mapImages = new Image[world.getHeight()][world.getWidth()];
        route = null;
        for(Sector[] array : world.sectorMap)
            for(Sector sector : array) {
                TextureRegion region = sector.isExplored() ? world.sectorAtlas.findRegion(sector.name) : null;
                if(region == null) region = world.sectorAtlas.findRegion(TextureAtlasService.UNEXPLORED);
                addMapImage(region, sector.getXi(), sector.getYi()).setTouchable(Touchable.disabled);
                sector.setExplored(world, DataService.isExplored(world, sector)); //this calls setMapImage
            }

        if(Cheats.available) addRoute();
        addActor(tip);
        addPlayer();
        placeMap();
        if(open) fill();
    }

    /** What a keyboard or gamepad can choose between: the buttons, then the items to switch on or off. */
    public void addChoices(Array<Actor> choices) {
        choices.add(buttonResume);
        if(buttonCheats != null) {
            choices.add(buttonCheats);
            if(cheats.hasParent()) choices.addAll(cheats.getChildren());
        }
        addItemChoices(choices);
    }

    public void open(Stage stage) {
        open = true;
        setTouchable(Touchable.childrenOnly);
        clearActions();
        addAction(Actions.sequence(Actions.alpha(0), Actions.fadeIn(FADE)));
        stage.addActor(this);
        tip.change();
        placeMap();
        fill();
    }

    /** Puts the map and the tip under it where they belong. A tall planet's map is moved up to make room for the tip,
     *  but never over the planet's name or the Resume button. Without enough room, the tip is left out. */
    private void placeMap() {
        mapLift = 0;
        float ceiling = title.getY();
        if(getMapX(world.getWidth()) > buttonResume.getX()) ceiling = Math.min(ceiling, buttonResume.getY());
        float width = getWidth() - getBreak() - BORDER * 2;
        tip.setWidth(width);
        tip.setSize(width, tip.getPrefHeight());
        float lift = liftForTip(getMapY(0), getMapY(world.getHeight()), Math.max(facts.getTop(), upgrades.getTop()),
                ceiling, tip.getHeight(), listLift);
        tip.setShown(lift >= 0);
        mapLift = lift >= 0 ? lift : listLift;
        tip.setPosition(getBreak() + BORDER, Math.round(getMapY(0) - TIP_GAP - tip.getHeight()));

        for(int yi = 0; yi < mapImages.length; yi++)
            for(Image image : mapImages[yi])
                image.setY(getMapY(yi));
        if(route != null) route.setY(getMapY(0));
    }

    /** How far the map has to be moved up for the tip to fit between it and the text below. It's never less than the
     *  lift that the map has anyway, and -1 if there's no room.
     *  @param mapBottom where the map starts, and mapTop where it ends, before any lift
     *  @param floor the top of the text below
     *  @param ceiling how high the map may reach */
    static float liftForTip(float mapBottom, float mapTop, float floor, float ceiling, float tipHeight, float lift) {
        float needed = floor + TIP_GAP * 2 + tipHeight - mapBottom;
        if(needed <= lift) return lift;
        return needed <= ceiling - mapTop ? needed : -1;
    }

    public void close() {
        open = false;
        setTouchable(Touchable.disabled);
        clearActions();
        addAction(Actions.fadeOut(FADE));
        TimeService.addTimer(new MenuTimer(FADE){
            @Override
            public boolean onCompletion() {
                if(!open) remove(); //the player may have paused again already
                return true;
            }
        });
        Image image = getPlayerImage();
        image.clear();
        image.setColor(Color.WHITE);
    }

    private void fill() {
        //the player's place on the map blinks
        getPlayerImage().addAction(Actions.forever(Actions.sequence(Actions.fadeOut(0.3f), Actions.fadeIn(0.2f))));
        showItems();
        upgrades.refresh();
    }

    /** The room on the map that the player is in. */
    private Image getPlayerImage() {
        Sector sector = world.getSector(Player.CURRENT.getCenter());
        return mapImages[sector.getYi()][sector.getXi()];
    }

    /** Shows a room that has just been explored. */
    public void setMapImage(String name, int xi, int yi) {
        TextureRegion region = world.sectorAtlas.findRegion(name);
        if(region != null) {
            mapImages[yi][xi].remove();
            addMapImage(region, xi, yi);
        }
    }

    /** For testing: the way that the planet's signs show, on top of the map. */
    private void addRoute() {
        route = new Actor() {
            @Override
            public void draw(Batch batch, float parentAlpha) {
                if(Cheats.showsRoute()) world.signs.drawRoute(batch, getX(), getY());
            }
        };
        route.setPosition(getMapX(0), getMapY(0));
        route.setTouchable(Touchable.disabled);
        addActor(route);
    }

    private float getMapX(int xi) {
        return getBreak() + (getWidth() - getBreak()) / 2 + (xi - world.getWidth()/2) * Sector.WIDTH;
    }

    private float getMapY(int yi) {
        return getY() + getHeight() / 2 + (yi - world.getHeight() / 2) * Sector.HEIGHT + mapLift;
    }

    private Image addMapImage(TextureRegion region, int xi, int yi) {
        Image image = new Image(region);
        image.setPosition(getMapX(xi), getMapY(yi));
        mapImages[yi][xi] = image;
        if(route == null) addActor(image);
        else addActorBefore(route, image);
        return image;
    }

    /** Adds a button below the given one, which opens and closes the panel of cheats. */
    private void addCheats(Actor above) {
        final CheatTable panel = new CheatTable(gameScreen);
        cheats = panel;
        TextButton button = new TextButton("", GdxGame.getUiService().getSkin()) {
            @Override
            public void act(float delta) {
                super.act(delta);
                setText(Text.get(Cheats.anyActive() ? "cheats.title_on" : "cheats.title"));
            }
        };
        button.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                if(!panel.remove()) addActor(panel);
            }
        });
        button.setBounds(above.getX(), above.getY() - above.getHeight() - 8, above.getWidth(), above.getHeight());
        addActor(button);
        buttonCheats = button;
        panel.setPosition(Math.round((getWidth() - panel.getWidth()) / 2), Math.round((getHeight() - panel.getHeight()) / 2));
    }
}
