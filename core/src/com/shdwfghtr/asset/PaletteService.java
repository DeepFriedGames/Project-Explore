package com.shdwfghtr.asset;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.TextureData;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.shdwfghtr.explore.HSL;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.HashMap;

/** The lists of colors the pictures are drawn with, and swapping them for a planet's own colors. */
public class PaletteService {
    //loaded together the first time one is needed. The colors are shared, so don't change them
    private static final HashMap<String, Color[]> PALETTES = new HashMap<String, Color[]>();
    static {
        for(String name : new String[]{"entity", "environment", "ui"})
            PALETTES.put(name, paletteFromPal(Gdx.files.internal("palette/" + name + ".pal")));
    }

    public static Color[] getPalette(String name) {
        return PALETTES.get(name);
    }

    private static Color[] paletteFromPal(FileHandle handle) {
        try {
            BufferedReader reader = handle.reader(256);

            String line = reader.readLine();
            if(line.matches("JASC-PAL")) {
                reader.readLine(); //this line is useless, it always says 0100

                int size = Integer.valueOf(reader.readLine());
                Color[] palette = new Color[size];

                for(int i=0; i < size; i++) {
                    line = reader.readLine();
                    String[] val = line.split(" ");
                    float r = Integer.valueOf(val[0]) / 255f,
                            g = Integer.valueOf(val[1]) / 255f,
                            b = Integer.valueOf(val[2]) / 255f,
                            a = 1;
                    palette[i] = new Color(r, g, b, a);
                }

                return palette;
            } else {
                System.out.print(handle.path() + " is not .pal format");
                return null;
            }
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    public static Color[] generatePalette(float seed) {
        Color[] defaultPalette = getPalette("environment");

        int length = defaultPalette.length;

        Color[] palette = new Color[length];

        for(int i=0; i<length; i++) {
            HSL hsl = new HSL(defaultPalette[i]);
            float hue = hsl.h + seed;
            if(hue < 0) hue += 1;  //HSL requires hue in [0, 1]
            if(hue > 1) hue -= 1;
            hsl.h = hue;
            palette[i] = hsl.toRGB();
        }

        return palette;
    }

    public static void recolorAtlasByRegion(Color[] oldPalette, Color[] newPalette, TextureAtlas atlas, String... regionNames) {
        //get the original texture of the atlas
        Texture first = atlas.getTextures().first();
        Texture texture = first;

        //recolor the texture
        for(String name : regionNames) {
            if(texture != first) texture.dispose(); //each region starts from the original texture again
            recolorTextureRegion(atlas.findRegion(name), oldPalette, newPalette);
            texture = atlas.findRegion(name).getTexture();
        }

        //assign the texture to the texture regions
        TextureRegion[] regions = atlas.getRegions().toArray(TextureRegion.class);
        for(TextureRegion tr : regions)
            tr.setTexture(texture);
        atlas.getTextures().add(texture);
        atlas.getTextures().remove(first);
        first.dispose();

    }

    public static void recolorTextureRegion(TextureRegion region, Color oldPalette[], Color newPalette[]) {
        //gives the region a new texture, which has to be disposed when the region is no longer used
        //the old texture is left as it was, because it can be shared
        int length = Math.min(oldPalette.length, newPalette.length);
        TextureData texData = region.getTexture().getTextureData();
        if(!texData.isPrepared()) texData.prepare();
        Pixmap pixmap = texData.consumePixmap();

        recolorPixmap(pixmap, region, oldPalette, newPalette, length);
        region.setTexture(new Texture(pixmap));
        pixmap.dispose();
    }

    private static void recolorPixmap(Pixmap pixmap, TextureRegion region, Color[] oldPalette, Color[] newPalette, int length) {
        //each pixel changes once, so a new color that happens to be another old color isn't changed again
        int y1 = region.getRegionY() - 1, x1 = region.getRegionX() - 1;
        int y2 = y1 + region.getRegionHeight() + 2, x2 = x1 + region.getRegionWidth() + 2;
        for (int y = y1; y < y2; y++) {
            for (int x = x1; x < x2; x++) {
                int pixel = pixmap.getPixel(x, y);
                for(int i = 0; i < length; i++)
                    if(pixel == Color.rgba8888(oldPalette[i])) {
                        pixmap.drawPixel(x, y, Color.rgba8888(newPalette[i]));
                        break;
                    }
            }
        }
    }
}
