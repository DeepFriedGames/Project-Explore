package com.shdwfghtr.explore;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.StreamUtils;
import com.electronwill.nightconfig.core.UnmodifiableConfig;
import com.electronwill.nightconfig.toml.TomlParser;

import java.io.Reader;
import java.util.Map;

/** What every symbol in a room file means, read from assets/map/legend.toml. Change it there, not here. The symbols
 *  that the code itself looks for also have names in Letter. */
final class Legend {
    /** What one symbol stands for. */
    static final class Entry {
        final char symbol, mirror; //mirror is the symbol it becomes when a room is mirrored
        final String tile, thing, breaks; //null if it has none
        final boolean solid, turns, patch;
        final float chance;

        private Entry(char symbol, String tile, UnmodifiableConfig config) {
            this.symbol = symbol;
            this.tile = tile;
            thing = config.get("thing");
            breaks = config.get("breaks");
            solid = config.getOrElse("solid", false);
            turns = config.getOrElse("turns", false);
            patch = config.getOrElse("patch", false);
            chance = config.<Number>getOrElse("chance", 1).floatValue();
            mirror = config.getOrElse("mirror", String.valueOf(symbol)).charAt(0);
        }
    }

    /** More than any symbol, as a number. */
    static final int SIZE = 256;
    private static final int FIRST_WITHOUT_SYMBOL = 128; //the ones that can be typed are below

    //made when it's first needed, by which time the game's files can be read. Java makes sure that it happens once
    private static final Entry[] ENTRIES = read();

    private Legend() { }

    /** A file in assets/map. The program that makes rooms runs in the project's folder, without the game. */
    static FileHandle file(String name) {
        return Gdx.files == null ? new FileHandle("android/assets/map/" + name) : Gdx.files.internal("map/" + name);
    }

    private static Entry[] read() {
        Entry[] entries = new Entry[SIZE];
        Reader reader = file("legend.toml").reader("UTF-8");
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
        } finally {
            StreamUtils.closeQuietly(reader);
        }
        return entries;
    }

    /** Null for a space, and for a symbol that means nothing. */
    static Entry get(char symbol) {
        return symbol < ENTRIES.length ? ENTRIES[symbol] : null;
    }

    /** The symbol for a thing, such as "crawler". */
    static Entry getThing(String name) {
        for(Entry entry : ENTRIES)
            if(entry != null && name.equals(entry.thing)) return entry;
        throw new IllegalArgumentException("map/legend.toml has no thing called " + name);
    }

    /** The symbol for a tile, such as "rock2". */
    static Entry getTile(String name) {
        for(Entry entry : ENTRIES)
            if(entry != null && name.equals(entry.tile)) return entry;
        throw new IllegalArgumentException("map/legend.toml has no tile called " + name);
    }

    static char mirror(char symbol) {
        Entry entry = get(symbol);
        return entry == null ? symbol : entry.mirror;
    }
}
