package com.shdwfghtr.entity;

import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.utils.Array;
import com.shdwfghtr.asset.DataService;
import com.shdwfghtr.asset.TimeService.Timer;
import com.shdwfghtr.asset.TimeService;
import com.shdwfghtr.explore.Economy;
import com.shdwfghtr.explore.GameCamera;
import com.shdwfghtr.explore.GdxGame;
import com.shdwfghtr.explore.Sector;
import com.shdwfghtr.explore.Tile;
import com.shdwfghtr.explore.World;
import com.shdwfghtr.asset.Text;

public class Boss extends Enemy {
    private static final String ARMOR = "item_armor_up", OXYGEN_TANK = "item_oxygen_tank"; //its prizes
    private static final int PRIZE_SIZE = 18, PIECE_STEPS = 6, //between two pieces of its payment
            BLAST_STEPS = 5, LAST_BLASTS = 5; //the explosions while it dies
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

    /** Puts back the prizes and the midasium of a boss beaten in an earlier visit, apart from what was collected. */
    public static void addPrizes(World world) {
        float[] position = DataService.getPrizePosition(world);
        addPrizes(world, position[0], position[1]);
        LooseMidasium.addLeftOver(world, position[0] + PRIZE_SIZE, position[1] + PRIZE_SIZE);
    }

    private static void addPrizes(World world, float x, float y) {
        world.addEntity(new Item(ARMOR, x, y));
        world.addEntity(new Item(OXYGEN_TANK, x + PRIZE_SIZE, y));
    }

    /** Whether this was, or still is, one of the prizes of this planet's boss, by the name it's saved under. */
    public static boolean isPrize(World world, String saveString) {
        if(!DataService.isBossBeaten(world)) return false;
        float[] position = DataService.getPrizePosition(world);
        return saveString.equals(DataService.getSaveString(world, new Item(ARMOR, position[0], position[1])))
                || saveString.equals(DataService.getSaveString(world, new Item(OXYGEN_TANK, position[0] + PRIZE_SIZE, position[1])));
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
        if(DataService.isBossNewsOwed()) {
            GdxGame.getUiService().addMessage(Text.get("message.both_bosses"));
            DataService.setBossNewsTold();
        }
        final Boss boss = this;

        final Array<Long> payments = LooseMidasium.split(payment, Economy.BOSS_PIECES);
        payments.shuffle();

        final Entity explosion = new Entity(getName(), getX(), getY(), getWidth(), getHeight()) {
            private int steps;

            @Override
            public void update(float delta) {
                if(++steps % PIECE_STEPS == 0 && payments.size > 0) throwPiece();
                if(steps % BLAST_STEPS != 0) return;
                Blast.add(World.RANDOM.nextInt(3) == 0 ? Blast.LARGE : Blast.MEDIUM,
                        getX() + World.RANDOM.nextFloat() * getWidth(), getY() + World.RANDOM.nextFloat() * getHeight());
                if(steps % (BLAST_STEPS * 3) == 0) {
                    GdxGame.getAudioService().playSound("explosion", 0.8f, World.RANDOM.nextFloat() * 0.4f + 0.8f, 0);
                    GameCamera.CURRENT.addTrauma(0.3f);
                }
            }

            @Override
            public void destroy() {
                addPrizes(world, prizeX, prizeY);
                super.destroy();
                while(payments.size > 0) throwPiece();
                //it goes out with one last bang, all over it at once
                GdxGame.getAudioService().playSound("boss_explosion");
                GameCamera.CURRENT.addTrauma(0.8f);
                for(int i = 0; i < LAST_BLASTS; i++)
                    Blast.add(Blast.LARGE, getX() + getWidth() * (i + 0.5f) / LAST_BLASTS, getY() + World.RANDOM.nextFloat() * getHeight());
            }

            /** The player gets nothing that they don't pick up. The pieces stay until they do. */
            private void throwPiece() {
                world.addEntity(LooseMidasium.fromBoss(payments.pop(), boss.getCenterX(), boss.getCenterY()));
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
