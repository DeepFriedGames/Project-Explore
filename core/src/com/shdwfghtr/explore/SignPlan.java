package com.shdwfghtr.explore;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.utils.Array;
import com.shdwfghtr.entity.Player;

import java.util.Random;

/** Works out the whole way from one place, and the signs for it. That can take a tenth of a second and more, so in the
 *  middle of play it's done on a thread of its own. Everything it needs from the game is copied here first. */
class SignPlan implements Runnable {
    private final char[][] tiles;
    private final int start, keyPlace, bossPlace; //-1 for a goal that the player has already reached
    private final SignStyle style;
    private final long seed;
    private final boolean crawl, doubleJump, wallJump;
    private final int height;

    final Array<RoutePlanner.Lock> locks = new Array<RoutePlanner.Lock>(); //planning opens some of them
    final Array<RoutePlanner.Leg> legs = new Array<RoutePlanner.Leg>();
    final Array<Array<Trail>> trails = new Array<Array<Trail>>(); //for each leg
    RoutePlanner planner;
    private volatile boolean ready; //written last, so whoever sees it sees the rest as well

    SignPlan(World world, char[][] tiles, Array<RoutePlanner.Lock> locks, int start, int keyPlace, int bossPlace, long seed) {
        this.tiles = tiles;
        this.start = start;
        this.keyPlace = keyPlace;
        this.bossPlace = bossPlace;
        this.seed = seed;
        style = SignStyle.of(world.index);
        for(RoutePlanner.Lock lock : locks) {
            RoutePlanner.Lock copy = new RoutePlanner.Lock(lock.door, lock.target);
            copy.open = lock.open;
            this.locks.add(copy);
        }
        Player player = Player.CURRENT;
        crawl = player.itemActive("compression_orb");
        doubleJump = player.itemActive("double_jump");
        wallJump = player.itemActive("wall_jump");
        float gravity = player.itemActive("anti_gravity") ? Math.min(world.gravity, World.STANDARD_GRAVITY) : world.gravity;
        height = (int) (player.jump_speed * player.jump_speed / (2 * World.GRAVITY * gravity) / Tile.HEIGHT);
    }

    /** Works in the background. The game goes on, and asks isReady now and then. */
    void begin() {
        Thread thread = new Thread(this, "signs");
        thread.setDaemon(true);
        thread.setPriority(Thread.MIN_PRIORITY);
        thread.start();
    }

    boolean isReady() {
        return ready;
    }

    @Override
    public void run() {
        try {
            make();
        } catch(RuntimeException e) {
            //the player can do without new signs, but not without the game
            Gdx.app.error("Signs", "no new signs", e);
            legs.clear();
            trails.clear();
        }
        ready = true;
    }

    void make() {
        planner = createPlanner((char) 0);
        RoutePlanner mapAfterItem = planner;
        int before = 0, from = start;
        if(keyPlace >= 0 && planner.plan(from, RoutePlanner.ITEM, keyPlace, null, legs)) {
            before = legs.size;
            from = legs.peek().path.peek();
            mapAfterItem = createPlanner(planner.getTile(keyPlace)); //it may open other ways
        }
        if(bossPlace >= 0) mapAfterItem.plan(from, RoutePlanner.BOSS, bossPlace, null, legs);

        Random random = new Random(seed);
        for(int i = 0; i < legs.size; i++)
            trails.add(Trail.plant(i < before ? planner : mapAfterItem, legs.get(i), style, random));
    }

    /** With what the player can do now, or with one more item. */
    private RoutePlanner createPlanner(char item) {
        RoutePlanner planner = new RoutePlanner(tiles, locks, item == 'C' || crawl);
        int jump = height;
        if(item == 'J' || doubleJump) jump += Math.max(1, jump - 1);
        planner.setJump(jump, item == 'W' || wallJump);
        return planner;
    }
}
