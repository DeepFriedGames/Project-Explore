package com.shdwfghtr.entity;

import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Rectangle;
import com.shdwfghtr.asset.TimeService.Timer;
import com.shdwfghtr.asset.TimeService;
import com.shdwfghtr.explore.LoreNames;
import com.shdwfghtr.explore.GameCamera;
import com.shdwfghtr.explore.GdxGame;
import com.shdwfghtr.explore.Tile;
import com.shdwfghtr.explore.World;

public class Bergamot extends Boss {
    private Enemy[] wormHives;
    private Crawler[] crawlers;
    private Snail snail;
    private float[] snailPos;
    private Wasp wasp;
    private transient Timer spawnTimer;

    public Bergamot(World world, float x, float y) {
        super("boss_bergamot_body", x, y);
        this.health = 40;
        initialize(world);
        this.world = world;

    }

    @Override
    public void initialize(final World world) {
        intro_music = GdxGame.getAssetService().getResource("audio/Bergamot_Intro.ogg", Music.class);
        main_music = GdxGame.getAssetService().getResource("audio/Bergamot.ogg", Music.class);
        wormHives = new Enemy[2];
        Enemy[] vines = new Enemy[4];
        crawlers = new Crawler[]{new Crawler(), new Crawler()};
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
                if(snail.isDead()) {
                    snail.respawn();
                    snail.setPosition(snailPos[0], snailPos[1]);
                    world.addEntity(snail);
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
        for(int i=-2; i<=2; i++)
            world.setChar('=', middle + Tile.WIDTH * i, petals.getCenterY());
        petals.power = 4;
        world.addEntity(petals);

        //creates a snail that will respawn with the crawlers
        snail = createSnail(world, middle - Tile.WIDTH / 2f, getY() + Tile.HEIGHT * 2);
        snailPos = new float[]{snail.getX(), snail.getY()};
        world.addEntity(snail);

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

    /** The snail that climbs the wall of Bergamot's room. It's the way back up to the door on a heavy planet.
     *  It starts in a gap in the wall (!), 8 tiles below and to the side of the boss's place on the map. */
    public static Snail createSnail(World world, float mapX, float mapY) {
        Snail snail = new Snail(mapX - Tile.WIDTH * 8, mapY - Tile.HEIGHT * 8);
        if(world.getChar(snail.getX(), snail.getY()) != '!') {
            snail.setX(mapX + Tile.WIDTH * 8);
            snail.left = true;
        }
        return snail;
    }

    @Override
    public void update(float delta) {
        if(!startFight("-" + LoreNames.TERRAN_BOSS.toUpperCase() + "-")) return;
        if(!main_music.isPlaying() && !intro_music.isPlaying()) {
            GdxGame.getAudioService().setVolume(1);
            GdxGame.getAudioService().setMusic(intro_music, false);
        }
        if(spawnTimer.isComplete()) spawnTimer.reset();

        if(wasp == null) {
            if (Player.CURRENT.getCenterY() < getY()) {
                wasp = Wasp.POOL.obtain();
                wasp.respawn();
                wasp.setPosition(getCenterX() - wasp.getWidth() / 2, getCenterY() - wasp.getHeight() / 2);
                wasp.d.set(0, -wasp.speed);
                world.addEntity(wasp);
            }
        } else {
            if (!GameCamera.CURRENT.getBox().overlaps(wasp.getBox()) && Player.CURRENT.getCenterY() < getY()) {
                wasp.setPosition(getCenterX() - wasp.getWidth() / 2, getCenterY() - wasp.getHeight() / 2);
                wasp.d.set(0, -wasp.speed);
            }
            if (wasp.isDead()) {
                wasp.free();
                wasp = null;
            }
        }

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
    public void takeDamage(float amount) {
        if(!hurt) GdxGame.getAudioService().playSound("boss_damage", 1, 1, (getCenterX() - Player.CURRENT.getCenterX()) / 16f);
        super.takeDamage(amount);
    }

    @Override
    public void destroy() {
        super.destroy();
        if(TimeService.contains(spawnTimer)) TimeService.removeTimer(spawnTimer);
    }
}
