package com.deepfried.mapgeneration;

import java.util.Random;

public class MapGenerator {
    public static final int MAX_ATTEMPTS = 100;

    private final Random random;
    private int attempts;

    public MapGenerator(long seed) {
        this.random = new Random(seed);
    }

    /** How many tries the last call to generate() needed. */
    public int getAttempts() { return attempts; }

    /** A finished map. The same seed and size always give the same map. */
    public WaveFunction<Character> generate(int width, int height) {
        for (attempts = 1; attempts <= MAX_ATTEMPTS; attempts++) {
            WaveFunction<Character> waveFunction = tryGenerate(width, height);
            if (waveFunction != null)
                return waveFunction;
        }
        throw new IllegalStateException("no map after " + MAX_ATTEMPTS + " attempts");
    }

    // returns null when a cell runs out of valid tiles
    private WaveFunction<Character> tryGenerate(int width, int height) {
        TileCell[][] grid = new TileCell[height][width];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                grid[y][x] = new TileCell(x, y);
            }
        }

        WaveFunction<Character> waveFunction = new WaveFunction<>(grid);

        int x = random.nextInt(width);
        int y = random.nextInt(height);
        WaveCell<Character> cell = grid[y][x];

        while (cell != null) {
            cell.collapse(random);
            waveFunction.updateNeighborsFrom(cell);
            if (waveFunction.hasContradiction())
                return null;
            cell = waveFunction.getCellWithLowestNonZeroEntropy();
        }

        return waveFunction;
    }
}
