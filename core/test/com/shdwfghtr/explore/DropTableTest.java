package com.shdwfghtr.explore;

import com.shdwfghtr.entity.Boss;
import com.shdwfghtr.entity.Enemy;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class DropTableTest {
    /** Every kind of Enemy that isn't a boss, and the pictures it goes by. None: it's only ever a part of something. */
    private static final Map<String, List<String>> CREATURES = new HashMap<String, List<String>>();
    static {
        creature("Crawler", "enemy_crawler");
        creature("Snail", "enemy_snail");
        creature("Gnats", "enemy_gnats");
        creature("Dropper", "enemy_dropper");
        creature("Dropper$Rock", "enemy_rock");
        creature("Hopper", "enemy_hopper");
        creature("WaspNest", "enemy_wasp_nest");
        creature("Wasp", "enemy_wasp");
        creature("Turret", "enemy_turret", "enemy_smart_turret");
        creature("Turret$Projectile", "enemy_turret_bullet");
        creature("ChainEnemy"); //only Burrower is made from it
        creature("FixedChainEntity"); //nothing makes one
        creature("Burrower", "enemy_burrower_head", "enemy_burrower_tail");
        creature("Glibber$Body", "boss_glibber_body");
        creature("Glibber$Goop", "boss_glibber_piece");
    }

    private static void creature(String type, String... pictures) {
        CREATURES.put(type, Arrays.asList(pictures));
    }

    private static DropTable read() throws IOException {
        File file = new File(System.getProperty("assets"), "drops.txt");
        return DropTable.parse(new String(Files.readAllBytes(file.toPath()), "UTF-8"));
    }

    @Test
    public void everyCreatureHasARow() throws Exception {
        DropTable table = read();
        File root = new File(Enemy.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        List<String> found = new ArrayList<String>();
        for(File file : new File(root, "com/shdwfghtr/entity").listFiles()) {
            String name = file.getName().replace(".class", "");
            Class<?> type = Class.forName("com.shdwfghtr.entity." + name, false, getClass().getClassLoader());
            if(Enemy.class.isAssignableFrom(type) && type != Enemy.class && !Boss.class.isAssignableFrom(type)
                    && !Modifier.isAbstract(type.getModifiers())) found.add(name);
        }
        assertTrue(found.contains("Crawler"));
        for(String type : found) {
            assertTrue("Say what " + type + " drops, in drops.txt and here", CREATURES.containsKey(type));
            for(String picture : CREATURES.get(type))
                for(String planet : new String[]{"planet_terran", "planet_ringed"})
                    assertNotNull(picture + " has no row", table.getRow(picture, planet));
        }
    }

    /** About the oxygen that a kill gave a player with half a tank before there were tables. No midasium either, except
     *  from the nests, as nothing that comes out of them pays (#175). */
    @Test
    public void onlyNestsPayInBossFights() throws IOException {
        DropTable table = read();
        for(String picture : new String[]{"bergamot crawler", "boss_bergamot_nest_left", "boss_bergamot_nest_right",
                "boss_bergamot_vine", "boss_glibber_body", "boss_glibber_piece"}) {
            DropTable.Row row = table.getRow(picture, "planet_ringed");
            assertEquals(picture, picture.contains("nest"), row.most > 0);
            double oxygen = 0;
            for(int roll = 0; roll < 100; roll++) {
                String item = row.getRefill(roll, 0, 0);
                if(item != null) oxygen += item.equals("item_O2_large") ? 0.25 : 0.10;
            }
            assertEquals(picture, 7.8, oxygen, 0.5);
        }
    }

    @Test
    public void ringedRowsAreUsedOnRinged() throws IOException {
        DropTable table = read();
        assertEquals(1, table.getRow("enemy_crawler", "planet_terran").value);
        assertEquals(3, table.getRow("enemy_crawler", "planet_ringed").value);
        assertEquals(1, table.getRow("enemy_crawler", "planet_station").value);
        assertEquals(0, table.getRow("enemy_wasp", "planet_ringed").most);
        assertNull(table.getRow("enemy_unheard_of", "planet_terran"));
    }

    @Test
    public void waspsGiveRefillsAndNoMidasium() throws IOException {
        DropTable.Row row = read().getRow("enemy_wasp", "planet_ringed");
        Map<String, Integer> percent = new HashMap<String, Integer>();
        for(int roll = 0; roll < 100; roll++) {
            String item = row.getRefill(roll, 3, 0);
            percent.put(item, percent.containsKey(item) ? percent.get(item) + 1 : 1);
        }
        assertEquals(0, row.most);
        assertEquals(40, (int) percent.get("item_O2_small"));
        assertEquals(20, (int) percent.get("item_ammo"));
        assertEquals(10, (int) percent.get("item_O2_large"));
        assertEquals(30, (int) percent.get(null));
    }

    @Test
    public void oneRefillAtMostAndOnlyWhatCanBeCarried() {
        DropTable.Row row = DropTable.parse("snail  midasium 1-3,  armor 35%,  small oxygen 20%")
                .getRow("enemy_snail", "planet_terran");
        assertEquals("item_armor", row.getRefill(34, 0, 2));
        assertEquals("item_O2_small", row.getRefill(54, 0, 2));
        assertNull(row.getRefill(56, 0, 2));
        assertNull(row.getRefill(34, 0, 0)); //no armor yet, and no oxygen instead of it
        row = DropTable.parse("turret midasium 2, missile 50%").getRow("enemy_turret", "planet_terran");
        assertNull(row.getRefill(1, 0, 2));
        assertEquals("item_ammo", row.getRefill(1, 3, 0));
    }

    @Test(expected = IllegalArgumentException.class)
    public void aMistypedRowIsRefused() {
        DropTable.parse("snail midasium 1-3, armour 35%");
    }
}
