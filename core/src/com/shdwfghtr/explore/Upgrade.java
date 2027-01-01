package com.shdwfghtr.explore;

import com.shdwfghtr.asset.Text;

/** Everything a planet can hold for the player to keep, for StarDeal to hand out. */
public enum Upgrade {
    //the major ones: where they turn up, and the room each lies in. Those without a room of their own share the mystery room
    BALL("compression_orb", Stage.EARLY, Room.BALL),
    WALL_JUMP("wall_jump", Stage.EARLY, Room.WALL_JUMP),
    CHARGE_SHOT("charge_shot", Stage.EARLY, Room.MYSTERY),
    WIDE_SHOT("wide_shot", Stage.EARLY, Room.MYSTERY),
    SWIFT_BOOTS("swift_boots", Stage.EARLY, Room.MYSTERY),
    BOMBS("bomb", Stage.MID, Room.BOMBS),
    DOUBLE_JUMP("double_jump", Stage.MID, Room.DOUBLE_JUMP),
    PHASE_SHOT("phase_shot", Stage.MID, Room.PHASE_SHOT),
    RAZOR_JUMP("razor_jump", Stage.MID, Room.MYSTERY),
    CHARGE_BOMB("charge_bomb", Stage.MID, Room.MYSTERY),
    CHARGE_MISSILE("charge_missile", Stage.MID, Room.MYSTERY),
    HOMING_MISSILE("homing_missile", Stage.MID, Room.MYSTERY),
    //LATER: the Mach Boots, once they do something (#10)

    //the smaller ones, which any planet can have, and which add up
    OXYGEN_TANK("oxygen_tank", null, Room.OXYGEN_TANK),
    MISSILES("missiles", null, Room.MISSILES),
    ARMOR("armor_up", null, Room.ARMOR);

    public enum Stage { EARLY, MID }

    private final String id;
    final Stage stage; //null for the smaller ones
    final char room;

    Upgrade(String id, Stage stage, char room) {
        this.id = id;
        this.stage = stage;
        this.room = room;
    }

    /** What must be found first, or in the same star system, for this to be of any use. Null if nothing. */
    Upgrade getNeeded() {
        switch(this) {
            case BOMBS: return BALL;
            case CHARGE_BOMB: return BOMBS;
            case CHARGE_MISSILE:
            case HOMING_MISSILE: return MISSILES;
            default: return null;
        }
    }

    public boolean isMajor() {
        return stage != null;
    }

    /** The name of its entity, which it's also saved under. */
    public String getItemName() {
        return "item_" + id;
    }

    /** What the player reads. It's the same as on the pause page and when picking it up. */
    public String getTitle() {
        return Text.get("item." + id);
    }

    /** The major upgrade with this entity name. Null if it's anything else. */
    public static Upgrade findMajor(String itemName) {
        for(Upgrade upgrade : values())
            if(upgrade.isMajor() && upgrade.getItemName().equals(itemName)) return upgrade;
        return null;
    }
}
