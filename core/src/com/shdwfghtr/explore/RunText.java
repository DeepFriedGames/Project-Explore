package com.shdwfghtr.explore;

/** Every word on the death and victory screens. These are drafts, for the owner to rewrite.
 *  The Collective is always polite and cheerful. */
public class RunText {
    public static final String DEATH_TITLE = "Signal Lost";
    public static final String DEATH_MESSAGE = "The Collective thanks you for your service.\nA new explorer is standing by!";
    public static final String VICTORY_TITLE = "Wonderful News!";
    public static final String VICTORY_MESSAGE = "Both targets are cleared. The Collective is delighted.\n"
            + "Freighters are already on their way.";
    public static final String VICTORY_HINT = "A message awaits. Leave when ready!";
    public static final String CONFIRM_TITLE = "Start a new run?";
    public static final String CONFIRM_MESSAGE = "This run will be erased for good.";

    public static final String NEW_RUN = "New run";
    public static final String KEEP_EXPLORING = "Keep exploring";
    public static final String CANCEL = "Cancel";
    public static final String ERASE = "Erase and start";

    public static final String CAUSE = "Cause";
    public static final String TIME = "Time exploring";
    public static final String PLANETS = "Planets visited";
    public static final String BOSSES = "Bosses beaten";
    public static final String NO_BOSSES = "None";
    public static final String SEED = "System seed";

    public static final String CAUSE_OXYGEN = "Ran out of oxygen";
    public static final String CAUSE_LEAK = "Oxygen leaked from a torn suit";
    public static final String CAUSE_SPIKES = "Ran into spikes";
    public static final String CAUSE_UNKNOWN = "Unexplained. We're looking into it!";

    /** What to say when this enemy, by the name of its picture, took the last of the oxygen. */
    public static String cause(String name) {
        if(name.equals("enemy_crawler")) return "Bitten by a crawler";
        if(name.equals("enemy_hopper")) return "Trampled by a hopper";
        if(name.equals("enemy_dropper")) return "Flattened by a dropper";
        if(name.equals("enemy_rock")) return "Struck by a falling rock";
        if(name.equals("enemy_wasp")) return "Stung by a wasp";
        if(name.equals("enemy_gnats")) return "Swarmed by gnats";
        if(name.equals("enemy_turret_bullet")) return "Shot by a turret";
        if(name.startsWith("enemy_burrower")) return "Caught by a burrower";
        if(name.startsWith("boss_bergamot")) return "Lashed by " + LoreNames.TERRAN_BOSS;
        if(name.equals("boss_glibber_piece")) return "Splashed by " + LoreNames.RINGED_BOSS;
        if(name.startsWith("boss_glibber")) return "Engulfed by " + LoreNames.RINGED_BOSS;
        return CAUSE_UNKNOWN;
    }
}
