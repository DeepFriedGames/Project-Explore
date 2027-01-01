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
import com.shdwfghtr.explore.LoreNames;
import com.shdwfghtr.explore.Atmosphere;
import com.shdwfghtr.explore.Cheats;
import com.shdwfghtr.explore.GameState;
import com.shdwfghtr.explore.GdxGame;
import com.shdwfghtr.explore.Sector;
import com.shdwfghtr.explore.World;
import com.shdwfghtr.screens.GameScreen;

/** The pause menu on a planet: the player, the planet, and a map of the rooms that have been explored. */
public class PlanetMenuTable extends PauseMenuTable {
    private static final float FADE = 0.6f;

    private final GameScreen gameScreen;
    private final World world;
    private Image[][] mapImages;
    private UpgradeList upgrades;
    private float mapLift; //how far the map is moved up to clear the list under it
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

        buttonResume = addCloseButton("Resume");
        buttonResume.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                gameScreen.setState(GameState.PLAY);
            }
        });
        if(Cheats.available) addCheats(buttonResume);

        Atmosphere air = world.getAtmosphere();
        Label label = new Label("  Type: " + LoreNames.planetType(world.index).toUpperCase() + '\n' +
                "  Gravity: " + world.getGravityLabel() + '\n' +
                "  Atmosphere: " + air + (air.effect == null ? "" : "\n  " + air.effect),
                new Label.LabelStyle(GdxGame.getUiService().getBodyFont(), Color.WHITE));
        //at the bottom, because a tall planet's map reaches up to where there's room for only three lines
        //a short screen has less room under the map, so the text sits lower there
        boolean isShort = stage.getHeight() < UserInterfaceService.UI_HEIGHT;
        label.setPosition(header.getX(), getY() + (isShort ? 6 : BORDER));
        addActor(label);
        upgrades = new UpgradeList(world, true);
        upgrades.setPosition(header.getX() + 215, label.getY()); //low, so that it's under the map
        addActor(upgrades);
        //there, the map also moves up if the list would cover it, but never over the title
        mapLift = 0;
        if(isShort)
            mapLift = Math.max(0, Math.min(upgrades.getTop() - getMapY(0), header.getY() - getMapY(world.getHeight())));

        //adds an image representation of each sector
        mapImages = new Image[world.getHeight()][world.getWidth()];
        route = null;
        for(Sector[] array : world.sectorMap)
            for(Sector sector : array) {
                TextureRegion region = sector.isExplored() ? world.sectorAtlas.findRegion(sector.name) : null;
                if(region == null) region = world.sectorAtlas.findRegion(TextureAtlasService.UNEXPLORED);
                addMapImage(region, sector.getXi(), sector.getYi()).setTouchable(Touchable.disabled);
                sector.setExplored(DataService.isExplored(sector)); //this calls setMapImage
            }

        if(Cheats.available) addRoute();
        addPlayer();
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
        fill();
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
                setText(Cheats.anyActive() ? "Cheats: ON" : "Cheats");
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
