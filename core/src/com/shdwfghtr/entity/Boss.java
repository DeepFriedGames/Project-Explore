package com.shdwfghtr.entity;

import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.ParticleEffectPool;
import com.badlogic.gdx.utils.Array;
import com.shdwfghtr.asset.DataService;
import com.shdwfghtr.asset.TimeService.Timer;
import com.shdwfghtr.asset.TimeService;
import com.shdwfghtr.explore.Economy;
import com.shdwfghtr.explore.GdxGame;
import com.shdwfghtr.explore.Messages;
import com.shdwfghtr.explore.RunText;
import com.shdwfghtr.explore.Sector;
import com.shdwfghtr.explore.ShortNumber;
import com.shdwfghtr.explore.Tile;
import com.shdwfghtr.explore.World;

public class Boss extends Enemy {
    private static final int PRIZE_SIZE = 18, PIECE_STEPS = 6; //between two pieces of its payment
    private final Array<Door> doors = new Array<Door>(); //the ones locked for the fight
    Music intro_music;
    Music main_music;
    World world;

    Boss(String name) {
        super(name);
    }

    Boss(String name, float x, float y) {
        super(name, x, y);
    }

    void initialize(World world) {
        drawLayer = DrawLayer.FOREGROUND;
        intro_music.setVolume(0.6f);
        intro_music.setOnCompletionListener(new Music.OnCompletionListener() {
            @Override
            public void onCompletion(Music music) {
                main_music.setVolume(0.7f);
                GdxGame.getAudioService().setMusic(main_music, true);
            }
        });
    }


    /** Starts the fight by locking the player in with the boss. The camera can wake a boss from the next room,
     *  so nothing happens until the player is inside. Returns whether the fight has started. */
    boolean startFight(String title) {
        if(doors.size > 0) return true;
        Sector room = world.getSector(getCenterX(), getCenterY());
        if(world.getSector(Player.CURRENT.getCenterX(), Player.CURRENT.getCenterY()) != room) return false;

        addDoors(world.getActiveEntities(), room);
        addDoors(world.getInactiveEntities(), room); //one that's out of view
        if(doors.size == 0) return false;

        GdxGame.getUiService().addMessage(title);
        for(Door door : doors) door.seal();
        return true;
    }

    /** Finds the doors of a room. A door is half in one room and half in the next. */
    private void addDoors(Entity[] entities, Sector room) {
        for(Entity e : entities)
            if(e instanceof Door && e.getBox().overlaps(room.getBox())) doors.add((Door) e);
    }

    /** Whether this planet's boss has been beaten, now or in an earlier visit. */
    public static boolean isDefeated(World world) {
        return DataService.isBossBeaten(world);
    }

    /** Puts back the prizes of a boss beaten in an earlier visit. The world leaves out any that were collected. */
    public static void addPrizes(World world) {
        float[] position = DataService.getPrizePosition(world);
        addPrizes(world, position[0], position[1]);
    }

    private static void addPrizes(World world, float x, float y) {
        world.addEntity(new Item("item_armor_up", x, y));
        world.addEntity(new Item("item_oxygen_tank", x + PRIZE_SIZE, y));
    }

    /** The top of the room's floor between two points. It's searched for from the bottom of the room up, because
     *  a boss can leave solid tiles below it, like the shield under Bergamot. */
    private float getFloor(Sector room, float left, float right) {
        float floor = room.getY();
        for(float x = left; x < right; x += Tile.WIDTH / 2f) {
            float y = room.getY();
            while(y < getY() && world.isBlocked(x, y)) y += Tile.HEIGHT;
            floor = Math.max(floor, y);
        }
        return floor;
    }

    @Override
    public void destroy() {
        super.destroy();
        //the prizes appear side by side on the floor below the boss, between the walls of the room
        Sector room = world.getSector(getCenterX(), getCenterY());
        final float prizeX = Math.max(room.getX() + Tile.WIDTH,
                Math.min(room.getRight() - Tile.WIDTH - PRIZE_SIZE * 2, getCenterX() - PRIZE_SIZE));
        final float prizeY = getFloor(room, prizeX, prizeX + PRIZE_SIZE * 2);
        final long payment = Economy.getBossPayment(world);
        DataService.setBossBeaten(world, prizeX, prizeY, payment);
        if(DataService.isVictoryOwed()) GdxGame.getUiService().addMessage(RunText.VICTORY_HINT);
        final Array<Midasium> pieces = new Array<Midasium>();
        int size = 3;
        final Boss boss = this;
        final ParticleEffectPool.PooledEffect[] effects = new ParticleEffectPool.PooledEffect[size];
        for(int i=0; i<size; i++) {
            final ParticleEffectPool.PooledEffect effect = GdxGame.getParticleService().obtain("explosion", false);
            effect.setPosition(World.RANDOM.nextInt((int) getWidth()) + getX(), World.RANDOM.nextInt((int) getHeight()) + getY());
            effects[i] = effect;
        }

        final Array<Long> payments = LooseMidasium.split(payment, Economy.BOSS_PIECES);
        payments.shuffle();

        final Entity explosion = new Entity(getName(), getX(), getY(), getWidth(), getHeight()) {
            private int steps;

            @Override
            public void update(float delta) {
                if(++steps % PIECE_STEPS == 0 && payments.size > 0) {
                    Midasium piece = LooseMidasium.fromBoss(payments.pop(), boss.getCenterX(), boss.getCenterY());
                    pieces.add(piece);
                    world.addEntity(piece);
                }
                for(ParticleEffectPool.PooledEffect effect : effects) {
                    if(World.RANDOM.nextFloat() < 0.05f) {
                        GdxGame.getParticleService().add(effect);
                        GdxGame.getAudioService().playSound("explosion");
                        float rx = World.RANDOM.nextInt((int) this.getWidth()) + this.getX();
                        float ry = World.RANDOM.nextInt((int) this.getHeight()) + this.getY();
                        effect.setPosition(rx, ry);
                    }
                }
            }

            @Override
            public void destroy() {
                addPrizes(world, prizeX, prizeY);
                super.destroy();
                //whatever wasn't caught is paid now, and the pieces go
                for(Midasium piece : pieces) {
                    if(piece.isDead()) continue;
                    GoldFlecks.add(piece.getCenterX(), piece.getCenterY());
                    piece.destroy();
                    world.removeEntity(piece);
                }
                GoldFlecks.count(DataService.payBossMidasium(Long.MAX_VALUE));
                GdxGame.getUiService().addMessage(Messages.BOSS_PAID + ShortNumber.format(payment));
                for(ParticleEffectPool.PooledEffect effect : effects)
                    GdxGame.getParticleService().remove(effect);
            }

            @Override
            public void draw(Batch batch) {
                if(World.RANDOM.nextBoolean())
                    batch.draw(boss.getAnimation().getKeyFrame(0), this.getX(), this.getY());
            }
        };
        world.addEntity(explosion);
        GdxGame.getAudioService().fadeOut(3);
        for(Door door : doors) door.setLocked(false);
        TimeService.addTimer(new Timer(3) {
            @Override
            public boolean onCompletion() {
                explosion.destroy();
                GdxGame.getAudioService().setMusic("World" + world.index);
                GdxGame.getAudioService().fadeIn(3);
                return true;
            }
        });
    }
}
