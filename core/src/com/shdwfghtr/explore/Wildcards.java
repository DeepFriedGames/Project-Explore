package com.shdwfghtr.explore;

import com.deepfried.mapgeneration.Vector2Int;
import com.deepfried.mapgeneration.WaveCell;
import com.deepfried.mapgeneration.WaveFunction;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Random;

/** Chooses a tile for every wildcard on a planet, so that they look like one structure. The choice is by wave function
 *  collapse, with the rules under [fill] in _legend.toml, from the tiles that this planet has. All of them are solid, so
 *  it only changes looks. It has random numbers of its own, and comes last, so nothing else on the planet changes. */
final class Wildcards {
    static final char WILDCARD = '*';
    private static final int TRIES = 20;
    private static final int[][] SIDES = {{0, 1}, {0, -1}, {-1, 0}, {1, 0}}; //above, below, left, right

    private final char[][] tiles; //of the whole planet. The first row is the lowest
    private final List<Character> pool = new ArrayList<Character>(), plain = new ArrayList<Character>();
    private final Random random;

    Wildcards(char[][] tiles, int planetType, long seed) {
        this.tiles = tiles;
        random = new Random(seed);
        for(char c = 0; c < Legend.SIZE; c++)
            if(Legend.getFill(c) != null && Legend.get(c).isIn(planetType)) pool.add(c);
        for(char tile : pool) if(isPlain(tile)) plain.add(tile);
        if(plain.isEmpty()) throw new IllegalStateException("no tile for wildcards goes with all the others like it");
    }

    /** Whether it goes with every such tile on every side, as rock does. */
    private boolean isPlain(char tile) {
        for(int side = 0; side < SIDES.length; side++)
            if(!Legend.agree(tile, tile, side)) return false;
        return true;
    }

    static void fill(World world, long seed) {
        char[][] tiles = new char[world.getHeight() * Sector.HEIGHT][world.getWidth() * Sector.WIDTH];
        for(int y = 0; y < tiles.length; y++)
            for(int x = 0; x < tiles[y].length; x++)
                tiles[y][x] = world.getSector(x / Sector.WIDTH, y / Sector.HEIGHT).getChar(x % Sector.WIDTH, y % Sector.HEIGHT);
        Wildcards wildcards = new Wildcards(tiles, world.index, seed);
        //room by room, each fitted to those before it: a whole planet at once would hardly ever work out
        for(int y = 0; y < world.getHeight(); y++)
            for(int x = 0; x < world.getWidth(); x++) {
                Sector sector = world.getSector(x, y);
                wildcards.random.setSeed(PlaceSeed.at(seed, x, y)); //so that a new room elsewhere changes nothing here
                if(!wildcards.fillRoom(x * Sector.WIDTH, y * Sector.HEIGHT)) continue;
                for(int ty = 0; ty < Sector.HEIGHT; ty++)
                    for(int tx = 0; tx < Sector.WIDTH; tx++)
                        if(sector.getChar(tx, ty) == WILDCARD)
                            sector.setChar(tiles[y * Sector.HEIGHT + ty][x * Sector.WIDTH + tx], tx, ty);
            }
    }

    /** Returns false if there are no wildcards in the room with this corner. */
    boolean fillRoom(int left, int bottom) {
        boolean any = false;
        for(int y = bottom; y < bottom + Sector.HEIGHT; y++)
            for(int x = left; x < left + Sector.WIDTH; x++)
                if(tiles[y][x] == WILDCARD) {
                    fillShape(left, bottom, x, y);
                    any = true;
                }
        return any;
    }

    /** Fills the wildcards that touch this one, inside the room. Each shape is on its own, so that an awkward place in one
     *  doesn't matter to the others. */
    private void fillShape(int left, int bottom, int startX, int startY) {
        boolean[][] shape = new boolean[Sector.HEIGHT][Sector.WIDTH];
        findShape(shape, left, bottom, startX - left, startY - bottom);
        Cell[][] grid = new Cell[Sector.HEIGHT][Sector.WIDTH];
        for(int attempt = 0; attempt <= TRIES + 1; attempt++) {
            for(int y = 0; y < Sector.HEIGHT; y++)
                for(int x = 0; x < Sector.WIDTH; x++)
                    grid[y][x] = new Cell(grid, x, y, !shape[y][x] ? null
                            : attempt < TRIES ? findFitting(left + x, bottom + y)
                            : attempt == TRIES ? plain : plain.subList(0, 1)); //one tile that goes with itself always works
            if(collapse(grid)) break;
        }
        for(int y = 0; y < Sector.HEIGHT; y++)
            for(int x = 0; x < Sector.WIDTH; x++)
                if(shape[y][x]) tiles[bottom + y][left + x] = grid[y][x].superposition.get(0);
    }

    private void findShape(boolean[][] shape, int left, int bottom, int x, int y) {
        if(x < 0 || y < 0 || x >= Sector.WIDTH || y >= Sector.HEIGHT || shape[y][x] || tiles[bottom + y][left + x] != WILDCARD) return;
        shape[y][x] = true;
        for(int[] side : SIDES) findShape(shape, left, bottom, x + side[0], y + side[1]);
    }

    private boolean collapse(Cell[][] grid) {
        WaveFunction<Character> wave = new WaveFunction<Character>(grid);
        for(Cell[] row : grid)
            for(Cell cell : row)
                if(!cell.drawn) wave.updateNeighborsFrom(cell);
        while(!wave.hasContradiction()) {
            WaveCell<Character> cell = wave.getCellWithLowestNonZeroEntropy();
            if(cell == null) return true;
            cell.collapse(random);
            wave.updateNeighborsFrom(cell);
        }
        return false;
    }

    /** The tiles that agree with the most of what's drawn around this place. People draw what the rules don't allow, so
     *  that isn't always all of it. Plain ground is always among them, so there's always an answer. */
    private List<Character> findFitting(int x, int y) {
        List<Character> best = new ArrayList<Character>();
        int most = -1;
        for(char tile : pool) {
            int agreeing = 0;
            for(int side = 0; side < SIDES.length; side++) {
                int nx = x + SIDES[side][0], ny = y + SIDES[side][1];
                boolean outside = ny < 0 || nx < 0 || ny >= tiles.length || nx >= tiles[ny].length;
                if(outside || tiles[ny][nx] == WILDCARD || Legend.agree(tile, tiles[ny][nx], side)) agreeing++;
            }
            if(agreeing > most) best.clear();
            if(agreeing >= most) best.add(tile);
            most = Math.max(most, agreeing);
        }
        for(char tile : plain) if(!best.contains(tile)) best.add(tile);
        return best;
    }

    private static final class Cell extends WaveCell<Character> {
        private final Cell[][] grid;
        final boolean drawn; //by hand, so it's not for this to change

        Cell(Cell[][] grid, int x, int y, List<Character> possible) {
            super(x, y);
            this.grid = grid;
            drawn = possible == null;
            superposition = new ArrayList<Character>();
            if(drawn) superposition.add(' ');
            else superposition.addAll(possible);
        }

        /** Picks one of the tiles left, by their weights. */
        @Override
        public void collapse(Random random) {
            int sum = 0;
            for(char tile : superposition) sum += Legend.getFill(tile).weight;
            int roll = random.nextInt(sum);
            for(char tile : superposition) {
                roll -= Legend.getFill(tile).weight;
                if(roll < 0) {
                    superposition.clear();
                    superposition.add(tile);
                    return;
                }
            }
        }

        @Override
        public boolean isValid(Character other, Vector2Int position) {
            if(drawn || grid[position.y][position.x].drawn) return true;
            for(int side = 0; side < SIDES.length; side++)
                if(position.x - this.position.x == SIDES[side][0] && position.y - this.position.y == SIDES[side][1])
                    for(char tile : superposition)
                        if(Legend.agree(tile, other, side)) return true;
            return false;
        }

        @Override
        public Collection<Vector2Int> getNeighboringPositions() {
            List<Vector2Int> positions = new ArrayList<Vector2Int>();
            for(int[] side : SIDES) positions.add(position.plus(new Vector2Int(side[0], side[1])));
            return positions;
        }
    }
}
