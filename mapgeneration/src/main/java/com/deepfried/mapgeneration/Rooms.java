package com.deepfried.mapgeneration;

import com.shdwfghtr.explore.RoomFile;
import com.shdwfghtr.explore.Sector;
import com.shdwfghtr.explore.Tile;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Reader;
import java.io.Writer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Reads, writes and dresses rooms in the game's text format. The first row is the top one. */
public class Rooms {
    public static final int WIDTH = Sector.WIDTH, HEIGHT = Sector.HEIGHT;

    private final File folder;
    private final Map<String, RoomFile> files = new HashMap<>();

    public Rooms(File folder) {
        this.folder = folder;
    }

    public char[][] read(String name) {
        return copy(readFile(name).tiles);
    }

    /** The sides where the room lets a door go, as in RoomFile. */
    public int getDoors(String name) {
        return readFile(name).doors;
    }

    /** What the game picks it for, as in RoomFile. */
    public String getGroup(String name) {
        return readFile(name).group;
    }

    private synchronized RoomFile readFile(String name) {
        RoomFile file = files.get(name);
        if(file == null) files.put(name, file = parse(name));
        return file;
    }

    private RoomFile parse(String name) {
        try (Reader reader = new InputStreamReader(new FileInputStream(new File(folder, name + ".toml")), "UTF-8")) {
            return new RoomFile(name, reader);
        } catch(IOException e) {
            throw new IllegalStateException("can't read " + name, e);
        }
    }

    /** The names of all rooms of a group, such as "hall" or "doorL". hall2 comes before hall10. */
    public List<String> getNames(String group) {
        List<String> names = new ArrayList<>();
        for(String file : folder.list())
            if(file.endsWith(".toml") && !file.startsWith("_")) names.add(file.substring(0, file.length() - 5));
        names.removeIf(name -> !group.equals(getGroup(name)));
        names.sort(Comparator.comparing((String name) -> name.replaceAll("[0-9]+$", "")).thenComparing(String::length).thenComparing(name -> name));
        return names;
    }

    /** All rooms of a group, in the same order. */
    public List<char[][]> readAll(String group) {
        List<char[][]> rooms = new ArrayList<>();
        for(String name : getNames(group)) rooms.add(read(name));
        return rooms;
    }

    public static void write(String kind, char[][] room, File file) throws IOException {
        try (Writer writer = new OutputStreamWriter(new FileOutputStream(file), "UTF-8")) {
            writer.write("kind = \"" + kind + "\"\n\ntiles = '''\n");
            for(char[] row : room) writer.write(new String(row) + "\n");
            writer.write("'''\n");
        }
    }

    public static char[][] mirror(char[][] room) {
        char[][] mirrored = new char[room.length][room[0].length];
        for(int y = 0; y < room.length; y++)
            for(int x = 0; x < room[y].length; x++) {
                char c = room[y][room[y].length - 1 - x];
                mirrored[y][x] = c == '/' ? '\\' : c == '\\' ? '/' : c;
            }
        return mirrored;
    }

    public static char[][] flip(char[][] room) {
        char[][] flipped = new char[room.length][];
        for(int y = 0; y < room.length; y++) flipped[y] = room[room.length - 1 - y].clone();
        return flipped;
    }

    /** Puts a door or a wall on top of a room, by the same rules as Sector.addTiles. */
    public static void dress(char[][] room, char[][] piece) {
        for(int y = 0; y < room.length; y++)
            for(int x = 0; x < room[y].length; x++)
                if(piece[y][x] != ' ') room[y][x] = piece[y][x];
    }

    public static char[][] copy(char[][] room) {
        char[][] copy = new char[room.length][];
        for(int y = 0; y < room.length; y++) copy[y] = room[y].clone();
        return copy;
    }

    public static boolean isSolid(char c) {
        return Tile.isSolid(c);
    }
}
