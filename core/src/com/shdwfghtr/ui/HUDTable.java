package com.shdwfghtr.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Array;
import com.shdwfghtr.asset.DataService;
import com.shdwfghtr.asset.UserInterfaceService;
import com.shdwfghtr.entity.GoldFlecks;
import com.shdwfghtr.entity.Player;
import com.shdwfghtr.explore.GameCamera;
import com.shdwfghtr.explore.GdxGame;
import com.shdwfghtr.explore.Sector;
import com.shdwfghtr.explore.ShortNumber;
import com.shdwfghtr.explore.World;

/** The bar at the top of the screen: oxygen, armor, missiles, messages and the small map. */
public class HUDTable extends Table {
    public static final int HEIGHT = Sector.HEIGHT * MiniMap.ROWS;

    private final MessageTable messages = new MessageTable();

    public HUDTable(World world) {
        super(GdxGame.getUiService().getSkin());

        Table healthTable = new Table();
        healthTable.add(new TanksTable()).expand().bottom().left();
        healthTable.row();
        healthTable.add(new OxygenLabel(getSkin())).left();
        healthTable.row();
        healthTable.add(new ArmorTable()).expandX().height(12).left().bottom();

        Table ammoTable = new Table();
        ammoTable.add(new Image(GdxGame.getTextureAtlasService().findUIRegion("hud_missile"))).left();
        ammoTable.add(new AmmoLabel(getSkin())).left();
        ammoTable.add(new Image(GdxGame.getTextureAtlasService().getMidasiumRegion())).size(16).padLeft(8);
        ammoTable.add(new MidasiumLabel(getSkin())).left().expandX();

        addActor(messages);
        pad(2.0f);
        add(healthTable).expandY().width(80).left().bottom();
        add(ammoTable).expand().left().bottom();
        add(new MiniMap(world)).width(Sector.WIDTH * MiniMap.COLUMNS).height(HEIGHT).left();
    }

    /** Has to be called whenever the size of the stage changes. */
    public void resize(float stageWidth, float stageHeight) {
        setBounds(0, stageHeight - HEIGHT, stageWidth, HEIGHT);
        //a third of the screen, but on a small one the messages still need their usual room
        float width = Math.max(stageWidth / 3, UserInterfaceService.UI_WIDTH / 3);
        messages.setX(Math.round((stageWidth - width) / 2));
        messages.setWidth(width);
    }

    private static TextureRegionDrawable getDrawable(String name) {
        return new TextureRegionDrawable(GdxGame.getTextureAtlasService().findUIRegion(name));
    }

    /** A tank for each 100 of oxygen that the player can carry. */
    private static class TanksTable extends Table {
        private final TextureRegionDrawable full = getDrawable("hud_O2_full"), empty = getDrawable("hud_O2_empty");
        private int nTanks = 0;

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
    }

    private static class OxygenLabel extends Label {
        OxygenLabel(Skin skin) {
            super("O2: ", skin);
        }

        @Override
        public void act(float delta) {
            super.act(delta);
            setText("O2: " + (int) Math.floor(Player.CURRENT.health % 100));
        }
    }

    /** A plate for every two points of armor. One that is half gone is smaller. */
    private static class ArmorTable extends Table {
        private final TextureRegionDrawable armor = getDrawable("hud_armor");
        private int nArmor = 0;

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
                if(image.getScaleX() != 0.0f && Player.CURRENT.armor <= i * 2)
                    image.setScale(0.0f);
            }
        }
    }

    /** The total. What was just picked up only joins it once its number has flown here, and then it turns gold for a
     *  moment and hops. */
    private static class MidasiumLabel extends Label {
        private static final float FLASH = 0.8f, HOP = 5; //in seconds, and pixels
        private final Array<Gain> gains = new Array<Gain>(); //the last one may still be growing
        private float flash;

        MidasiumLabel(Skin skin) {
            super(": " + ShortNumber.format(DataService.getMidasium()), skin);
        }

        @Override
        public void act(float delta) {
            super.act(delta);
            long amount = GoldFlecks.takeCounted();
            if(amount > 0) {
                Gain last = gains.size == 0 ? null : gains.peek();
                if(last == null || last.isFlying()) {
                    last = new Gain(GdxGame.getUiService().getSkin(), this);
                    gains.add(last);
                    getStage().addActor(last);
                }
                last.add(amount);
            }
            long total = DataService.getMidasium();
            for(int i = gains.size - 1; i >= 0; i--)
                if(gains.get(i).hasLanded()) {
                    gains.removeIndex(i).remove();
                    flash = FLASH;
                } else total -= gains.get(i).amount;
            flash = Math.max(0, flash - delta);
            setText(": " + ShortNumber.format(total));
            setColor(flash > 0 ? GoldFlecks.GOLD : Color.WHITE);
        }

        @Override
        public void draw(Batch batch, float parentAlpha) {
            float hop = Math.round(HOP * flash / FLASH);
            moveBy(0, hop);
            super.draw(batch, parentAlpha);
            moveBy(0, -hop);
        }
    }

    /** How much was just picked up. It waits over the player while there's more coming, then flies to the total. */
    private static class Gain extends Label {
        private static final float WAIT = 0.7f, FLIGHT = 0.5f; //in seconds
        private final MidasiumLabel total;
        private final Vector2 from = new Vector2(), to = new Vector2();
        private long amount;
        private float wait = WAIT, flown;

        Gain(Skin skin, MidasiumLabel total) {
            super("", skin);
            this.total = total;
            setColor(GoldFlecks.GOLD);
            setTouchable(Touchable.disabled);
        }

        void add(long more) {
            amount += more;
            wait = WAIT;
            setText("+" + ShortNumber.format(amount));
            pack();
            placeOverPlayer();
        }

        boolean isFlying() { return flown > 0; }

        boolean hasLanded() { return flown >= FLIGHT; }

        private void placeOverPlayer() {
            if(Player.CURRENT == null || total.getStage() == null) return;
            GameCamera.CURRENT.toWindow(Player.CURRENT.getCenterX(), Player.CURRENT.getTop() + 6, from);
            total.getStage().screenToStageCoordinates(from);
            from.x -= getWidth() / 2;
            setPosition(Math.round(from.x), Math.round(from.y));
        }

        @Override
        public void act(float delta) {
            super.act(delta);
            wait -= delta;
            if(flown == 0 && wait > 0) {
                placeOverPlayer();
                return;
            }
            //slow at first, so the eye can follow, then faster and faster
            flown += delta;
            float part = Math.min(1, flown / FLIGHT);
            part *= part;
            total.localToStageCoordinates(to.set(0, 0));
            setPosition(Math.round(from.x + (to.x - from.x) * part), Math.round(from.y + (to.y - from.y) * part));
        }
    }

    private static class AmmoLabel extends Label {
        AmmoLabel(Skin skin) {
            super(": " + Player.CURRENT.missiles, skin);
        }

        @Override
        public void act(float delta) {
            super.act(delta);
            setText(": " + Player.CURRENT.missiles);
        }
    }
}
