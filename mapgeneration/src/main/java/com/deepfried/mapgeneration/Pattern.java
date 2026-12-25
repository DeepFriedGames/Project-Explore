package com.deepfried.mapgeneration;

import java.util.BitSet;

/** A square piece of a hand-made room, and the pieces that fit when they overlap it by all but one row or column. */
public class Pattern {
    public final int id;
    public final char[][] tiles;
    public int count; //how often it was seen
    /** What fits above, below, to the left and to the right. */
    final BitSet[] fits = {new BitSet(), new BitSet(), new BitSet(), new BitSet()};
    final BitSet places = new BitSet(); //where in a room it was seen

    Pattern(int id, char[][] tiles) {
        this.id = id;
        this.tiles = tiles;
    }

    /** Whether the other piece can lie this far away from this one. */
    boolean agreesWith(Pattern other, int dx, int dy) {
        int size = tiles.length;
        for(int y = Math.max(0, dy); y < Math.min(size, size + dy); y++)
            for(int x = Math.max(0, dx); x < Math.min(size, size + dx); x++)
                if(tiles[y][x] != other.tiles[y - dy][x - dx]) return false;
        return true;
    }
}
