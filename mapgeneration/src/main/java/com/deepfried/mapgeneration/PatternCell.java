package com.deepfried.mapgeneration;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collection;
import java.util.List;
import java.util.Random;

/** A place in the room that holds one 3 by 3 piece of a hand-made room, where TileCell holds a single tile. */
public class PatternCell extends WaveCell<Pattern> {
    private static final int[][] OFFSETS = {{0, -1}, {0, 1}, {-1, 0}, {1, 0}}; //above, below, left, right

    private final BitSet[] allowed = {new BitSet(), new BitSet(), new BitSet(), new BitSet()};
    private int allowedFor = -1; //how many pieces were left when allowed was worked out

    public PatternCell(int x, int y, List<Pattern> patterns) {
        super(x, y);
        this.superposition = new ArrayList<>(patterns);
    }

    /** Picks one of the pieces left. Common ones are more likely. */
    @Override
    public void collapse(Random random) {
        int sum = 0;
        for(Pattern pattern : superposition) sum += pattern.count;

        int roll = random.nextInt(sum);
        for(Pattern pattern : superposition) {
            roll -= pattern.count;
            if(roll < 0) {
                superposition.clear();
                superposition.add(pattern);
                return;
            }
        }
    }

    @Override
    public boolean isValid(Pattern other, Vector2Int position) {
        //pieces are only ever removed, so the same number means nothing has changed
        if(allowedFor != superposition.size()) {
            allowedFor = superposition.size();
            for(int side = 0; side < OFFSETS.length; side++) {
                allowed[side].clear();
                for(Pattern pattern : superposition) allowed[side].or(pattern.fits[side]);
            }
        }
        for(int side = 0; side < OFFSETS.length; side++)
            if(position.x - this.position.x == OFFSETS[side][0] && position.y - this.position.y == OFFSETS[side][1])
                return allowed[side].get(other.id);
        return false;
    }

    @Override
    public Collection<Vector2Int> getNeighboringPositions() {
        ArrayList<Vector2Int> positions = new ArrayList<>();
        for(int[] offset : OFFSETS)
            positions.add(position.plus(new Vector2Int(offset[0], offset[1])));
        return positions;
    }
}
