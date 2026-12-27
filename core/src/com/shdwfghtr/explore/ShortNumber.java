package com.shdwfghtr.explore;

/** Writes large numbers so that they fit on the screen: 9999, 12.3K, 1.2M, 3.4B. It uses only plain Java,
 *  so it can be tested on its own. */
public class ShortNumber {
    private static final long FULL_BELOW = 10000;
    private static final String[] UNITS = {"K", "M", "B", "T"};

    /** Rounds down, so the player never appears to have more than they do. */
    public static String format(long number) {
        if(number < 0) return "-" + format(number == Long.MIN_VALUE ? Long.MAX_VALUE : -number);
        if(number < FULL_BELOW) return Long.toString(number);

        long size = 1000;
        int unit = 0;
        while(unit < UNITS.length - 1 && number / size >= 1000) {
            size *= 1000;
            unit++;
        }
        long tenths = number / (size / 10);
        return tenths / 10 + (tenths % 10 == 0 ? "" : "." + tenths % 10) + UNITS[unit];
    }
}
