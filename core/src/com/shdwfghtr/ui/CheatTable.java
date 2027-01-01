package com.shdwfghtr.ui;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.shdwfghtr.entity.Player;
import com.shdwfghtr.explore.Cheats;
import com.shdwfghtr.explore.GameState;
import com.shdwfghtr.explore.GdxGame;
import com.shdwfghtr.screens.GameScreen;
import com.shdwfghtr.asset.Text;

/** The panel on the pause menu of a test build, with a button for each of the Cheats. */
class CheatTable extends Table {
    CheatTable(final GameScreen gameScreen) {
        setBackground(new TextureRegionDrawable(GdxGame.getTextureAtlasService().findUIRegion("window_background")));
        setTouchable(Touchable.enabled);
        defaults().size(180, 48).pad(4);
        add(new CheatButton(Text.get("cheats.no_damage")) {
            @Override
            boolean isOn() { return Cheats.noDamage; }

            @Override
            void switchCheat() {
                Cheats.noDamage = !Cheats.noDamage;
                Player.CURRENT.health = Player.CURRENT.maxHealth;
            }
        });
        add(new CheatButton(Text.get("cheats.strong_shots")) {
            @Override
            boolean isOn() { return Cheats.strongShots; }

            @Override
            void switchCheat() { Cheats.strongShots = !Cheats.strongShots; }
        }).row();
        add(new CheatButton(Text.get("cheats.endless_missiles")) {
            @Override
            boolean isOn() { return Cheats.endlessMissiles; }

            @Override
            void switchCheat() { Cheats.endlessMissiles = !Cheats.endlessMissiles; }
        });
        add(new CheatButton(Text.get("cheats.all_items")) {
            @Override
            boolean isOn() { return Cheats.allItems; }

            @Override
            void switchCheat() { Cheats.allItems = !Cheats.allItems; }
        }).row();

        TextButton buttonBoss = new TextButton(Text.get("cheats.go_to_boss"), GdxGame.getUiService().getSkin());
        buttonBoss.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                remove();
                gameScreen.setState(GameState.PLAY);
                if(!Cheats.goToBoss(gameScreen.world)) GdxGame.getUiService().addMessage(Text.get("cheats.no_boss"));
            }
        });
        add(buttonBoss);
        TextButton buttonDoors = new TextButton(Text.get("cheats.unlock_doors"), GdxGame.getUiService().getSkin());
        buttonDoors.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                remove();
                gameScreen.setState(GameState.PLAY);
                GdxGame.getUiService().addMessage(Text.get("cheats.doors_unlocked", Cheats.unlockDoors(gameScreen.world)));
            }
        });
        add(buttonDoors).row();

        //the trial of generated rooms
        add(new CheatButton(Text.get("cheats.new_rooms")) {
            @Override
            boolean isOn() { return Cheats.generatedRooms; }

            @Override
            void switchCheat() { Cheats.generatedRooms = !Cheats.generatedRooms; }
        });
        TextButton buttonRoom = new TextButton(Text.get("cheats.next_new_room"), GdxGame.getUiService().getSkin());
        buttonRoom.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                remove();
                gameScreen.setState(GameState.PLAY);
                String room = Cheats.goToNextGeneratedRoom(gameScreen.world);
                GdxGame.getUiService().addMessage(room == null ? Text.get("cheats.no_new_rooms") : room);
            }
        });
        add(buttonRoom).row();
        add(new CheatButton(Text.get("cheats.show_route")) {
            @Override
            boolean isOn() { return Cheats.showRoute; }

            @Override
            void switchCheat() { Cheats.showRoute = !Cheats.showRoute; }
        });
        pack();
    }

    private abstract static class CheatButton extends TextButton {
        private final String title;

        CheatButton(String title) {
            super("", GdxGame.getUiService().getSkin());
            this.title = title;
            addListener(new ChangeListener() {
                @Override
                public void changed(ChangeEvent event, Actor actor) {
                    switchCheat();
                    showState();
                }
            });
            showState();
        }

        private void showState() {
            setText(Text.get(isOn() ? "cheats.on" : "cheats.off", title));
        }

        abstract boolean isOn();
        abstract void switchCheat();
    }
}
