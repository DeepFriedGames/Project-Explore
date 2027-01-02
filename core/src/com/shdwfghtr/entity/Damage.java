package com.shdwfghtr.entity;

/** What each thing that hurts the player takes per hit. To be tuned by playing: all the numbers are here. What the
 *  player's own shots and bombs do is their power. */
enum Damage {
    //oxygen, armor
    GNATS(2, 0),
    TURRET_SHOT(1, 1),
    SPIKES(4, 1),
    GOOP(3, 1),
    HOPPER(3, 1),
    ROCK(6, 1),             //thrown up by a dropper
    CRAWLER(8, 1),
    GLIBBER_BODY(8, 2),
    GLIBBER_EYE(12, 4),
    GORGEBLOOM(0, 4),       //its body, vines and thorns
    WASP(18, 2),
    BURROWER(18, 6);        //not on any planet yet

    /** Armor lowers this, and never the armor damage. */
    final int oxygen;
    /** How many points of armor it takes. A plate on the screen is two. */
    final int armor;

    Damage(int oxygen, int armor) {
        this.oxygen = oxygen;
        this.armor = armor;
    }

    /** How much oxygen a hit costs a player with this much armor. Gnats get in through the gaps. */
    float getOxygen(int armorWorn) {
        return this == GNATS ? oxygen : oxygen * Armor.getShare(armorWorn);
    }
}
