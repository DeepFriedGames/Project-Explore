package com.shdwfghtr.asset;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.shdwfghtr.entity.Door;
import com.shdwfghtr.entity.Entity;
import com.shdwfghtr.entity.Item;
import com.shdwfghtr.entity.Player;
import com.shdwfghtr.explore.Sector;
import com.shdwfghtr.explore.StarSeed;
import com.shdwfghtr.explore.Upgrade;
import com.shdwfghtr.explore.World;

/** The saved game: the star system, the player's strength, and what happened on each planet.
 *  What the player carries is saved by the InventoryService. */
public class DataService {
    private static final Preferences data = Gdx.app.getPreferences("data");

    /** RAISE THIS NUMBER by one in any release where an older save would no longer fit: items, doors and gold blocks
     *  are saved by their place on a planet, so that means any change to room files, to how planets or star systems
     *  are made, or to the names that things are saved under. Players with an older save then start a new run. */
    public static final int SAVE_VERSION = 5;

    /** Forgets everything, for a new player. */
    public static void reset() {
        data.clear();
        newSteps = 0;
        data.putInteger("version", SAVE_VERSION);
        data.flush();
    }

    //the version of the save

    /** To be called when the game starts, before anything saved is read. A run saved by another version is forgotten.
     *  Options and controls are saved elsewhere, and stay. */
    public static void checkVersion() {
        if(data.getInteger("version", 0) == SAVE_VERSION) {
            forgetOldExplored();
            return;
        }

        //a seed alone isn't a run: nothing can be in the wrong place
        boolean run = !InventoryService.getItems().isEmpty();
        for(String key : data.get().keySet())
            if(!key.equals("seed") && !key.equals("version")) run = true;
        if(run) {
            reset();
            InventoryService.reset();
            data.putBoolean("save_notice", true);
        }
        data.putInteger("version", SAVE_VERSION);
        data.flush();
    }

    /** Explored rooms used to be saved as room, column and row, without the planet, so nothing says which planet such a
     *  mark belongs to. They're never read again, and are taken out here. Nothing else is saved under a name like that. */
    private static void forgetOldExplored() {
        boolean found = false;
        for(String key : data.get().keySet())
            if(key.matches("[^,]+,\\d+,\\d+")) {
                data.remove(key);
                found = true;
            }
        if(found) data.flush();
    }

    /** Whether the player still has to be told that their old run is gone. */
    public static boolean hasSaveNotice() {
        return data.getBoolean("save_notice", false);
    }

    public static void clearSaveNotice() {
        data.remove("save_notice");
        data.flush();
    }

    //midasium

    public static long getMidasium() {
        return data.getLong("midasium", 0);
    }

    public static void addMidasium(long amount) {
        long total = getMidasium() + amount;
        if(amount > 0 && total < 0) total = Long.MAX_VALUE; //a full purse, or it would wrap around to a debt
        data.putLong("midasium", total);
        data.flush();
    }

    /** Pays, if the player has enough. Otherwise nothing changes and this returns false. */
    public static boolean spendMidasium(long amount) {
        if(amount < 0 || amount > getMidasium()) return false;
        addMidasium(-amount);
        return true;
    }

    /** Sells an item, if the player has enough midasium. The midasium and the items are saved in separate files, so
     *  what was paid for is noted along with the payment, and handed over by deliverPurchase. */
    public static boolean buy(String item, long price) {
        if(InventoryService.has(item) || price > getMidasium()) return false;
        data.putString("delivery", item);
        spendMidasium(price); //saves both together
        deliverPurchase();
        return true;
    }

    /** Hands over an item that's paid for. If the game closed before this was done, it happens the next time. */
    public static void deliverPurchase() {
        String item = data.getString("delivery", "");
        if(item.isEmpty()) return;
        InventoryService.add(item);
        data.remove("delivery");
        data.flush();
    }

    /** Whether the player already took the midasium from this gold block, or sold this upgrade. Only for items: a door
     *  saves its lock under the same kind of name, so it would seem to be taken too. */
    public static boolean isEmptied(World world, Item item) {
        return data.contains(getSaveString(world, item));
    }

    /** Takes the midasium from a gold block, which stays empty from then on. */
    public static void emptyBlock(World world, Item gold, long value) {
        if(isEmptied(world, gold)) return;
        data.putBoolean(getSaveString(world, gold), true);
        addMidasium(value); //saves both together
    }

    /** Sells an upgrade that the player has already, from its place on this planet. */
    public static void sell(World world, Item item, long value) {
        emptyBlock(world, item, value); //saved the same way
    }

    /** Whether the player sold this upgrade when they found it on this planet. */
    public static boolean isSoldFrom(World world, Upgrade upgrade) {
        String start = upgrade.getItemName() + "," + world.getName() + ",";
        for(String key : data.get().keySet())
            if(key.startsWith(start)) return true;
        return false;
    }

    /** Whether the player broke the gold block here, by the column and row of its tile. It stays broken. */
    public static boolean isGoldBroken(World world, int x, int y) {
        return data.contains(getGoldString(world, x, y));
    }

    public static void setGoldBroken(World world, int x, int y) {
        data.putBoolean(getGoldString(world, x, y), true);
        data.flush();
    }

    /** How much of what this planet's boss threw out hasn't been picked up yet. */
    public static long getBossMidasium(World world) {
        return data.getLong(getBossMidasiumString(world), 0);
    }

    /** Picks up a piece of what a boss threw out. Only the player does this: nothing else pays for a boss. */
    public static void takeBossMidasium(World world, long value) {
        long taken = Math.min(value, getBossMidasium(world));
        data.putLong(getBossMidasiumString(world), getBossMidasium(world) - taken);
        addMidasium(taken); //saves both together
    }

    //the star system

    public static boolean hasSeed() {
        return data.contains("seed");
    }

    /** The run's seed, which decides every star on the way. */
    public static long getSeed() {
        return data.getLong("seed");
    }

    public static void setSeed(long seed) {
        data.putLong("seed", seed);
        data.flush();
    }

    /** Which upgrades are on which planet of this star system, as StarDeal writes it. It's empty for a star system from
     *  before they were handed out: there, each planet picks its own. */
    public static String getDeal() {
        return data.getString("deal", "");
    }

    public static void setDeal(String deal) {
        data.putString("deal", deal);
        data.flush();
    }

    /** How many stars of this run the player has left behind. */
    public static int getStar() {
        return data.getInteger("star", 0);
    }

    /** The seed of the star system that the player is in. */
    public static long getStarSeed() {
        return StarSeed.of(getSeed(), getStar());
    }

    public static void goToNextStar() {
        data.putInteger("star", getStar() + 1);
        data.remove("deal");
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
        player.speed = Math.max(player.speed, data.getFloat("speed", 0)); //a run from before the player got faster does too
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

    public static boolean isExplored(World world, Sector sector) {
        return data.getBoolean(getSaveString(world, sector), false);
    }

    /** Only a change is saved. Building a planet's map asks for every room, and most have nothing new to say. */
    public static void setExplored(World world, Sector sector, boolean explored) {
        if(explored == isExplored(world, sector)) return;
        data.putBoolean(getSaveString(world, sector), explored);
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

    /** Remembers that the boss is beaten, and where its prizes are, so they can still be collected in a later visit.
     *  So is its midasium, until each piece is picked up. */
    public static void setBossBeaten(World world, float prizeX, float prizeY, long midasium) {
        if(!isBossBeaten(world)) data.putLong(getBossMidasiumString(world), midasium);
        data.putString(getBossString(world), prizeX + "," + prizeY);
        data.putInteger("run_bosses", data.getInteger("run_bosses", 0) | 1 << world.index);
        data.flush();
    }

    /** The x and y of the prizes that a beaten boss left. */
    public static float[] getPrizePosition(World world) {
        String[] position = data.getString(getBossString(world)).split(",");
        return new float[]{Float.parseFloat(position[0]), Float.parseFloat(position[1])};
    }

    //the statistics of this run. They're kept with the rest, so whatever erases the save erases them too

    //Android can't read back what wasn't flushed yet, so the steps are added up here in between
    private static long newSteps;

    /** Counts one step of the game that wasn't paused. It's saved with the next flush. */
    public static void addPlayStep() {
        newSteps++;
    }

    public static long getPlaySteps() {
        return data.getLong("run_steps", 0) + newSteps;
    }

    public static void flush() {
        if(newSteps > 0) data.putLong("run_steps", getPlaySteps());
        newSteps = 0;
        data.flush();
    }

    public static void visitPlanet(String name) {
        String planets = data.getString("run_planets", "");
        if(("," + planets + ",").contains("," + name + ",")) return;
        data.putString("run_planets", planets.isEmpty() ? name : planets + "," + name);
        data.flush();
    }

    public static int getPlanetsVisited() {
        String planets = data.getString("run_planets", "");
        return planets.isEmpty() ? 0 : planets.split(",").length;
    }

    /** How many of the hints at the start of this run the player has been given. */
    public static int getHintsShown() {
        return data.getInteger("run_hints", 0);
    }

    public static void setHintsShown(int number) {
        data.putInteger("run_hints", number);
        data.flush();
    }

    /** Whether a boss of this planet type has been beaten in this run, on any planet. */
    public static boolean isBossTypeBeaten(int type) {
        return (data.getInteger("run_bosses", 0) & 1 << type) != 0;
    }

    /** Both kinds of boss are beaten, and the player hasn't heard from the Collective about it yet. */
    public static boolean isBossNewsOwed() {
        return isBossTypeBeaten(0) && isBossTypeBeaten(2) && !data.getBoolean("run_victory_shown", false);
    }

    public static void setBossNewsTold() {
        data.putBoolean("run_victory_shown", true);
        data.flush();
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

    private static String getSaveString(World world, Sector sector) {
        return "explored," + world.getName() + "," + sector.name + "," + sector.getXi() + "," + sector.getYi();
    }

    private static String getGoldString(World world, int x, int y) {
        return "gold_broken," + world.getName() + "," + x + "," + y;
    }

    private static String getBossMidasiumString(World world) {
        return "boss_midasium," + world.getName();
    }

    private static String getBossString(World world) {
        return "boss," + world.getName();
    }
}
