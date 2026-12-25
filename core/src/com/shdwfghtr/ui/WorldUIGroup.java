package com.shdwfghtr.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Disposable;
import com.shdwfghtr.asset.PaletteService;
import com.shdwfghtr.entity.Player;
import com.shdwfghtr.explore.GdxGame;
import com.shdwfghtr.explore.Sector;
import com.shdwfghtr.explore.World;
import com.shdwfghtr.explore.WorldLoader;

public class WorldUIGroup {
    public final String worldName;
    public final WorldLoader worldLoader;

    public WorldUIGroup(WorldLoader worldLoader) {
        this.worldLoader = worldLoader;
        this.worldName = "World " + worldLoader.world.name;
    }

    public TextureRegion getWorldColorTextureRegion() {
        String worldType = World.getType(worldLoader.world.index);
        TextureRegion textureRegion = GdxGame.textureAtlasService.findEnvironmentRegion(worldType);
        PaletteService.recolorTextureRegion(textureRegion
                , PaletteService.getPalette("environment"), worldLoader.world.palette);
        return textureRegion;
    }

    public class WorldImage extends Image {
        public WorldImage() {
            super(WorldUIGroup.this.getWorldColorTextureRegion());

            float variance = 1 - WorldUIGroup.this.worldLoader.area / World.AVG_AREA;
            variance *= 32;
            float worldSize = getDrawable().getMinWidth() * (2.25f + variance);
            setSize(worldSize, worldSize);
        }
    }

    public class WorldClickListener extends ClickListener {
        @Override
        public void clicked(InputEvent event, float x, float y) {
            super.clicked(event, x, y);

            Dialog dialog = WorldUIGroup.this.new WorldClickDialog();
            dialog.addAction(Actions.moveTo(x, y));
            dialog.show(event.getStage());
        }
    }

    public class WorldInformationLabel extends Label {
        public WorldInformationLabel() {
            super("Type:  " + World.getType(worldLoader.world.index).replace("planet_", "").toUpperCase() + '\n' +
                    "Gravity:  " + Math.round(worldLoader.world.getGravity() * 100) + "%\n" +
                    "Atmosphere:  " + Math.round(worldLoader.world.getAtmosphere() * 100) + '%'
                    , GdxGame.uiService.getSkin());
        }
    }

    private class WorldClickDialog extends Dialog {
        private WorldClickDialog() {
            super(WorldUIGroup.this.worldName, GdxGame.uiService.getSkin());
            this.text(WorldUIGroup.this.new WorldInformationLabel())
                    .button("Travel", 0)
                    .button("Return", 1);
        }

        @Override
        protected void result(Object object) {
            if(object.equals(0)){
                World.CURRENT = worldLoader.world;
                Thread thread = new Thread(worldLoader);
                thread.start();
            }
            remove();
        }
    }
    public class WorldMap extends Table implements Disposable {
        private static final int MINIMAP_WIDTH = 5, MINIMAP_HEIGHT = 3;
        private final World world = WorldUIGroup.this.worldLoader.world;
        private final TextureAtlas sectorAtlas = GdxGame.textureAtlasService.generateSectorAtlas(world);
        public final Table miniMap;

        private Actor current;

        public WorldMap(){
            setName(worldName);

            //tables are filled from the top down, but the world's first row is at the bottom
            for(int yi = world.getHeight() - 1; yi >= 0; yi--){
                for(int xi=0; xi < world.getWidth(); xi++)
                    add(new SectorActor(world.getSector(xi, yi))).size(Sector.WIDTH, Sector.HEIGHT);
                row();
            }

            this.miniMap = new Table() {
                @Override
                public void draw(Batch batch, float parentAlpha) {
                    batch.setColor(1, 1, 1, parentAlpha);
                    Sector center = world.getSector(Player.CURRENT.getCenterX(), Player.CURRENT.getCenterY());
                    for(int row = 0; row < MINIMAP_HEIGHT; row++)
                        for(int col = 0; col < MINIMAP_WIDTH; col++)
                            drawSector(batch, world.getSector(center.getXi() + col - MINIMAP_WIDTH / 2,
                                    center.getYi() + row - MINIMAP_HEIGHT / 2),
                                    getX() + col * Sector.WIDTH, getY() + row * Sector.HEIGHT);
                }
            };
            miniMap.add().size(MINIMAP_WIDTH * Sector.WIDTH, MINIMAP_HEIGHT * Sector.HEIGHT);
        }

        /** Draws a sector's picture, or an empty cell if the player hasn't been there. */
        private void drawSector(Batch batch, Sector sector, float x, float y) {
            if(sector == null) return;
            TextureRegion region = sectorAtlas.findRegion(sector.explored ? sector.name : "dead0");
            if(region != null) batch.draw(region, x, y, Sector.WIDTH, Sector.HEIGHT);
        }

        @Override
        public void act(float delta) {
            super.act(delta);
            //set the current sector
            int x = MathUtils.floor(Player.CURRENT.getCenterX() / Sector.pWIDTH);
            int y = MathUtils.floor(Player.CURRENT.getCenterY() / Sector.pHEIGHT);
            Actor newCurrent = getCells().get((world.getHeight() - 1 - y) * world.getWidth() + x).getActor();

            if(newCurrent != current) {
                if(current != null) {
                    current.clearActions();
                    current.setColor(Color.WHITE);
                }

                //an action can't be used again once it has been cleared
                newCurrent.addAction(Actions.forever(Actions.sequence(
                        Actions.color(Color.BLACK, 0.5f, Interpolation.smooth)
                        , Actions.color(Color.WHITE, 0.5f, Interpolation.smooth))));
                current = newCurrent;
            }
        }

        @Override
        public void dispose() {
            sectorAtlas.dispose();
        }

        private class SectorActor extends Actor {
            private final Sector sector;

            private SectorActor(Sector sector) {
                this.sector = sector;
            }

            @Override
            public void draw(Batch batch, float parentAlpha) {
                batch.setColor(getColor().r, getColor().g, getColor().b, getColor().a * parentAlpha);
                drawSector(batch, sector, getX(), getY());
            }
        }
    }

}
