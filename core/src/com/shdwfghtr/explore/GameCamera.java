package com.shdwfghtr.explore;

import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.math.Intersector;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector3;
import com.shdwfghtr.entity.Entity;
import com.shdwfghtr.entity.Player;

public class GameCamera extends OrthographicCamera {
	private static final Rectangle RECTANGLE = new Rectangle();
	private static final Vector3 POSITION = new Vector3();  //target camera position
	private static final Vector3 SHAKE = new Vector3();  //amount of camera shake to be applied
	private static final Perlin PERLIN = new Perlin();	//Noise used for shaking the camera
	private static final float H_WEIGHT = 0.5f, UP_WEIGHT = 0.1f, DN_WEIGHT = 0.2f;	//% distance to target each frame by direction

	private final Rectangle area = new Rectangle();  //the connected rooms around the player, as far as they matter for the view
	private final Vector3 last = new Vector3(), next = new Vector3();  //where it's drawn before and after the last step
	private final Vector3 actual = new Vector3();
	private float padding = Tile.WIDTH, trauma = 0, maxOffsetX = 4, maxOffsetY = 3;

	GameCamera() {
		super(Sector.pWIDTH, Sector.pHEIGHT);
	}

	/** Always shows exactly the height of one sector. The width follows the shape of the screen. */
	public void resize(int width, int height) {
		if(width <= 0 || height <= 0) return;  //minimized
		viewportHeight = Sector.pHEIGHT;
		viewportWidth = viewportHeight * width / height;
		super.update();  //the picture has to fit the new shape even while the game is paused
	}

	/** Called before each step of the game. */
	public void rememberPosition() {
		last.set(next);
		next.set(position);
	}

	/** Moves the camera to where it belongs in a picture between two steps, where blend is the part of the last one
	 *  that has passed. After drawing, it has to go back with endDraw(). */
	public void beginDraw(float blend) {
		actual.set(position);
		position.set(next);
		if(blend < 1 && last.dst(next) < World.MAX_BLEND) position.set(last).lerp(next, blend);
		super.update();
	}

	public void endDraw() {
		position.set(actual);
	}

	@Override
	public void update() {
		super.update();
		if(Player.CURRENT != null) {

			//determine the target camera position as a weighted average of points of interest
			float maxDx = (viewportWidth - 2 * padding) * zoom,
					maxDy = (viewportHeight - 2 * padding) * zoom;
					
			float sumX = 0, sumY = 0, sumXWeight = 0, sumYWeight = 0;
			
			Entity[] interests = World.CURRENT.getInterests();
			for(Entity entity : interests) {
				float x = entity.getCenterX(),
						y = entity.getCenterY();

				float dx = Math.abs(x - Player.CURRENT.getCenterX()),
						dy = Math.abs(y - Player.CURRENT.getCenterY());
					
				if(dx < maxDx) {
					//assign each a weight of proximity * importance
					float wX = (1 - dx / maxDx) * entity.getImportance();
							
					sumX += x * wX;
					sumXWeight += wX;
				}
				if(dy < maxDy) {
					float wY = (1 - dy / maxDy) * entity.getImportance();

					sumY += y * wY;
					sumYWeight += wY;
				}
			}
			//calculate weighted average of entity position * weight
			POSITION.x = sumX / sumXWeight;
			POSITION.y = sumY / sumYWeight;
			
			//constrain target position to edges of sectors
			Sector sector = World.CURRENT.getSector(Player.CURRENT.getCenterX(), Player.CURRENT.getCenterY());
			if(!sector.UP && POSITION.y + viewportHeight * zoom / 2 > sector.getTop())
				POSITION.y = sector.getTop() - viewportHeight * zoom / 2;
			if(!sector.DOWN && POSITION.y - viewportHeight * zoom / 2 < sector.getY())
				POSITION.y = sector.getY() + viewportHeight * zoom / 2;
			//the view can be wider than a sector, so sideways it's the whole row of connected sectors that counts
			findArea(sector);
			if(area.width <= viewportWidth * zoom)
				POSITION.x = area.x + area.width / 2;
			else
				POSITION.x = MathUtils.clamp(POSITION.x, area.x + viewportWidth * zoom / 2,
						area.x + area.width - viewportWidth * zoom / 2);

			//smoothly move camera to target position using asymptotic averaging
			float dx = POSITION.x - position.x, dy = POSITION.y - position.y;
			position.x += dx * H_WEIGHT;
			position.y += dy * (dy > 0 ? UP_WEIGHT : DN_WEIGHT);

			//camera shake
			float time = Asset.TIME;
			float shake = trauma * trauma;  //trauma cubed "feels" best
			SHAKE.x = maxOffsetX * shake * PERLIN.getFloat(time + 1, -1, 1);
			SHAKE.y = maxOffsetY * shake * PERLIN.getFloat(time + 2, -1, 1);

			if(Asset.CONTROLS.getBoolean("shake", true)) position.add(SHAKE);
			addTrauma(-0.02f);  //trauma decreases linearly over time
		}
	}

	/** Finds how far the player's sector is open to the left and right, and whether it's open above and below. */
	private void findArea(Sector sector) {
		int reach = MathUtils.ceil(viewportWidth * zoom / Sector.pWIDTH);
		Sector left = sector, right = sector;
		for(int i = 0; i < reach && left.LEFT; i++) {
			Sector next = World.CURRENT.getSector(left.getXi() - 1, left.getYi());
			if(next == null) break;
			left = next;
		}
		for(int i = 0; i < reach && right.RIGHT; i++) {
			Sector next = World.CURRENT.getSector(right.getXi() + 1, right.getYi());
			if(next == null) break;
			right = next;
		}
		float bottom = sector.DOWN ? sector.getY() - Sector.pHEIGHT : sector.getY(),
				top = sector.UP ? sector.getTop() + Sector.pHEIGHT : sector.getTop();
		area.set(left.getX(), bottom, right.getRight() - left.getX(), top - bottom);
	}

	public void addTrauma(float amount) {
		this.trauma += amount;
		this.trauma = MathUtils.clamp(trauma, 0, 1);  //maintain trauma in [0,1]
	}

	/** The part of the view that belongs to the rooms the player is in. A wide screen can also show rooms
	 * behind a wall or door, and nothing there should wake up yet. */
	public Rectangle getBox() {
		RECTANGLE.set(getX(), getY(), viewportWidth * zoom, viewportHeight * zoom);
		if(area.width > 0) Intersector.intersectRectangles(RECTANGLE, area, RECTANGLE);
		return RECTANGLE;
	}

	public float getX() {
		return position.x - viewportWidth * zoom / 2;
	}

	public float getY() {
		return position.y - viewportHeight * zoom / 2;
	}

	public float getRight() {
		return position.x + viewportWidth * zoom / 2;
	}

	public float getTop() {
		return position.y + viewportHeight * zoom / 2;
	}
}
