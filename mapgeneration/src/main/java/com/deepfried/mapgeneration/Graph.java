package com.deepfried.mapgeneration;

import java.util.Collection;

public interface Graph<N,E> {
    public N[][] getGrid();
    public Collection<N> getNodes();
    public Collection<E> getEdges();
    public int getWidth();
    public int getHeight();
    public N[] getNeighbors(N node);
}
