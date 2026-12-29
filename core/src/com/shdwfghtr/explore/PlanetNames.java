package com.shdwfghtr.explore;

import java.util.Random;

/** What the planets of a star system are called, the way astronomers name them: the star, then a letter or a
 *  numeral for each planet, counted from the inside out. The stars are invented, so no name claims to be a real
 *  planet. These names are only shown. Saves use World.getName. */
public class PlanetNames {
    private static final long SALT = 0x4E414D45L; //any number, but changing it renames every system

    //invented catalogues, written like Kepler-186 and HD 40307
    static final String[] CATALOGUES = {"Ostrander-", "Halloran-", "Tessaly-", "Vell ", "Marrow ", "QD ", "XC "};
    //the game's font has no Greek letters, so they're spelled out
    static final String[] GREEK = {"Alpha", "Beta", "Gamma", "Delta", "Epsilon", "Zeta", "Eta", "Theta", "Iota",
            "Kappa", "Lambda", "Mu", "Sigma", "Tau", "Omega"};
    //"of the lantern", "of the anchor" and so on, for constellations that aren't in our sky
    static final String[] CONSTELLATIONS = {"Lanternae", "Ancorae", "Astrolabii", "Clepsydrae", "Cribri", "Mallei",
            "Fusi", "Vitri", "Salamandrae"};
    static final String[] PROPER = {"Aldrith", "Caldan", "Corvane", "Halcyra", "Isaura", "Maren", "Oriel", "Sunniva",
            "Tamber", "Veyra", "Ysolde", "Zerin", "Amaranth", "Brisa", "Celandine", "Elowen", "Ferelith", "Ilvane", "Jessamy",
            "Liorah", "Nerys", "Ottilie", "Quillon", "Seren"};
    static final String[] LETTERS = {"b", "c", "d", "e", "f", "g", "h", "i"};
    static final String[] NUMERALS = {"I", "II", "III", "IV", "V", "VI", "VII", "VIII"};

    /** The names of a system's planets, the closest to the star first. The same seed always gives the same names.
     *  It has its own random numbers, so that the planets stay the same. */
    public static String[] of(long systemSeed, int planets) {
        Random random = new Random(scramble(systemSeed ^ SALT));
        String star;
        String[] suffixes = LETTERS;
        switch(random.nextInt(8)) {
            case 0: case 1: //Bayer's way, a Greek letter and a constellation
                star = pick(GREEK, random) + " " + pick(CONSTELLATIONS, random);
                break;
            case 2: case 3: //Flamsteed's way, a number and a constellation
                star = (random.nextInt(98) + 2) + " " + pick(CONSTELLATIONS, random);
                break;
            case 4: //a star with a name of its own
                star = pick(PROPER, random);
                suffixes = NUMERALS;
                break;
            default: //one of countless stars in a catalogue
                String catalogue = pick(CATALOGUES, random);
                star = catalogue + (random.nextInt(catalogue.endsWith("-") ? 900 : 49000) + 100);
        }
        String[] names = new String[planets];
        for(int i = 0; i < planets; i++)
            names[i] = star + " " + suffixes[i];
        return names;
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
