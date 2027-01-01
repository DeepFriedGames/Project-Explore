package com.shdwfghtr.asset;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.TextureData;
import com.badlogic.gdx.graphics.g2d.PixmapPacker;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.PixmapTextureData;
import com.badlogic.gdx.utils.Array;
import com.shdwfghtr.explore.Sector;
import com.shdwfghtr.explore.Tile;
import com.shdwfghtr.explore.World;

/** Finds pictures by their names. The large pictures that hold them belong to the AssetManagerService. */
public class TextureAtlasService {
    private final TextureAtlas uiAtlas, entityAtlas, environmentAtlas, bgAtlas, explosionAtlas;
    private TextureRegion midasium; //made when first needed
    private Pixmap midasiumPixels;
    private TextureRegion emblem; //made when first needed
    private Pixmap emblemPixels;

    /** @param assets has to be done loading */
    public TextureAtlasService(AssetManagerService assets) {
        uiAtlas = assets.getResource("atlas/UI.atlas", TextureAtlas.class);
        bgAtlas = assets.getResource("atlas/BG.atlas", TextureAtlas.class);
        environmentAtlas = assets.getResource("atlas/Environment.atlas", TextureAtlas.class);
        entityAtlas = assets.getResource("atlas/Entity.atlas", TextureAtlas.class);
        explosionAtlas = assets.getResource("atlas/Explosions.atlas", TextureAtlas.class);
    }

    /** There's no artwork for midasium yet, so this draws a small gold nugget. */
    public TextureRegion getMidasiumRegion() {
        if(midasium == null) {
            //each row is a line of the picture: o outline, g gold, l light, d dark
            String[] rows = {
                    "    oooo    ",
                    "  oollggoo  ",
                    " ollgggggdo ",
                    " olgggggggdo",
                    "ollggggggddo",
                    "oggggglgdddo",
                    " oggggggddo ",
                    " oogggddddo ",
                    "   ooooooo  "};
            //the same golds as the gold blocks, on every planet
            int gold = Color.rgba8888(PaletteService.getPalette("environment")[7]),
                    darkGold = Color.rgba8888(PaletteService.getPalette("environment")[8]);
            midasiumPixels = new Pixmap(16, 16, Pixmap.Format.RGBA8888);
            midasiumPixels.setBlending(Pixmap.Blending.None);
            for(int y = 0; y < rows.length; y++)
                for(int x = 0; x < rows[y].length(); x++) {
                    int i = "ogld".indexOf(rows[y].charAt(x));
                    if(i < 0) continue;
                    midasiumPixels.drawPixel(x + 2, y + 4,
                            new int[]{0x5a3a00ff, gold, 0xfff3a0ff, darkGold}[i]);
                }
            //managed, so that it comes back after Android has been in the background
            midasium = new TextureRegion(new Texture(
                    new PixmapTextureData(midasiumPixels, null, false, false, true)));
        }
        return midasium;
    }

    /** The Collective's emblem, until it's drawn: a clean white ring around a small planet. */
    public TextureRegion getEmblemRegion() {
        if(emblem == null) {
            emblemPixels = new Pixmap(32, 32, Pixmap.Format.RGBA8888);
            emblemPixels.setBlending(Pixmap.Blending.None);
            for(int y = 0; y < 32; y++)
                for(int x = 0; x < 32; x++) {
                    double dx = x - 15.5, dy = y - 15.5, r = Math.sqrt(dx*dx + dy*dy);
                    boolean ring = r >= 12.5 && r <= 15.5 && Math.abs(dx) > 1.5 && Math.abs(dy) > 1.5;
                    if(ring || r <= 6) emblemPixels.drawPixel(x, y, 0xe8f6ffff);
                }
            //managed, so that it comes back after Android has been in the background
            emblem = new TextureRegion(new Texture(new PixmapTextureData(emblemPixels, null, false, false, true)));
        }
        return emblem;
    }

    public void dispose() {
        if(midasium != null) {
            midasium.getTexture().dispose();
            midasiumPixels.dispose();
        }
        if(emblem != null) {
            emblem.getTexture().dispose();
            emblemPixels.dispose();
        }
    }

    public AtlasRegion findUIRegion(String name) {
        return uiAtlas.findRegion(name);
    }

    public AtlasRegion findEntityRegion(String name) {
        return entityAtlas.findRegion(name);
    }

    public Array<AtlasRegion> findEntityRegions(String name) {
        return entityAtlas.findRegions(name);
    }

    public AtlasRegion findEnvironmentRegion(String name) {
        return environmentAtlas.findRegion(name);
    }

    public Array<AtlasRegion> findEnvironmentRegions(String name) {
        return environmentAtlas.findRegions(name);
    }

    public Array<AtlasRegion> findExplosionRegions(String name) {
        return explosionAtlas.findRegions(name);
    }

    public AtlasRegion findBackgroundRegion(String name) {
        return bgAtlas.findRegion(name);
    }

    /** The picture on the map for a room that hasn't been explored. No room's name can have a _ in it. */
    public static final String UNEXPLORED = "_unexplored";

    private Pixmap drawEmptyCell(Pixmap.Format format) {
        Pixmap pixmap = new Pixmap(Sector.WIDTH, Sector.HEIGHT, format);
        TextureRegion tr = findUIRegion("hud_empty_cell");
        TextureData texData = tr.getTexture().getTextureData();
        if (!texData.isPrepared()) texData.prepare();
        Pixmap texMap = texData.consumePixmap();
        for (int ty = 0; ty < Sector.HEIGHT; ty++)
            for (int tx = 0; tx < Sector.WIDTH; tx++)
                pixmap.drawPixel(tx, ty, texMap.getPixel(tr.getRegionX() + tx, tr.getRegionY() + ty));
        texMap.dispose();
        return pixmap;
    }

    /** Draws a small picture of each of the planet's rooms, for the map. */
    public TextureAtlas generateSectorAtlas(World world) {
        Pixmap.Format format = Pixmap.Format.RGB565;
        int width = world.getWidth(), height = world.getHeight();
        PixmapPacker packer =
                new PixmapPacker(width * Sector.WIDTH, height * Sector.HEIGHT,
                        format, 2, true);

        Pixmap empty = drawEmptyCell(format);
        packer.pack(UNEXPLORED, empty);
        for(int yi=0; yi < height; yi++)
            for(int xi=0; xi < width; xi++) {
                Sector sector = world.getSector(xi, yi);
                if(packer.getPageIndex(sector.name) < 0) {
                    Pixmap pixmap = sector.isKind("dead") ? empty : new Pixmap(Sector.WIDTH, Sector.HEIGHT, format);

                    if(!sector.isKind("dead")) {
                        pixmap.setColor(world.palette[1]);
                        pixmap.fill();
                        pixmap.setColor(Color.WHITE);
                        //color in each pixel is a tile
                        for (int ty = 0; ty < Sector.HEIGHT; ty++)
                            for (int tx = 0; tx < Sector.WIDTH; tx++)
                                if (Tile.isSolid(sector.getChar(tx, Sector.HEIGHT - ty - 1)))
                                    pixmap.drawPixel(tx, ty);
                    }
                    //pack the pixmap
                    packer.pack(sector.name, pixmap);
                    if(pixmap != empty) pixmap.dispose();
                }
            }
        empty.dispose();

        TextureAtlas atlas = packer.generateTextureAtlas(
                Texture.TextureFilter.Linear, Texture.TextureFilter.Linear, false);
        packer.dispose();
        return atlas;
    }
}
