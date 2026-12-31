package com.deepfried.mapgeneration;

import org.junit.Test;

import com.shdwfghtr.explore.RoomFile;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class RoomsTest {
    /** With doors on any of the sides that a room allows, a player who only jumps gets from each way in to all the others.
     *  tools/rooms/paths.sh says which sides that can be. */
    @Test
    public void everyRoomWorksWithItsDoors() {
        final Rooms rooms = new Rooms(new File("android/assets/map"));
        final Layouts layouts = new Layouts(rooms);
        List<String> names = new ArrayList<>();
        for(String kind : new String[]{"hall", "shaft"})
            for(int i = 0; i < rooms.readAll(kind).size(); i++) names.add(kind + i);
        names.remove("hall20"); //its floor is all spikes, which count as no way here, so it has no doors
        String spoiled = names.parallelStream().filter(name -> {
            int doors = rooms.getDoors(name);
            boolean[] allowed = {(doors & RoomFile.LEFT) != 0, (doors & RoomFile.RIGHT) != 0, (doors & RoomFile.UP) != 0, (doors & RoomFile.DOWN) != 0};
            for(Layouts.Layout layout : Layouts.withDoorsOn(allowed, layouts.all(rooms.read(name), name.startsWith("hall"))))
                if(!layout.isPassable(1, true)) return true;
            return false;
        }).collect(Collectors.joining(", "));
        assertEquals("rooms spoiled by their doors", "", spoiled);
    }

    /** The program that makes rooms runs without the game, so nothing it uses may need the game to be running. */
    @Test
    public void roomsCanBeReadAndWrittenWithoutTheGame() throws Exception {
        Rooms rooms = new Rooms(new File("android/assets/map"));
        assertTrue(rooms.readAll("hall").size() > 30);
        assertTrue(Rooms.isSolid('1') && !Rooms.isSolid('c'));
        File folder = new File("mapgeneration/build/test-rooms"), file = new File(folder, "hall0.toml");
        folder.mkdirs();
        Rooms.write("hall", rooms.read("hall3"), file);
        assertArrayEquals(rooms.read("hall3"), new Rooms(folder).read("hall0"));
    }
}
