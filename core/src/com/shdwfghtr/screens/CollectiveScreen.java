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
import com.shdwfghtr.explore.Messages;

import java.util.Locale;

/** The message screen on the ship, where the Collective sells its items. */
public class CollectiveScreen extends Menu implements Selector.Screen {
    private final Table content = new Table();
    private final Array<TextButton> buttons = new Array<TextButton>(); //the ones that sell something now
    private TextButton back;
    private Selector selector;
    private String message = Messages.COLLECTIVE_GREETING;

    public CollectiveScreen() {
        super("");
    }

    @Override
    public void show() {
        super.show();
        GdxGame.getAudioService().setMusic("Intro");
        content.setFillParent(true);
        table.addActor(content);

        back = new TextButton(Messages.BACK, GdxGame.getUiService().getSkin());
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
        heading.add(label(Messages.COLLECTIVE_TITLE, "title", Color.WHITE));
        content.add(heading).colspan(3).padBottom(12).row();

        Label text = label(message, "font", Color.WHITE);
        text.setAlignment(Align.center);
        content.add(text).colspan(3).padBottom(12).row();
        content.add(label(Messages.MIDASIUM + ": " + format(DataService.getMidasium()), "font", Color.WHITE))
                .colspan(3).padBottom(20).row();

        addItem(Messages.GENERATOR, Messages.GENERATOR_TEXT, Economy.GENERATOR_PRICE, InventoryService.ANTI_GRAVITY);
        addItem(Messages.BELL_JAR, Messages.BELL_JAR_TEXT, Economy.BELL_JAR_PRICE, InventoryService.BELL_JAR);
        addItem(Messages.NAUTILUS, Messages.NAUTILUS_TEXT, Economy.NAUTILUS_PRICE, null);
        addItem(Messages.TERRA_FIRMA, Messages.TERRA_FIRMA_TEXT, Economy.TERRA_FIRMA_PRICE, null);
    }

    /** @param key what the item is saved as, or null if it can't be bought yet */
    private void addItem(final String name, String description, final long price, final String key) {
        boolean owned = key != null && InventoryService.has(key);
        Color color = key == null ? Color.GRAY : Color.WHITE;

        Table item = new Table();
        item.left();
        item.add(label(name, "font", color)).left().row();
        item.add(label(description, "font", key == null ? Color.GRAY : Color.LIGHT_GRAY)).left();
        content.add(item).width(430).left();
        content.add(label(format(price), "font", color)).width(150).right().padRight(20);

        long missing = price - DataService.getMidasium();
        Actor state;
        if(key == null)
            state = label(Messages.NOT_AVAILABLE, "font", Color.GRAY);
        else if(owned)
            state = label(Messages.OWNED, "font", Color.WHITE);
        else if(missing > 0)
            state = label(Messages.SHORT_BY + format(missing) + Messages.SHORT_BY_END, "font", Color.LIGHT_GRAY);
        else {
            TextButton button = new TextButton(Messages.BUY, GdxGame.getUiService().getSkin());
            button.addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    confirm(name, price, key);
                }
            });
            buttons.add(button);
            state = button;
        }
        Cell<Actor> cell = content.add(state);
        if(state instanceof TextButton) cell.size(120, 44);
        else cell.width(180);
        content.row().padTop(14);
    }

    /** There are no refunds, so the player is asked first. */
    private void confirm(String name, final long price, final String key) {
        GdxGame.getAudioService().playSound("select");
        Dialog dialog = new Dialog(Messages.COLLECTIVE_TITLE, GdxGame.getUiService().getSkin()) {
            @Override
            protected void result(Object object) {
                if(object.equals(0)) buy(key, price);
            }
        };
        dialog.text(Messages.CONFIRM_BUY + format(price) + " " + Messages.MIDASIUM + "\nfor the " + name
                + Messages.CONFIRM_BUY_END);
        dialog.getContentTable().pad(16);
        TextButton yes = new TextButton(Messages.BUY, GdxGame.getUiService().getSkin()),
                no = new TextButton(Messages.NOT_NOW, GdxGame.getUiService().getSkin());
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
        message = Messages.COLLECTIVE_THANKS;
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
