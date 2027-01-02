package com.shdwfghtr.explore;

import java.util.Arrays;
import java.util.Random;
import com.shdwfghtr.asset.Text;

/** What the planets of a star system are called, the way astronomers name them: the star, then a letter or a
 *  numeral for each planet, counted from the inside out. The stars are invented, so no name claims to be a real
 *  planet. These names are only shown. Saves use World.getName. */
public class PlanetNames {
    private static final long SALT = 0x4E414D45L; //any number, but changing it renames every system

    static final String[] LETTERS = {"b", "c", "d", "e", "f", "g", "h", "i"};
    static final String[] NUMERALS = {"I", "II", "III", "IV", "V", "VI", "VII", "VIII"};

    /** The names of a system's planets, the closest to the star first. The same seed always gives the same names.
     *  It has its own random numbers, so that the planets stay the same. */
    public static String[] of(long systemSeed, int planets) {
        String star = star(systemSeed);
        String[] suffixes = Arrays.asList(Text.list("star_name.proper")).contains(star) ? NUMERALS : LETTERS;
        String[] names = new String[planets];
        for(int i = 0; i < planets; i++)
            names[i] = star + " " + suffixes[i];
        return names;
    }

    /** The name of the star itself, which is what the player calls the whole system. */
    public static String star(long systemSeed) {
        Random random = new Random(scramble(systemSeed ^ SALT));
        switch(random.nextInt(8)) {
            case 0: case 1: //Bayer's way, a Greek letter and a constellation
                return pick(Text.list("star_name.greek"), random) + " " + pick(Text.list("star_name.constellations"), random);
            case 2: case 3: //Flamsteed's way, a number and a constellation
                return (random.nextInt(98) + 2) + " " + pick(Text.list("star_name.constellations"), random);
            case 4: //a star with a name of its own
                return pick(Text.list("star_name.proper"), random);
            default: //one of countless stars in a catalogue
                String catalogue = pick(Text.list("star_name.catalogues"), random);
                boolean joined = catalogue.endsWith("-"); //to the number, without a space
                return catalogue + (joined ? "" : " ") + (random.nextInt(joined ? 900 : 49000) + 100);
        }
    }

    /** Where each planet comes, counting from 0 at the star, given the size of each one's orbit. */
    public static int[] places(int[] radii) {
        int[] places = new int[radii.length];
        for(int i = 0; i < radii.length; i++)
            for(int j = 0; j < radii.length; j++)
                if(radii[j] < radii[i] || radii[j] == radii[i] && j < i) places[i]++;
        return places;
    }

    /** Random starts out almost the same for seeds that are close together, such as 1 and 2, so they're mixed up
     *  first. These are the steps of SplitMix64. */
    private static long scramble(long seed) {
        seed = (seed ^ (seed >>> 30)) * 0xBF58476D1CE4E5B9L;
        seed = (seed ^ (seed >>> 27)) * 0x94D049BB133111EBL;
        return seed ^ (seed >>> 31);
    }

    private static String pick(String[] from, Random random) {
        return from[random.nextInt(from.length)];
    }
}
