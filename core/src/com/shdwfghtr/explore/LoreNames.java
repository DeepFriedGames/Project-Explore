package com.shdwfghtr.explore;

/** What the player reads for things whose name in docs/LORE.md or docs/WORLDS.md isn't their name in the code.
 *  Only what's shown goes through here. Atlas regions, saves and classes keep their own names. */
public class LoreNames {
    public static final String TERRAN_BOSS = "Gorgebloom"; //Bergamot in the code
    public static final String RINGED_BOSS = "Ocullet"; //Glibber in the code

    /** The name of a planet type, as numbered by World.getType. */
    public static String planetType(int index) {
        String name = World.getType(index).replace("planet_", "");
        if(name.equals("station")) return "Artificial";
        return Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }
}
