package com.deepfried.mapgeneration;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Every piece seen in a set of hand-made rooms, in the places where it was seen. */
public class PatternBook {
    public static final int SIZE = 3;
    public static final int COLUMNS = Rooms.WIDTH - SIZE + 1, ROWS = Rooms.HEIGHT - SIZE + 1;

    public final List<Pattern> patterns = new ArrayList<>();
    private final Map<String, Pattern> byText = new HashMap<>();
    private final int slackX, slackY; //how many tiles a piece may move from where it was seen

    public PatternBook(int slackX, int slackY) {
        this.slackX = slackX;
        this.slackY = slackY;
    }

    /** Learns from a room and its mirror image, because the game shows both. */
    public void learn(char[][] room, boolean onlyInside) {
        char[][] plain = simplify(room);
        learnOne(plain, onlyInside);
        learnOne(Rooms.mirror(plain), onlyInside);
    }

    private void learnOne(char[][] room, boolean onlyInside) {
        for(int y = 0; y < ROWS; y++)
            for(int x = 0; x < COLUMNS; x++) {
                if(onlyInside && (x == 0 || y == 0 || x == COLUMNS - 1 || y == ROWS - 1)) continue;
                char[][] tiles = new char[SIZE][SIZE];
                StringBuilder text = new StringBuilder();
                for(int ty = 0; ty < SIZE; ty++)
                    for(int tx = 0; tx < SIZE; tx++)
                        text.append(tiles[ty][tx] = room[y + ty][x + tx]);

                Pattern pattern = byText.get(text.toString());
                if(pattern == null) {
                    pattern = new Pattern(patterns.size(), tiles);
                    patterns.add(pattern);
                    byText.put(text.toString(), pattern);
                }
                pattern.count++;
                for(int py = 0; py < ROWS; py++)
                    for(int px = 0; px < COLUMNS; px++)
                        if(near(x, px, COLUMNS, slackX) && near(y, py, ROWS, slackY))
                            pattern.places.set(py * COLUMNS + px);
            }
    }

    /** Pieces at the edge of a room stay at that edge, so floors stay floors and walls stay walls. */
    private boolean near(int seen, int place, int size, int slack) {
        if(seen == 0 || seen == size - 1 || place == 0 || place == size - 1) return seen == place;
        return Math.abs(seen - place) <= slack;
    }

    /** Works out which pieces fit together. Call it after the last room. */
    public void finish() {
        for(Pattern a : patterns)
            for(Pattern b : patterns) {
                if(a.agreesWith(b, 0, 1)) {
                    a.fits[1].set(b.id);
                    b.fits[0].set(a.id);
                }
                if(a.agreesWith(b, 1, 0)) {
                    a.fits[3].set(b.id);
                    b.fits[2].set(a.id);
                }
            }
    }

    /** Leaves out what would make every piece unique: the four looks of rock, critters, and hidden things. They
     *  are added again at the end. */
    public static char[][] simplify(char[][] room) {
        char[][] plain = new char[room.length][room[0].length];
        for(int y = 0; y < room.length; y++)
            for(int x = 0; x < room[y].length; x++) {
                char c = room[y][x];
                if("*01234@I".indexOf(c) >= 0) c = '1';
                else if(c == '+') c = x > 0 && "7-".indexOf(room[y][x - 1]) >= 0 ? '-' : '|'; //a switch is part of a pipe
                else if(c == '!' || Character.isLetter(c)) c = ' ';
                plain[y][x] = c;
            }
        return plain;
    }
}
