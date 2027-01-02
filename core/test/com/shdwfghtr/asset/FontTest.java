package com.shdwfghtr.asset;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.shdwfghtr.FakeGdx;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.Assert.assertEquals;

/** A character that the font doesn't have is left out on the screen, without a word. */
public class FontTest {
    @Test
    public void theFontHasEveryCharacterInTheText() throws IOException {
        FakeGdx.install();
        String assets = System.getProperty("assets");
        BitmapFont.BitmapFontData font = new BitmapFont.BitmapFontData(
                new FileHandle(new File(assets, "skin/font-export.fnt")), false);
        Properties entries = new Properties();
        try(Reader reader = Files.newBufferedReader(new File(assets, "text.properties").toPath(), StandardCharsets.UTF_8)) {
            entries.load(reader); //which turns \\u escapes into their characters
        }

        Set<Character> missing = new TreeSet<Character>();
        for(String name : entries.stringPropertyNames())
            for(char c : entries.getProperty(name).toCharArray())
                if(c != '\n' && font.getGlyph(c) == null) missing.add(c);
        assertEquals("not in font-export", "[]", missing.toString());
    }
}
