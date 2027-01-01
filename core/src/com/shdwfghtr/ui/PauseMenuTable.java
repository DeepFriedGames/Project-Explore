package com.shdwfghtr.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Array;
import com.shdwfghtr.asset.DataService;
import com.shdwfghtr.asset.InventoryService;
import com.shdwfghtr.asset.UserInterfaceService;
import com.shdwfghtr.asset.PaletteService;
import com.shdwfghtr.entity.Player;
import com.shdwfghtr.explore.GdxGame;
import com.shdwfghtr.explore.ShortNumber;
import com.shdwfghtr.asset.Text;

/** What the menus on a planet and on the star map have in common: the player, with statistics and items, on the
 *  left, and a title and a button to close the menu on the right. */
public class PauseMenuTable extends Table {
    public static final float BORDER = 15;
    private static final float LINE = 4, //between the left part and the rest
            BUTTON_WIDTH = 96;

    private final Array<Actor> items = new Array<Actor>();
    private Actor inventory;
    private Label header;

    public PauseMenuTable() {
        setName("Pause Menu");
    }

    /** Empties the menu for a new size. After this, the parts can be added again. */
    public void reset(float x, float y, float width, float height) {
        clearChildren();
        items.clear();
        setBackground(new TextureRegionDrawable(GdxGame.getTextureAtlasService().findUIRegion("pauseMenu")));
        setBounds(x, y, width, height);
    }

    /** The width of the left part, with the player. */
    public float getBreak() {
        return getWidth() / 4;
    }

    /** Where the right part's text starts. A long title can start further left. */
    public float getContentX() {
        return getBreak() + BORDER * 2;
    }

    public Label addHeader(String text) {
        header = new Label(text, GdxGame.getUiService().getSkin(), "title", PaletteService.getPalette("ui")[1]);
        header.setPosition(getContentX(), getHeight() - header.getHeight() - BORDER);
        addActor(header);
        return header;
    }

    /** The menu covers the touch controls, so it needs its own way out. Add the header first. */
    public TextButton addCloseButton(String text) {
        TextButton button = new TextButton(text, GdxGame.getUiService().getSkin());
        //on a small screen the button would hide the end of a long title, so that moves left, and the button gets narrower
        float right = getWidth() - BORDER, room = right - header.getWidth() - LINE;
        header.setX(Math.max(getBreak() + LINE, Math.min(header.getX(), room - BUTTON_WIDTH)));
        button.setSize(Math.min(BUTTON_WIDTH, right - header.getRight() - LINE), 48);
        button.setPosition(right - button.getWidth(), getHeight() - button.getHeight() - BORDER);
        addActor(button);
        return button;
    }

    /** Adds the player's picture, the statistics, and the title of the inventory. */
    public void addPlayer() {
        for(String key : InventoryService.getItems())
            addItem(key);
        float textHeight = GdxGame.getUiService().getBodyFont().getLineHeight() * 7; //statistics, and the inventory's title
        for(Actor item : items) textHeight += item.getHeight();

        TextureRegion tr = GdxGame.getTextureAtlasService().findEntityRegion("player_stand_front");
        Image player = new Image(tr);
        //smaller when a small screen needs the room for a long list of items
        int zoom = tr.getRegionHeight() * 3 + BORDER * 3 + textHeight > getHeight() ? 2 : 3;
        player.setSize(tr.getRegionWidth() * zoom, tr.getRegionHeight() * zoom);
        player.setPosition(getBreak()/2 - player.getWidth()/2, getHeight() - player.getHeight() - BORDER);
        player.setTouchable(Touchable.disabled);
        addActor(player);

        Actor statistics = new Statistics();
        statistics.setPosition(BORDER, player.getY() - BORDER);
        statistics.setTouchable(Touchable.disabled);
        addActor(statistics);

        inventory = new Actor() {
            @Override
            public void draw(Batch batch, float parentAlpha) {
                BitmapFont font = GdxGame.getUiService().getBodyFont();
                font.setColor(1, 1, 1, parentAlpha);
                font.draw(batch, Text.get("pause.inventory"), getX(), getY());
                font.setColor(Color.WHITE);
            }
        };
        inventory.setName("Inventory Label");
        inventory.setPosition(BORDER, statistics.getY() - GdxGame.getUiService().getBodyFont().getLineHeight() * 6);
        inventory.setTouchable(Touchable.disabled);
        addActor(inventory);
    }

    /** Remembers an item for the inventory. It's visible after showItems. */
    public void addItem(String key) {
        String id = key.split(",")[0];
        if(id.contains("_up") || id.contains("ammo")
                || id.contains("missiles") || id.contains("oxygen")
                || id.contains("armor") || id.contains("small")
                || id.contains("large") || id.length() <= 0)
            return;
        String title = " " + Text.get("item." + id.replace("item_", ""));
        Actor item = new InventoryItem(key, title, getNameWidth());
        //a name that's too long for the left part of a small screen goes on two lines
        BitmapFont font = GdxGame.getUiService().getBodyFont();
        UserInterfaceService.GLYPH.setText(font, title, Color.WHITE, getNameWidth(), Align.left, true);
        float lines = UserInterfaceService.GLYPH.height > font.getLineHeight() ? 2 : 1;
        item.setSize(getBreak() - BORDER * 2, font.getLineHeight() * lines);
        items.add(item);
    }

    /** Adds the items that are on the screen, for choosing with a keyboard or gamepad. */
    void addItemChoices(Array<Actor> choices) {
        for(Actor item : items)
            if(item.hasParent()) choices.add(item);
    }

    public void showItems() {
        float y = inventory.getY() - GdxGame.getUiService().getBodyFont().getLineHeight();
        for(Actor item : items) {
            y -= item.getHeight();
            if(item.hasParent()) continue;
            item.setPosition(inventory.getX(), y);
            addActor(item);
        }
    }

    /** How wide the name of an item can be before it reaches the line that ends the left part. */
    private float getNameWidth() {
        return getBreak() - BORDER - LINE;
    }

    private static class Statistics extends Actor {
        @Override
        public void draw(Batch batch, float parentAlpha) {
            BitmapFont font = GdxGame.getUiService().getBodyFont();
            font.setColor(1, 1, 1, parentAlpha);
            font.draw(batch, Text.get("pause.statistics"), getX(), getY());
            float power = Player.CURRENT.power;
            power *= 100; //round power to the nearest 100th
            power = Math.round(power);
            power /= 100;
            String[] lines = {
                    Text.get("pause.power", power),
                    Text.get("pause.range", Player.calculateBulletRange(Player.CURRENT.bullet_life)),
                    Text.get("pause.speed", Player.calculateSpeed(Player.CURRENT.speed)),
                    Text.get("pause.jump", Player.calculateJumpHeight(Player.CURRENT.jump_speed)),
                    Text.get("pause.midasium", ShortNumber.format(DataService.getMidasium()))
            };
            for(int i=0; i<lines.length; i++)
                font.draw(batch, lines[i], getX() + BORDER, getY() - font.getLineHeight() * (i + 1));
            font.setColor(Color.WHITE);
        }
    }

    /** Touching an item switches it on or off. One that's off is darker. */
    private static class InventoryItem extends Actor {
        private final String key;
        private final String title;
        private final float nameWidth;

        InventoryItem(String itemKey, String title, float nameWidth) {
            this.key = itemKey;
            this.title = title;
            this.nameWidth = nameWidth;
            addListener(new ClickListener() {
                @Override
                public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                    InventoryService.toggle(key);
                    return super.touchDown(event, x, y, pointer, button);
                }
            });
        }

        @Override
        public void draw(Batch batch, float parentAlpha) {
            BitmapFont font = GdxGame.getUiService().getBodyFont();
            float light = InventoryService.isSwitchedOn(key) ? 1 : 0.3f;
            font.setColor(light, light, light, parentAlpha);
            font.draw(batch, title, getX(), getY() + getHeight(), nameWidth, Align.left, true);
            font.setColor(Color.WHITE);
        }
    }
}
