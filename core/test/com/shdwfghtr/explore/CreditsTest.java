package com.shdwfghtr.explore;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** Keeps credits.txt complete, and readable by a program. */
public class CreditsTest {
    private static final File ASSETS = new File(System.getProperty("assets"));

    /** The entries, each as its names and values. */
    private static List<Map<String, String>> read() throws IOException {
        List<Map<String, String>> entries = new ArrayList<Map<String, String>>();
        Map<String, String> entry = null;
        String name = null;
        for(String line : Files.readAllLines(new File(ASSETS, "credits.txt").toPath(), StandardCharsets.UTF_8)) {
            if(line.startsWith("#")) continue;
            if(line.trim().isEmpty()) {
                entry = null;
            } else if(line.startsWith(" ")) {
                assertTrue("Nothing to continue: " + line, entry != null);
                entry.put(name, entry.get(name) + " " + line.trim());
            } else {
                int colon = line.indexOf(": ");
                assertTrue("Not \"Name: value\": " + line, colon > 0);
                if(entry == null) entries.add(entry = new LinkedHashMap<String, String>());
                name = line.substring(0, colon);
                assertEquals("Twice in one entry: " + line, null, entry.put(name, line.substring(colon + 2).trim()));
            }
        }
        return entries;
    }

    private static void list(File folder, String path, List<String> found) {
        for(File file : folder.listFiles()) {
            if(file.isHidden()) continue;
            if(file.isDirectory()) list(file, path + file.getName() + "/", found);
            else found.add(path + file.getName());
        }
    }

    private static boolean matches(String pattern, String path) {
        return path.matches(("\\Q" + pattern + "\\E").replace("*", "\\E.*\\Q"));
    }

    @Test
    public void everyEntryIsFilledIn() throws IOException {
        for(Map<String, String> entry : read()) {
            for(String name : new String[]{"Title", "Files", "Made by", "Source", "Licence", "Status"})
                assertTrue(entry + " has no " + name, entry.containsKey(name));
            assertTrue(entry.toString(), Arrays.asList("confirmed", "check", "replace").contains(entry.get("Status")));
            boolean unknown = entry.values().toString().contains("unknown");
            assertTrue("Confirmed, but something is unknown: " + entry, !unknown || !entry.get("Status").equals("confirmed"));
        }
    }

    @Test
    public void everyAssetIsCreditedOnce() throws IOException {
        List<String> assets = new ArrayList<String>();
        list(ASSETS, "", assets);
        assertTrue(assets.contains("audio/World0.ogg"));
        Map<String, String> credited = new LinkedHashMap<String, String>();
        for(Map<String, String> entry : read())
            for(String pattern : entry.get("Files").split(" +")) {
                boolean used = pattern.startsWith("../"); //the icon, which is outside this folder
                for(String asset : assets) {
                    if(!matches(pattern, asset)) continue;
                    used = true;
                    assertEquals(asset + " is credited twice", null, credited.put(asset, entry.get("Title")));
                }
                assertTrue("credits.txt lists a file that isn't there: " + pattern, used);
            }
        assets.removeAll(credited.keySet());
        assertTrue("Add these to credits.txt: " + assets, assets.isEmpty());
    }
}
