package com.shdwfghtr.explore;

/** What the letters and signs in a room file stand for, where World.createEntities() puts something there. Tile knows
 *  the ones that are drawn as ground. The letters for whole rooms are in Room, and a few differ. */
final class Letter {
    static final char START = 'S', BOSS = '$', DOOR = 'D', SWITCH = '+', GOLD = '@',
            SHUT = '='; //solid but not drawn, where a shut door or a switch is

    static final char BALL = 'C', BOMBS = 'B', WALL_JUMP = 'W', DOUBLE_JUMP = 'J', PHASE_SHOT = 'P',
            MIDASIUM = 'G', MYSTERY = 'I', OXYGEN_TANK = 'O', MISSILES = 'M',
            ARMOR = 'H', MACH_BOOTS = 'A'; //no room holds the boots yet

    static final char CRAWLER = 'c', HOPPER = 'h', DROPPER = 'd', SNAIL = 's', WASP_NEST = 'w', GNATS = 'g', TURRET = 't';

    private Letter() { }
}
