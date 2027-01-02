package com.shdwfghtr.explore;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.ParticleEffectPool;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.IntArray;
import com.badlogic.gdx.utils.Pool;
import com.shdwfghtr.asset.DataService;
import com.shdwfghtr.asset.InventoryService;
import com.shdwfghtr.asset.PaletteService;
import com.shdwfghtr.asset.ParticleService;
import com.shdwfghtr.asset.TimeService.Timer;
import com.shdwfghtr.asset.TimeService;
import com.shdwfghtr.entity.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Random;
import com.shdwfghtr.asset.Text;

public class World {
    private static final Pool<RestoreTimer> BREAK_TIMER_POOL = new Pool<RestoreTimer>() {
        @Override
        protected RestoreTimer newObject() {
            return new RestoreTimer();
        }
    };
    private static final Pool<DisruptTimer> DISRUPT_TIMER_POOL = new Pool<DisruptTimer>() {
        @Override
        protected DisruptTimer newObject() {
            return new DisruptTimer();
        }
    };
    public static final int MIN_WIDTH = 16, MAX_WIDTH = 27, NUM_INDICES = 7;
    public static final float AVG_AREA = 320f, DENSITY = 0.18f;
    /** Every planet has one of these three gravities. Change the numbers here; 1 is 100%. */
    public static final float HEAVY_GRAVITY = 1.4f, STANDARD_GRAVITY = 1f, LIGHT_GRAVITY = 0.6f;
    /** The planet types in the game so far, as numbered by getType. Every star system has at least one of each, as
     *  long as it has enough planets: there are 3 to 6. To bring in another type, add its number here. */
    public static final int[] TYPES = {0, 2};
    /** Whatever moves further than this in one step has jumped, and isn't drawn on the way. */
    public static final float MAX_BLEND = 2 * Tile.WIDTH;
    /** Pixels per step, on a planet with 100% gravity. */
    public static final float GRAVITY = 0.14f;
    public static World CURRENT;
    /** How bright the tiles behind everything are, so they never look like ground. */
    private static final float BACKGROUND_SHADE = 0.3f;
    private enum Layer { BACKGROUND, GROUND, FOREGROUND }

    /** For effects, critters and everything else that happens while playing. Making a planet uses its own, below. */
    public static final Random RANDOM = new Random();
    /** For short calculations, so they don't need a new object each time. They are shared: isBlocked and getChar
     *  change the vector too. Enemy.initiateMovement comes out differently if it gets a vector of its own. */
    public static final Vector2 VECTOR2 = new Vector2();
    public static final Rectangle RECTANGLE = new Rectangle();

    private final Array<Entity> activeEntities = new Array<Entity>();
    private final Array<Entity> inactiveEntities = new Array<Entity>();
    private final Array<Spawner> spawners = new Array<Spawner>();
    HashSet<Integer> switchSpots; //the tiles that can be shot before any locked door is open, counted along the rows
    HashSet<Integer> addedGold = new HashSet<Integer>(); //blocks that were added at the end, by column and row like those
    Sector beforeLostBoss; //the room left of a boss room that has no map, so would have held its locked door

    /** Draws the numbers that make this planet: first its rooms, then what's in them. Nothing else may use it, or the
     *  same seed would give another planet. */
    public final Random random = new Random();
    long seed;
    public final Sector[][] sectorMap;

    private final HashMap<Character, TextureRegion> tileRegions = new HashMap<Character, TextureRegion>();
    public final TextureAtlas entityAtlas;

    private final EntityUpdateThread entityThread;
    private final Matrix4 transform = new Matrix4();
    private Runnable changes; //the entities to add and remove after the last update
    public Color[] palette;
    public TextureAtlas sectorAtlas;
    private TextureAtlas tileAtlas;
    public String name;
    private String designation;
    public int index = 0;
    /** What StarDeal gave this planet. Null in a star system from before that. */
    public Upgrade[] upgrades;
    public float gravity;
    /** What the planet's air does to the player, and their oxygen. */
    public final Air air = new Air(this);
    /** What leads the player to the key item and the boss. */
    public final Signs signs = new Signs(this);

    public World(int width, int height) {
        this.sectorMap = new Sector[height][width];
        this.entityAtlas = new TextureAtlas("atlas/Entity.atlas");
        this.entityThread = new EntityUpdateThread();
    }

    /** Called before each step of the game. */
    public void rememberPositions() {
        for(Entity entity : activeEntities) entity.rememberPosition();
    }

    public synchronized void update(float delta) {
        if(changes != null) changes.run(); //with two steps in a frame, this is the second

        //marks the player's current sector as explored
        if(!getSector(Player.CURRENT.getBox().getCenter(World.VECTOR2)).isExplored())
            getSector(Player.CURRENT.getBox().getCenter(World.VECTOR2)).setExplored(this, true);

        entityThread.delta = delta;
        entityThread.run();
        GoldFlecks.step();
    }

    /** Brings out whatever the camera can see, without moving anything, for a view that moves while the game is frozen. */
    public void wakeView() {
        Rectangle view = GameCamera.CURRENT.getBox();
        for(Entity e : getInactiveEntities())
            if(view.overlaps(e.getBox()) || view.overlaps(getSector(e.getCenterX(), e.getCenterY()).getBox()))
                setActive(e, true);
    }

    public char getChar(float x, float y) {
        if(x < 0 || y < 0) return ' ';
        Sector sector = getSector(World.VECTOR2.set(x, y)); //none past the edge of the planet
        return sector == null ? ' ' : sector.getChar(x, y);
    }

    public void setChar(char c, float x, float y) {
        Sector sector = getSector(World.VECTOR2.set(x, y));
        int xi = (int) Math.floor((x - sector.getX()) / Tile.WIDTH);
        int yi = (int) Math.floor((y - sector.getY()) / Tile.HEIGHT);

        sector.setChar(c, xi, yi);
    }

    private char getChar(int x, int y) {
        int sx = (int) Math.floor(x / Sector.WIDTH),
                sy = (int) Math.floor(y / Sector.HEIGHT),
                tx = (int) Math.floor(x % Sector.WIDTH),
                ty = (int) Math.floor(y % Sector.HEIGHT);

        //a wide view can reach past the edge of the planet
        Sector sector = getSector(sx, sy);
        if(x < 0 || y < 0 || sector == null) return ' ';
        return sector.getChar(tx, ty);
    }

    public static int getTileX(float x) {
        return (int) Math.floor(x / Tile.WIDTH) * Tile.WIDTH;
    }

    public static int getTileY(float y) {
        return (int) Math.floor(y / Tile.HEIGHT) * Tile.HEIGHT;
    }

    /** Blend is the part of the last step that has passed, from 0 to 1. */
    public void draw(Batch batch, float blend) {
        drawBackgroundTexture(batch, "background" + index, palette[1], 0.92f, 0);
        batch.setColor(BACKGROUND_SHADE, BACKGROUND_SHADE, BACKGROUND_SHADE, 1);
        drawTiles(batch, Layer.BACKGROUND);
        batch.setColor(Color.WHITE);
        signs.draw(batch);
        drawEntities(batch, blend, false);
        drawTiles(batch, Layer.GROUND);
        drawEntities(batch, blend, true);
        drawTiles(batch, Layer.FOREGROUND);
        GoldFlecks.draw(batch, blend, entityAtlas.findRegions("midasium_flake"));
        drawBackgroundTexture(batch, "fog", new Color(1, 1, 1, getAtmosphere().fog), 1.0f, TimeService.getTime());
        float storm = air.getStorm();
        if(storm > 0) drawStorm(batch, storm, blend);
    }

    /** Dust in the color of the ground: a haze that leaves the player's surroundings clear, and streaks of it
     *  racing past. */
    private void drawStorm(Batch batch, float storm, float blend) {
        air.drawHaze(batch, palette[2], storm, blend);
        Color color = new Color(palette[2]).lerp(Color.WHITE, 0.4f);
        color.a = Atmosphere.STORM_STREAKS * storm;
        drawBackgroundTexture(batch, "fog", color, 1.0f, TimeService.getTime() * 180);
    }

    /** What to draw at this place, or a space for nothing. */
    private char getPicture(int x, int y, Layer layer) {
        Sector sector = getSector(x / Sector.WIDTH, y / Sector.HEIGHT);
        if(x < 0 || y < 0 || sector == null) return ' ';
        int tx = x % Sector.WIDTH, ty = y % Sector.HEIGHT;
        switch(layer) {
            case FOREGROUND: return sector.getForeground(tx, ty);
            case BACKGROUND: return sector.getBackground(tx, ty);
            default:
                char around = sector.getTileAround(tx, ty);
                return around == ' ' ? sector.getChar(tx, ty) : around;
        }
    }

    private void drawTiles(Batch batch, Layer layer) {
        int x1 = (int) Math.floor(GameCamera.CURRENT.getX() / Tile.WIDTH),
                y1 = (int) Math.floor(GameCamera.CURRENT.getY() / Tile.HEIGHT),
                x2 = (int) Math.floor(GameCamera.CURRENT.getRight() / Tile.WIDTH),
                y2 = (int) Math.floor(GameCamera.CURRENT.getTop() / Tile.HEIGHT);

        for(int y = y1; y <= y2; y++)
            for(int x = x1; x <= x2; x++) {
                char t = getPicture(x, y, layer);
                if (Tile.isVisible(t))
                    try {
                        if(Tile.isRotational(t)) {
                            float rotation = getTileRotation(x, y);
                            batch.draw(tileRegions.get(t), x * Tile.WIDTH, y * Tile.HEIGHT,
                                    Tile.WIDTH / 2, Tile.HEIGHT / 2, Tile.WIDTH, Tile.HEIGHT,
                                    1.0f, 1.0f, rotation);

                        } else
                            batch.draw(tileRegions.get(t), x * Tile.WIDTH, y * Tile.HEIGHT);
                    } catch(NullPointerException e) {
                        System.out.println("unable to draw " + String.valueOf(t));
                    }
            }
    }

    private float getTileRotation(int x, int y) {
        if(Tile.isSolid(getChar(x, y - 1))
                && !Tile.isBreakable(getChar(x, y - 1)) && !Tile.isDisruptable(getChar(x, y - 1)))
            return 0;
        if(Tile.isSolid(getChar(x, y + 1))
                && !Tile.isBreakable(getChar(x, y + 1)) && !Tile.isDisruptable(getChar(x, y + 1)))
            return 180;
        if(Tile.isSolid(getChar(x - 1, y))
                && !Tile.isBreakable(getChar(x - 1, y)) && !Tile.isDisruptable(getChar(x - 1, y)))
            return 270;
        if(Tile.isSolid(getChar(x + 1, y))
                && !Tile.isBreakable(getChar(x + 1, y)) && !Tile.isDisruptable(getChar(x + 1, y)))
            return 90;
        return 0;
    }

    private void drawEntities(Batch batch, float blend, boolean overTiles) {
        for(Entity entity : getActiveEntities()) {
            if(entity.drawsOverTiles() != overTiles) continue;
            //only the picture is shifted. Moving the entity itself could change what happens in the game
            Vector2 lag = entity.getLag().scl(1 - blend);
            if(lag.isZero()) {
                entity.draw(batch);
                entity.drawDisguise(batch);
            } else {
                batch.setTransformMatrix(transform.setToTranslation(lag.x, lag.y, 0));
                entity.draw(batch);
                entity.drawDisguise(batch);
                batch.setTransformMatrix(transform.idt());
            }
        }
    }

    private void drawBackgroundTexture(Batch batch, String name, Color color, float parallax, float offset) throws NullPointerException {
        TextureRegion bg = GdxGame.getTextureAtlasService().findBackgroundRegion(name);
        if(bg == null) return;
        //draws a parallax scrolling background image
        int w = bg.getRegionWidth(),
                h = bg.getRegionHeight();
        float camX = GameCamera.CURRENT.getX(),
                camY = GameCamera.CURRENT.getY();
        int cutX = Math.round((camX * parallax + offset) % w),
                cutY = Math.round((camY * parallax + offset) % h);
        if(cutX < 0) cutX += w;
        if(cutY < 0) cutY += h;

        Color c = new Color(batch.getColor());
        batch.setColor(color);

        //repeated until it fills the view
        for(float y = camY - cutY; y < GameCamera.CURRENT.getTop(); y += h)
            for(float x = camX - cutX; x < GameCamera.CURRENT.getRight(); x += w)
                batch.draw(bg, x, y);

        batch.setColor(c.r, c.g, c.b, c.a);
    }

    public Sector getSector(Vector2 worldPoint) {
        return getSector(worldPoint.x, worldPoint.y);
    }

    public Sector getSector(float worldX, float worldY) {
        //returns a sector based on a world point
        int sx = (int) Math.floor(worldX / Sector.pWIDTH);
        int sy = (int) Math.floor(worldY / Sector.pHEIGHT);

        return getSector(sx, sy);
    }

    public void addEntity(Entity entity) {
        if(!activeEntities.contains(entity, true) && !InventoryService.contains(this, entity)
                && !(entity instanceof Item && DataService.isEmptied(this, (Item) entity))) {
            entity.loadAnimation(this);
            inactiveEntities.add(entity);
        } else
            System.out.println(entity.getName() + " not added to world");
    }

    private void setActive(Entity e, boolean activate) {
        if(activate) {
            e.rememberPosition();
            inactiveEntities.removeValue(e, true);
            if(!activeEntities.contains(e, true))
                switch (e.drawLayer) {
                    case BACKGROUND:
                        activeEntities.insert(0, e);
                        break;
                    case FOREGROUND:
                        activeEntities.add(e);
                        break;
                    default:
                        activeEntities.insert(0, e);
                        break;
                }
        } else if(!e.persistent) {
            activeEntities.removeValue(e, true);
            if(!inactiveEntities.contains(e, true))
                inactiveEntities.add(e);
        }
    }

    public void removeEntity(Entity entity) {
        activeEntities.removeValue(entity, true);
        inactiveEntities.removeValue(entity, true);
    }

    private void addSpawner(Spawner spawner) {
        spawners.add(spawner);
    }

    public Sector getSector(int x, int y) {
        if(y >= 0 && x >=0 && y < getHeight() && x < getWidth())
            return sectorMap[y][x];
        else
			return null;
    }

    public int getWidth() {
        //returns the sector map's width in sectors
        return sectorMap[0].length;
    }

    public int getHeight() {
        //returns the sector map's height in sectors
        return sectorMap.length;
    }

    public Entity[] getActiveEntities() {
        return activeEntities.toArray(Entity.class);
    }

    public Entity[] getInactiveEntities() {
        return inactiveEntities.toArray(Entity.class);
    }

    private Spawner[] getSpawners() {
        return spawners.toArray(Spawner.class);
    }

    public boolean isBlocked(float x, float y) {
        return Tile.isSolid(getChar(x, y));
    }

    public boolean isSlick(float x, float y) {
        for(Entity e : getActiveEntities())
            if(e instanceof Slick)
                if(e.getBox().contains(x, y))
                    return true;
        return false;
    }

    void setSector(String fileName, int x, int y, boolean flipX, boolean flipY) {
        sectorMap[y][x] = new Sector(fileName, x*Sector.pWIDTH, y*Sector.pHEIGHT, flipX, flipY);

    }

    void setSector(Sector sector) {
        sectorMap[sector.getYi()][sector.getXi()] = sector;

    }

    /** An upgrade that has no room of its own. It's inside a block, and only shows once that's broken. */
    private static Item createMystery(String itemName, final Sector sector, float x, float y) {
        return new Item(itemName, x - 1, y - 1) {
            @Override
            public void collideWith(Entity entity) {
                if (!Tile.isSolid(sector.getChar(getCenterX(), getCenterY())))
                    super.collideWith(entity);
            }

            @Override
            public void draw(Batch batch) {
                if (!Tile.isSolid(sector.getChar(getCenterX(), getCenterY())))
                    super.draw(batch);
            }
        };
    }

    public void createEntities() {
        Array<Upgrade> mysteries = new Array<Upgrade>(); //for the mystery rooms, in the order that they're come across
        if(upgrades != null)
            for(Upgrade upgrade : upgrades)
                if(upgrade.room == Room.MYSTERY) mysteries.add(upgrade);
        LinkedHashMap<Door, Switch> switches = new LinkedHashMap<Door, Switch>();
        ArrayList<float[]> switchPositions = new ArrayList<float[]>();
        ArrayList<Door> doorsWithoutSwitch = new ArrayList<Door>();
        for(Sector[] array : sectorMap)
            for(final Sector sector : array) {
                if(sector.isKind("dead")) continue; //solid rock has nothing in it
                random.setSeed(PlaceSeed.at(seed, sector.getXi(), sector.getYi())); //so no room changes what's in another
                for (int y = 0; y < Sector.HEIGHT; y++)
                    for (int x = 0; x < Sector.WIDTH; x++) {
                        float worldX = sector.getX() + x * Tile.WIDTH,
                                worldY = sector.getY() + y * Tile.HEIGHT;
                        char id = sector.getChar(x, y);
                        if (Character.isDigit(id)) continue;

                        if (id == Letter.SWITCH)
                            switchPositions.add(new float[]{worldX, worldY});
                        else if (id == Letter.BOSS) {
                            if(Boss.isDefeated(this))
                                Boss.addPrizes(this);
                            else if(index == 0)
                                addEntity(new Bergamot(this, worldX - 24, worldY - 32));
                            else if(index == 2)
                                addEntity(new Glibber(this, worldX - 8, worldY));
                        } else if (id == Letter.GOLD) {
                            boolean added = addedGold.contains((sector.getYi() * Sector.HEIGHT + y) * getWidth() * Sector.WIDTH
                                    + sector.getXi() * Sector.WIDTH + x);
                            if (added || random.nextFloat() < Item.PROB_GENERIC_ITEM) {
                                //gold blocks held one of these items. The number is still drawn, so the rest of the
                                //planet stays the same
                                if(!added) random.nextInt(Item.GENERIC_ITEMS.size());
                                Midasium gold = new Midasium(Economy.getBlockValue(this), worldX - 1, worldY - 1) {
                                    @Override
                                    public void draw(Batch batch) {
                                        if (!Tile.isSolid(sector.getChar(getCenterX(), getCenterY())))
                                            super.draw(batch);
                                    }
                                };
                                boolean emptied = DataService.isEmptied(this, gold);
                                if(!emptied) addEntity(gold);
                                if(emptied || DataService.isGoldBroken(this, sector.getXi() * Sector.WIDTH + x,
                                        sector.getYi() * Sector.HEIGHT + y))
                                    sector.setChar(' ', x, y);
                            }
                        } else if (Character.isUpperCase(id)) {
                            //upper case letters in maps represent items
                            if (id == Letter.START) {
                                CURRENT = this;
                                Player.CURRENT = new Player(worldX, worldY);
                                Player.CURRENT.loadAnimations();
                                if(DataService.hasPlayer())
                                    Player.load(Player.CURRENT);
                                addEntity(Player.CURRENT);
                            } else if (id == Letter.MYSTERY && upgrades != null) {
                                if(mysteries.size > 0) addEntity(createMystery(mysteries.removeIndex(0).getItemName(), sector, worldX, worldY));
                            } else if (id == Letter.MYSTERY) {
                                if(Item.OPTIONAL_ITEMS.isEmpty()) {   //the player already has every upgrade
                                    random.nextInt(1);  //still draw a number, so the rest of the planet stays the same
                                    continue;
                                }
                                int index = random.nextInt(Item.OPTIONAL_ITEMS.size());
                                String name = Item.OPTIONAL_ITEMS.get(index);
                                System.out.println("index " + index + ": " + name);
                                addEntity(createMystery("item_" + name, sector, worldX, worldY));
                            } else if (id == Letter.DOOR) {
                                String name = null;
                                if (x == Sector.WIDTH - 1) name = "door_horizontal";
                                else if (y == Sector.HEIGHT - 1) name = "door_vertical";
                                if (name != null) {
                                    final Door door = new Door(name, worldX, worldY);
                                    if (isLockable(sector.getXi(), sector.getYi(), x, y)) {
                                        switches.put(door, new Switch() {
                                            @Override
                                            public void trigger() {
                                                super.trigger();
                                                DataService.setLocked(CURRENT, door, false);
                                                door.setLocked(false);
                                            }
                                        });
                                    }
                                    addEntity(door);
                                    doorsWithoutSwitch.add(door);
                                }
                            } else if (id == Letter.WALL_JUMP)
                                addEntity(new Item("item_wall_jump", worldX, worldY));
                            else if (id == Letter.BALL)
                                addEntity(new Item("item_compression_orb", worldX, worldY));
                            else if (id == Letter.BOMBS)
                                addEntity(new Item("item_bomb", worldX, worldY));
                            else if (id == Letter.MIDASIUM) {
                                //the gravity suit was here, until the Collective started selling its generator
                                Midasium cache = new Midasium(Economy.getCacheValue(this), worldX, worldY);
                                if(!DataService.isEmptied(this, cache)) addEntity(cache);
                            } else if (id == Letter.MACH_BOOTS)
                                addEntity(new Item("item_mach_boots", worldX, worldY));
                            else if (id == Letter.DOUBLE_JUMP)
                                addEntity(new Item("item_double_jump", worldX, worldY));
                            else if (id == Letter.PHASE_SHOT)
                                addEntity(new Item("item_phase_shot", worldX, worldY));
                            else if (id == Letter.OXYGEN_TANK) {
                                addEntity(new Item("item_oxygen_tank", worldX, worldY));
                            } else if (id == Letter.MISSILES) {
                                addEntity(new Item("item_missiles", worldX, worldY));
                            } else if (id == Letter.ARMOR) {
                                addEntity(new Item("item_armor_up", worldX, worldY));
                            }
                        } else if (Character.isLowerCase(id)) {
                            //lower case letters in maps represent critters
                            if (random.nextFloat() >= 1 - sector.getChance(x, y)) {
                                Entity enemy = null;
                                if (id == Letter.CRAWLER)
                                    enemy = new Crawler(worldX, worldY);
                                else if (id == Letter.HOPPER)
                                    enemy = new Hopper(worldX, worldY);
                                else if (id == Letter.DROPPER)
                                    enemy = new Dropper(worldX, worldY);
                                else if (id == Letter.SNAIL)
                                    enemy = new Snail(worldX, worldY);
                                else if(id == Letter.WASP_NEST)
                                    enemy = new WaspNest(worldX, worldY);
                                else if(id == Letter.GNATS)
                                    enemy = new Gnats(worldX, worldY);
                                else if(id == Letter.TURRET)
                                    enemy = new Turret(World.RECTANGLE.set(worldX, worldY, Tile.WIDTH, Tile.HEIGHT), this);
                                if(enemy != null) {
                                    //without the creature, what it would have worn is an ordinary tile
                                    char disguise = sector.takeTileAround(x, y);
                                    if(disguise != ' ')
                                        enemy.setDisguise(tileRegions.get(disguise), !Tile.isRotational(disguise) ? 0
                                                : getTileRotation(sector.getXi() * Sector.WIDTH + x, sector.getYi() * Sector.HEIGHT + y));
                                    addSpawner(new Spawner(enemy));
                                    addEntity(enemy);
                                }
                            }
                        }
                    }
                if(sector == beforeLostBoss)
                    switches.put(null, null); //stands for the door that a boss room would have had here
            }
        for(Door door : switches.keySet())
            if(switchPositions.size() > 0) {
                Switch s = switches.get(door);
                int choice = findSwitchSpot(switchPositions, door);
                if(choice < 0) continue; //a door that nobody could unlock is left open
                float[] pos = switchPositions.remove(choice);
                if(door == null) continue; //its switch is used up all the same, so the other switches stay put
                setChar(Letter.SHUT, pos[0], pos[1]);
                s.setPosition(pos[0], pos[1]);
                door.setLocked(DataService.isLocked(this, door, true));
                if(!door.isLocked())
                    s.name = s.name.replace("_locked", "");
                addEntity(s);
                signs.addLock(door, s);
                doorsWithoutSwitch.remove(door);
            }
        //older saves can hold a boss door that was locked by a fight, with no switch to open it
        for(Door door : doorsWithoutSwitch)
            if(door.isLocked()) door.setLocked(false);
        signs.plan();
    }

    /** A door between an ordinary room and one with an item or a boss is locked, until its switch is shot. */
    boolean isLockable(int sectorX, int sectorY, int x, int y) {
        Sector sector = getSector(sectorX, sectorY), otherSector = getSector(sectorX + 1, sectorY);
        return x == Sector.WIDTH - 1 && y != Sector.HEIGHT - 1 && otherSector != null
                && (sector.isKind("item") ^ otherSector.isKind("item")
                ^ sector.isKind("boss") ^ otherSector.isKind("boss"));
    }

    /** A place for the switch of this door, out of those that the player can shoot. -1 if there is none. */
    private int findSwitchSpot(ArrayList<float[]> positions, Door door) {
        //each place draws a number for this door, and the lowest wins, so a new room seldom moves the other switches
        long start = door == null ? seed : PlaceSeed.at(seed, (int) door.getX(), (int) door.getY()), lowest = 0;
        int best = -1;
        for(int i = 0; i < positions.size(); i++) {
            int x = (int) (positions.get(i)[0] / Tile.WIDTH), y = (int) (positions.get(i)[1] / Tile.HEIGHT);
            if(switchSpots != null && !switchSpots.contains(y * getWidth() * Sector.WIDTH + x)) continue;
            long drawn = PlaceSeed.at(start, x, y);
            if(best >= 0 && drawn >= lowest) continue;
            best = i;
            lowest = drawn;
        }
        return best;
    }

    public void setName(String name) {
        this.name = name;
    }

    /** The code made from the planet's seed. Things on it are saved under this, so it has to stay as it is. */
    public String getName() { return this.name; }

    public void setDesignation(String designation) {
        this.designation = designation;
    }

    /** What the player calls the planet. PlanetNames makes it, for the whole star system at once. */
    public String getDesignation() { return designation == null ? name : designation; }

    public float getGravity() { return World.GRAVITY * gravity; }

    public Atmosphere getAtmosphere() { return Atmosphere.of(index); }

    /** Every planet type has its own gravity. The reasons are in docs/WORLDS.md. */
    public static float getGravity(int index) {
        switch(index) {
            case 1: //rocky
            case 4: //living
            case 6: //aquatic
                return LIGHT_GRAVITY;
            case 2: //ringed
            case 3: //gaseous
                return HEAVY_GRAVITY;
            default: //terran, station and barren
                return STANDARD_GRAVITY;
        }
    }

    /** Chooses a planet's type from a number below NUM_INDICES. A type that's in the game is kept.
     *  @param others the types of the planets before it in the star system
     *  @param left how many planets still need a type, with this one */
    public static int pickType(int number, IntArray others, int left) {
        int firstMissing = -1, missing = 0;
        boolean known = false;
        for(int type : TYPES) {
            if(type == number) known = true;
            if(others.contains(type)) continue;
            if(missing++ == 0) firstMissing = type;
        }
        int type = known ? number : TYPES[number % TYPES.length];
        //the last planets make up for what the system doesn't have yet
        return missing >= left && others.contains(type) ? firstMissing : type;
    }

    /** What the player is told about the gravity, instead of a number. */
    public String getGravityLabel() {
        if(gravity > STANDARD_GRAVITY) return Text.get("gravity.heavy");
        return Text.get(gravity < STANDARD_GRAVITY ? "gravity.light" : "gravity.standard");
    }

    /** What the player calls a type of planet. */
    public static String getTypeName(int index) {
        return Text.get("planet_type." + getType(index).replace("planet_", ""));
    }

    public void disruptTile(float x, float y) {
        if(Tile.isDisruptable(getChar(x, y))) {
            DisruptTimer timer = DISRUPT_TIMER_POOL.obtain();
            timer.box.setPosition((int) Math.floor(x / Tile.WIDTH) * Tile.WIDTH,
                    (int) Math.floor(y / Tile.HEIGHT) * Tile.HEIGHT);
            timer.t = getChar(x, y);
            timer.reset();
        }
    }

    public void breakTile(float x, float y) {
        if(Tile.isBreakable(getChar(x, y))) {
            GameCamera.CURRENT.addTrauma(0.15f);
            int column = (int) Math.floor(x / Tile.WIDTH), row = (int) Math.floor(y / Tile.HEIGHT);
            if(getChar(x, y) == '@') DataService.setGoldBroken(this, column, row); //for good. All others come back
            else {
                RestoreTimer timer = BREAK_TIMER_POOL.obtain();
                timer.box.setPosition(column * Tile.WIDTH, row * Tile.HEIGHT);
                timer.t = getChar(x, y);
                timer.reset();
            }
            Vector2 center = World.VECTOR2.set((column + 0.5f) * Tile.WIDTH, (row + 0.5f) * Tile.HEIGHT);
            GdxGame.getAudioService().playSound("disruption", 0.7f, World.RANDOM.nextFloat() * 0.4f + 0.8f, (center.x - Player.CURRENT.getCenterX()) / Tile.WIDTH);
            ParticleEffectPool.PooledEffect effect = GdxGame.getParticleService().obtain("break", false);
            ParticleService.colorEffect(effect, World.CURRENT.palette[2]);
            effect.setPosition(center.x, center.y);
            GdxGame.getParticleService().add(effect);
            setChar(' ', x, y);
        }
    }

    public void dispose() {
        GoldFlecks.clear();
        entityAtlas.dispose();
        sectorAtlas.dispose();
        tileAtlas.dispose();
        air.dispose();
        signs.dispose();
    }

    public static String getType(int index) {
        if(index == 0)
            return "planet_terran";
        else if(index == 1)
            return "planet_rocky";
        else if(index == 2)
            return "planet_ringed";
        else if(index == 3)
            return "planet_gaseous";
        else if(index == 4)
            return "planet_living";
        else if(index == 5)
            return "planet_station";
        else if(index == 6)
            return "planet_aquatic";
        else
            return "planet_barren";
    }

    public void generateTileRegions() {
        tileAtlas = new TextureAtlas("atlas/Environment.atlas");
        PaletteService.recolorAtlasByRegion(PaletteService.getPalette("environment"),
                palette, tileAtlas,"tileSheet");

        for(char c = 0; c < Legend.SIZE; c++) {
            if(!Tile.isVisible(c)) continue;
            String name = Legend.get(c).tile;
            TextureRegion own = tileAtlas.findRegion(name, index); //only the switch looks the same everywhere
            tileRegions.put(c, own != null ? own : tileAtlas.findRegion(name));
        }
    }

    public static Rectangle getTileBox(float x, float y) {
        return new Rectangle(getTileX(x), getTileY(y), Tile.WIDTH, Tile.HEIGHT);
    }

    public boolean isBlocked(Vector2 v) {
        return isBlocked(v.x, v.y);
    }

    private static class RestoreTimer extends Timer implements Pool.Poolable {
        final transient Rectangle box = new Rectangle(0, 0, Tile.WIDTH, Tile.HEIGHT);
        transient char t;
        private RestoreTimer() {
            super(4.5f);
        }

        @Override
        public boolean onCompletion() {
            if (!box.overlaps(Player.CURRENT.getBox())) {
                Vector2 center = box.getCenter(World.VECTOR2);
                World.CURRENT.setChar(t, center.x, center.y);
                BREAK_TIMER_POOL.free(this);
                return true;
            } else {
                this.reset();
                return false;
            }
        }
    }

    private static class DisruptTimer extends Timer implements Pool.Poolable {
        final transient Rectangle box = new Rectangle(0, 0, Tile.WIDTH, Tile.HEIGHT);
        transient char t;
        private DisruptTimer() {
            super(0.1f);
        }

        @Override
        public boolean onCompletion() {
            GdxGame.getAudioService().playSound("disruption", 0.4f);
            ParticleEffectPool.PooledEffect effect = GdxGame.getParticleService().obtain("disrupt", false);
            ParticleService.colorEffect(effect, World.CURRENT.palette[2]);
            Vector2 center = box.getCenter(World.VECTOR2);
            effect.setPosition(center.x, center.y);
            GdxGame.getParticleService().add(effect);
            World.CURRENT.setChar(' ', center.x, center.y);
            RestoreTimer timer = BREAK_TIMER_POOL.obtain();
            timer.t = t;
            timer.box.setPosition(box.getPosition(World.VECTOR2));
            timer.reset();
            DISRUPT_TIMER_POOL.free(this);
            return true;
        }
    }

    private class EntityUpdateThread extends Thread {
        float delta;

        @Override
        public synchronized void run() {
            Entity[] inactiveArray = getInactiveEntities();
            Entity[] activeArray = getActiveEntities();

            final Array<Entity> activate = new Array<Entity>();
            final Array<Entity> deactivate = new Array<Entity>();
            final Array<Entity> dead = new Array<Entity>();

            final Rectangle cameraBox = GameCamera.CURRENT.getBox();

            for(Entity inactive : inactiveArray)
                if(cameraBox.overlaps(inactive.getBox())
                        || cameraBox.overlaps(getSector(inactive.getCenterX(), inactive.getCenterY()).getBox()))
                    activate.add(inactive);

            //the world primarily checks collisions for all of the activeArray and tiles it contains
            Entity entity, other;
            int size = activeArray.length;
            for(int i = 0; i < size; i++) {
                entity = activeArray[i];

                entity.update(delta);

                for(int j = i + 1; j < size; j++) {
                    //check to see if the entity collides with any other entity
                    other = activeArray[j];
                    if(entity.getBox().overlaps(other.getBox())) {
                        //if their bounding boxes overlap, then the collision is passed on to the activeArray for handling
                        entity.collideWith(other);
                        other.collideWith(entity);
                    }
                }

                if(!(cameraBox.overlaps(entity.getBox())
                        || cameraBox.overlaps(getSector(entity.getCenterX(), entity.getCenterY()).getBox()))
                        //a dead wasp is back with the pool, so it mustn't stay among the inactive
                        && !(entity instanceof Wasp && entity.isDead()))
                    deactivate.add(entity);

                if(entity.isDead())
                    dead.add(entity);
            }

            for(Spawner spawner : getSpawners())
                if(spawner.entity.isDead() && !cameraBox.overlaps(getSector(spawner.getCenter()).getBox()))
                    spawner.spawn();

            // post a Runnable to the rendering thread that processes the result
            changes = new Runnable() {
                @Override
                public void run() {
                    if(changes != this) return; //the next step came first
                    changes = null;
                    for(Object e : dead.toArray(Entity.class))
                        removeEntity((Entity) e);
                    for(Object e : activate.toArray(Entity.class))
                        setActive((Entity) e, true);
                    for(Object e : deactivate.toArray(Entity.class))
                        setActive((Entity) e, false);
                }
            };
            Gdx.app.postRunnable(changes);
        }
    }
}
