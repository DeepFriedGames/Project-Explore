package com.shdwfghtr.explore;

/** The symbols of assets/map/_legend.toml that the code itself looks for, mostly where World.createEntities() puts
 *  something there. Tile knows what the ground does. An item has the same letter here, in Room and in its room's name. */
final class Letter {
    static final char START = 'S', BOSS = '$', DOOR = 'D', SWITCH = '+', GOLD = '@',
            SHUT = '=', //solid but not drawn, where a shut door or a switch is
            ERASED = '!'; //empty, where a door piece cleared what was there

    static final char BALL = 'C', BOMBS = 'B', WALL_JUMP = 'W', DOUBLE_JUMP = 'J', PHASE_SHOT = 'P',
            MIDASIUM = 'G', MYSTERY = 'I', OXYGEN_TANK = 'O', MISSILES = 'M',
            ARMOR = 'A', MACH_BOOTS = 'X'; //no room holds the boots yet

    static final char CRAWLER = 'c', HOPPER = 'h', DROPPER = 'd', SNAIL = 's', WASP_NEST = 'w', GNATS = 'g', TURRET = 't';

    private Letter() { }
}
