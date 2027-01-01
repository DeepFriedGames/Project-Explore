package com.shdwfghtr.explore;

import com.shdwfghtr.asset.Text;

/** Writes large numbers so that they fit on the screen: 9999, 12.3K, 1.2M, 3.4B. */
public class ShortNumber {
    private static final long FULL_BELOW = 10000;

    /** Rounds down, so the player never appears to have more than they do. */
    public static String format(long number) {
        if(number < 0) return "-" + format(number == Long.MIN_VALUE ? Long.MAX_VALUE : -number);
        if(number < FULL_BELOW) return Long.toString(number);

        String[] units = Text.list("number.units");
        long size = 1000;
        int unit = 0;
        while(unit < units.length - 1 && number / size >= 1000) {
            size *= 1000;
            unit++;
        }
        long tenths = number / (size / 10);
        return tenths / 10 + (tenths % 10 == 0 ? "" : "." + tenths % 10) + units[unit];
    }
}
