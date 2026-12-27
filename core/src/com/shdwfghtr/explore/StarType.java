package com.shdwfghtr.explore;

import com.badlogic.gdx.graphics.Color;

import java.util.Random;

/** The kinds of star that a system can have. Its light tints everything on the planets around it. */
public enum StarType {
    //        how often  its light   its picture on the star map
    BLUE     (10,        0xABC2FFFF, 0x8FAEFFFF),
    WHITE    (15,        0xFBF7FFFF, 0xF4F6FFFF),
    YELLOW   (25,        0xFFF1EAFF, 0xFFE680FF),
    ORANGE   (25,        0xFFDEBCFF, 0xFFB347FF),
    RED      (25,        0xFFBF7AFF, 0xFF6A3CFF);

    private static final long SALT = 0x57A2C0105L; //any number, but changing it gives every saved system another star

    private final int weight;
    public final Color light, picture;

    StarType(int weight, int light, int picture) {
        this.weight = weight;
        this.light = new Color(light);
        this.picture = new Color(picture);
    }

    /** The star of a system. It has its own random numbers, so that the planets stay the same. */
    public static StarType of(long systemSeed) {
        int total = 0;
        for(StarType type : values()) total += type.weight;
        int roll = new Random(systemSeed ^ SALT).nextInt(total);
        for(StarType type : values()) {
            roll -= type.weight;
            if(roll < 0) return type;
        }
        return YELLOW;
    }
}
