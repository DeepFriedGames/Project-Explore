package com.shdwfghtr.asset;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.TextureData;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.shdwfghtr.explore.StarType;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.HashMap;

/** The lists of colors the pictures are drawn with, and swapping them for a planet's own colors. */
public class PaletteService {
    private static final int VARIANTS = 2; //palette files for each type of planet
    private static final int TINTED = 7; //the colors from here on are midasium, which always looks the same
    private static final float TINT = 0.5f; //0 is no starlight, 1 is all of it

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

    /** The colors of a planet: one of the palettes for its type, in the light of its star. */
    public static Color[] planetPalette(String type, float random, StarType star) {
        int variant = Math.min((int) (random * VARIANTS), VARIANTS - 1);
        String name = type.replace("planet_", "") + "_" + variant;
        Color[] palette = paletteFromPal(Gdx.files.internal("palette/planet/" + name + ".pal"));
        for(int i = 1; i < TINTED; i++)
            palette[i] = tint(palette[i], star.light);
        return palette;
    }

    /** Takes away what the star doesn't shine, then makes the color as bright as it was, so it's as easy to see. */
    static Color tint(Color color, Color light) {
        float r = color.r * (1 - TINT + TINT * light.r),
                g = color.g * (1 - TINT + TINT * light.g),
                b = color.b * (1 - TINT + TINT * light.b);
        float before = brightness(color.r, color.g, color.b), after = brightness(r, g, b);
        float scale = after == 0 ? 1 : before / after;
        return new Color(r * scale, g * scale, b * scale, color.a); //Color keeps each part between 0 and 1
    }

    private static float brightness(float r, float g, float b) {
        return 0.2126f * r + 0.7152f * g + 0.0722f * b;
    }

    /** Swaps the colors in some of the atlas's pictures. The atlas gets one new texture, for all of its pictures. */
    public static void recolorAtlasByRegion(Color[] oldPalette, Color[] newPalette, TextureAtlas atlas, String... regionNames) {
        Texture original = atlas.getTextures().first();
        Pixmap pixmap = getRecoloredPixels(oldPalette, newPalette, atlas, regionNames);
        Texture texture = new Texture(pixmap);
        pixmap.dispose();

        for(TextureRegion region : atlas.getRegions())
            region.setTexture(texture);
        atlas.getTextures().add(texture);
        atlas.getTextures().remove(original);
        original.dispose();
    }

    static Pixmap getRecoloredPixels(Color[] oldPalette, Color[] newPalette, TextureAtlas atlas, String... regionNames) {
        Pixmap pixmap = getPixels(atlas.getTextures().first());
        for(String name : regionNames)
            recolorPixmap(pixmap, atlas.findRegion(name), oldPalette, newPalette);
        return pixmap;
    }

    public static void recolorTextureRegion(TextureRegion region, Color[] oldPalette, Color[] newPalette) {
        //gives the region a new texture, which has to be disposed when the region is no longer used
        //the old texture is left as it was, because it can be shared
        Pixmap pixmap = getPixels(region.getTexture());
        recolorPixmap(pixmap, region, oldPalette, newPalette);
        region.setTexture(new Texture(pixmap));
        pixmap.dispose();
    }

    private static Pixmap getPixels(Texture texture) {
        TextureData data = texture.getTextureData();
        if(!data.isPrepared()) data.prepare();
        return data.consumePixmap();
    }

    /** See-through pixels change color too, and stay as see-through as they were. */
    private static void recolorPixmap(Pixmap pixmap, TextureRegion region, Color[] oldPalette, Color[] newPalette) {
        pixmap.setBlending(Pixmap.Blending.None); //or a see-through color would be mixed with the old one
        int length = Math.min(oldPalette.length, newPalette.length);
        //each pixel changes once, so a new color that happens to be another old color isn't changed again
        int y1 = region.getRegionY() - 1, x1 = region.getRegionX() - 1;
        int y2 = y1 + region.getRegionHeight() + 2, x2 = x1 + region.getRegionWidth() + 2;
        for (int y = y1; y < y2; y++) {
            for (int x = x1; x < x2; x++) {
                int pixel = pixmap.getPixel(x, y), alpha = pixel & 0xff;
                if(alpha == 0) continue;
                for(int i = 0; i < length; i++)
                    if((pixel | 0xff) == Color.rgba8888(oldPalette[i])) {
                        pixmap.drawPixel(x, y, Color.rgba8888(newPalette[i]) & ~0xff | alpha);
                        break;
                    }
            }
        }
    }
}
