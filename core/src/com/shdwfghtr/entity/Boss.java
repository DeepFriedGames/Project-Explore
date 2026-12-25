package com.shdwfghtr.entity;

import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.ParticleEffectPool;
import com.shdwfghtr.explore.Asset;
import com.shdwfghtr.explore.Sector;
import com.shdwfghtr.explore.Tile;
import com.shdwfghtr.explore.Timer;
import com.shdwfghtr.explore.World;

public class Boss extends Enemy {
    private static final int PRIZE_SIZE = 18;
    Door door = null;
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
                Asset.getMusicHandler().setMusic(main_music, true);
            }
        });
    }


    /** Starts the fight by locking the player in with the boss. The camera can wake a boss from the next room,
     *  so nothing happens until the player is inside. Returns whether the fight has started. */
    boolean startFight(String title) {
        if(door != null) return true;
        if(world.getSector(Player.CURRENT.getCenterX(), Player.CURRENT.getCenterY())
                != world.getSector(getCenterX(), getCenterY())) return false;

        float minDst2 = 1000000f;
        for(Entity e : world.getActiveEntities()) {
            if (!(e instanceof Door)) continue;

            float dst2 = getCenter().dst2(e.getCenterX(), e.getCenterY());
            if(dst2 < minDst2) {
                door = (Door) e;
                minDst2 = dst2;
            }
        }
        if(door == null) return false;

        Asset.MESSAGES.add(title);
        door.openTimer.onCompletion();
        door.seal();
        return true;
    }

    private static String getDefeatString(World world) {
        return "boss," + world.getName();
    }

    /** Whether this planet's boss has been beaten, now or in an earlier visit. */
    public static boolean isDefeated(World world) {
        return Asset.DATA.contains(getDefeatString(world));
    }

    /** Puts back the prizes of a boss beaten in an earlier visit. The world leaves out any that were collected. */
    public static void addPrizes(World world) {
        String[] position = Asset.DATA.getString(getDefeatString(world)).split(",");
        addPrizes(world, Float.parseFloat(position[0]), Float.parseFloat(position[1]));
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
        //the defeat is saved with the place of the prizes, so they can still be collected in a later visit
        Asset.DATA.putString(getDefeatString(world), prizeX + "," + prizeY);
        Asset.DATA.flush();
        int size = 3;
        final Boss boss = this;
        final ParticleEffectPool.PooledEffect[] effects = new ParticleEffectPool.PooledEffect[size];
        for(int i=0; i<size; i++) {
            final ParticleEffectPool.PooledEffect effect = Asset.getParticles().obtain("explosion", false);
            effect.setPosition(Asset.RANDOM.nextInt((int) getWidth()) + getX(), Asset.RANDOM.nextInt((int) getHeight()) + getY());
            effects[i] = effect;
        }

        final Entity explosion = new Entity(getName(), getX(), getY(), getWidth(), getHeight()) {
            @Override
            public void update(float delta) {
                for(ParticleEffectPool.PooledEffect effect : effects) {
                    if(Asset.RANDOM.nextFloat() < 0.05f) {
                        Asset.getParticles().add(effect);
                        Asset.getMusicHandler().playSound("explosion");
                        float rx = Asset.RANDOM.nextInt((int) this.getWidth()) + this.getX();
                        float ry = Asset.RANDOM.nextInt((int) this.getHeight()) + this.getY();
                        effect.setPosition(rx, ry);
                        if(Asset.RANDOM.nextFloat() < 0.2f) {
                            PooledItem pooledItemDrop = new PooledItem("item_" + Item.GENERIC_ITEMS.get(Asset.RANDOM.nextInt(Item.GENERIC_ITEMS.size())), rx, ry);
                            pooledItemDrop.lifeTimer.reset();
                            world.addEntity(pooledItemDrop);
                        }
                    }
                }
            }

            @Override
            public void destroy() {
                addPrizes(world, prizeX, prizeY);
                super.destroy();
                for(ParticleEffectPool.PooledEffect effect : effects)
                    Asset.getParticles().remove(effect);
            }

            @Override
            public void draw(Batch batch) {
                if(Asset.RANDOM.nextBoolean())
                    batch.draw(boss.getAnimation().getKeyFrame(0), this.getX(), this.getY());
            }
        };
        world.addEntity(explosion);
        Asset.getMusicHandler().fadeOut(3);
        if(door != null) door.setLocked(false);
        Asset.TIMERS.add(new Timer(3) {
            @Override
            public boolean onCompletion() {
                explosion.destroy();
                Asset.getMusicHandler().setMusic("World" + world.index);
                Asset.getMusicHandler().fadeIn(3);
                return true;
            }
        });
    }
}
