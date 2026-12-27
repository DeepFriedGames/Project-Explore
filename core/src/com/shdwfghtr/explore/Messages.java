package com.shdwfghtr.explore;

/** What the player is told. These are drafts, kept together so they're easy to rewrite. */
public class Messages {
    public static final String MIDASIUM = "Midasium";
    public static final String FIRST_MIDASIUM = "MIDASIUM - GOLD!";
    /** Followed by the amount. */
    public static final String BOSS_PAID = "MIDASIUM FROM BOSS: ";

    /** Shown once, when a save from an older version had to be left behind. */
    public static final String OLD_SAVE_TITLE = "New Run";
    public static final String OLD_SAVE = "The game has changed, and your\n"
            + "old save no longer fits it.\n"
            + "A new run has started. Your\n"
            + "options and controls are kept.";

    //air. One line for the planet screens about what each kind does, which has to fit a narrow column
    public static final String AIR_NONE = "Hits make your suit leak";
    public static final String AIR_THIN = "Dust storms blind you";
    public static final String AIR_CRUSHING = "Pressure crushes armor";
    public static final String AIR_LIQUID = "The whole world is water";
    /** Shown the first time it happens on a visit, at the top of the screen. */
    public static final String SUIT_LEAK = "SUIT LEAK!";
    public static final String PRESSURE = "PRESSURE! ARMOR -1";
}
