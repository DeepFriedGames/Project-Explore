package com.shdwfghtr.screens;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.shdwfghtr.entity.GoldFlecks;
import com.shdwfghtr.explore.GdxGame;
import com.shdwfghtr.asset.Text;

/** The happy ending: the player has paid the Collective to retire. Like the death screen, but it's raining gold. The
 *  save is already gone by now, so closing the game here can't bring the run back. */
public class VictoryScreen extends RunEndScreen {
    private final Summary summary;

    private VictoryScreen(Summary summary) {
        this.summary = summary;
    }

    /** Remembers the statistics for the screen, and erases the save at once. */
    static VictoryScreen endRun() {
        Summary summary = new Summary();
        eraseRun();
        return new VictoryScreen(summary);
    }

    @Override
    public void show() {
        super.show();
        GdxGame.getAudioService().playSound("power_up");
        Actor rain = new GoldRain();
        table.addActor(rain);
        rain.toBack(); //behind the words
        addHeading(Text.get("victory.title"), GoldFlecks.GOLD, Text.get("victory.message"));
        addStatistics(summary);
        addButtons(new String[]{Text.get("run_summary.new_run")}, new Runnable() {
            @Override
            public void run() {
                goToScreen(new TravelScreen());
            }
        });
    }

    @Override
    void goToPreviousScreen() {
        //there's nothing to go back to
    }

    /** Pieces of midasium that fall slowly down the whole screen, and start again at the top. */
    private static class GoldRain extends Actor {
        private static final int PIECES = 45;
        private static final float SLOWEST = 40, FASTEST = 110, SWAY = 10; //in pixels, each second for the first two
        private final TextureRegion piece = GdxGame.getTextureAtlasService().getMidasiumRegion();
        private final float[] across = new float[PIECES], down = new float[PIECES], speed = new float[PIECES];
        private float time;

        GoldRain() {
            setTouchable(Touchable.disabled);
            for(int i = 0; i < PIECES; i++) {
                across[i] = MathUtils.random(); //parts of the screen, so that it can change size
                down[i] = MathUtils.random();
                speed[i] = MathUtils.random(SLOWEST, FASTEST);
            }
        }

        @Override
        public void act(float delta) {
            super.act(delta);
            time += delta;
        }

        @Override
        public void draw(Batch batch, float parentAlpha) {
            float size = piece.getRegionHeight(), height = getStage().getHeight() + size;
            batch.setColor(1, 1, 1, parentAlpha);
            for(int i = 0; i < PIECES; i++)
                batch.draw(piece, Math.round(across[i] * getStage().getWidth() + MathUtils.sin(time + i) * SWAY),
                        Math.round(height - size - (down[i] * height + time * speed[i]) % height));
        }
    }
}
