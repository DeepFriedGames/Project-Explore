package com.shdwfghtr.entity;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Array;
import com.shdwfghtr.asset.DataService;
import com.shdwfghtr.asset.TimeService;
import com.shdwfghtr.asset.TimeService.Timer;
import com.shdwfghtr.explore.GameCamera;
import com.shdwfghtr.explore.GdxGame;
import com.shdwfghtr.explore.Sector;
import com.shdwfghtr.explore.Tile;
import com.shdwfghtr.explore.World;

public class Door extends Entity {
	private boolean open = false;
	private boolean sealed = false;  //shut by a boss fight, which is never saved
	private float animationTime;
	private int entered;  //the side the player came in from, while they're in it: -1 or 1
	final Timer openTimer = new Timer(5) {
        @Override
        public boolean onCompletion() {
            if (getBox().overlaps(Player.CURRENT.getBox())) {
                //the edge between the two rooms is in the middle, and belongs to the room to the right or above
                if(name.contains("horizontal")) {
                    if (Player.CURRENT.getCenterX() >= getCenterX()) Player.CURRENT.setX(getRight());
                    else Player.CURRENT.setX(getX() - Player.CURRENT.getWidth() - 1);
                } else {
                    if (Player.CURRENT.getCenterY() >= getCenterY()) Player.CURRENT.setY(getTop());
                    else Player.CURRENT.setY(getY() - Player.CURRENT.getHeight() - 1);
                    
                }
            }
            setOpen(false);
            return true;
        }
    };
	private Animation<TextureRegion> unlockedAnimation;
    private Animation<TextureRegion> lockedAnimation;

    public Door(String name, float x, float y) {
		super(name, x, y, GdxGame.getTextureAtlasService().findEntityRegion(name).getRegionWidth(), GdxGame.getTextureAtlasService().findEntityRegion(name).getRegionHeight());
        drawLayer = DrawLayer.FOREGROUND;
	}

	@Override
    public void loadAnimation(World world) {
        String unlockedName = this.name.replace("_locked", "");
        String lockedName = unlockedName.concat("_locked");

        this.unlockedAnimation = new Animation<TextureRegion>(0.1f,
                world.entityAtlas.findRegions(unlockedName), Animation.PlayMode.NORMAL);
        this.lockedAnimation = new Animation<TextureRegion>(0.1f,
                world.entityAtlas.findRegions(lockedName), Animation.PlayMode.NORMAL);

        //the current world may not be this one yet, while it is still loading
        setAnimation(DataService.isLocked(world, this, false) ? lockedAnimation : unlockedAnimation);
    }

    @Override
	public void update(float delta) {
		if(open) animationTime += delta;
		else animationTime -= delta;
		if(animationTime < 0) animationTime = 0;
		if(open) closeBehind();

        for(float x = getX(); x < getRight(); x += Tile.WIDTH)
            for(float y = getY(); y < getTop(); y += Tile.HEIGHT)
                if(open) World.CURRENT.setChar(' ', x, y);
                else World.CURRENT.setChar('=', x, y);
	}
	
	/** Whether this is the open door between these two rooms, with the player in it. */
	public boolean isDoorway(Sector from, Sector to) {
		boolean sideways = from.getXi() != to.getXi();
		return open && sideways == isSideways() && getBox().overlaps(from.getBox()) && getBox().overlaps(to.getBox())
				&& getBox().overlaps(Player.CURRENT.getBox());
	}

	/** Whether it's gone through to the left or right, and not up or down. */
	public boolean isSideways() {
		return name.contains("horizontal");
	}

	/** Draws the door this far open, from 0 to 1, while the game is frozen. It stays open for everything else. */
	public void showOpening(float part) {
		animationTime = part * getAnimation().getFrameDuration() * 3;
	}

	public void playSound(boolean opening) {
		GdxGame.getAudioService().playSound(opening ? "door_open" : "door_close", 1, 1, (getCenterX() - Player.CURRENT.getCenterX()) / 16f);
	}

	/** Shuts as soon as the player has walked through. One who turns back leaves it open for the rest of its time. */
	private void closeBehind() {
		boolean across = name.contains("horizontal");
		int side = (across ? Player.CURRENT.getCenterX() < getCenterX() : Player.CURRENT.getCenterY() < getCenterY()) ? -1 : 1;
		if(getBox().overlaps(Player.CURRENT.getBox())) {
			if(entered == 0) entered = side;
		} else {
			if(entered == -side) {
				TimeService.removeTimer(openTimer);
				setOpen(false);
			}
			entered = 0;
		}
	}

	@Override
	public void draw(Batch batch) {
            batch.draw(getAnimation().getKeyFrame(animationTime), getX(), getY());
    }
	
	@Override
	public void collideWith(Entity e) {
        //the rest of a wide shot stops at the door that one of them opened, as a single shot would
        boolean sameShot = e instanceof Bullet && ((Bullet) e).shotHasHit(this);
        if ((e instanceof Bullet || e instanceof Bomb.Explosion) && (!open || sameShot)) {
            e.destroy();
            if(!open) {
                if(e instanceof Bullet) ((Bullet) e).isFirstToHit(this);
                setOpen(true);
                openTimer.reset();
            }
        }
        else if(!(e instanceof Player || e instanceof Midasium)) { //gold reaches further than it looks, and may be inside a block next to this
            if(!GameCamera.CURRENT.getBox().contains(e.getBox())) e.setDelete(true);
        }
    }
    
    public boolean isLocked() {	return sealed || DataService.isLocked(World.CURRENT, this, false);	}

	private void setOpen(boolean b) {
		entered = 0; //or a player who was still inside when it shut would shut it again with the next shot
		if(!isLocked()) {
            if(GameCamera.CURRENT.getBox().overlaps(getBox())) {
                playSound(b);
            }
			if(b) animationTime = 0;
			else animationTime = getAnimation().getFrameDuration() * 3;
			open = b;
		}
	}

	/** Shuts and locks the door until the boss is beaten. Quitting halfway through the fight leaves it as it was. */
	void seal() {
		if(open) openTimer.onCompletion();
		sealed = true;
		showLocked(true);
	}

	public void setLocked(boolean locked) {
		if(!locked) sealed = false;
		showLocked(locked);
        DataService.setLocked(World.CURRENT, this, locked);
	}

	private void showLocked(boolean locked) {
		if(name.contains("_locked") && !locked) this.name = name.replace("_locked", "");
        else if(!name.contains("_locked") && locked) this.name = name.concat("_locked");
        setAnimation(locked ? lockedAnimation : unlockedAnimation);
	}
}
