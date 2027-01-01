package com.shdwfghtr.explore;

/** What the player is told, kept together so it's easy to rewrite. Agents chose the words for the Collective's screen
 *  while the owner was away (#207), and the owner can still change them. The rest are drafts. */
public class Messages {
    public static final String MIDASIUM = "Midasium";
    public static final String FIRST_MIDASIUM = "MIDASIUM";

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

    //the hints at the start of a run. The message box holds two lines of about 30 letters
    public static final String HINT_MOVE = "MOVE: ";
    public static final String HINT_AIM = "AIM: ";
    public static final String HINT_JUMP = "JUMP: ";
    public static final String HINT_JUMP_HIGHER = "HOLD IT TO JUMP HIGHER";
    public static final String HINT_SHOOT = "SHOOT: ";
    public static final String HINT_OXYGEN = "YOUR OXYGEN IS RUNNING OUT\nARMOR MAKES IT LAST LONGER";
    //the screen between the star map and a planet. One of the tips is shown each time
    public static final String LOADING_TITLE = "TELEPORTING TO THE WORLD SURFACE";
    /** Followed by the player's back button. */
    public static final String LOADING_BACK = "PRESS ";
    public static final String LOADING_BACK_END = " TO RETURN TO SHIP";
    //one tip at a time is also shown on the star map, in the Collective and in the pause menu, after this
    public static final String TIP = "TIP: ";
    public static final String[] TIPS = {
            "Armor makes your oxygen last longer.",
            "Gold-flecked blocks hold midasium.",
            "Shoot a switch to open its locked door.",
            "Break the nest, and the wasps stop.",
            "A boss's midasium waits until you collect it."};

    //what the things are called that the player presses
    public static final String HINT_ARROW_KEYS = "ARROW KEYS";
    public static final String HINT_ARROWS = "THE ARROWS";
    public static final String HINT_ARROWS_AIM = "UP / DOWN ARROWS";
    public static final String HINT_STICK = "THE STICK";
    public static final String HINT_STICK_AIM = "STICK UP / DOWN";
    public static final String HINT_DPAD = "D-PAD";
    public static final String HINT_DPAD_AIM = "D-PAD UP / DOWN";
    /** Followed by the number, for a button or key without a name. */
    public static final String HINT_BUTTON = "BUTTON ";
    /** In the order of TouchHandler.BUTTONS. */
    public static final String[] HINT_TOUCH_BUTTONS = {"UP ARROW", "DOWN ARROW", "LEFT ARROW", "RIGHT ARROW",
            "Y BUTTON", "A BUTTON", "X BUTTON", "B BUTTON", "PAUSE BAR", "BACK BAR"};
    public static final String[] HINT_PAD_BUTTONS = {"A BUTTON", "B BUTTON", "X BUTTON", "Y BUTTON",
            "LEFT BUMPER", "RIGHT BUMPER", "LEFT TRIGGER", "RIGHT TRIGGER", "LEFT STICK BUTTON", "RIGHT STICK BUTTON",
            "START", "BACK", "D-PAD UP", "D-PAD DOWN", "D-PAD LEFT", "D-PAD RIGHT"};
    public static final String HINT_PAD_SELECT = "SELECT";

    //the same buttons on the controls page, where there's less room
    public static final String[] PAD_BUTTONS = {"A", "B", "X", "Y", "L1", "R1", "L2", "R2", "L3", "R3",
            "Start", "Back", "D-pad up", "D-pad down", "D-pad left", "D-pad right"};
    public static final String PAD_SELECT = "Select";
    /** Followed by the number, for a button or stick without a name. */
    public static final String PAD_BUTTON = "Button ";
    public static final String PAD_AXIS = "Axis ";
    public static final String[] PAD_AXES = {"Left stick X", "Left stick Y", "Right stick X", "Right stick Y"};
    /** What the buttons for pausing and for leaving a planet are called on the controls page. */
    public static final String PAUSE = "PAUSE";
    public static final String LEAVE = "LEAVE";
    public static final String RESET_BUTTONS = "Reset buttons";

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
    //LATER: it also stops leaks and dust, which matter once Rocky and Barren worlds are built
    public static final String BELL_JAR_TEXT = "Crushing air won't dent your armor.";
    //LATER, with their worlds: Nautilus, "Stroll through the deepest seas.", and Terra Firma, "Firm footing on the
    //finest storms."
    public static final String RETIRE = "Retirement";
    public static final String RETIRE_TEXT = "Put your feet up. You've earned it!";
    public static final String RETIRE_BUTTON = "Retire";
    /** Followed by the price. */
    public static final String CONFIRM_RETIRE = "Send ";
    public static final String CONFIRM_RETIRE_END = " and retire?\nYour run ends here, happily!";
    /** Told once in a run, when both kinds of boss are beaten. The message box holds two lines of about 30 letters. */
    public static final String BOTH_BOSSES = "BOTH TARGETS CLEARED!\nASK US ABOUT RETIREMENT";
    public static final String BUY = "Buy";
    public static final String NOT_NOW = "Not now";
    public static final String OWNED = "Owned";
    /** Followed by the amount that's missing. */
    public static final String SHORT_BY = "You need ";
    public static final String SHORT_BY_END = " more";
    /** Followed by the price and the item. */
    public static final String CONFIRM_BUY = "Send ";
    public static final String CONFIRM_BUY_END = "?\nAll sales are wonderfully final!";
    public static final String BACK = "Back";

    /** For an upgrade that the player has already. */
    public static String sold(String upgrade, long midasium) {
        return upgrade + " sold for " + midasium + " midasium";
    }
}
