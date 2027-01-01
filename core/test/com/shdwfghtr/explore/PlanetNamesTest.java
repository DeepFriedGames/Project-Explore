package com.shdwfghtr.explore;

import com.shdwfghtr.FakeGdx;
import com.shdwfghtr.asset.Text;
import org.junit.BeforeClass;
import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class PlanetNamesTest {
    @BeforeClass
    public static void loadText() {
        FakeGdx.install();
        Text.load();
    }

    @Test
    public void theSameSeedGivesTheSameNames() {
        for(long seed = -500; seed < 500; seed++)
            assertArrayEquals(PlanetNames.of(seed, 6), PlanetNames.of(seed, 6));
    }

    @Test
    public void planetsShareTheirStarAndDifferByTheLastWord() {
        for(long seed = 0; seed < 2000; seed++) {
            String[] names = PlanetNames.of(seed, 6);
            String star = names[0].substring(0, names[0].lastIndexOf(' '));
            assertEquals(star, PlanetNames.star(seed));
            Set<String> different = new HashSet<String>();
            for(String name : names) {
                assertEquals(star, name.substring(0, name.lastIndexOf(' ')));
                assertTrue(name, name.length() <= 22 && !name.contains(",")); //short enough for the menus
                different.add(name);
            }
            assertEquals(6, different.size());
        }
    }

    @Test
    public void systemsRarelyShareAName() {
        Set<String> stars = new HashSet<String>();
        for(long seed = 0; seed < 1000; seed++) stars.add(PlanetNames.of(seed, 1)[0]);
        assertTrue("only " + stars.size(), stars.size() > 650);
    }

    @Test
    public void planetsAreCountedFromTheStarOutwards() {
        assertArrayEquals(new int[]{2, 0, 1, 3}, PlanetNames.places(new int[]{90, 20, 50, 90}));
    }

    @Test
    public void theGameFontHasEveryLetter() throws IOException {
        for(String font : new String[]{"font-export.fnt", "font-title-export.fnt"}) {
            File file = new File("../android/assets/skin/" + font);
            Matcher matcher = Pattern.compile("char id=(\\d+)")
                    .matcher(new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8));
            Set<Integer> letters = new HashSet<Integer>();
            while(matcher.find()) letters.add(Integer.parseInt(matcher.group(1)));
            for(long seed = 0; seed < 2000; seed++)
                for(String name : PlanetNames.of(seed, 8))
                    for(char c : name.toCharArray())
                        assertTrue(font + " lacks " + c, letters.contains((int) c));
        }
    }
}
