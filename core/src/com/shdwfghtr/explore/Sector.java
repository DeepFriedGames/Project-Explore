package com.shdwfghtr.explore;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.math.Rectangle;
import com.shdwfghtr.asset.DataService;
import com.shdwfghtr.screens.GameScreen;

import java.util.Arrays;

public class Sector {
	public static final int WIDTH = 17, HEIGHT = 14;
	public static final int pHEIGHT = HEIGHT * Tile.HEIGHT;
	public static final int pWIDTH = WIDTH * Tile.WIDTH;

    private final float x, y; //global position of the sector's bottom left corner
	private final char[][] charMap = new char[HEIGHT][WIDTH];
	private final char[][] foreground = new char[HEIGHT][WIDTH], background = new char[HEIGHT][WIDTH]; //only looks
	private final RoomFile.Detail[][] details = new RoomFile.Detail[HEIGHT][WIDTH]; //mostly null
	public String name;
	/** What its room file says it is: "hall", "shaft", "item", "boss" or "start". Or "dead", for solid rock without a file. */
	String kind;
	private char item = Room.NONE;
	private boolean explored;
	boolean UP, DOWN, RIGHT;
	public boolean LEFT;

    Sector(String name, float x, float y, boolean flipX, boolean flipY) {
		this.x = x;
        this.y = y;
		this.name = name;
        addTiles(name, flipX, flipY);
        try {
            RoomFile room = RoomFile.get(name);
            kind = room.kind;
            if(isKind("item")) item = room.group.charAt(4); //the A of itemA
        } catch(Exception e) {
            //addTiles has already said what's wrong
        }
	}

	/** Solid rock, where a planet has no room. The player can only glimpse its edge when the screen shakes, so it has no
	 *  file. The game also makes rooms of its own from it. */
	Sector(int x, int y) {
		this.x = x * pWIDTH;
		this.y = y * pHEIGHT;
		name = "generated_rock";
		kind = "dead";
		for(int row = 0; row < HEIGHT; row++) {
			Arrays.fill(charMap[row], '1');
			Arrays.fill(foreground[row], ' ');
			Arrays.fill(background[row], ' ');
		}
	}

	public char getChar(int xi, int yi) {
		//returns a tile based on indices
		return charMap[yi][xi];
	}

	char getChar(float x, float y) {
		int xi = (int) Math.floor((x - getX()) / Tile.WIDTH);
		int yi = (int) Math.floor((y - getY()) / Tile.HEIGHT);
    	return getChar(xi, yi);
	}

	public boolean isExplored() {
		return explored;
	}

	/** @param world the planet this room is on. It may not be World.CURRENT yet while that planet is loading. */
	public void setExplored(World world, boolean bool) {
        if(bool)
            ((GameScreen) ((GdxGame) Gdx.app.getApplicationListener()).getScreen()).setMapImage(name, getXi(), getYi());
        this.explored = bool;
        DataService.setExplored(world, this, bool);
	}
    
	public Rectangle getBox() {
		return World.RECTANGLE.set(x, y, pWIDTH, pHEIGHT);
	}

	public float getX() {
		return x;
	}
	public float getY() {
		return y;
	}

	public float getTop() {
		return y + pHEIGHT;
	}

	public float getRight() {
		return x + pWIDTH;
	}

    void setChar(char c, int x, int y) {
        charMap[y][x] = c;
    }

	/** Puts a room file into this sector, or a door piece on top of what's there. A space keeps what's underneath.
	 *  Anything else replaces it: the ground, what's in it, and the looks in front and behind. '!' does only that. */
	void addTiles(String name, boolean flipX, boolean flipY) {
		try {
			addTiles(RoomFile.get(name), flipX, flipY);
		} catch (Exception e) {
			System.out.println("error adding tiles for " + name);
			e.printStackTrace();
		}
	}

	void addTiles(RoomFile room, boolean flipX, boolean flipY) {
		for(int row = 0; row < HEIGHT; row++)
			for(int x = 0; x < WIDTH; x++) {
				int tx = flipX ? WIDTH - 1 - x : x, ty = flipY ? row : HEIGHT - 1 - row;
				char c = room.tiles[row][x];
				if(c != ' ' || charMap[ty][tx] == '\u0000') {
					charMap[ty][tx] = flipX ? Legend.mirror(c) : c;
					RoomFile.Detail detail = room.details[row][x];
					details[ty][tx] = detail != null && flipX ? detail.mirror() : detail;
					foreground[ty][tx] = background[ty][tx] = ' ';
				}
				char front = room.foreground[row][x], back = room.background[row][x];
				if(front != ' ') foreground[ty][tx] = flipX ? Legend.mirror(front) : front;
				if(back != ' ') background[ty][tx] = flipX ? Legend.mirror(back) : back;
			}
	}

	/** Closes this side, as numbered by RoomFile, with one line of wildcards. They're filled in later, to go with the room. */
	void addWall(int side) {
		boolean upright = side == RoomFile.LEFT || side == RoomFile.RIGHT;
		for(int i = 0; i < (upright ? HEIGHT : WIDTH); i++) {
			int x = side == RoomFile.LEFT ? 0 : side == RoomFile.RIGHT ? WIDTH - 1 : i,
					y = side == RoomFile.DOWN ? 0 : side == RoomFile.UP ? HEIGHT - 1 : i;
			charMap[y][x] = Wildcards.WILDCARD;
			details[y][x] = null;
			foreground[y][x] = background[y][x] = ' ';
		}
	}

	/** The picture of ground around the thing at this place, or a space for none. Once the game picks a switch for a
	 *  door, the player has to see it, so it isn't covered any more. */
	char getTileAround(int x, int y) {
		RoomFile.Detail detail = details[y][x];
		return detail != null && (Character.isLetter(charMap[y][x]) || charMap[y][x] == Letter.SWITCH)
				? detail.tile : ' ';
	}

	/** The same, but from now on it isn't there any more, because a creature has put it on. */
	char takeTileAround(int x, int y) {
		char tile = getTileAround(x, y);
		details[y][x] = null; //the room file has its own
		return tile;
	}

	/** How likely the thing at this place is to be there. */
	float getChance(int x, int y) {
		return details[y][x] != null ? details[y][x].chance : Legend.get(charMap[y][x]).chance;
	}

	/** Takes away the looks wherever this piece puts something down, as addTiles does. */
	void clearLooksUnder(Sector piece) {
		for(int y = 0; y < HEIGHT; y++)
			for(int x = 0; x < WIDTH; x++)
				if(piece.charMap[y][x] != ' ') foreground[y][x] = background[y][x] = ' ';
	}

	char getForeground(int x, int y) { return foreground[y][x]; }

	char getBackground(int x, int y) { return background[y][x]; }

	void setOpenness() {
		//By default sectors are closed on all sides, if whitespace is found on an edge, then that side is considered open,
		for(int ty=0; ty<HEIGHT; ty++) {
			if (Character.isWhitespace(getChar(0, ty))) LEFT = true;
			if (Character.isWhitespace(getChar(WIDTH - 1, ty))) RIGHT = true;
		}
		for(int tx=0; tx<WIDTH; tx++) {
			if (Character.isWhitespace(getChar(tx, 0))) DOWN = true;
			if (Character.isWhitespace(getChar(tx, HEIGHT - 1))) UP = true;
		}
	}

    public int getXi() {
        return (int) Math.floor(getX() / pWIDTH);
    }
    
	public int getYi() {
		return (int) Math.floor(getY() / pHEIGHT);
	}
    
    public String getName() {return name;}

    public boolean isKind(String kind) { return kind.equals(this.kind); }

    /** The letter of what an item room holds, or Room.NONE for any other room. */
    char getItem() { return item; }
}
