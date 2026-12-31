package com.deepfried.mapgeneration;

import com.deepfried.mapgeneration.Layouts.Layout;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Makes rooms from the hand-made ones and writes them as files for the game.
 *  Arguments: the folder with the rooms, the folder to write to, how many halls, how many shafts, and then the numbers
 *  of tries that a person doesn't want, such as hall12. The same arguments always give the same rooms. */
public class RoomProgram {
    private static final int HALL_TRIES = 3000, SHAFT_TRIES = 120000;
    private static final int DIFFERENT_FROM_HAND_MADE = 24; //in tiles, of 238
    //doors in a floor or ceiling are rare and hard to fit: hand-made rooms manage 55 to 100%, an empty hall 98%.
    //With all other doors and walls, a room always has to work
    private static final float WORKING_LAYOUTS = 0.9f;

    private static class Candidate {
        int number, newTiles;
        char[][] room;
        boolean[][] reachable;
        boolean heavy;
        String parts; //what is in it besides rock
        float score, working;
    }

    public static void main(String[] args) throws IOException {
        Rooms rooms = new Rooms(new File(args[0]));
        File folder = new File(args[1]);
        folder.mkdirs();
        Set<String> unwanted = new HashSet<>();
        for(int i = 4; i < args.length; i++) unwanted.add(args[i]);
        make(rooms, folder, "hall", Integer.parseInt(args[2]), HALL_TRIES, unwanted);
        make(rooms, folder, "shaft", Integer.parseInt(args[3]), SHAFT_TRIES, unwanted);
    }

    private static void make(Rooms rooms, File folder, String kind, int wanted, int tries, Set<String> unwanted) throws IOException {
        if(wanted == 0) return;
        boolean hall = kind.equals("hall");
        RoomGenerator generator = new RoomGenerator(rooms, hall);
        Layouts layouts = new Layouts(rooms);
        List<char[][]> handMade = rooms.readAll(kind);
        List<Candidate> candidates = new ArrayList<>();
        int filled = 0, passed = 0;
        for(int number = 0; number < tries; number++) {
            Candidate candidate = new Candidate();
            candidate.number = number;
            candidate.room = generator.tryGenerate(new Random(number * 7919L + 1));
            if(candidate.room == null) continue;
            filled++;
            RoomFinisher.tidy(candidate.room);
            Layout plain = layouts.plain(candidate.room, hall);
            JumpCheck check = new JumpCheck(plain.room, plain.sides, 1, false);
            if(!check.connectsAll() || check.countTraps() > 0) continue;
            passed++;
            candidate.newTiles = Integer.MAX_VALUE;
            for(char[][] other : handMade) candidate.newTiles = Math.min(candidate.newTiles, countDifferent(candidate.room, other));
            if(candidate.newTiles < DIFFERENT_FROM_HAND_MADE || unwanted.contains(kind + number)) continue;
            candidate.reachable = check.getVisited();
            candidate.heavy = new JumpCheck(plain.room, plain.sides, 1.4f, false).connectsAll();
            candidate.score = score(candidate, hall);
            candidates.add(candidate);
        }
        System.out.println(kind + ": " + tries + " tries, the pieces fitted in " + filled + ", the player can cross " + passed
                + ", " + candidates.size() + " are different enough from the hand-made ones");

        Collections.sort(candidates, new Comparator<Candidate>() {
            @Override
            public int compare(Candidate a, Candidate b) { return Float.compare(b.score, a.score); }
        });
        //shafts have fewer parts to choose from, so they can't differ as much
        int differentFromOthers = hall ? 40 : 30, maxSameParts = hall ? 3 : 6;
        List<Integer> critters = getCritterCounts(handMade, wanted);
        List<Candidate> chosen = new ArrayList<>();
        int tested = 0;
        for(Candidate candidate : candidates) {
            if(chosen.size() == wanted) break;
            boolean different = true;
            int sameParts = 0;
            for(Candidate other : chosen) {
                if(countDifferent(candidate.room, other.room) < differentFromOthers) different = false;
                if(candidate.parts.equals(other.parts)) sameParts++;
            }
            if(!different || sameParts == maxSameParts) continue;
            tested++;
            List<Layout> all = layouts.all(candidate.room, hall);
            boolean space = true;
            for(Layout layout : all) if(!layout.hasSpace()) space = false;
            if(!space) continue;
            List<Layout> ordinary = Layouts.withoutFloorDoors(all);
            //a quick look first, because all of them take a while
            if(countWorking(Layouts.sample(all, 40, new Random(1))) < 34 || countWorking(ordinary) < ordinary.size()) continue;
            candidate.working = countWorking(all) / (float) all.size();
            if(candidate.working < WORKING_LAYOUTS) continue;
            write(candidate, folder, kind, chosen.size(), critters.get(chosen.size()));
            chosen.add(candidate);
        }
        System.out.println(kind + ": wrote " + chosen.size() + ", after testing " + tested + " with all doors");
    }

    /** As many critters as in the hand-made rooms, where about half have none. More would make the planets harder. */
    private static List<Integer> getCritterCounts(List<char[][]> handMade, int wanted) {
        List<Integer> all = new ArrayList<>(), counts = new ArrayList<>();
        for(char[][] room : handMade) all.add(RoomFinisher.countCritters(room));
        Collections.sort(all);
        for(int i = 0; i < wanted; i++) counts.add(all.get((2 * i + 1) * all.size() / (2 * wanted)));
        Collections.shuffle(counts, new Random(wanted));
        return counts;
    }

    private static int countWorking(List<Layout> layouts) {
        int working = 0;
        for(Layout layout : layouts) if(layout.isPassable(1, true)) working++;
        return working;
    }

    private static void write(Candidate candidate, File folder, String kind, int index, int critters) throws IOException {
        Random random = new Random(candidate.number);
        RoomFinisher.paint(candidate.room, random);
        RoomFinisher.addCritters(candidate.room, candidate.reachable, critters, random);
        Rooms.write(kind, candidate.room, new File(folder, kind + index + ".toml"));
        System.out.println("\n" + kind + index + " (try " + kind + candidate.number + "): works with " + Math.round(candidate.working * 1000) / 10f
                + "% of doors, " + candidate.newTiles + " tiles unlike any hand-made " + kind + (candidate.heavy ? ", also on HEAVY planets" : ""));
        for(char[] row : candidate.room) System.out.println("  " + new String(row));
    }

    /** Both ways round. The looks of rock don't count. */
    private static int countDifferent(char[][] a, char[][] b) {
        char[][] plain = PatternBook.simplify(a), other = PatternBook.simplify(b), mirrored = Rooms.mirror(other);
        int different = 0, differentMirrored = 0;
        for(int y = 0; y < Rooms.HEIGHT; y++)
            for(int x = 0; x < Rooms.WIDTH; x++) {
                if(plain[y][x] != other[y][x]) different++;
                if(plain[y][x] != mirrored[y][x]) differentMirrored++;
            }
        return Math.min(different, differentMirrored);
    }

    /** Prefers rooms with something to climb, some variety, and no space that is out of reach. */
    private static float score(Candidate candidate, boolean hall) {
        char[][] room = candidate.room;
        int heights = 0, open = 0, wasted = 0, solid = 0;
        boolean flat = hall;
        StringBuilder text = new StringBuilder();
        for(int y = 1; y < Rooms.HEIGHT; y++) {
            int longest = 0, length = 0;
            for(int x = 1; x < Rooms.WIDTH - 1; x++) {
                text.append(room[y][x]);
                if(y == Rooms.HEIGHT - 1) {
                    if(!Rooms.isSolid(room[y][x])) flat = false;
                    continue;
                }
                if(Rooms.isSolid(room[y][x])) {
                    solid++;
                    if(y == Rooms.HEIGHT - 2) flat = false;
                } else {
                    open++;
                    if(!candidate.reachable[y][x]) wasted++;
                }
                length = Rooms.isSolid(room[y][x]) && !Rooms.isSolid(room[y - 1][x]) && candidate.reachable[y - 1][x] ? length + 1 : 0;
                longest = Math.max(longest, length);
            }
            if(longest > 1) heights++;
        }
        candidate.parts = "";
        for(String part : new String[]{"|", "/", "^", "%", "#", "?"}) if(text.indexOf(part) >= 0) candidate.parts += part;
        return 2 * Math.min(heights, 5) + 1.5f * Math.min(candidate.parts.length(), 3) + (flat ? 0 : 3) + (candidate.heavy ? 2 : 0)
                - 30 * Math.max(0, wasted / (float) open - 0.05f) - 20 * Math.abs(solid / (float) (solid + open) - 0.2f);
    }
}
