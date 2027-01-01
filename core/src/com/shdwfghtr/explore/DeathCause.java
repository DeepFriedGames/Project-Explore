package com.shdwfghtr.explore;

import com.shdwfghtr.asset.Text;

/** What took the last of the oxygen, as the name of its text. */
public class DeathCause {
    public static final String OXYGEN = "death_cause.oxygen", SUIT_LEAK = "death_cause.suit_leak",
            SPIKES = "death_cause.spikes", UNKNOWN = "death_cause.unknown";

    /** @param enemy the name of its picture */
    public static String of(String enemy) {
        if(enemy.equals("enemy_crawler")) return "death_cause.crawler";
        if(enemy.equals("enemy_hopper")) return "death_cause.hopper";
        if(enemy.equals("enemy_dropper")) return "death_cause.dropper";
        if(enemy.equals("enemy_rock")) return "death_cause.rock";
        if(enemy.equals("enemy_wasp")) return "death_cause.wasp";
        if(enemy.equals("enemy_gnats")) return "death_cause.gnats";
        if(enemy.equals("enemy_turret_bullet")) return "death_cause.turret";
        if(enemy.startsWith("enemy_burrower")) return "death_cause.burrower";
        if(enemy.startsWith("boss_bergamot")) return "death_cause.terran_boss";
        if(enemy.equals("boss_glibber_piece")) return "death_cause.ringed_boss_piece";
        if(enemy.startsWith("boss_glibber")) return "death_cause.ringed_boss";
        return UNKNOWN;
    }

    public static String describe(String cause) {
        String boss = cause.startsWith("death_cause.terran_boss") ? "boss.terran" : "boss.ringed";
        return Text.get(cause, Text.get(boss)); //only a boss's line has a place for the name
    }
}
