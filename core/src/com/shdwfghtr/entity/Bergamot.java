package com.shdwfghtr.entity;

import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;
import com.shdwfghtr.asset.TimeService.Timer;
import com.shdwfghtr.asset.TimeService;
import com.shdwfghtr.explore.GdxGame;
import com.shdwfghtr.explore.Sector;
import com.shdwfghtr.explore.Tile;
import com.shdwfghtr.explore.World;
import com.shdwfghtr.asset.Text;
import java.util.Locale;

public class Bergamot extends Boss {
    //To be tuned
    private static final float HEALTH = 40,
            TOUCH_DAMAGE = 10,          //the same as a vine, so standing inside it to shoot is costly
            SIDE_LIMIT = HEALTH / 2;    //more damage than this from one side, and that side is shut off
    private static final int BURST_STEPS = 9; //between a vine or nest blowing up and the next, once it's dead

    private Enemy[] wormHives, vines;
    private Crawler[] crawlers;
    private final Array<Thorn> thorns = new Array<Thorn>();
    private int thornSteps = Thorn.FIRST_STEPS; //until the next one
    private boolean aimNext; //under the player, or somewhere to stand
    private transient Timer spawnTimer;
    private float leftDamage, rightDamage; //taken from each side so far
    private float hitX = Float.NaN; //where the shot is that's hitting it now
    private Thorn blocker; //shuts off a side for the rest of the fight

    public Bergamot(World world, float x, float y) {
        super("boss_bergamot_body", x, y);
        this.health = HEALTH;
        this.power = TOUCH_DAMAGE;
        this.world = world;
        initialize(world);

    }

    @Override
    public void initialize(final World world) {
        intro_music = GdxGame.getAssetService().getResource("audio/Bergamot_Intro.ogg", Music.class);
        main_music = GdxGame.getAssetService().getResource("audio/Bergamot.ogg", Music.class);
        wormHives = new Enemy[2];
        vines = new Enemy[4];
        crawlers = new Crawler[]{new Crawler(), new Crawler()};
        for(Crawler crawler : crawlers) crawler.dropsAs = "bergamot crawler"; //the nests never stop making them, so no midasium
        spawnTimer = new Timer(2) {
            @Override
            public boolean onCompletion() {
                int size = crawlers.length;
                for(int i=0; i<size; i++)
                    if(crawlers[i].isDead()) {
                        crawlers[i].respawn();
                        crawlers[i].setPosition(wormHives[i].getCenterX() - crawlers[i].getWidth() / 2,
                                wormHives[i].getTop() - crawlers[i].getHeight());
                        crawlers[i].left = (i == 0);
                        world.addEntity(crawlers[i]);
                    }
                return true;
            }
        };
        //everything is placed around the middle of Bergamot, which is the part above the petals
        float left = getX() + Tile.WIDTH, right = getRight() - Tile.WIDTH, middle = getX() + getWidth() / 2;

        //creates a couple of worm spawners
        wormHives[0] = new Enemy("boss_bergamot_nest_right", right - 5.5f, getTop() - 9);
        wormHives[0].health = 10;
        world.addEntity(wormHives[0]);

        wormHives[1] = new Enemy("boss_bergamot_nest_left", left + 5.5f, getTop() - 9);
        wormHives[1].translateX(-wormHives[1].getWidth());
        wormHives[1].health = 10;
        world.addEntity(wormHives[1]);

        //creates some vines that hang from the ceiling
        for(int i = 0; i< vines.length; i++) {
            Enemy vine = new Enemy("boss_bergamot_vine");
            vine.setSize(9, 34);
            if(i < vines.length/2)
                vine.setPosition(left - Tile.WIDTH * (i + 1) - vine.getWidth(), getTop() - vine.getHeight());
            else
                vine.setPosition(right + Tile.WIDTH * (i - 1), getTop() - vine.getHeight());
            vine.health = 6;
            vine.power = 10;
            if(vine.getX() > middle) vine.left = true;
            vines[i] = vine;
            world.addEntity(vine);
            vine.getAnimation().setFrameDuration(1.5f);
        }

        //creates an shield around Bergamot's petals that stops bullets
        Entity petals = new Entity();
        petals.setBounds(getX(), getY() + 2, 64, 16);
        //sets the petal shield tiles to be solid, all the way across so Bergamot can't be shot from below
        setShield('=');
        petals.power = 4;
        world.addEntity(petals);

        int size = crawlers.length;
        for(int i=0; i<size; i++) {
            crawlers[i].setPosition(wormHives[i].getCenterX() - crawlers[i].getWidth()/2,
                    wormHives[i].getTop() - crawlers[i].getHeight());
            crawlers[i].left = (i == 0);
            world.addEntity(crawlers[i]);
        }
        spawnTimer.reset();
        super.initialize(world);
    }

    @Override
    public void update(float delta) {
        if(!startFight(Text.get("message.boss", Text.get("boss.terran").toUpperCase(Locale.ROOT)))) return;
        if(!main_music.isPlaying() && !intro_music.isPlaying()) {
            GdxGame.getAudioService().setVolume(1);
            GdxGame.getAudioService().setMusic(intro_music, false);
        }
        if(spawnTimer.isComplete()) spawnTimer.reset();
        growThorns();
    }

    /** Sends out thorns: by turns one under the player, so that standing still doesn't pay, and one at the side of the
     *  room to stand on and shoot from. */
    private void growThorns() {
        int out = 0;
        for(int i = thorns.size - 1; i >= 0; i--) {
            Thorn thorn = thorns.get(i);
            if(!thorn.isGone()) out++;
            else if(--thorn.rest <= 0) thorns.removeIndex(i);
        }
        if(--thornSteps > 0 || out >= Thorn.MOST_AT_ONCE) return;

        Sector room = world.getSector(getCenterX(), getCenterY());
        //boss0.toml has two rows of floor, and a column of wall at each side
        float floor = room.getY() + Tile.HEIGHT * 2, left = room.getX() + Tile.WIDTH,
                right = room.getRight() - Tile.WIDTH;
        Player player = Player.CURRENT;
        Thorn next = null;
        if(aimNext && player.onGround() && player.getY() < floor + 1)
            next = free(new Thorn(Thorn.Side.FLOOR, Math.max(left,
                    Math.min(right - Thorn.THICKNESS, Math.round(player.getCenterX() - Thorn.THICKNESS / 2))), floor));
        if(next == null) {
            Array<Thorn> places = new Array<Thorn>();
            places.add(new Thorn(Thorn.Side.LEFT_WALL, left, floor + Thorn.WALL_HEIGHT));
            places.add(new Thorn(Thorn.Side.RIGHT_WALL, right, floor + Thorn.WALL_HEIGHT));
            for(int column : new int[]{2, 4, 12, 14}) //either side of the boss, clear of the shield under it
                places.add(new Thorn(Thorn.Side.FLOOR, room.getX() + column * Tile.WIDTH, floor));
            for(int i = places.size - 1; i >= 0; i--)
                if(free(places.get(i)) == null || isShutOff(places.get(i))) places.removeIndex(i);
            if(places.size == 0) return;
            next = places.get(World.RANDOM.nextInt(places.size));
        }
        aimNext = !aimNext;
        thornSteps = Thorn.GAP_STEPS;
        thorns.add(next);
        world.addEntity(next);
    }

    /** Whether it's on the side that has been shut off, where there's nothing left to climb it for. */
    private boolean isShutOff(Thorn thorn) {
        return blocker != null && thorn.getCenterX() < getCenterX() == blocker.getCenterX() < getCenterX();
    }

    /** The thorn, if nothing is using its place. */
    private Thorn free(Thorn thorn) {
        for(Thorn other : thorns)
            if(thorn.isInTheWayOf(other)) return null;
        return thorn;
    }

    @Override
    public void draw(Batch batch) {
        super.draw(batch);
        //the worm nests sit in front of the boss
        for(Enemy hive : wormHives)
            if(!hive.isDead()) hive.draw(batch);
    }

    /** Only the part above the petals can be hit. */
    @Override
    public Rectangle getBox() {
        Rectangle box = super.getBox();
        box.y += Tile.HEIGHT;
        box.height -= Tile.HEIGHT;
        return box;
    }

    @Override
    public void collideWith(Entity entity) {
        hitX = entity.getCenterX();
        super.collideWith(entity);
        hitX = Float.NaN;
    }

    @Override
    public void takeDamage(float amount) {
        if(!hurt) GdxGame.getAudioService().playSound("boss_damage", 1, 1, (getCenterX() - Player.CURRENT.getCenterX()) / 16f);
        float before = health;
        super.takeDamage(amount);
        //a razor jump isn't a shot, so it counts from where the player is
        boolean fromLeft = (Float.isNaN(hitX) ? Player.CURRENT.getCenterX() : hitX) < getCenterX();
        if(fromLeft) leftDamage += before - health;
        else rightDamage += before - health;
        if(blocker == null && !isDead() && (fromLeft ? leftDamage : rightDamage) > SIDE_LIMIT) shutOff(fromLeft);
    }

    private void setShield(char tile) {
        for(int i = -2; i <= 2; i++)
            world.setChar(tile, getCenterX() + Tile.WIDTH * i, getY() + Tile.HEIGHT / 2f);
    }

    /** Sends a thorn down from the ceiling beside it, which meets the shield, so the player has to attack from the
     *  other side. The two sides can't both take more than half, so this happens once at most. */
    private void shutOff(boolean leftSide) {
        GdxGame.getAudioService().playSound("enemy");
        blocker = new Thorn(Thorn.Side.CEILING, leftSide ? getX() - Tile.WIDTH * 1.5f : getRight() + Tile.WIDTH / 2f, getTop());
        world.addEntity(blocker);
    }

    @Override
    public void destroy() {
        super.destroy();
        if(TimeService.contains(spawnTimer)) TimeService.removeTimer(spawnTimer);
        for(Thorn thorn : thorns) thorn.burst();
        if(blocker != null) blocker.burst();
        setShield(' '); //or what drops would lie on it, in the air

        final Array<Enemy> growths = new Array<Enemy>(vines);
        growths.addAll(wormHives);
        Entity burster = new Entity() {
            private int steps;

            @Override
            public void update(float delta) {
                if(++steps % BURST_STEPS != 0) return;
                while(growths.size > 0) {
                    Enemy next = growths.removeIndex(0);
                    if(next.isDead()) continue;
                    next.destroy();
                    return;
                }
                destroy();
            }
        };
        burster.setBounds(getX(), getY(), getWidth(), getHeight());
        world.addEntity(burster);
    }
}
