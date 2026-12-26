package com.deepfried.mapgeneration;

import java.util.ArrayList;

public class WaveFunction<N> {
    //https://github.com/mxgmn/WaveFunctionCollapse
    private final WaveCell<N>[][] _grid;

    public WaveFunction(WaveCell<N>[][] grid) {
        this._grid = grid;
    }

    public WaveCell<N>[][] getGrid() { return _grid; }

    public void updateNeighborsFrom(WaveCell<N> initial) {
        ArrayList<WaveCell<N>> toUpdate = new ArrayList<>();

        toUpdate.add(initial);

        int n = 0;
        while (n < toUpdate.size()) {
            WaveCell<N> cell = toUpdate.get(n);

            for (Vector2Int position : cell.getNeighboringPositions()) {
                if (isPositionWithinGrid(position)) {
                    WaveCell<N> neighbor = _grid[position.y][position.x];

                    for (int i = neighbor.superposition.size() - 1; i >= 0; i--) {
                        if (!cell.isValid(neighbor.superposition.get(i), position)) {
                            neighbor.superposition.remove(i);
                            // queue it again even if it was already processed, it has changed since
                            if (!toUpdate.subList(n + 1, toUpdate.size()).contains(neighbor))
                                toUpdate.add(neighbor);
                        }
                    }
                }
            }
            n++;
        }
    }

    private boolean isPositionWithinGrid(Vector2Int p) {
        return 0 <= p.y && p.y < _grid.length && 0 <= p.x && p.x < _grid[0].length;
    }

    public boolean hasContradiction() {
        for (WaveCell<N>[] row : _grid)
            for (WaveCell<N> cell : row)
                if (cell.superposition.isEmpty())
                    return true;

        return false;
    }

    public int getTotalEntropy() {
        int total = 0;
        for (WaveCell<N>[] row : _grid)
            for (WaveCell<N> cell : row)
                total += cell.getEntropy();

        return total;
    }

    public WaveCell<N> getCellWithLowestNonZeroEntropy() {
        WaveCell<N> least = null;
        for (WaveCell<N>[] array : _grid)
            for (WaveCell<N> cell : array)
                if (cell.getEntropy() > 0
                        && (least == null || cell.compareTo(least) < 0))
                    least = cell;

        return least;
    }

    @Override
    public String toString() {
        StringBuilder output = new StringBuilder();

        for (WaveCell<N>[] cells : _grid) {
            for (WaveCell<N> cell : cells) {
                output.append(cell.toString());
            }
            output.append(System.lineSeparator());
        }

        return output.toString();
    }
}
