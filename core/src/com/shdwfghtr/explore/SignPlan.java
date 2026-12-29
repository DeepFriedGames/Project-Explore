package com.shdwfghtr.explore;

import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.IntArray;

import java.util.Random;

/** Works out the whole way from the start, and the signs for it. It counts on a player without upgrades, so a planet has
 *  the same signs on every visit, and anybody can follow them. */
class SignPlan {
    private static final int LIES = 2; //on average, one goal in this many is a false one, on late worlds
    private static final int LIE_TRIES = 5;

    private final char[][] tiles;
    private final Array<RoutePlanner.Lock> locks;
    private final int start, keyPlace, bossPlace; //-1 for a goal that the planet doesn't have
    private final int height;
    private final SignStyle style;
    private final Random random;

    final Array<RoutePlanner.Leg> legs = new Array<RoutePlanner.Leg>();
    Array<Array<Trail>> trails; //for each leg
    Array<IntArray> ways; //the line that the signs of each leg follow, with its gaps

    /** @param tiles as they are on landing, with every door shut and every block whole
     *  @param height how many tiles up the player can jump */
    SignPlan(char[][] tiles, Array<RoutePlanner.Lock> locks, int start, int keyPlace, int bossPlace, int height,
             SignStyle style, long seed) {
        this.tiles = tiles;
        this.locks = locks;
        this.start = start;
        this.keyPlace = keyPlace;
        this.bossPlace = bossPlace;
        this.height = height;
        this.style = style;
        random = new Random(seed);
    }

    void make() {
        RoutePlanner planner = new RoutePlanner(tiles, locks, false), mapAfterItem = planner;
        planner.setJump(height, false);
        int from = start;
        if(keyPlace >= 0 && !lie(planner, from) && planner.plan(from, RoutePlanner.ITEM, keyPlace, null, legs)) {
            from = legs.peek().path.peek();
            //the item may open other ways
            char item = planner.getTile(keyPlace);
            if(item == Letter.BALL) mapAfterItem = new RoutePlanner(tiles, locks, true);
            mapAfterItem.setJump(item == Letter.DOUBLE_JUMP ? height + Math.max(1, height - 1) : height, item == Letter.WALL_JUMP);
        }
        int before = legs.size;
        if(bossPlace >= 0 && !lie(mapAfterItem, from)) mapAfterItem.plan(from, RoutePlanner.BOSS, bossPlace, null, legs);

        TrailPlanter planter = new TrailPlanter(tiles, style, random);
        for(int i = 0; i < legs.size; i++) planter.plant(i < before ? planner : mapAfterItem, legs.get(i));
        planter.addShoots(planner);
        trails = planter.trails;
        ways = planter.ways;
    }

    /** On late worlds, the signs may lead to some room or other instead of to a goal. */
    private boolean lie(RoutePlanner planner, int from) {
        if(!style.mayLie || random.nextInt(LIES) != 0) return false;
        for(int i = 0; i < LIE_TRIES; i++) {
            int room = planner.getRoom(from), to = planner.getRandomPlace(random);
            if(planner.getRoom(to) == room || (keyPlace >= 0 && planner.getRoom(to) == planner.getRoom(keyPlace))
                    || (bossPlace >= 0 && planner.getRoom(to) == planner.getRoom(bossPlace))) continue;
            if(planner.plan(from, RoutePlanner.NOWHERE, to, null, legs)) return true;
        }
        return false;
    }
}
