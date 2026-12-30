package com.shdwfghtr.asset;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Cursor;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.kotcrab.vis.ui.VisUI;
import com.shdwfghtr.explore.Sector;

import java.util.HashMap;

/** Everything in front of the game: the stage for buttons and menus, how they look, the mouse cursor,
 *  and the messages that wait to be shown. */
public class UserInterfaceService implements Disposable {
    //A third of the normal PC window, which the interface is laid out for. The camera sets its own size.
    public static final int CAM_WIDTH = Sector.pWIDTH;
    public static final int CAM_HEIGHT = Sector.WIDTH * 10;
    //How big the interface is: 1 looks as it does in the normal PC window, 1.2 is a fifth bigger
    private static final float UI_ZOOM = 1f;
    //The least space the interface has for its layout, which is the size of the normal PC window.
    //This is scaled to fit the screen, and the longer side of the screen gets extra space. See UiViewport for small screens.
    public static final float UI_WIDTH = CAM_WIDTH * 3 / UI_ZOOM;
    public static final float UI_HEIGHT = CAM_HEIGHT * 3 / UI_ZOOM;
    /** Every page fits in a window of this size. The player can't make it smaller. */
    public static final int SMALLEST_WIDTH = 640, SMALLEST_HEIGHT = 480;
    /** For measuring text. It's shared, so use the answer before measuring anything else. */
    public static final GlyphLayout GLYPH = new GlyphLayout();

    private final Stage stage = new Stage(new UiViewport());
    private Skin skin; //only once everything is loaded
    private Texture pixel; //one white one, for drawing small shapes
    private final Array<String> messages = new Array<String>();
    /** How many times larger than the camera the desktop window is. The desktop launcher raises it on dense screens. */
    public static int windowScale = 3;

    private final HashMap<String, Cursor> cursors = new HashMap<String, Cursor>();
    private final Vector2 pointer = new Vector2();
    private String cursor = "";

    /** Scales the interface up with the screen, but never below one screen pixel for each of its own, because
     *  shrinking loses whole rows of the letters and maps. A screen that's too small gets less space instead. */
    static class UiViewport extends ExtendViewport {
        UiViewport() {
            super(UI_WIDTH, UI_HEIGHT);
        }

        @Override
        public void update(int screenWidth, int screenHeight, boolean centerCamera) {
            setMinWorldWidth(Math.min(UI_WIDTH, screenWidth));
            setMinWorldHeight(Math.min(UI_HEIGHT, screenHeight));
            super.update(screenWidth, screenHeight, centerCamera);
        }
    }

    public UserInterfaceService() {
        Gdx.input.setInputProcessor(stage);
    }

    public void loadSkin() {
        skin = new Skin(Gdx.files.internal("skin/neutralizer-ui.json"));

        //vis-ui 1.5.9 is made for libGDX 1.14.1 and would warn about 1.14.2, which only fixes bugs
        VisUI.setSkipGdxVersionCheck(true);
        if(!VisUI.isLoaded()) VisUI.load(skin);

        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixmap.setColor(1, 1, 1, 1);
        pixmap.fill();
        pixel = new Texture(pixmap);
        pixmap.dispose();
    }

    public Texture getPixel() {
        return pixel;
    }

    public Stage getStage() {
        return stage;
    }

    public Skin getSkin() {
        return skin;
    }

    public BitmapFont getBodyFont() {
        return skin.getFont("font");
    }

    public BitmapFont getHeaderFont() {
        return skin.getFont("title");
    }

    /** Messages are shown at the top of the screen, one after the other. */
    public void addMessage(String message) {
        messages.add(message);
    }

    /** How many are waiting, with the one that's shown now. */
    public int getMessageCount() {
        return messages.size;
    }

    public boolean hasMessage() {
        return messages.size > 0;
    }

    /** The message to show now. */
    public String getMessage() {
        return messages.first();
    }

    public void removeMessage() {
        messages.removeIndex(0);
    }

    /** Drops the messages that are still waiting. */
    public void clearMessages() {
        messages.clear();
    }

    /** Changes the cursor if it is over a touchable interface. */
    public void updateCursor() {
        pointer.set(Gdx.input.getX(), Gdx.input.getY());
        pointer.set(stage.screenToStageCoordinates(pointer));
        Actor hit = stage.hit(pointer.x, pointer.y, true);
        if (hit != null && hit.isTouchable() && hit.isVisible())
            setCursor("hand");
        else
            setCursor("arrow");
    }

    private void setCursor(String name) {
        if(cursor.equals(name)) return;

        cursor = name;
        if(!cursors.containsKey(name)) {
            Pixmap pixmap = new Pixmap(Gdx.files.internal("cursor/" + name + ".png"));
            cursors.put(name, Gdx.graphics.newCursor(pixmap, 0, 0));
            pixmap.dispose();
        }
        Gdx.graphics.setCursor(cursors.get(name));
    }

    @Override
    public void dispose() {
        if(skin != null) skin.dispose();
        if(pixel != null) pixel.dispose();
        stage.dispose();
    }
}
