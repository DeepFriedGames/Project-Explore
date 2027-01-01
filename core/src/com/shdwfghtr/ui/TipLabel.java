package com.shdwfghtr.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.utils.Align;
import com.shdwfghtr.explore.GdxGame;
import com.shdwfghtr.asset.Text;

/** A quiet line with a tip, for the menus. All screens take their tips from here, the loading screen too, so that the
 *  same one doesn't come twice in a row. */
public class TipLabel extends Label {
    private static int lastTip = -1;
    private int tip = -1, before; //this label's tip, and the one that was last until then

    public TipLabel() {
        super("", GdxGame.getUiService().getSkin(), "font", Color.LIGHT_GRAY);
        setWrap(true);
        setAlignment(Align.center);
        setTouchable(Touchable.disabled);
    }

    /** Takes another tip. */
    public void change() {
        before = lastTip;
        setText(Text.get("tip.label", next()));
        tip = lastTip;
    }

    /** Hides the tip where there's no room for it. A tip that isn't shown doesn't count as the last one. */
    public void setShown(boolean shown) {
        setVisible(shown);
        if(tip >= 0) lastTip = shown ? tip : before;
    }

    /** A tip other than the last one. */
    public static String next() {
        String[] tips = Text.startingWith("tips.");
        lastTip = pickTip(lastTip, tips.length, MathUtils.random);
        return tips[lastTip];
    }

    /** A number other than the last one. -1 means there was none yet. */
    static int pickTip(int last, int count, java.util.Random random) {
        if(last < 0) return random.nextInt(count);
        int pick = random.nextInt(count - 1);
        return pick < last ? pick : pick + 1;
    }
}
