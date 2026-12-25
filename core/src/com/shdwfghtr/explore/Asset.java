package com.shdwfghtr.explore;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Cursor;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.kotcrab.vis.ui.VisUI;
import com.shdwfghtr.asset.ControllerService;
import com.shdwfghtr.asset.InventoryService;
import com.shdwfghtr.asset.OptionsService;
import com.shdwfghtr.entity.Player;

import java.util.HashMap;
import java.util.Random;

public class Asset {
    //Global Resources
    private final Stage stage;
    private TextureAtlas uiAtlas, entityAtlas, environmentAtlas, bgAtlas, explosionAtlas;
    private Skin skin;

    public Asset() {
        this.stage = new Stage(new ExtendViewport(UI_WIDTH, UI_HEIGHT));
        Gdx.input.setInputProcessor(stage);
    }

    public void initializeResources() {
        uiAtlas = GdxGame.getAssetService().getResource("atlas/UI.atlas", TextureAtlas.class);
        bgAtlas = GdxGame.getAssetService().getResource("atlas/BG.atlas", TextureAtlas.class);
        environmentAtlas = GdxGame.getAssetService().getResource("atlas/Environment.atlas", TextureAtlas.class);
        entityAtlas = GdxGame.getAssetService().getResource("atlas/Entity.atlas", TextureAtlas.class);
        explosionAtlas = GdxGame.getAssetService().getResource("atlas/Explosions.atlas", TextureAtlas.class);

        skin = new Skin(Gdx.files.internal("skin/neutralizer-ui.json"));

        if(!VisUI.isLoaded()) VisUI.load(skin);
    }

    void dispose() {
        uiAtlas.dispose();
        entityAtlas.dispose();
        environmentAtlas.dispose();
        bgAtlas.dispose();
        skin.dispose();
        stage.dispose();

    }

    //Global static constants
    public static final Random RANDOM = new Random();
    public static final Vector2 VECTOR2	= new Vector2();
    public static final Rectangle RECTANGLE = new Rectangle();
    //A third of the normal PC window, which the interface is laid out for. The camera sets its own size.
    public static final int CAM_WIDTH = Sector.pWIDTH;
    public static final int CAM_HEIGHT = Sector.WIDTH * 10;
    //How big the interface is: 1 looks as it does in the normal PC window, 1.2 is a fifth bigger
    private static final float UI_ZOOM = 1f;
    //The least space the interface has for its layout, which is the size of the normal PC window.
    //This is scaled to fit the screen, and the longer side of the screen gets extra space.
    public static final float UI_WIDTH = CAM_WIDTH * 3 / UI_ZOOM;
    public static final float UI_HEIGHT = CAM_HEIGHT * 3 / UI_ZOOM;
    public static final float GRAVITY = 0.14f;
    public static final GlyphLayout GLYPH = new GlyphLayout();
    public static final GameCamera CAMERA = new GameCamera();
    public static final Array<String> MESSAGES = new Array<String>();

    public static TextureAtlas getUIAtlas() {
        return ((GdxGame) Gdx.app.getApplicationListener()).asset.uiAtlas;
    }

    public static TextureAtlas getEntityAtlas() {
        return ((GdxGame) Gdx.app.getApplicationListener()).asset.entityAtlas;
    }

    public static TextureAtlas getEnvironmentAtlas() {
        return ((GdxGame) Gdx.app.getApplicationListener()).asset.environmentAtlas;
    }

    public static TextureAtlas getExplosionAtlas() {
        return ((GdxGame) Gdx.app.getApplicationListener()).asset.explosionAtlas;
    }

    static TextureAtlas getBGAtlas() {
        return ((GdxGame) Gdx.app.getApplicationListener()).asset.bgAtlas;
    }

    public static Stage getStage() {
        return ((GdxGame) Gdx.app.getApplicationListener()).asset.stage;
    }

    public static BitmapFont getBodyFont() {
        return getSkin().getFont("font");
    }

    public static BitmapFont getHeaderFont() {
        return getSkin().getFont("title");
    }

    public static Skin getSkin() {
        return ((GdxGame) Gdx.app.getApplicationListener()).asset.skin;
    }

    public static void initialize() {
//	    resetData();
        Player.CURRENT = new Player();
        Player.load(Player.CURRENT);

        OptionsService.initialize();

        InventoryService.initialize();
        ControllerService.initialize();

    }

    static class Cursors {
        private static final HashMap<String, Cursor> CURSORS = new HashMap<String, Cursor>();
        private static String CURRENT = "";

        static void setCurrent(String name) {
            if(CURRENT.matches(name)) return;

            CURRENT = name;
            if(!CURSORS.containsKey(name)) {
                Pixmap pixmap = new Pixmap(Gdx.files.internal("cursor/" + name + ".png"));
                CURSORS.put(name, Gdx.graphics.newCursor(pixmap, 0, 0));
                pixmap.dispose();
            }
            Gdx.graphics.setCursor(CURSORS.get(name));
        }
    }
}
