package com.shdwfghtr.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Cell;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Array;
import com.shdwfghtr.asset.DataService;
import com.shdwfghtr.asset.InventoryService;
import com.shdwfghtr.explore.Economy;
import com.shdwfghtr.explore.GdxGame;
import com.shdwfghtr.ui.TapOutside;
import com.shdwfghtr.ui.TipLabel;

import java.util.Locale;
import com.shdwfghtr.asset.Text;

/** The message screen on the ship, where the Collective sells its items. */
public class CollectiveScreen extends Menu implements Selector.Screen {
    private final Table content = new Table();
    private final Array<TextButton> buttons = new Array<TextButton>(); //the ones that sell something now
    private TextButton back;
    private TipLabel tip;
    private Selector selector;
    private String message = Text.get("collective.greeting");

    public CollectiveScreen() {
        super("");
    }

    @Override
    public void show() {
        super.show();
        GdxGame.getAudioService().setMusic("Intro");
        content.setFillParent(true);
        content.pad(0, 16, 0, 16); //off the edges of a small screen
        table.addActor(content);
        tip = new TipLabel(); //here rather than in fill, so that buying doesn't change it
        tip.change();
        table.addActor(tip);

        back = new TextButton(Text.get("common.back"), GdxGame.getUiService().getSkin());
        back.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                goBack();
            }
        });
        Table corner = new Table();
        corner.setFillParent(true);
        corner.top().right().add(back).size(96, 48).pad(8);
        table.addActor(corner);

        fill();
        selector = new Selector(this);
    }

    /** Writes the screen again, after anything has changed. */
    private void fill() {
        content.clearChildren();
        buttons.clear();

        Table heading = new Table();
        heading.add(new Image(GdxGame.getTextureAtlasService().getEmblemRegion())).size(48).padRight(16);
        heading.add(label(Text.get("collective.title"), "title", Color.WHITE));
        content.add(heading).colspan(3).padBottom(12).row();

        Label text = label(message, "font", Color.WHITE);
        text.setAlignment(Align.center);
        content.add(text).colspan(3).padBottom(12).row();
        content.add(label(Text.get("collective.balance", format(DataService.getMidasium())), "font", Color.WHITE))
                .colspan(3).padBottom(20).row();

        addItem(Text.get("collective.generator"), Text.get("collective.generator_offer"), Economy.GENERATOR_PRICE,
                InventoryService.ANTI_GRAVITY);
        //LATER: the Bell Jar also stops leaks and dust, which matter once Rocky and Barren worlds are built
        addItem(Text.get("collective.bell_jar"), Text.get("collective.bell_jar_offer"), Economy.BELL_JAR_PRICE,
                InventoryService.BELL_JAR);
        //LATER: once their worlds are built (see Economy), the Nautilus, "Stroll through the deepest seas.", and the
        //Terra Firma, "Firm footing on the finest storms."
        addOffer(Text.get("collective.retirement"), Text.get("collective.retirement_offer"), Economy.RETIRE_PRICE, false,
                Text.get("collective.retire"), Text.get("collective.retire_question", format(Economy.RETIRE_PRICE)),
                new Runnable() {
            @Override
            public void run() {
                if(DataService.getMidasium() >= Economy.RETIRE_PRICE) goToScreen(VictoryScreen.endRun());
            }
        });
        placeTip();
    }

    @Override
    public void resize(int width, int height) {
        super.resize(width, height);
        placeTip();
    }

    /** At the bottom, or lower on a short screen, and left out where the list reaches too far down. */
    private void placeTip() {
        tip.setWidth(table.getWidth() - 32);
        float height = tip.getPrefHeight(),
                under = (table.getHeight() - content.getPrefHeight()) / 2, //what's written is in the middle
                y = Math.round(Math.min(24, under - height));
        tip.setBounds(16, y, table.getWidth() - 32, height);
        tip.setShown(y >= 4);
    }

    /** @param key what the item is saved as */
    private void addItem(String name, String description, final long price, final String key) {
        addOffer(name, description, price, InventoryService.has(key), Text.get("collective.buy"),
                Text.get("collective.buy_question", format(price), name), new Runnable() {
            @Override
            public void run() {
                buy(key, price);
            }
        });
    }

    /** @param question what the player is asked before anything is paid
     *  @param accept what happens if they agree */
    private void addOffer(String name, String description, long price, boolean owned, final String buttonText,
                          final String question, final Runnable accept) {
        Table item = new Table();
        item.left();
        item.add(label(name, "font", Color.WHITE)).left().row();
        item.add(label(description, "font", Color.LIGHT_GRAY)).left();
        //these widths can give way, so that the columns also fit on a small screen
        content.add(item).prefWidth(430).left();
        content.add(label(format(price), "font", Color.WHITE)).prefWidth(150).right().padRight(20);

        long missing = price - DataService.getMidasium();
        Actor state;
        if(owned)
            state = label(Text.get("collective.owned"), "font", Color.WHITE);
        else if(missing > 0)
            state = label(Text.get("collective.short_by", format(missing)), "font", Color.LIGHT_GRAY);
        else {
            TextButton button = new TextButton(buttonText, GdxGame.getUiService().getSkin());
            button.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    confirm(question, buttonText, accept);
                }
            });
            buttons.add(button);
            state = button;
        }
        Cell<Actor> cell = content.add(state);
        if(state instanceof TextButton) cell.size(120, 44);
        else cell.prefWidth(180);
        content.row().padTop(14);
    }

    /** There are no refunds, so the player is asked first. */
    private void confirm(String question, String buttonText, final Runnable accept) {
        GdxGame.getAudioService().playSound("select");
        Dialog dialog = new Dialog(Text.get("collective.title"), GdxGame.getUiService().getSkin()) {
            @Override
            protected void result(Object object) {
                if(object.equals(0)) accept.run();
            }
        };
        dialog.text(question);
        dialog.getContentTable().pad(16);
        TextButton yes = new TextButton(buttonText, GdxGame.getUiService().getSkin()),
                no = new TextButton(Text.get("collective.not_now"), GdxGame.getUiService().getSkin());
        dialog.button(yes, 0).button(no, 1);
        dialog.getButtonTable().getCell(yes).size(120, 44).pad(8);
        dialog.getButtonTable().getCell(no).size(120, 44).pad(8);
        dialog.show(GdxGame.getUiService().getStage());
        TapOutside.closes(dialog);
        selector.chooseInDialog(no); //so that pressing jump twice by habit doesn't spend anything
    }

    private void buy(String key, long price) {
        if(!DataService.buy(key, price)) return;
        GdxGame.getAudioService().playSound("item", 0.6f);
        message = Text.get("collective.thanks");
        fill();
    }

    /** Written out in full, so that the big prices look as big as they are. */
    private static String format(long number) {
        return String.format(Locale.US, "%,d", number);
    }

    private static Label label(String text, String font, Color color) {
        return new Label(text, GdxGame.getUiService().getSkin(), font, color);
    }

    @Override
    public void addChoices(Array<Actor> choices) {
        choices.addAll(buttons);
        choices.add(back);
    }

    @Override
    public void goBack() {
        if(!GdxGame.isLeaving()) backButtonPressed = true;
    }

    @Override
    void goToPreviousScreen() {
        goToScreen(new TravelScreen());
    }

    @Override
    public void dispose() {
        selector.close();
        super.dispose();
    }
}
