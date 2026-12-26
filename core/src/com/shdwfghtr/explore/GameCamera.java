package com.shdwfghtr.explore;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.glutils.HdpiUtils;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector3;
import com.shdwfghtr.asset.OptionsService;
import com.shdwfghtr.asset.TimeService;
import com.shdwfghtr.entity.Entity;
import com.shdwfghtr.entity.Player;

public class GameCamera extends OrthographicCamera {
	private static final Rectangle RECTANGLE = new Rectangle();
	private static final Vector3 POSITION = new Vector3();  //target camera position
	private static final Vector3 SHAKE = new Vector3();  //amount of camera shake to be applied
	private static final Perlin PERLIN = new Perlin();	//Noise used for shaking the camera
	private static final float H_WEIGHT = 0.5f, UP_WEIGHT = 0.1f, DN_WEIGHT = 0.2f;	//% distance to target each frame by direction

	/** The one camera, which shows the planet the player is on. */
	public static final GameCamera CURRENT = new GameCamera();

	private final Vector3 last = new Vector3(), next = new Vector3();  //where it's drawn before and after the last step
	private final Vector3 actual = new Vector3();
	private float padding = Tile.WIDTH, trauma = 0, maxOffsetX = 4, maxOffsetY = 3;

	private GameCamera() {
		super(Sector.pWIDTH, Sector.pHEIGHT);
	}

	/** Until endView, everything is drawn in the middle of the screen, in the shape of one sector. What's left
	 *  of the screen stays black, so nobody sees more than one sector, however wide the screen is. */
	public void beginView() {
		int width = Gdx.graphics.getWidth(), height = Gdx.graphics.getHeight();
		float scale = Math.min(width / viewportWidth, height / viewportHeight);
		int w = Math.round(viewportWidth * scale), h = Math.round(viewportHeight * scale);
		int x = (width - w) / 2, y = (height - h) / 2;
		//black bars, without touching the color of the planet's sky in between
		if(x > 0) {
			drawBar(0, 0, x, height);
			drawBar(x + w, 0, width - x - w, height);
		}
		if(y > 0) {
			drawBar(0, 0, width, y);
			drawBar(0, y + h, width, height - y - h);
		}
		HdpiUtils.glViewport(x, y, w, h);
	}

	private void drawBar(int x, int y, int width, int height) {
		Gdx.gl.glEnable(GL20.GL_SCISSOR_TEST);
		HdpiUtils.glScissor(x, y, width, height);
		Gdx.gl.glClearColor(0, 0, 0, 1);
		Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
		Gdx.gl.glDisable(GL20.GL_SCISSOR_TEST);
	}

	/** Goes back to the whole screen, which the interface uses. */
	public void endView() {
		HdpiUtils.glViewport(0, 0, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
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
			if(!sector.RIGHT && POSITION.x + viewportWidth * zoom / 2 > sector.getRight())
				POSITION.x = sector.getRight() - viewportWidth * zoom / 2;
			if(!sector.LEFT && POSITION.x - viewportWidth * zoom / 2 < sector.getX())
				POSITION.x = sector.getX() + viewportWidth * zoom / 2;

			//smoothly move camera to target position using asymptotic averaging
			float dx = POSITION.x - position.x, dy = POSITION.y - position.y;
			position.x += dx * H_WEIGHT;
			position.y += dy * (dy > 0 ? UP_WEIGHT : DN_WEIGHT);

			//camera shake
			float time = TimeService.getTime();
			float shake = trauma * trauma;  //trauma cubed "feels" best
			SHAKE.x = maxOffsetX * shake * PERLIN.getFloat(time + 1, -1, 1);
			SHAKE.y = maxOffsetY * shake * PERLIN.getFloat(time + 2, -1, 1);

			if(OptionsService.isShakeEnabled()) position.add(SHAKE);
			addTrauma(-0.02f);  //trauma decreases linearly over time
		}
	}

	public void addTrauma(float amount) {
		this.trauma += amount;
		this.trauma = MathUtils.clamp(trauma, 0, 1);  //maintain trauma in [0,1]
	}

	public Rectangle getBox() {
		return RECTANGLE.set(getX(), getY(), viewportWidth * zoom, viewportHeight * zoom);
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
