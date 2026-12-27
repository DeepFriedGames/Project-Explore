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

    //the Collective's message screen. It's cheerful, polite and the same to everyone
    public static final String COLLECTIVE = "Collective";
    public static final String COLLECTIVE_TITLE = "The Collective";
    public static final String COLLECTIVE_GREETING = "Hello, Explorer! It's wonderful to hear from you.\n"
            + "Send us your midasium, and we'll send something lovely back.";
    public static final String COLLECTIVE_THANKS = "Thank you, Explorer! Your parcel has arrived.\n"
            + "We hope you enjoy it. We know we enjoyed the midasium!";
    public static final String GENERATOR = "Anti-Gravity Field Generator";
    public static final String GENERATOR_TEXT = "Heavy worlds will feel just like home.";
    public static final String BELL_JAR = "Bell Jar";
    public static final String BELL_JAR_TEXT = "No more bad air: no leaks, dust or pressure.";
    public static final String NAUTILUS = "Nautilus";
    public static final String NAUTILUS_TEXT = "Stroll through the deepest seas.";
    public static final String TERRA_FIRMA = "Terra Firma";
    public static final String TERRA_FIRMA_TEXT = "Firm footing on the finest storms.";
    public static final String BUY = "Buy";
    public static final String NOT_NOW = "Not now";
    public static final String OWNED = "Owned";
    public static final String NOT_AVAILABLE = "Not available yet";
    /** Followed by the amount that's missing. */
    public static final String SHORT_BY = "You need ";
    public static final String SHORT_BY_END = " more";
    /** Followed by the price and the item. */
    public static final String CONFIRM_BUY = "Send ";
    public static final String CONFIRM_BUY_END = "?\nAll sales are wonderfully final!";
    public static final String BACK = "Back";
}
