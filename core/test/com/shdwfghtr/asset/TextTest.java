package com.shdwfghtr.asset;

import com.shdwfghtr.FakeGdx;
import com.shdwfghtr.entity.Item;
import com.shdwfghtr.explore.Atmosphere;
import com.shdwfghtr.explore.DeathCause;
import com.shdwfghtr.explore.Upgrade;
import com.shdwfghtr.explore.World;

import org.junit.BeforeClass;
import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

/** Keeps text.properties and the code that reads it in step. */
public class TextTest {
    private static final Properties ENTRIES = new Properties() {
        @Override
        public synchronized Object put(Object key, Object value) {
            assertFalse(key + " is there twice, and the game reads only the last one. Ask the owner which to keep",
                    containsKey(key));
            return super.put(key, value);
        }
    };

    @BeforeClass
    public static void load() throws IOException {
        FakeGdx.install();
        Text.load();
        File file = new File(System.getProperty("assets"), "text.properties");
        try(Reader reader = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
            ENTRIES.load(reader);
        }
    }

    /** Every name of an entry that's written out in the code, whether or not it's right at the call. */
    private static void findKeys(File folder, Pattern literal, Set<String> found) throws IOException {
        for(File file : folder.listFiles()) {
            if(file.isDirectory()) findKeys(file, literal, found);
            else {
                Matcher matcher = literal.matcher(new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8));
                while(matcher.find())
                    if(!matcher.group(1).endsWith(".")) found.add(matcher.group(1));
            }
        }
    }

    private static Set<String> writtenKeys() throws IOException {
        Set<String> groups = new TreeSet<String>(), found = new TreeSet<String>();
        for(String key : ENTRIES.stringPropertyNames()) groups.add(key.substring(0, key.indexOf('.')));
        String group = "\"((?:" + String.join("|", groups) + ")\\.[A-Za-z0-9_.-]*)\"";
        findKeys(new File("src"), Pattern.compile(group), found);
        findKeys(new File("src"), Pattern.compile("Text\\.(?:get|list)\\(\\s*\"([^\"]*)\""), found);
        return found;
    }

    private static void add(Set<String> keys, String group, String... names) {
        for(String name : names) keys.add(group + name);
    }

    /** The names that the code puts together while the game runs. */
    private static Set<String> builtKeys() {
        Set<String> keys = new TreeSet<String>();
        InventoryService.initialize();
        for(Upgrade upgrade : Upgrade.values()) add(keys, "item.", upgrade.getItemName().replace("item_", ""));
        for(String name : Item.GENERIC_ITEMS) add(keys, "item.", name);
        add(keys, "item.", "mach_boots", "anti_gravity", "bell_jar", "O2_large", "O2_small", "ammo", "armor");
        for(int type = 0; type <= World.NUM_INDICES; type++)
            add(keys, "planet_type.", World.getType(type).replace("planet_", ""));
        for(Atmosphere air : Atmosphere.values()) {
            add(keys, "atmosphere.", air.name().toLowerCase(Locale.ROOT));
            if(air != Atmosphere.STANDARD) add(keys, "atmosphere_effect.", air.name().toLowerCase(Locale.ROOT));
        }
        add(keys, "action.", ControllerService.INPUT_LIST);
        add(keys, "controls.", "keyboard", "touch", "gamepad");
        add(keys, "hint_touch.", "arrow_up", "arrow_down", "arrow_left", "arrow_right", "y", "a", "x", "b", "pause", "back");
        for(String group : new String[]{"pad.", "hint_pad."})
            add(keys, group, "a", "b", "x", "y", "l1", "r1", "l2", "r2", "l3", "r3", "start", "back", "select",
                    "dpad_up", "dpad_down", "dpad_left", "dpad_right");
        add(keys, "pad.", "left_stick_x", "left_stick_y", "right_stick_x", "right_stick_y");
        return keys;
    }

    @Test
    public void everyNameTheCodeUsesHasAnEntry() throws IOException {
        Set<String> missing = writtenKeys();
        missing.addAll(builtKeys());
        missing.removeAll(ENTRIES.stringPropertyNames());
        assertEquals("Add these to text.properties", new TreeSet<String>(), missing);
    }

    private static Set<String> unusedKeys() throws IOException {
        Set<String> unused = new TreeSet<String>(ENTRIES.stringPropertyNames());
        unused.removeAll(writtenKeys());
        unused.removeAll(builtKeys());
        for(String key : ENTRIES.stringPropertyNames())
            if(key.startsWith("tips.")) unused.remove(key);
        return unused;
    }

    /** Never fails, because the owner may write words before the game needs them. GitHub shows the warning. */
    @Test
    public void unusedEntriesAreReported() throws IOException {
        Set<String> unused = unusedKeys();
        if(!unused.isEmpty())
            System.out.println("::warning file=android/assets/text.properties::Nothing reads these yet: " + unused
                    + ". They may be for something that isn't built, so ask the owner before deleting any");
    }

    @Test
    public void placeholdersMatchWhatTheCodeFillsIn() throws IOException {
        Map<String, Integer> filled = new HashMap<String, Integer>();
        for(String key : new String[]{"star_map.system", "planet.type", "planet.gravity", "planet.atmosphere",
                "planet.air", "tip.label", "hint.return_to_ship", "hint.jump", "hint.shoot", "hint_pad.other",
                "message.boss", "message.pad_disconnected", "message.using_device", "death_cause.terran_boss",
                "death_cause.ringed_boss", "death_cause.ringed_boss_piece", "hud.oxygen", "pause.power",
                "pause.range", "pause.speed", "pause.jump", "pause.midasium", "collective.balance",
                "collective.short_by", "collective.retire_question", "controls.change_question",
                "controls.change_question_unused", "pad.other_button", "pad.other_axis", "cheats.on", "cheats.off",
                "cheats.doors_unlocked"})
            filled.put(key, 1);
        for(String key : new String[]{"hint.move_and_aim", "message.sold", "collective.buy_question"})
            filled.put(key, 2);

        Set<String> used = new TreeSet<String>(ENTRIES.stringPropertyNames());
        used.removeAll(unusedKeys());
        for(String key : used) {
            Set<String> found = new TreeSet<String>(), wanted = new TreeSet<String>();
            Matcher matcher = Pattern.compile("\\{[^}]*\\}").matcher(ENTRIES.getProperty(key));
            while(matcher.find()) found.add(matcher.group());
            for(int i = 0; filled.containsKey(key) && i < filled.get(key); i++) wanted.add("{" + i + "}");
            assertEquals(key, wanted, found);
        }
    }

    @Test
    public void numbersAreFilledInAsTheyAre() {
        assertEquals("Midasium: 1234", Text.get("pause.midasium", 1234));
    }

    @Test
    public void planetTypesAreCalledWhatTheLoreCallsThem() {
        assertEquals("Terran", World.getTypeName(0));
        assertEquals("Ringed", World.getTypeName(2));
        assertEquals("Artificial", World.getTypeName(5));
        assertEquals("planet_station", World.getType(5)); //the art and the economy still go by this
    }

    @Test
    public void bossesAreCalledByTheirNewNames() {
        assertEquals("Lashed by Gorgebloom", DeathCause.describe(DeathCause.of("boss_bergamot_body")));
        assertEquals("Splashed by Ocullet", DeathCause.describe(DeathCause.of("boss_glibber_piece")));
        assertEquals("Engulfed by Ocullet", DeathCause.describe(DeathCause.of("boss_glibber_eye")));
    }

    @Test
    public void everyKnownEnemyHasItsOwnCauseOfDeath() {
        for(String enemy : new String[]{"enemy_crawler", "enemy_hopper", "enemy_dropper", "enemy_rock", "enemy_wasp",
                "enemy_gnats", "enemy_turret_bullet", "enemy_burrower", "boss_bergamot", "boss_glibber",
                "boss_glibber_piece"}) {
            assertFalse(enemy, DeathCause.of(enemy).equals(DeathCause.UNKNOWN));
            assertFalse(enemy, DeathCause.describe(DeathCause.of(enemy)).contains("?"));
        }
    }
}
