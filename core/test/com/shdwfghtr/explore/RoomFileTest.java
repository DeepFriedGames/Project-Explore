package com.shdwfghtr.explore;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.TextureAtlasData;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.TextureAtlasData.Region;
import com.shdwfghtr.FakeGdx;

import org.junit.BeforeClass;
import org.junit.Test;

import java.io.File;
import java.io.StringReader;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class RoomFileTest {
    private static final String QUOTES = "'''\n";

    @BeforeClass
    public static void fakeGdx() {
        FakeGdx.install();
    }

    private static RoomFile read(String text) {
        return new RoomFile("test", new StringReader(text));
    }

    private static String tiles(String... rows) {
        return "tiles = " + QUOTES + String.join("\n", rows) + "\n" + QUOTES;
    }

    private static void assertRefused(String why, String text) {
        try {
            read(text);
        } catch(IllegalArgumentException e) {
            assertTrue(e.getMessage(), e.getMessage().contains(why));
            return;
        }
        fail("This should have been refused, because: " + why);
    }

    @Test
    public void everyRoomCanBeRead() {
        for(String folder : new String[]{"", Cheats.GENERATED_FOLDER}) {
            File[] files = new File(System.getProperty("assets", "../android/assets"), "map/" + folder).listFiles();
            int count = 0;
            for(File file : files) {
                String name = file.getName().replace(".toml", "");
                if(file.isDirectory() || name.equals("_legend")) continue;
                assertTrue(file + " isn't a TOML file", file.getName().endsWith(".toml"));
                assertNotNull(name + " doesn't say its kind", name.startsWith("_") ? "" : RoomFile.get(folder + name).group);
                count++;
            }
            assertTrue(count >= 20);
        }
    }

    /** People copy the template, so it has to stay empty. */
    @Test
    public void theTemplateIsEmptyAndFullSize() {
        String text = Gdx.files.internal("map/_template.toml").readString("UTF-8");
        StringBuilder empty = new StringBuilder(QUOTES);
        for(int y = 0; y < Sector.HEIGHT; y++) empty.append("                 \n");
        for(String layer : new String[]{"tiles", "foreground", "background"})
            assertTrue(layer, text.replace("\r", "").contains("\n" + layer + " = " + empty + "'''\n"));
        assertTrue(text.contains("# use the INSERT key for easy editing"));
    }

    @Test
    public void aRoomCanHaveItsOwnSymbols() {
        RoomFile room = read(tiles("ckp", "xc") + "[legend]\n"
                + "k = { tile = \"rock2\", thing = \"switch\" }\n"
                + "p = { tile = \"plant\", thing = \"crawler\", chance = 0.9 }\n"
                + "x = { tile = \"slope-left\" }\n");
        assertEquals("c+c              ", new String(room.tiles[0]));
        assertEquals('\\', room.tiles[1][0]);
        assertEquals(null, room.details[0][0]);
        assertEquals('2', room.details[0][1].tile);
        assertEquals('%', room.details[0][2].tile);
        assertEquals(0.9f, room.details[0][2].chance, 0);
        assertEquals(0.5f, Legend.get('c').chance, 0);
    }

    @Test
    public void aRoomSaysWhereItBelongs() {
        RoomFile room = read("kind = \"hall\"\nworlds = [\"ringed\"]\nweight = 3\n" + tiles("1"));
        assertTrue(room.fits(2) && !room.fits(0));
        assertTrue(read(tiles("1")).fits(0));
        assertRefused("no world is called mars", "kind = \"hall\"\nworlds = [\"mars\"]\n" + tiles("1"));
        assertEquals(10, read("kind = \"hall\"\nweight = 0.1\n" + tiles("1")).weight);
        assertRefused("from 0.01", "kind = \"hall\"\nweight = 0.001\n" + tiles("1"));
        assertRefused("only a hall", "kind = \"door\"\nweight = 2\n" + tiles("1"));

    }

    private static RoomFile named(String name, String start) {
        return new RoomFile(name, new StringReader(start + "\n" + tiles("1")));
    }

    /** The name says nothing, whatever it looks like. What a room is for is in its kind and its drawing. */
    @Test
    public void aRoomCanHaveAnyName() {
        for(String name : new String[]{"acid-crumble", "item-hall", "boss0", "doorL0", Cheats.GENERATED_FOLDER + "acid-crumble"})
            for(String kind : new String[]{"hall", "shaft", "start"})
                assertEquals(kind, named(name, "kind = \"" + kind + "\"").group);
        assertEquals("itemA", read("kind = \"item\"\n" + tiles("1 A 1")).group);
        assertRefused("needs the letter", "kind = \"item\"\n" + tiles("1"));
        assertRefused("not both A and B", "kind = \"item\"\n" + tiles("1 A B"));
        assertRefused("no kind is called", "kind = \"tunnel\"\n" + tiles("1"));
        assertRefused("say its worlds", "kind = \"boss\"\n" + tiles("1"));
    }

    @Test
    public void aDoorIsWhereItIsDrawn() {
        String none = "";
        assertEquals("doorL", read("kind = \"door\"\n" + tiles(none, "D")).group);
        assertEquals("doorR", read("kind = \"door\"\n" + tiles(none, "                D")).group);
        assertEquals("doorU", read("kind = \"door\"\n" + tiles("1111D")).group);
        assertEquals("doorD", read("kind = \"door\"\n" + tiles(none, none, none, none, none, none, none, none, none, none, none, none, none, "1111D")).group);
        assertRefused("needs a D", "kind = \"door\"\n" + tiles(none, "  D"));
    }

    /** A new room takes places from all the others, and they never swap among themselves. */
    @Test
    public void aNewRoomOnlyTakesThePlacesItWins() {
        List<RoomFile> few = new ArrayList<RoomFile>();
        for(int i = 0; i < 9; i++) few.add(named("hall" + i, "kind = \"hall\""));
        List<RoomFile> more = new ArrayList<RoomFile>(few);
        more.add(4, named("acid-crumble", "kind = \"hall\""));
        int won = 0;
        for(int place = 0; place < 10000; place++) {
            RoomFile pick = WorldLoader.pick(more, PlaceSeed.at(1, place, 0));
            if(pick.name.equals("acid-crumble")) won++;
            else assertEquals(WorldLoader.pick(few, PlaceSeed.at(1, place, 0)), pick);
        }
        assertEquals(1000, won, 150);
    }

    @Test
    public void aRoomSaysWhereItsDoorsGo() {
        RoomFile room = read("kind = \"hall\"\ndoors = [\"left\", \"down\"]\n" + tiles("1"));
        assertTrue(room.takesDoors(0, false) && room.takesDoors(RoomFile.LEFT | RoomFile.DOWN, false));
        assertTrue(!room.takesDoors(RoomFile.RIGHT, false) && !room.takesDoors(RoomFile.UP, false));
        assertTrue(room.takesDoors(RoomFile.RIGHT | RoomFile.DOWN, true) && !room.takesDoors(RoomFile.LEFT, true));
        assertTrue(read("kind = \"hall\"\n" + tiles("1")).takesDoors(RoomFile.ALL_SIDES, true));
        assertTrue(!read("kind = \"hall\"\ndoors = []\n" + tiles("1")).takesDoors(RoomFile.UP, true));
        assertRefused("no side is called top", "kind = \"hall\"\ndoors = [\"top\"]\n" + tiles("1"));
        assertRefused("only a hall or shaft", "kind = \"item\"\ndoors = []\n" + tiles("1"));
    }

    /** Whatever doors a place needs, the game has a few rooms to choose from on every world. */
    @Test
    public void everyMixOfDoorsHasRooms() {
        for(int type : World.TYPES)
            for(String kind : new String[]{"hall", "shaft"})
                for(int doors = 0; doors <= RoomFile.ALL_SIDES; doors++) {
                    int rooms = 0;
                    for(RoomFile room : RoomFile.getGroup("", kind))
                        if(room.fits(type) && (room.takesDoors(doors, false) || room.takesDoors(doors, true))) rooms++;
                    assertTrue("only " + rooms + " " + kind + "s take doors " + doors + " on " + World.getType(type), rooms >= 3);
                }
    }

    /** Every world in the game needs at least one of each kind that it uses. */
    @Test
    public void everyWorldHasRoomsOfEveryKind() {
        String[] kinds = {"hall", "shaft", "start", "itemI", "itemC", "itemB", "itemW", "itemG", "itemJ", "itemP", "itemO", "itemM", "itemA"};
        for(int type : World.TYPES)
            for(String kind : kinds) {
                boolean any = false;
                for(RoomFile room : RoomFile.getGroup("", kind)) any |= room.fits(type);
                assertTrue("no " + kind + " for " + World.getType(type), any);
            }
    }

    @Test
    public void somethingBigIsDrawnAtItsSize() {
        RoomFile hangs = read(tiles("11111", "$$$$$", "$$$$$")), stands = read(tiles("", " $$$", " $$$", "11111"));
        assertEquals("  $              ", new String(hangs.tiles[1]));
        assertEquals("                 ", new String(hangs.tiles[2]));
        assertEquals("                 ", new String(stands.tiles[1]));
        assertEquals("  $              ", new String(stands.tiles[2]));
        RoomFile two = read(tiles("", "$$$ $$$", "$$$ $$$", "1111111"));
        assertEquals("                 ", new String(two.tiles[1]));
        assertEquals(" $   $           ", new String(two.tiles[2]));
        assertRefused("odd width", tiles("$$"));
        assertRefused("full rectangle", tiles("$$$", "$$"));
    }

    @Test
    public void mistakesAreRefused() {
        assertRefused("map/test.toml", tiles("z"));
        assertRefused("no legend has the symbol 'z'", tiles("z"));
        assertRefused("no tiles", "kind = \"hall\"\n");
        assertRefused("nothing uses tile", "tile = 1\n" + tiles("1"));
        assertRefused("too wide", tiles("123456789012345678"));
        assertRefused("can't be in a solid tile", tiles("k") + "[legend]\nk = { tile = \"rock1\", thing = \"crawler\" }\n");
        assertRefused("has to look like gold", tiles("k") + "[legend]\nk = { tile = \"rock1\", thing = \"gold\" }\n");
        assertRefused("from 0 to 1", tiles("c") + "[legend]\nc = { chance = 2 }\n");
        assertRefused("always there", tiles("+") + "[legend]\n'+' = { chance = 0.5 }\n");
        assertRefused("isn't the symbol of a tile", tiles("1") + "foreground = " + QUOTES + "c\n" + QUOTES);
    }

    /** A room of this group that's on the first world. Tests mustn't know any file by its name. */
    static String pick(String group) {
        for(RoomFile room : RoomFile.getGroup("", group)) if(room.fits(0)) return room.name;
        throw new IllegalStateException("no " + group);
    }

    /** What a door piece puts down clears everything that was there: ground, things and looks. */
    @Test
    public void aPieceOnTopClearsWhatItCovers() {
        Sector sector = new Sector(pick("boss"), 0, 0, false, false);
        assertEquals('%', sector.getBackground(10, 10));
        sector.setChar('c', 15, 6);
        sector.addTiles(pick("doorR"), false, false);
        assertEquals(Letter.ERASED, sector.getChar(15, 6));
        String rock = "11111111111111111";
        sector.addTiles(read(tiles(rock, rock, rock, rock)), false, false);
        assertEquals(' ', sector.getBackground(10, 10));
    }

    /** A wall is one line of wildcards on its own side, over whatever was there. */
    @Test
    public void aWallClosesOneSide() {
        for(int side : new int[]{RoomFile.LEFT, RoomFile.RIGHT, RoomFile.UP, RoomFile.DOWN}) {
            Sector sector = new Sector(0, 0);
            sector.addWall(side);
            for(int y = 0; y < Sector.HEIGHT; y++)
                for(int x = 0; x < Sector.WIDTH; x++) {
                    boolean wall = side == RoomFile.LEFT ? x == 0 : side == RoomFile.RIGHT ? x == Sector.WIDTH - 1
                            : side == RoomFile.DOWN ? y == 0 : y == Sector.HEIGHT - 1;
                    assertEquals(wall ? Wildcards.WILDCARD : '1', sector.getChar(x, y));
                }
        }
    }

    /** The two halves of a door are in two rooms, so every piece has it in the same place, with the doorway clear. */
    @Test
    public void doorsOnEverySideLineUp() {
        checkDoors("doorL", 0, 8, 0, 6);
        checkDoors("doorR", Sector.WIDTH - 1, 8, Sector.WIDTH - 1, 6);
        checkDoors("doorU", 7, 0, 7, 0);
        checkDoors("doorD", 7, Sector.HEIGHT - 1, 7, Sector.HEIGHT - 1);
    }

    /** @param x the column of the door's letter
     *  @param gapX the first of the three places of the doorway */
    private static void checkDoors(String kind, int x, int y, int gapX, int gapY) {
        assertTrue("there's no " + kind, !RoomFile.getGroup("", kind).isEmpty());
        for(RoomFile piece : RoomFile.getGroup("", kind)) {
            char[][] tiles = piece.tiles;
            assertEquals(piece.name, Letter.DOOR, tiles[y][x]);
            for(int n = 0; n < 3; n++) {
                char c = gapX == 7 ? tiles[gapY][gapX + n] : tiles[gapY + n][gapX];
                assertTrue(piece.name + " has " + c + " in the doorway", c == Letter.DOOR || c == Letter.ERASED);
            }
        }
    }

    /** A switch can look like rock, until the game picks it for a door. Then the player has to see it. */
    @Test
    public void aPickedSwitchIsNeverHidden() {
        Sector sector = new Sector(0, 0);
        sector.addTiles(read(tiles("k") + "[legend]\nk = { tile = \"rock2\", thing = \"switch\" }\n"), false, false);
        assertEquals('2', sector.getTileAround(0, Sector.HEIGHT - 1));
        sector.setChar(Letter.SHUT, 0, Sector.HEIGHT - 1);
        assertEquals(' ', sector.getTileAround(0, Sector.HEIGHT - 1));
    }

    @Test
    public void aRareRoomIsRare() {
        List<RoomFile> rooms = new ArrayList<RoomFile>();
        for(int i = 0; i < 39; i++) rooms.add(named("hall" + i, "kind = \"hall\""));
        rooms.add(named("rare", "kind = \"hall\"\nweight = 0.1"));
        rooms.add(named("common", "kind = \"hall\"\nweight = 3"));
        Map<String, Integer> picked = new HashMap<String, Integer>();
        for(int i = 0; i < 421000; i++) picked.merge(WorldLoader.pick(rooms, PlaceSeed.at(1, i, 0)).name, 1, Integer::sum);
        assertEquals(1000, picked.get("rare"), 150); //of 42.1 in all, it has 0.1
        assertEquals(10000, picked.get("hall8"), 500);
        assertEquals(30000, picked.get("common"), 900);
    }

    /** A creature takes its disguise with it, in this room only and not in the next one from the same file. */
    @Test
    public void aCreatureTakesItsDisguiseAlong() {
        RoomFile room = read(tiles("p") + "[legend]\np = { tile = \"plant\", thing = \"crawler\" }\n");
        Sector sector = new Sector(0, 0), next = new Sector(0, 0);
        sector.addTiles(room, false, false);
        next.addTiles(room, false, false);
        assertEquals('%', sector.takeTileAround(0, Sector.HEIGHT - 1));
        assertEquals(' ', sector.getTileAround(0, Sector.HEIGHT - 1));
        assertEquals('%', next.getTileAround(0, Sector.HEIGHT - 1));
    }

    @Test
    public void theCodeAndTheLegendAgree() throws IllegalAccessException {
        for(Field field : Letter.class.getDeclaredFields())
            if(field.getType() == char.class && !field.isSynthetic())
                assertNotNull(field.getName(), Legend.get(field.getChar(null)));
        for(char c = 0; c < Legend.SIZE; c++)
            if(Legend.get(c) != null) assertEquals(c, Legend.mirror(Legend.mirror(c)));
    }

    /** Each row of Environment.png is the design of one planet. A tile has a picture in the row of each planet that has
     *  the tile, always in the same column. Only the switch is the same everywhere. */
    @Test
    public void everyPlanetHasPicturesOfItsTiles() {
        FileHandle atlas = Gdx.files.internal("atlas/Environment.atlas");
        Map<String, Region> pictures = new HashMap<String, Region>();
        int[] rows = new int[World.NUM_INDICES];
        Arrays.fill(rows, -1);
        for(Region region : new TextureAtlasData(atlas, atlas.parent(), false).getRegions())
            pictures.put(region.name + region.index, region);
        Set<Integer> found = new HashSet<Integer>();
        for(char c = 0; c < Legend.SIZE; c++) {
            if(!Tile.isVisible(c) || c == Letter.SWITCH) continue;
            String name = Legend.get(c).tile;
            int column = -1;
            for(int planet = 0; planet < rows.length; planet++) {
                if(!Legend.get(c).isIn(planet)) continue;
                Region picture = pictures.get(name + planet);
                assertNotNull("Environment.atlas has no " + name + " for " + World.getType(planet), picture);
                if(rows[planet] < 0) rows[planet] = picture.top;
                assertEquals(name + " isn't in the row of " + World.getType(planet), rows[planet], picture.top);
                if(column < 0) column = picture.left;
                assertEquals(name + " isn't in one column", column, picture.left);
            }
        }
        for(int row : rows) assertTrue("two planets share a row", found.add(row));
    }
}
