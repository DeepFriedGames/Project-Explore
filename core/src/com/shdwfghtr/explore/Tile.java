package com.shdwfghtr.explore;

/** What the ground does, for each symbol. assets/map/_legend.toml says so. */
public class Tile {
    public static final int WIDTH = 16, HEIGHT = 16;

    //looked up for every tile of a planet again and again, so they're kept in tables
    private static final boolean[] SOLID = new boolean[Legend.SIZE], VISIBLE = new boolean[Legend.SIZE],
            BREAKABLE = new boolean[Legend.SIZE], DISRUPTABLE = new boolean[Legend.SIZE],
            ROTATIONAL = new boolean[Legend.SIZE];

    static {
        for(char c = 0; c < SOLID.length; c++) {
            Legend.Entry entry = Legend.get(c);
            if(entry == null) continue;
            SOLID[c] = entry.solid;
            VISIBLE[c] = entry.tile != null;
            BREAKABLE[c] = "shot".equals(entry.breaks);
            DISRUPTABLE[c] = "step".equals(entry.breaks);
            ROTATIONAL[c] = entry.turns;
        }
    }

    private static boolean is(boolean[] table, char t) {
        return t < table.length && table[t];
    }

    public static boolean isSolid(char t) { return is(SOLID, t); }

    static boolean isVisible(char t) { return is(VISIBLE, t); }

    /** By a shot. */
    public static boolean isBreakable(char t) { return is(BREAKABLE, t); }

    /** By stepping on it. */
    static boolean isDisruptable(char t) { return is(DISRUPTABLE, t); }

    /** Whether its picture turns towards the ground beside it. */
    static boolean isRotational(char t) { return is(ROTATIONAL, t); }
}
