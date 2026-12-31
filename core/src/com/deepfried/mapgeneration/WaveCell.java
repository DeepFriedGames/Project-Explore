package com.deepfried.mapgeneration;

import java.util.Collection;
import java.util.List;
import java.util.Random;

public abstract class WaveCell<N> implements Comparable<WaveCell<N>> {
    public List<N> superposition;
    public Vector2Int position;

    public WaveCell(int x, int y) {
        this.position = new Vector2Int(x, y);
    }

    @Override
    public int compareTo(WaveCell other) {
        return this.getEntropy() - other.getEntropy();
    }
    public int getEntropy() {
        return superposition.size() - 1;
    }

    public abstract void collapse(Random random);
    public abstract boolean isValid(N other, Vector2Int position);
    public abstract Collection<Vector2Int> getNeighboringPositions();
}
