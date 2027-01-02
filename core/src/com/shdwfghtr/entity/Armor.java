package com.shdwfghtr.entity;

/** How well armor protects the player's oxygen, from hits and from the planet's air. */
public class Armor {
    /** With this many points of armor, half of the oxygen is saved. */
    private static final float HALF = 3;

    /** The part of a loss of oxygen that still gets through this much armor: 1 without any, and never quite 0. */
    public static float getShare(int armor) {
        return HALF / (Math.max(armor, 0) + HALF);
    }
}
