package com.shdwfghtr.explore;

import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.StreamUtils;
import com.electronwill.nightconfig.core.UnmodifiableConfig;
import com.electronwill.nightconfig.toml.TomlParser;

import java.io.Reader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** One room, as drawn in a file in assets/map. docs/ROOMS.md describes the format. The first row is the top one. */
public final class RoomFile {
    private static final Set<String> KEYS = new HashSet<String>(Arrays.asList(
            "kind", "worlds", "weight", "doors", "idea", "tiles", "foreground", "background", "legend")),
            LEGEND_KEYS = new HashSet<String>(Arrays.asList("tile", "thing", "chance"));
    /** The kinds that the game picks from by world and weight. The others go where they fit, on every planet. */
    private static final Set<String> PICKED = new HashSet<String>(Arrays.asList("hall", "shaft", "item", "start", "boss"));
    /** Sides of a room, to add up. */
    public static final int LEFT = 1, RIGHT = 2, UP = 4, DOWN = 8, ALL_SIDES = LEFT | RIGHT | UP | DOWN;
    private static final List<String> SIDES = Arrays.asList("left", "right", "up", "down"); //in the same order
    private static final Map<String, RoomFile> ROOMS = new HashMap<String, RoomFile>();
    private static final Map<String, List<RoomFile>> GROUPS = new HashMap<String, List<RoomFile>>(); //by folder and group

    /** What a room's own legend says about one place, beyond what its symbol says. */
    static final class Detail {
        final char tile; //the picture of ground around the thing, or a space for none
        final float chance; //that the thing is there

        Detail(char tile, float chance) {
            this.tile = tile;
            this.chance = chance;
        }

        Detail mirror() {
            return new Detail(Legend.mirror(tile), chance);
        }
    }

    public final String kind;
    final String name;
    /** The rooms that the game picks one from: the kind, with the letter of what an item room holds, or the side of a
     *  door or wall, such as "hall", "itemA", "doorL" or "wallR". Null for a room that doesn't say its kind. */
    public final String group;
    static final int USUAL_WEIGHT = 100;
    /** How often it's picked, in hundredths: 10 is a tenth as often as the usual. */
    final int weight;
    private final List<String> worlds; //null for all
    /** The sides where a door may go, as drawn. */
    public final int doors;
    /** The ground and the things in it. The symbols are always those of _legend.toml, whatever the room calls them. */
    public final char[][] tiles;
    /** Only looks, in front of the creatures and behind everything. */
    final char[][] foreground, background;
    final Detail[][] details = new Detail[Sector.HEIGHT][Sector.WIDTH]; //mostly null

    /** All rooms of a group, in no order that matters.
     *  @param folder "" for the game's own */
    static synchronized List<RoomFile> getGroup(String folder, String group) {
        if(!GROUPS.containsKey(folder)) {
            GROUPS.put(folder, Collections.<RoomFile>emptyList()); //the folder has been read
            for(String name : list(folder))
                try {
                    RoomFile room = get(name);
                    if(room.group == null) throw new IllegalArgumentException("map/" + name + ".toml: it doesn't say its kind");
                    List<RoomFile> rooms = GROUPS.get(folder + room.group);
                    if(rooms == null) GROUPS.put(folder + room.group, rooms = new ArrayList<RoomFile>());
                    rooms.add(room);
                } catch(IllegalArgumentException e) {
                    System.out.println("left out a room with a mistake: " + e.getMessage()); //or loading would never end
                }
        }
        List<RoomFile> rooms = GROUPS.get(folder + group);
        return rooms == null ? Collections.<RoomFile>emptyList() : rooms;
    }

    /** The names of all rooms in a folder. Nothing can look into a folder inside the game's jar, so the desktop build
     *  puts a list there (desktop/build.gradle). */
    private static List<String> list(String folder) {
        List<String> names = new ArrayList<String>();
        for(FileHandle file : Legend.file(folder).list())
            if(file.name().endsWith(".toml") && !file.name().startsWith("_")) names.add(folder + file.nameWithoutExtension());
        if(names.isEmpty())
            for(String name : Legend.file("_rooms.txt").readString("UTF-8").split("\n"))
                if(name.startsWith(folder) && name.indexOf('/') == folder.length() - 1) names.add(name);
        Collections.sort(names);
        return names;
    }

    /** The room with this name, such as "hall3". Each file is read once. */
    static synchronized RoomFile get(String name) {
        RoomFile room = ROOMS.get(name);
        if(room == null) {
            Reader reader = file(name).reader("UTF-8");
            try {
                ROOMS.put(name, room = new RoomFile(name, reader));
            } finally {
                StreamUtils.closeQuietly(reader);
            }
        }
        return room;
    }

    private static FileHandle file(String name) {
        return Legend.file(name + ".toml");
    }

    /** @param name for messages about mistakes */
    public RoomFile(String name, Reader reader) {
        this.name = name;
        try {
            UnmodifiableConfig file = new TomlParser().parse(reader);
            checkKeys(file, KEYS);
            kind = file.get("kind");
            Number often = file.get("weight");
            weight = often == null ? USUAL_WEIGHT : (int) Math.round(often.doubleValue() * USUAL_WEIGHT);
            worlds = file.get("worlds");
            if((worlds != null || file.get("weight") != null) && !PICKED.contains(kind))
                throw new IllegalArgumentException("only a hall, shaft, item, start or boss room can have worlds or a weight");
            if(worlds == null && "boss".equals(kind)) throw new IllegalArgumentException("a boss room has to say its worlds");
            if(weight < 1 || weight > 1000 * USUAL_WEIGHT) throw new IllegalArgumentException("the weight has to be from 0.01 to 1000");
            if(worlds != null)
                for(String world : worlds) checkWorld(world);
            List<String> sides = file.get("doors");
            if(sides != null && !"hall".equals(kind) && !"shaft".equals(kind)) throw new IllegalArgumentException("only a hall or shaft can say where its doors go");
            int allowed = sides == null ? ALL_SIDES : 0;
            if(sides != null)
                for(String side : sides) {
                    if(!SIDES.contains(side)) throw new IllegalArgumentException("no side is called " + side);
                    allowed |= 1 << SIDES.indexOf(side);
                }
            doors = allowed;
            if(file.get("tiles") == null) throw new IllegalArgumentException("it has no tiles");
            UnmodifiableConfig own = file.get("legend");
            Map<String, Object> legend = own == null ? Collections.<String, Object>emptyMap() : own.valueMap();
            for(Map.Entry<String, Object> line : legend.entrySet()) {
                if(line.getKey().length() != 1) throw new IllegalArgumentException("a symbol is one character, unlike " + line.getKey());
                UnmodifiableConfig entry = (UnmodifiableConfig) line.getValue();
                checkKeys(entry, LEGEND_KEYS);
                if(entry.get("tile") != null) Legend.getTile(entry.<String>get("tile")); //or it says there's none
            }
            tiles = readPicture(file, "tiles");
            foreground = readPicture(file, "foreground");
            background = readPicture(file, "background");
            for(char[][] picture : new char[][][]{tiles, foreground, background}) checkTiles(picture, legend);
            for(int y = 0; y < Sector.HEIGHT; y++)
                for(int x = 0; x < Sector.WIDTH; x++) {
                    foreground[y][x] = findPicture(foreground[y][x], legend);
                    background[y][x] = findPicture(background[y][x], legend);
                    placeThing(x, y, legend);
                }
            joinPatches();
            group = kind == null ? null : findGroup();
        } catch(RuntimeException e) {
            throw new IllegalArgumentException("map/" + name + ".toml: " + e.getMessage(), e);
        }
    }

    /** The name of a file says nothing. What a room is for is in its kind and its drawing. check_rooms.py has the same rules. */
    private String findGroup() {
        switch(kind) {
            case "hall": case "shaft": case "start": case "boss": return kind;
            case "item": return kind + findReward();
            case "door": return kind + findDoorSide();
            case "wall":
                boolean right = tiles[Sector.HEIGHT / 2][Sector.WIDTH - 1] != ' ', bottom = tiles[Sector.HEIGHT - 1][Sector.WIDTH / 2] != ' ';
                if(right == bottom) throw new IllegalArgumentException("a wall has to be on the right or at the bottom");
                return kind + (right ? 'R' : 'D');
            default: throw new IllegalArgumentException("no kind is called " + kind);
        }
    }

    private char findReward() {
        char reward = Room.NONE;
        for(char[] row : tiles)
            for(char c : row)
                if(Character.isUpperCase(c)) {
                    if(reward != Room.NONE) throw new IllegalArgumentException("an item room has one letter for what it holds, not both " + reward + " and " + c);
                    reward = c;
                }
        if(reward == Room.NONE) throw new IllegalArgumentException("an item room needs the letter of what it holds");
        return reward;
    }

    private char findDoorSide() {
        for(int y = 0; y < Sector.HEIGHT; y++)
            for(int x = 0; x < Sector.WIDTH; x++)
                if(tiles[y][x] == Letter.DOOR) {
                    if(x == 0) return 'L';
                    if(x == Sector.WIDTH - 1) return 'R';
                    if(y == 0) return 'U';
                    if(y == Sector.HEIGHT - 1) return 'D';
                }
        throw new IllegalArgumentException("a door needs a D at one side");
    }

    /** Whether it may be on planets of this type, as numbered by World.getType. */
    boolean fits(int type) {
        return worlds == null || worlds.contains(World.getType(type).replace("planet_", ""));
    }

    /** Whether all these sides may have a door.
     *  @param mirrored whether the room is the other way round, with its left on the right */
    boolean takesDoors(int sides, boolean mirrored) {
        int mine = !mirrored ? doors : (doors & (UP | DOWN)) | ((doors & LEFT) != 0 ? RIGHT : 0) | ((doors & RIGHT) != 0 ? LEFT : 0);
        return (sides & ~mine) == 0;
    }

    /** Every tile has to be on all the planets where the room can be. */
    private void checkTiles(char[][] picture, Map<String, Object> legend) {
        for(char[] row : picture)
            for(char symbol : row) {
                UnmodifiableConfig own = (UnmodifiableConfig) legend.get(String.valueOf(symbol));
                Legend.Entry tile = own != null && own.get("tile") != null ? Legend.getTile(own.<String>get("tile")) : Legend.get(symbol);
                if(tile == null) continue; //a space, or a mistake that's found later
                for(int type = 0; type < World.NUM_INDICES; type++)
                    if(fits(type) && !tile.isIn(type))
                        throw new IllegalArgumentException(World.getType(type) + " has no " + tile.tile + ", so the room can't be there");
            }
    }

    private static void checkWorld(String name) {
        for(int type = 0; type < World.NUM_INDICES; type++)
            if(World.getType(type).equals("planet_" + name)) return;
        throw new IllegalArgumentException("no world is called " + name);
    }

    private static void checkKeys(UnmodifiableConfig config, Set<String> known) {
        for(String key : config.valueMap().keySet())
            if(!known.contains(key)) throw new IllegalArgumentException("nothing uses " + key);
    }

    /** Short lines and missing rows count as empty. */
    private static char[][] readPicture(UnmodifiableConfig file, String layer) {
        char[][] picture = new char[Sector.HEIGHT][Sector.WIDTH];
        String text = file.getOrElse(layer, "");
        String[] lines = text.split("\r?\n");
        if(lines.length > Sector.HEIGHT) throw new IllegalArgumentException(layer + " has " + lines.length + " rows");
        for(int y = 0; y < Sector.HEIGHT; y++) {
            Arrays.fill(picture[y], ' ');
            if(y >= lines.length) continue;
            if(lines[y].length() > Sector.WIDTH) throw new IllegalArgumentException(layer + " is too wide in row " + (y + 1));
            lines[y].getChars(0, lines[y].length(), picture[y], 0);
        }
        return picture;
    }

    /** The symbol of the picture that this one shows, in a layer that's only for looks. */
    private static char findPicture(char symbol, Map<String, Object> legend) {
        if(symbol == ' ') return ' ';
        UnmodifiableConfig own = (UnmodifiableConfig) legend.get(String.valueOf(symbol));
        if(own != null && own.get("tile") != null) return Legend.getTile(own.<String>get("tile")).symbol;
        Legend.Entry entry = Legend.get(symbol);
        if(entry == null || entry.tile == null) throw new IllegalArgumentException("'" + symbol + "' isn't the symbol of a tile");
        return symbol;
    }

    /** Puts what the room's own legend says in the terms of the shared one. */
    private void placeThing(int x, int y, Map<String, Object> legend) {
        char symbol = tiles[y][x];
        if(symbol == ' ') return;
        Legend.Entry shared = Legend.get(symbol);
        UnmodifiableConfig own = (UnmodifiableConfig) legend.get(String.valueOf(symbol));
        if(own == null) {
            if(shared == null) throw new IllegalArgumentException("no legend has the symbol '" + symbol + "'");
            return;
        }
        String tile = own.get("tile"), thing = own.get("thing");
        Number chance = own.get("chance");
        if(thing == null && shared != null) thing = shared.thing;
        if(thing == null) {
            if(tile == null || chance != null) throw new IllegalArgumentException("say which thing '" + symbol + "' is");
            tiles[y][x] = Legend.getTile(tile).symbol;
            return;
        }
        Legend.Entry entry = Legend.getThing(thing);
        if(tile != null && Legend.getTile(tile).solid != entry.solid)
            throw new IllegalArgumentException("a " + thing + (entry.solid ? " needs a solid tile" : " can't be in a solid tile"));
        if(tile != null && entry.solid && entry.breaks != null) throw new IllegalArgumentException(thing + " has to look like " + thing);
        if(chance != null && (chance.floatValue() < 0 || chance.floatValue() > 1)) throw new IllegalArgumentException("a chance is from 0 to 1");
        if(chance != null && entry.chance == 1) throw new IllegalArgumentException("a " + thing + " is always there");
        tiles[y][x] = entry.symbol;
        if(tile != null || chance != null)
            details[y][x] = new Detail(tile == null ? ' ' : Legend.getTile(tile).symbol, chance == null ? entry.chance : chance.floatValue());
    }

    /** Something big is drawn at its real size, as a patch of one symbol. The game needs one place for it: the middle of
     *  the top row if it hangs from solid ground, and of the bottom row if not. */
    private void joinPatches() {
        boolean[][] joined = new boolean[Sector.HEIGHT][Sector.WIDTH];
        for(int y = 0; y < Sector.HEIGHT; y++)
            for(int x = 0; x < Sector.WIDTH; x++) {
                char c = tiles[y][x];
                if(c == ' ' || joined[y][x] || !Legend.get(c).patch) continue;
                int right = x, bottom = y;
                while(right + 1 < Sector.WIDTH && tiles[y][right + 1] == c) right++;
                while(bottom + 1 < Sector.HEIGHT && tiles[bottom + 1][x] == c) bottom++;
                if((right - x) % 2 != 0) throw new IllegalArgumentException("a patch of '" + c + "' needs an odd width, to have a middle");
                for(int ty = y; ty <= bottom; ty++)
                    for(int tx = x; tx <= right; tx++) {
                        if(tiles[ty][tx] != c) throw new IllegalArgumentException("a patch of '" + c + "' has to be a full rectangle");
                        tiles[ty][tx] = ' ';
                    }
                int middle = (x + right) / 2;
                boolean hangs = y > 0 && Tile.isSolid(tiles[y - 1][middle]);
                tiles[hangs ? y : bottom][middle] = c;
                joined[hangs ? y : bottom][middle] = true;
            }
    }
}
