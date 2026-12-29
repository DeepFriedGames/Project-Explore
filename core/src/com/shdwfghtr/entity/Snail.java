package com.shdwfghtr.entity;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.shdwfghtr.explore.GdxGame;
import com.shdwfghtr.explore.Tile;
import com.shdwfghtr.explore.World;

/**
 * Created by Stuart on 7/6/2015.
 * A snail is a type of crawler enemy which makes the tile below it @Slick, reducing the friction
 * of the tile.
 */
public class Snail extends Enemy {
    private float slimeX, slimeY; //where the snail last left slime

    Snail() {
        this(0, 0);
    }

    public Snail(float x, float y) {
        super("enemy_snail", x, y);
        this.health = 4;
        this.power = 0;
        this.speed = 0.11f;
    }

    @Override
    void setAnimation(Animation<TextureRegion> animation) {
        animation.setFrameDuration(0.5f);
        animation.setPlayMode(Animation.PlayMode.LOOP_PINGPONG);
        super.setAnimation(animation);
    }

    @Override
    public void checkCollisions() {
        Enemy.crawl(this);
        if(!falling) leaveSlime();
    }

    /** Leaves slime on each tile the snail has covered completely, on the side that it crawls on. */
    private void leaveSlime() {
        int dx = (int) Math.signum(d.x), dy = (int) Math.signum(d.y);
        int sideX = left ? dy : -dy, sideY = left ? -dx : dx; //away from the surface
        float tailX = getCenterX() - dx * (Tile.WIDTH / 2 - 1), tailY = getCenterY() - dy * (Tile.HEIGHT / 2 - 1);
        float x = World.getTileX(tailX) - sideX * Tile.WIDTH, y = World.getTileY(tailY) - sideY * Tile.HEIGHT;
        if(x == slimeX && y == slimeY) return;
        if(!World.CURRENT.isBlocked(x, y) || World.CURRENT.isBlocked(tailX, tailY)) return;
        slimeX = x;
        slimeY = y;
        Slick.spawn(this, x, y, sideX, sideY);
    }

    @Override
    public void collideWith(Entity entity) {
        if (entity instanceof Bullet || entity instanceof Bomb.Explosion) {
            Rectangle hitBox = World.RECTANGLE;
            float angle = falling ? (left ? 180 : 0) : d.angle(); //it falls upright
            if(left) {
                if (angle == 0)
                    hitBox.set(getCenterX(), getCenterY(), getWidth() / 2, getHeight() / 2);
                else if (angle == 90)
                    hitBox.set(getX(), getCenterY(), getWidth(), getHeight() / 2);
                else if (angle == 180)
                    hitBox.set(getX(), getY(), getWidth() / 2, getHeight() / 2);
                else if (angle == 270)
                    hitBox.set(getCenterX(), getY(), getWidth() / 2, getHeight() / 2);
            } else {
                if (angle == 0)
                    hitBox.set(getCenterX(), getY(), getWidth() / 2, getHeight() / 2);
                else if (angle == 90)
                    hitBox.set(getCenterX(), getCenterY(), getWidth(), getHeight() / 2);
                else if (angle == 180)
                    hitBox.set(getX(), getCenterY(), getWidth() / 2, getHeight() / 2);
                else if (angle == 270)
                    hitBox.set(getX(), getY(), getWidth() / 2, getHeight() / 2);
            }
            if (hitBox.overlaps(entity.getBox())) takeDamage(entity.power);
        }
    }

    @Override
    void takeDamage(float amount) {
        if(!hurt) GdxGame.getAudioService().playSound("damage1");
        super.takeDamage(amount);
    }

    @Override
    public void respawn() {
        super.respawn();
        this.health = 4;
        this.d.setAngle(0);
        this.slimeX = this.slimeY = 0;
    }
}
