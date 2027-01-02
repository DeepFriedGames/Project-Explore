package com.shdwfghtr.entity;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.shdwfghtr.asset.TimeService;
import com.shdwfghtr.explore.DropTable;
import com.shdwfghtr.explore.GdxGame;
import com.shdwfghtr.explore.Sector;
import com.shdwfghtr.explore.Tile;
import com.shdwfghtr.explore.World;
import com.shdwfghtr.screens.GameScreen;

public class Enemy extends Entity {
    private static final float MAX_FALL = 9; //as fast as a falling Dropper
    boolean falling; //a crawler that has lost its hold
    Damage damage; //to a player who touches it. Null for none
    String dropsAs; //its row in drops.txt, if that isn't the one for its picture

	Enemy(String name) {
		super(name);
	}
	
	Enemy(String name, float x, float y) {
		super(name, x, y);
	}
	
	void initiateMovement() {
        Rectangle check = World.getTileBox(getCenterX(), getCenterY());
        Vector2 center = check.getCenter(World.VECTOR2);
        if (World.CURRENT.isBlocked(center.x, check.getY() - speed)) {
            setPosition(center.x - getWidth() / 2, check.getY());
            d.set(left ? -speed : speed, 0);
        } else if (World.CURRENT.isBlocked(check.getX() - speed,center.y)) {
            setPosition(check.getX(), center.y - getWidth() / 2);
            d.set(0, left ? speed : -speed);
        } else if (World.CURRENT.isBlocked(check.getX() + check.width + speed,center.y)) {
            setPosition(check.getX() + check.width - getHeight(), center.y - getWidth() / 2);
            d.set(0, left ? -speed : speed);
        } else if(World.CURRENT.isBlocked(center.x, check.getY() + check.height + speed)) {
            setPosition(center.x - getWidth() / 2, check.getY() + check.height - getHeight());
            d.set(left ? speed : -speed, 0);
        }
    }

    @Override
    public void respawn() {
        super.respawn();
        falling = false;
    }

    @Override
    public void draw(Batch batch) {
        setRegion(getAnimation().getKeyFrame(TimeService.getTime()));
        setFlip(left, false);
        //this top if statement creates a flashing effect if the entity is hurt
        if(!hurt || World.RANDOM.nextBoolean()) {
            if (!falling && (d.angle() == 270 || d.angle() == 90))
                batch.draw(this, getX(), getY(), getWidth() / 2, getHeight() / 2, getWidth(), getHeight(), 1, 1, 0, d.angle() == (left ? 90 : 270));
            else //one that isn't moving is only mirrored
                batch.draw(this, getX(), getY(), getWidth() / 2, getHeight() / 2, getWidth(), getHeight(), 1, 1,
                        d.isZero() || falling ? 0 : d.angle() + (left ? 180 : 0));
        }
    }

    /** A step for a creature that crawls on surfaces. Without one, because a door opened or a tile broke, it falls
     *  until it lands on a floor, and crawls on from there. Bosses don't use it. */
    static void crawl(Enemy e) {
        if(!e.falling && (e.d.isZero() || isHeld(e))) {
            float x = e.getX(), y = e.getY(), width = e.getWidth(), height = e.getHeight(),
                    dx = e.d.x, dy = e.d.y;
            geemerCollisionAI(e);
            if(!e.d.isZero() && isHeld(e)) {
                if(isOnPlanet(e)) {
                    turnAtDoors(e);
                    boolean across = e.d.x != 0; //along a floor or a ceiling
                    if(across) e.setSurfaceAngle(e.d.x > 0 == e.left ? 180 : 0);
                    else e.setSurfaceAngle(e.d.y > 0 == e.left ? 270 : 90);
                } else { //the planet ends here, so it goes back the way it came
                    e.setBounds(x, y, width, height);
                    e.d.set(-dx, -dy);
                    e.left = !e.left;
                }
                return;
            }
            //turning that corner would have taken it out into the open
            e.setBounds(x, y, width, height);
            e.d.set(dx, dy);
        }
        fall(e);
    }

    private static boolean isOnPlanet(Enemy e) {
        return e.getCenterX() >= 0 && e.getCenterX() < World.CURRENT.getWidth() * Sector.pWIDTH
                && e.getCenterY() >= 0 && e.getCenterY() < World.CURRENT.getHeight() * Sector.pHEIGHT;
    }

    /** Whether there's something solid touching it, or nearly. A corner that it's going round counts. */
    private static boolean isHeld(Enemy e) {
        float margin = e.speed + 2;
        //points no further apart than half a tile, so none gets between them
        for(int i = 0; i <= 4; i++)
            for(int j = 0; j <= 4; j++)
                if(World.CURRENT.isBlocked(e.getX() - margin + i * (e.getWidth() + 2 * margin) / 4,
                        e.getY() - margin + j * (e.getHeight() + 2 * margin) / 4)) return true;
        return false;
    }

    private static void fall(Enemy e) {
        World world = World.CURRENT;
        if(!e.falling) {
            e.falling = true;
            e.setSurfaceAngle(0);
            //upright again, about the same middle
            float width = e.getRegionWidth(), height = e.getRegionHeight();
            e.setBounds(e.getCenterX() - width / 2, e.getCenterY() - height / 2, width, height);
            e.setOriginCenter();
            //without overlapping a wall beside it
            if(world.isBlocked(e.getX(), e.getCenterY()) && !world.isBlocked(e.getCenterX(), e.getCenterY()))
                e.setX(World.getTileX(e.getX()) + Tile.WIDTH);
            else if(world.isBlocked(e.getRight() - 0.5f, e.getCenterY()) && !world.isBlocked(e.getCenterX(), e.getCenterY()))
                e.setX(World.getTileX(e.getRight()) - width);
            e.d.setZero();
        }
        e.d.set(0, Math.max(e.d.y - world.getGravity(), -MAX_FALL));

        //only a floor that it comes down onto stops it, not one that it's already inside
        float next = e.getY() + e.d.y;
        float[] points = {e.getCenterX(), e.getX() + 0.5f, e.getRight() - 0.5f};
        for(float x : points)
            if(next < 0 || (world.isBlocked(x, next) && !world.isBlocked(x, e.getY() + 1))) {
                e.falling = false;
                e.setY(next < 0 ? 0 : World.getTileY(next) + Tile.HEIGHT);
                //with only an end of it on a ledge, it shuffles over until its middle is on it too
                if(next >= 0 && x != e.getCenterX())
                    e.setX(x < e.getCenterX() ? World.getTileX(x) + Tile.WIDTH - 0.5f - e.getWidth() / 2
                            : World.getTileX(x) + 0.5f - e.getWidth() / 2);
                e.d.set(e.left ? -e.speed : e.speed, 0);
                return;
            }
    }

    /** A shut door is solid, but it isn't a safe place to crawl: it opens. Turns a crawler round before it gets onto
     *  or against one, open or shut. */
    private static void turnAtDoors(Enemy e) {
        float dx = Math.signum(e.d.x), dy = Math.signum(e.d.y);
        float halfLength = (dx != 0 ? e.getWidth() : e.getHeight()) / 2 + e.speed,
                halfDepth = (dx != 0 ? e.getHeight() : e.getWidth()) / 2 + e.speed;
        float toSurfaceX = e.left ? -dy : dy, toSurfaceY = e.left ? dx : -dx;
        //halfway round a corner it can't turn back, so that waits until there's surface under its middle again
        if(!World.CURRENT.isBlocked(e.getCenterX() + toSurfaceX * halfDepth, e.getCenterY() + toSurfaceY * halfDepth))
            return;
        float alongX = dx * halfLength, alongY = dy * halfLength;
        float downX = toSurfaceX * halfDepth, downY = toSurfaceY * halfDepth;
        //one that has a door both ways carries on, or it would dither there until the door opened
        if(meetsDoor(e, alongX, alongY, downX, downY) && !meetsDoor(e, -alongX, -alongY, downX, downY)) {
            //going back the other way, the surface is on its other hand
            e.left = !e.left;
            e.d.scl(-1);
        }
    }

    /** Whether there's a door that far along from it, either level with it or under that. */
    private static boolean meetsDoor(Enemy e, float alongX, float alongY, float downX, float downY) {
        float x = e.getCenterX() + alongX, y = e.getCenterY() + alongY;
        return isDoor(x, y) || isDoor(x + downX, y + downY);
    }

    private static boolean isDoor(float x, float y) {
        for(Entity entity : World.CURRENT.getActiveEntities())
            if(entity instanceof Door && entity.getBox().contains(x, y)) return true;
        return false;
    }

    static void geemerCollisionAI(Enemy e) {
        if(e.d.isZero())
            e.initiateMovement();
        //where it is before turning a corner, which moves it
        float x = e.getX(), right = e.getRight(), top = e.getTop(),
                centerX = e.getCenterX(), centerY = e.getCenterY();
        if (e.d.angle() == 0) {
            if (!World.CURRENT.isBlocked(centerX, e.left ? top + e.speed : e.getY() - e.speed)) {
                e.setPosition(centerX, (e.left ? top : e.getY()) - e.getWidth() / 2);
                e.d.rotate90(e.left ? 1 : -1);
            }
            if (World.CURRENT.isBlocked(right + e.speed, centerY)) {
                e.setPosition(right - e.getHeight(), e.left ? top - e.getWidth() : e.getY());
                e.d.rotate90(e.left ? -1 : 1);
            }
        } else if (e.d.angle() == 180) {
            if (!World.CURRENT.isBlocked(centerX, e.left ? e.getY() - e.speed : top + e.speed)) {
                e.setPosition(centerX - e.getHeight(), (e.left ? e.getY() : top) - e.getWidth() / 2);
                e.d.rotate90(e.left ? 1 : -1);
            }
            if (World.CURRENT.isBlocked(x - e.speed, centerY)) {
                if(e.left) e.setY(top - e.getWidth());
                e.d.rotate90(e.left ? -1 : 1);
            }
        } else if (e.d.angle() == 90) {
            if (!World.CURRENT.isBlocked(e.left ? e.getX() - e.speed : right + e.speed, centerY)) {
                e.setPosition((e.left ? e.getX() : right) - e.getHeight() / 2, centerY);
                e.d.rotate90(e.left ? 1 : -1);
            }
            if (World.CURRENT.isBlocked(centerX, top + e.speed)) {
                e.setPosition(e.left ? e.getX() : right - e.getHeight(), top - e.getWidth());
                e.d.rotate90(e.left ? -1 : 1);
            }
        } else if (e.d.angle() == 270) {
            if (!World.CURRENT.isBlocked(e.left ? right + e.speed : e.getX() - e.speed, centerY)) {
                e.setPosition((e.left ? right : e.getX()) - e.getHeight() / 2, centerY - e.getWidth());
                e.d.rotate90(e.left ? 1 : -1);
            }
            if (World.CURRENT.isBlocked(centerX, e.getY() - e.speed)) {
                e.setPosition(e.left ? right - e.getHeight() : e.getX(), e.getY());
                e.d.rotate90(e.left ? -1 : 1);
            }
        }
        if(e.d.y != 0) e.setSize(e.getRegionHeight(), e.getRegionWidth());
        else e.setSize(e.getRegionWidth(), e.getRegionHeight());
        e.setOriginCenter();
    }

	@Override
    void destroy() {
        GdxGame.getAudioService().playSound("explosion", 1, World.RANDOM.nextFloat() *0.4f + 0.8f, 0);
		if(!isDead()) Blast.add(this);
		if(!isDead()) {
			dropItem();
		}
		super.destroy();
	}

	/** Everything a beaten creature drops, which its row in drops.txt says. Bosses are different. */
	private void dropItem() {
		if(this instanceof Boss) {
			dropBossRefill();
			return;
		}
		DropTable.Row row = DropTable.get().getRow(dropsAs != null ? dropsAs : getName(), World.getType(World.CURRENT.index));
		if(row == null) return;
		LooseMidasium.dropFrom(this, row.fewest + World.RANDOM.nextInt(row.most - row.fewest + 1), row.value);
		String refill = row.getRefill(World.RANDOM.nextFloat() * 100, Player.CURRENT.maxMissiles, Player.CURRENT.maxArmor);
		if(refill != null) dropRefill(refill);
	}

	/** A boss throws out its own midasium, and maybe this refills what the player is short of. */
	private void dropBossRefill() {
		float rand = World.RANDOM.nextFloat();
		double probArmor = Math.exp(((double) -3 * Player.CURRENT.armor / Player.CURRENT.maxArmor));
		double probBigHealth = Math.exp(((double) -3 * Player.CURRENT.health / Player.CURRENT.maxHealth));
        double probSmallHealth = Math.exp(((double) -3 * (Player.CURRENT.health - 20) / Player.CURRENT.maxHealth));
		double probAmmo = Math.exp(((double) -3 * Player.CURRENT.missiles / Player.CURRENT.maxMissiles));
        String name;
		if(rand < probBigHealth)
			name = "O2_large";
		else if(rand < probSmallHealth)
			name = "O2_small";
		else if(rand < probAmmo)
			name = "ammo";
		else if(rand < probArmor)
			name = "armor";
        else return;

        dropRefill("item_" + name);
	}

	private void dropRefill(String name) {
        PooledItem item = PooledItem.POOL.obtain();
        item.set(name, getCenterX(), getCenterY());
        item.setDelete(false);
		((GameScreen) ((GdxGame) Gdx.app.getApplicationListener()).getScreen()).world.addEntity(item);
	}
	
	@Override
	public void collideWith(Entity entity) {
		if(entity instanceof Bullet || entity instanceof Bomb.Explosion)
			takeDamage(entity.power);
	}
}
