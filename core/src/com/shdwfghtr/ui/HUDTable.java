package com.shdwfghtr.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.shdwfghtr.asset.DataService;
import com.shdwfghtr.entity.GoldFlecks;
import com.shdwfghtr.entity.Player;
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
        messages.setX(stageWidth / 3);
        messages.setWidth(stageWidth / 3);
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

    /** Every time there's more, it turns gold for a moment and jumps up. */
    private static class MidasiumLabel extends Label {
        private static final float FLASH = 0.8f, HOP = 4; //in seconds, and pixels
        private long shown = DataService.getMidasium();
        private float flash;

        MidasiumLabel(Skin skin) {
            super(": " + ShortNumber.format(DataService.getMidasium()), skin);
        }

        @Override
        public void act(float delta) {
            super.act(delta);
            long total = DataService.getMidasium();
            if(total > shown) flash = FLASH;
            shown = total;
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
