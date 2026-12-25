package com.shdwfghtr.asset;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.shdwfghtr.entity.Door;
import com.shdwfghtr.entity.Entity;
import com.shdwfghtr.entity.Player;
import com.shdwfghtr.explore.Sector;
import com.shdwfghtr.explore.World;

/** The saved game: the star system, the player's strength, and what happened on each planet.
 *  What the player carries is saved by the InventoryService. */
public class DataService {
    private static final Preferences data = Gdx.app.getPreferences("data");

    /** Forgets everything, for a new player. */
    public static void reset() {
        data.clear();
        data.flush();
    }

    //the star system

    public static boolean hasSeed() {
        return data.contains("seed");
    }

    public static long getSeed() {
        return data.getLong("seed");
    }

    public static void setSeed(long seed) {
        data.putLong("seed", seed);
        data.flush();
    }

    public static void clearSeed() {
        data.remove("seed");
        data.flush();
    }

    //the player

    public static boolean hasPlayer() {
        return data.contains("power");
    }

    public static void save(Player player) {
        data.putFloat("bullet_life", player.bullet_life);
        data.putFloat("speed", player.speed);
        data.putFloat("jump_speed", player.jump_speed);
        data.putFloat("power", player.power);
        data.putFloat("health", player.health);

        data.putInteger("maxHealth", player.maxHealth);
        data.putInteger("maxMissiles", player.maxMissiles);
        data.putInteger("missiles", player.missiles);
        data.putInteger("armor", player.armor);
        data.putInteger("maxArmor", player.maxArmor);
        data.flush();
    }

    /** What was never saved stays as it is. The player always starts with full oxygen. */
    public static void load(Player player) {
        player.bullet_life = data.getFloat("bullet_life", player.bullet_life);
        player.speed = data.getFloat("speed", player.speed);
        player.jump_speed = data.getFloat("jump_speed", player.jump_speed);
        player.power = data.getFloat("power", player.power);

        player.maxHealth = data.getInteger("maxHealth", player.maxHealth);
        player.maxMissiles = data.getInteger("maxMissiles", player.maxMissiles);
        player.missiles = data.getInteger("missiles", player.missiles);
        player.armor = data.getInteger("armor", player.armor);
        player.maxArmor = data.getInteger("maxArmor", player.maxArmor);
        player.health = player.maxHealth;
    }

    //the planets

    public static boolean isExplored(Sector sector) {
        return data.getBoolean(getSaveString(sector), false);
    }

    public static void setExplored(Sector sector, boolean explored) {
        data.putBoolean(getSaveString(sector), explored);
        data.flush();
    }

    /** @param unknown the answer for a door that was never saved */
    public static boolean isLocked(World world, Door door, boolean unknown) {
        return data.getBoolean(getSaveString(world, door), unknown);
    }

    public static void setLocked(World world, Door door, boolean locked) {
        data.putBoolean(getSaveString(world, door), locked);
        data.flush();
    }

    public static boolean isBossBeaten(World world) {
        return data.contains(getBossString(world));
    }

    /** Remembers that the boss is beaten, and where its prizes are, so they can still be collected in a later visit. */
    public static void setBossBeaten(World world, float prizeX, float prizeY) {
        data.putString(getBossString(world), prizeX + "," + prizeY);
        data.flush();
    }

    /** The x and y of the prizes that a beaten boss left. */
    public static float[] getPrizePosition(World world) {
        String[] position = data.getString(getBossString(world)).split(",");
        return new float[]{Float.parseFloat(position[0]), Float.parseFloat(position[1])};
    }

    //The names that things are saved under. Changing them would lose what players have saved.

    /** The name of something on the planet the player is on. */
    public static String getSaveString(Entity entity) {
        return getSaveString(World.CURRENT, entity);
    }

    public static String getSaveString(World world, Entity entity) {
        String name = entity.getName().replace("_locked", ""); //the _locked tag is cumbersome for saving
        return name + "," + world.name + "," + entity.getX() + "," + entity.getY();
    }

    private static String getSaveString(Sector sector) {
        return sector.name + ',' + sector.getXi() + ',' + sector.getYi();
    }

    private static String getBossString(World world) {
        return "boss," + world.getName();
    }
}
