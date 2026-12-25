package com.shdwfghtr.explore;

import com.badlogic.gdx.utils.Array;
import com.shdwfghtr.entity.Door;
import com.shdwfghtr.entity.Entity;
import com.shdwfghtr.entity.Player;

/** Shortcuts for testing, found on the pause menu. They last until the game is closed, and don't exist in a
 *  release: only the launchers of test builds turn them on. */
public class Cheats {
    public static final float SHOT_STRENGTH = 10;

    public static boolean available = false;  //set by the launchers
    public static boolean noDamage, strongShots, endlessMissiles, allItems;

    public static boolean anyActive() {
        return noDamage || strongShots || endlessMissiles || allItems;
    }

    /** Puts the player on the floor of the boss room, on the side of its door. Returns false if there's no such room. */
    public static boolean goToBoss(World world) {
        Sector room = null;
        for(Sector[] row : world.sectorMap)
            for(Sector sector : row)
                if(sector.getName().contains("boss")) room = sector;
        if(room == null) return false;

        float doorX = room.getX();
        float centerX = room.getX() + Sector.pWIDTH / 2f, centerY = room.getY() + Sector.pHEIGHT / 2f;
        float minDst2 = Float.MAX_VALUE;
        for(Door door : getDoors(world)) {
            float dx = door.getCenterX() - centerX, dy = door.getCenterY() - centerY;
            if(dx * dx + dy * dy < minDst2) {
                minDst2 = dx * dx + dy * dy;
                doorX = door.getCenterX();
            }
        }

        //the lowest place with a floor and enough space to stand, but not in the way of the door
        for(int y = 1; y < Sector.HEIGHT - 2; y++) {
            float bestX = -1, best = Float.MAX_VALUE;
            for(int x = 2; x < Sector.WIDTH - 2; x++) {
                float tileX = room.getX() + x * Tile.WIDTH;
                float distance = Math.abs(tileX + Tile.WIDTH / 2f - doorX);
                if(Tile.isSolid(room.getChar(x, y - 1)) && room.getChar(x, y) == ' ' && room.getChar(x, y + 1) == ' '
                        && distance > Tile.WIDTH * 2 && distance < best) {
                    best = distance;
                    bestX = tileX;
                }
            }
            if(bestX >= 0) {
                Player player = Player.CURRENT;
                player.setPosition(bestX, room.getY() + y * Tile.HEIGHT);
                player.d.setZero();
                GameCamera.CURRENT.position.set(centerX, centerY, 0);
                return true;
            }
        }
        return false;
    }

    /** Unlocks every locked door on the planet. Returns how many there were. */
    public static int unlockDoors(World world) {
        int unlocked = 0;
        for(Door door : getDoors(world))
            if(door.isLocked()) {
                door.setLocked(false);
                unlocked++;
            }
        return unlocked;
    }

    private static Array<Door> getDoors(World world) {
        Array<Door> doors = new Array<Door>();
        for(Entity entity : world.getActiveEntities())
            if(entity instanceof Door) doors.add((Door) entity);
        for(Entity entity : world.getInactiveEntities())
            if(entity instanceof Door) doors.add((Door) entity);
        return doors;
    }
}
