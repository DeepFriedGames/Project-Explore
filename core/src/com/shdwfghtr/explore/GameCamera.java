package com.shdwfghtr.explore;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.glutils.HdpiUtils;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.shdwfghtr.asset.OptionsService;
import com.shdwfghtr.asset.TimeService;
import com.shdwfghtr.entity.Player;

public class GameCamera extends OrthographicCamera {
	private static final Rectangle RECTANGLE = new Rectangle();
	private static final Vector3 POSITION = new Vector3();  //target camera position
	private static final Vector3 SHAKE = new Vector3();  //amount of camera shake to be applied
	private static final Perlin PERLIN = new Perlin();	//Noise used for shaking the camera
	private static final float H_WEIGHT = 0.5f, UP_WEIGHT = 0.1f, DN_WEIGHT = 0.2f;	//% distance to target each frame by direction
	//how the view moves over to the next room. In pixels, and steps of the game, of which there are 60 in a second
	private static final float PAN_JUMP = 16,	//the target moving this far at once means that the player is in another room
			PAN_SPEED = 9, PAN_START = 0.6f,	//how fast it gets, and how much faster each step
			PAN_WEIGHT = 0.14f;	//it slows down over the last part

	/** The one camera, which shows the planet the player is on. */
	public static final GameCamera CURRENT = new GameCamera();

	private final Vector3 last = new Vector3(), next = new Vector3();  //where it's drawn before and after the last step
	private final Vector3 actual = new Vector3();
	private final Pan panX = new Pan(), panY = new Pan();
	private float trauma = 0, maxOffsetX = 4, maxOffsetY = 3;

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

	/** Where a place on the planet is in the window, with y counted from the top. */
	public Vector2 toWindow(float x, float y, Vector2 to) {
		int width = Gdx.graphics.getWidth(), height = Gdx.graphics.getHeight();
		float scale = Math.min(width / viewportWidth, height / viewportHeight);
		return to.set(width / 2f + (x - position.x) * scale, height / 2f - (y - position.y) * scale);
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
		if(Player.CURRENT != null && panY != null) { //the constructor above this one already calls it
			aim();

			//smoothly move camera to target position using asymptotic averaging
			float dx = POSITION.x - position.x, dy = POSITION.y - position.y;
			position.x += panX.move(POSITION.x, dx, H_WEIGHT);
			position.y += panY.move(POSITION.y, dy, dy > 0 ? UP_WEIGHT : DN_WEIGHT);

			//camera shake
			float time = TimeService.getTime();
			float shake = trauma * trauma;  //trauma cubed "feels" best
			SHAKE.x = maxOffsetX * shake * PERLIN.getFloat(time + 1, -1, 1);
			SHAKE.y = maxOffsetY * shake * PERLIN.getFloat(time + 2, -1, 1);

			if(OptionsService.isShakeEnabled()) position.add(SHAKE);
			addTrauma(-0.02f);  //trauma decreases linearly over time
		}
	}

	/** Where the camera wants to be: on the player, but not past the closed sides of their room. */
	public Vector3 aim() {
		POSITION.set(Player.CURRENT.getCenterX(), Player.CURRENT.getCenterY(), 0);

		//constrain target position to edges of sectors
		Sector sector = World.CURRENT.getSector(POSITION.x, POSITION.y);
		if(!sector.UP && POSITION.y + viewportHeight * zoom / 2 > sector.getTop())
			POSITION.y = sector.getTop() - viewportHeight * zoom / 2;
		if(!sector.DOWN && POSITION.y - viewportHeight * zoom / 2 < sector.getY())
			POSITION.y = sector.getY() + viewportHeight * zoom / 2;
		if(!sector.RIGHT && POSITION.x + viewportWidth * zoom / 2 > sector.getRight())
			POSITION.x = sector.getRight() - viewportWidth * zoom / 2;
		if(!sector.LEFT && POSITION.x - viewportWidth * zoom / 2 < sector.getX())
			POSITION.x = sector.getX() + viewportWidth * zoom / 2;
		return POSITION;
	}

	/** Follows the target along one axis: closely in a room, and smoothly from one room to the next. */
	private static class Pan {
		private float target = Float.NaN, speed;
		private boolean panning;

		/** How far to move in this step. */
		float move(float newTarget, float distance, float weight) {
			float moved = Float.isNaN(target) ? 0 : Math.abs(newTarget - target);
			target = newTarget;
			if(moved > PAN_JUMP && !panning) {
				panning = true;
				speed = 0;
			}
			if(Math.abs(distance) < 1 || Math.abs(distance) > Sector.pWIDTH * 1.5f) panning = false; //a landing isn't a walk
			if(!panning) return distance * weight;
			speed = Math.min(speed + PAN_START, PAN_SPEED);
			//the player may be moving on, so that's added, or the view would never catch up
			float step = Math.min(Math.abs(distance) * PAN_WEIGHT, speed) + (moved > PAN_JUMP ? 0 : moved);
			return Math.copySign(Math.min(step, Math.abs(distance)), distance);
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
