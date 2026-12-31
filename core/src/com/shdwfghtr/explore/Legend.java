package com.shdwfghtr.explore;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.StreamUtils;
import com.electronwill.nightconfig.core.UnmodifiableConfig;
import com.electronwill.nightconfig.toml.TomlParser;

import java.io.Reader;
import java.util.BitSet;
import java.util.List;
import java.util.Map;

/** What every symbol in a room file means, read from assets/map/_legend.toml. Change it there, not here. The symbols
 *  that the code itself looks for also have names in Letter. */
final class Legend {
    /** What one symbol stands for. */
    static final class Entry {
        final char symbol, mirror; //mirror is the symbol it becomes when a room is mirrored
        final String tile, thing, breaks; //null if it has none
        final boolean solid, turns, patch;
        final float chance;
        final List<String> worlds; //the ones that have a picture of this tile. Null for all

        private Entry(char symbol, String tile, UnmodifiableConfig config) {
            this.symbol = symbol;
            this.tile = tile;
            thing = config.get("thing");
            breaks = config.get("breaks");
            solid = config.getOrElse("solid", false);
            turns = config.getOrElse("turns", false);
            patch = config.getOrElse("patch", false);
            worlds = config.get("worlds");
            chance = config.<Number>getOrElse("chance", 1).floatValue();
            mirror = config.getOrElse("mirror", String.valueOf(symbol)).charAt(0);
        }

        /** Whether this planet type, as numbered by World.getType, has this tile. */
        boolean isIn(int planetType) {
            return worlds == null || worlds.contains(World.getType(planetType).replace("planet_", ""));
        }
    }

    /** When a wildcard may become this tile. */
    static final class Fill {
        static final String[] SIDES = {"above", "below", "left", "right"};
        final int weight; //how often, compared with the others
        /** What may be on each side, by symbol, with a space for anything that isn't solid. Null for everything. */
        private final BitSet[] accepts = new BitSet[SIDES.length];

        private Fill(UnmodifiableConfig config, UnmodifiableConfig groups, Entry[] entries) {
            weight = config.getInt("weight");
            for(int side = 0; side < SIDES.length; side++) {
                List<String> names = config.get(SIDES[side]);
                if(names == null) continue;
                accepts[side] = new BitSet();
                for(String name : names) {
                    List<String> group = groups.get(name);
                    if(name.equals("empty")) accepts[side].set(' ');
                    else if(group == null) accepts[side].set(find(entries, name).symbol);
                    else for(String member : group) accepts[side].set(find(entries, member).symbol);
                }
            }
        }

        private static Entry find(Entry[] entries, String tile) {
            for(Entry entry : entries)
                if(entry != null && tile.equals(entry.tile)) return entry;
            throw new IllegalArgumentException("map/_legend.toml has no tile called " + tile);
        }

        private boolean accepts(int side, char other) {
            if(accepts[side] == null) return true;
            if(!Tile.isSolid(other)) return accepts[side].get(' ');
            return getFill(other) == null || accepts[side].get(other); //the rules leave out crates, doors and so on
        }
    }

    /** More than any symbol, as a number. */
    static final int SIZE = 256;
    private static final int FIRST_WITHOUT_SYMBOL = 128; //the ones that can be typed are below

    //made when it's first needed, by which time the game's files can be read. Java makes sure that it happens once
    private static final Fill[] FILLS = new Fill[SIZE];
    private static final Entry[] ENTRIES = read();

    private Legend() { }

    /** A file in assets/map. The program that makes rooms runs in the project's folder, without the game. */
    static FileHandle file(String name) {
        return Gdx.files == null ? new FileHandle("android/assets/map/" + name) : Gdx.files.internal("map/" + name);
    }

    private static Entry[] read() {
        Entry[] entries = new Entry[SIZE];
        Reader reader = file("_legend.toml").reader("UTF-8");
        try {
            UnmodifiableConfig file = new TomlParser().parse(reader), legend = file.get("legend"), tiles = file.get("tiles");
            for(Map.Entry<String, Object> line : legend.valueMap().entrySet()) {
                char symbol = line.getKey().charAt(0);
                UnmodifiableConfig config = (UnmodifiableConfig) line.getValue();
                entries[symbol] = new Entry(symbol, config.<String>get("tile"), config);
            }
            //the game needs one character for every tile, so these get one that no room can use by accident
            char next = FIRST_WITHOUT_SYMBOL;
            if(tiles != null)
                for(Map.Entry<String, Object> line : tiles.valueMap().entrySet())
                    entries[next] = new Entry(next++, line.getKey(), (UnmodifiableConfig) line.getValue());
            UnmodifiableConfig fill = file.get("fill");
            for(Map.Entry<String, Object> line : fill.valueMap().entrySet())
                FILLS[Fill.find(entries, line.getKey()).symbol] = new Fill((UnmodifiableConfig) line.getValue(), file.<UnmodifiableConfig>get("groups"), entries);
        } finally {
            StreamUtils.closeQuietly(reader);
        }
        return entries;
    }

    /** Null for a space, and for a symbol that means nothing. */
    static Entry get(char symbol) {
        return symbol < ENTRIES.length ? ENTRIES[symbol] : null;
    }

    /** Null if a wildcard never becomes this tile. */
    static Fill getFill(char symbol) {
        return symbol < SIZE ? FILLS[symbol] : null;
    }

    /** Whether the other tile may be on this side of the first, as numbered in Fill.SIDES, which has a rule. Both have
     *  a say. */
    static boolean agree(char tile, char other, int side) {
        Fill otherFill = getFill(other);
        return getFill(tile).accepts(side, other) && (otherFill == null || otherFill.accepts(side ^ 1, tile));
    }

    /** The symbol for a thing, such as "crawler". */
    static Entry getThing(String name) {
        for(Entry entry : ENTRIES)
            if(entry != null && name.equals(entry.thing)) return entry;
        throw new IllegalArgumentException("map/_legend.toml has no thing called " + name);
    }

    /** The symbol for a tile, such as "rock2". */
    static Entry getTile(String name) {
        for(Entry entry : ENTRIES)
            if(entry != null && name.equals(entry.tile)) return entry;
        throw new IllegalArgumentException("map/_legend.toml has no tile called " + name);
    }

    static char mirror(char symbol) {
        Entry entry = get(symbol);
        return entry == null ? symbol : entry.mirror;
    }
}
