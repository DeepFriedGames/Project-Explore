package com.shdwfghtr.asset;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.shdwfghtr.entity.Boss;
import com.shdwfghtr.entity.Entity;
import com.shdwfghtr.entity.Item;
import com.shdwfghtr.explore.Upgrade;
import com.shdwfghtr.explore.World;

import java.util.Collections;
import java.util.Set;

/** The items that the player has found. Each is saved under its name and the place it was found, separated by commas,
 *  with whether it's switched on. That's also how a planet knows which items to leave out. */
public class InventoryService {
    private static final Preferences inventory = Gdx.app.getPreferences("inventory");
    /** What the Collective sells has no place on a planet, so these names say where it came from instead. */
    public static final String ANTI_GRAVITY = "item_anti_gravity,collective", BELL_JAR = "item_bell_jar,collective";

    public static void initialize() {
        fillOptionalItems();

        String[] itemsGen = {"power_up", "jump_up", "speed_up", "range_up"};
        Collections.addAll(Item.GENERIC_ITEMS, itemsGen);
    }

    /** Forgets everything, for a new player. */
    public static void reset() {
        inventory.clear();
        inventory.flush();
        fillOptionalItems();
    }

    /** lists the upgrades that the player doesn't have yet */
    private static void fillOptionalItems() {
        Item.OPTIONAL_ITEMS.clear();
        String[] itemsOpt = {"charge_shot", "charge_missile", "wide_shot", "homing_missile",
                "razor_jump", "charge_bomb", "swift_boots"};
        boolean add;
        for(String item : itemsOpt) {
            add = true;
            for(String key : inventory.get().keySet())
                if(key.contains(item)) add = false;
            if(add) Item.OPTIONAL_ITEMS.add(item);
        }
    }

    /** The saved names of everything the player has found. */
    public static Set<String> getItems() {
        return inventory.get().keySet();
    }

    /** Whether the player found an item with this in its name, and it's switched on. */
    public static boolean isActive(String itemName) {
        for(String key : getItems())
            if(key.contains(itemName) && inventory.getBoolean(key))
                return true;
        return false;
    }

    /** Whether the player has this one item, by its saved name, switched on or off. */
    public static boolean has(String key) {
        return inventory.contains(key);
    }

    /** Whether this one item, by its saved name, is switched on. */
    public static boolean isSwitchedOn(String key) {
        return inventory.getBoolean(key);
    }

    /** Switches one item on or off, by its saved name. */
    public static void toggle(String key) {
        inventory.putBoolean(key, !isSwitchedOn(key));
        inventory.flush();
    }

    /** Whether the player has found one of these in this run, on any planet. */
    public static boolean knows(Upgrade upgrade) {
        for(String key : getItems())
            if(key.startsWith(upgrade.getItemName() + ",")) return true;
        return false;
    }

    /** How many of these the player has taken from the rooms of this planet, kept or sold. What its boss left isn't one. */
    public static int countTaken(World world, Upgrade upgrade) {
        String start = upgrade.getItemName() + "," + world.getName() + ",";
        int count = DataService.isSoldFrom(world, upgrade) ? 1 : 0;
        for(String key : getItems())
            if(key.startsWith(start) && !Boss.isPrize(world, key)) count++;
        return count;
    }

    /** Whether the player already took this from its place on this planet. */
    public static boolean contains(World world, Entity entity) {
        return inventory.contains(DataService.getSaveString(world, entity));
    }

    /** Adds an item, switched on. Returns false if the player already has it. */
    public static boolean add(String key) {
        if(inventory.contains(key)) return false;
        inventory.putBoolean(key, true);
        inventory.flush();
        return true;
    }

    /** Whether an item only fills up oxygen, missiles or armor. Enemies drop these all the time. */
    public static boolean isRefill(String itemName) {
        return itemName.startsWith("item_O2_") || itemName.equals("item_ammo") || itemName.equals("item_armor");
    }

    /** Older versions remembered where every refill was picked up, and none could be dropped there again. */
    public static void removeRefills() {
        boolean changed = false;
        for(String key : getItems().toArray(new String[0]))
            if(isRefill(key.split(",")[0])) {
                inventory.remove(key);
                changed = true;
            }
        if(changed) inventory.flush();
    }
}
