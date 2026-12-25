package com.shdwfghtr.asset;

/** Turns numbers into short text and back. Seeds are typed and planets are named this way. */
public class ConversionService {
    private static final String ALPHABET = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";

    /** Negative numbers start with a minus sign. Planets are named with this, so positive ones have to stay as they are. */
    public static String toString(long l) {
        if(l == 0) return "0";

        StringBuilder result = new StringBuilder();
        long tmp = l;
        while (tmp != 0) {
            long module = tmp % ALPHABET.length();
            result.insert(0, ALPHABET.charAt((int) Math.abs(module)));
            tmp /= ALPHABET.length();
        }
        if(l < 0) result.insert(0, '-');
        return result.toString();
    }

    /** Turns any text into a number. Characters that aren't used are skipped, and too many of them
     *  simply lead to another number. */
    public static long toLong(String s) {
        long result = 0;
        for (int i = 0; i < s.length(); i++) {
            int digit = ALPHABET.indexOf(s.charAt(i));
            if(digit >= 0) result = result * ALPHABET.length() + digit;
        }
        return s.startsWith("-") ? -result : result;
    }

    /** Whether this character can be part of a number. */
    public static boolean isDigit(char c) {
        return ALPHABET.indexOf(c) >= 0;
    }
}
