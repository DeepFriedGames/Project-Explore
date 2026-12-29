package com.shdwfghtr.explore;

/** What each place on a planet's plan is, as WorldLoader.generateCharacterMap() draws it: one letter for each room.
 *  An item's letter is also part of the names of its room files, so Room.BALL uses itemC0.txt. The letters inside
 *  those files are in Letter, and a few differ. */
final class Room {
    static final char NONE = '%', SHAFT = '|', HALL = '=', START = 'S', BOSS = '$';

    //the key items. A planet gets one of these
    static final char BALL = 'C', BOMBS = 'B', WALL_JUMP = 'W', DOUBLE_JUMP = 'J', PHASE_SHOT = 'P',
            MIDASIUM = 'G', //the gravity suit used to be here
            MYSTERY = 'I';  //an upgrade that the player doesn't have yet, such as the charge shot

    //the smaller upgrades. A planet gets one to three, and can have two the same
    static final char OXYGEN_TANK = 'O', MISSILES = 'M', ARMOR = 'A';

    private Room() { }
}
