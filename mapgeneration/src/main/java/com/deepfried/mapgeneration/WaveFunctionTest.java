package com.deepfried.mapgeneration;

import com.shdwfghtr.explore.Sector;

import java.util.Random;

class WaveFunctionTest {
    public static void main (String[] arg) {
        System.out.println("Hello World!");

        TileCell[][] grid = new TileCell[Sector.HEIGHT][Sector.WIDTH];
        for(int y=0; y<Sector.HEIGHT;y++){
            for(int x=0; x<Sector.WIDTH; x++) {
                grid[y][x] = new TileCell(x, y);
            }
        }

        WaveFunction<Character> waveFunction = new WaveFunction<>(grid);

        Random random = new Random();

        int x = random.nextInt(grid[0].length);
        int y = random.nextInt(grid.length);
        TileCell first = grid[y][x];

        first.collapse();

        waveFunction.updateNeighborsFrom(first);

        while(waveFunction.getTotalEntropy() > 0) {
            WaveCell<Character> cell = waveFunction.getCellWithLowestNonZeroEntropy();

            if(cell !=null) {
                cell.collapse();
                waveFunction.updateNeighborsFrom(cell);
            }
        }

        System.out.println(waveFunction.toString());
    }
}