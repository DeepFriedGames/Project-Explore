package com.shdwfghtr.entity;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class DamageTest {
    @Test
    public void armorSavesPartOfTheOxygen() {
        assertEquals(1, Armor.getShare(0), 0);
        assertEquals(0.5f, Armor.getShare(3), 0.0001f);
        assertEquals(1 / 3f, Armor.getShare(6), 0.0001f);
        assertEquals(1, Armor.getShare(-1), 0);
    }

    @Test
    public void onlyGnatsIgnoreArmor() {
        for(Damage damage : Damage.values()) {
            assertEquals(damage.name(), damage.oxygen, damage.getOxygen(0), 0);
            assertEquals(damage.name(), damage == Damage.GNATS ? damage.oxygen : damage.oxygen / 2f,
                    damage.getOxygen(3), 0.0001f);
        }
    }
}
