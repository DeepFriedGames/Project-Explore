package com.deepfried.mapgeneration;

import org.junit.Test;

import java.io.File;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertTrue;

public class RoomsTest {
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
