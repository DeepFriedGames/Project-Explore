package com.shdwfghtr.ui;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.shdwfghtr.asset.TextureAtlasService;
import com.shdwfghtr.entity.Player;
import com.shdwfghtr.explore.Sector;
import com.shdwfghtr.explore.World;

/** The rooms around the player, in the corner of the screen. */
class MiniMap extends Table {
    static final int COLUMNS = 5, ROWS = 3;

    private final World world;

    MiniMap(World world) {
        this.world = world;
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        int width = Sector.WIDTH,
                height = Sector.HEIGHT;
        Sector center = world.getSector(Player.CURRENT.getCenterX(), Player.CURRENT.getCenterY());
        int left = center.getXi() - COLUMNS / 2,
                bottom = center.getYi() - ROWS / 2;
        for(int row = 0; row < ROWS; row++) {
            for(int col = 0; col < COLUMNS; col++) {
                int x = left + col, y = bottom + row;
                if(x >= 0 && y >= 0 && x < world.getWidth() && y < world.getHeight()) {
                    Sector sector = world.getSector(x, y);
                    if(world.sectorAtlas.findRegion(sector.name) != null)
                        batch.draw(world.sectorAtlas.findRegion(sector.isExplored() ? sector.name : TextureAtlasService.UNEXPLORED),
                                getX() + col*width, getY() + row*height, width, height);
                }
            }
        }
    }
}
