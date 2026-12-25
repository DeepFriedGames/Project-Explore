package com.shdwfghtr.asset;

import com.badlogic.gdx.assets.AssetManager;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.utils.Disposable;

/** Loads the pictures, sounds, music and fonts while the game starts. */
public class AssetManagerService implements Disposable {
    private final AssetManager manager = new AssetManager();

    public AssetManagerService() {
        //here we load a butt ton of assets, which I would LOVE to do systematically, but java
        //doesn't support that, so brute force it is.  Just don't forget to add new assets here.
        manager.load("atlas/BG.atlas", TextureAtlas.class);
        manager.load("atlas/Entity.atlas", TextureAtlas.class);
        manager.load("atlas/Environment.atlas", TextureAtlas.class);
        manager.load("atlas/Explosions.atlas", TextureAtlas.class);
        manager.load("atlas/particle.atlas", TextureAtlas.class);
        manager.load("atlas/UI.atlas", TextureAtlas.class);

        manager.load("audio/ammo.wav", Sound.class);
        manager.load("audio/armor.wav", Sound.class);
        manager.load("audio/bomb.wav", Sound.class);
        manager.load("audio/boss_damage.wav", Sound.class);
        manager.load("audio/boss_explosion.wav", Sound.class);
        manager.load("audio/bullet.wav", Sound.class);
        manager.load("audio/damage1.wav", Sound.class);
        manager.load("audio/disruption.wav", Sound.class);
        manager.load("audio/door_close.wav", Sound.class);
        manager.load("audio/door_open.wav", Sound.class);
        manager.load("audio/enemy.wav", Sound.class);
        manager.load("audio/enemy_damage.wav", Sound.class);
        manager.load("audio/explosion.wav", Sound.class);
        manager.load("audio/footstep.wav", Sound.class);
        manager.load("audio/gnat.wav", Sound.class);
        manager.load("audio/item.wav", Sound.class);
        manager.load("audio/jump.wav", Sound.class);
        manager.load("audio/missile.wav", Sound.class);
        manager.load("audio/oxygen.wav", Sound.class);
        manager.load("audio/phase_shot.wav", Sound.class);
        manager.load("audio/player_damage.wav", Sound.class);
        manager.load("audio/power_up.wav", Sound.class);
        manager.load("audio/razor_jump.wav", Sound.class);
        manager.load("audio/select.wav", Sound.class);
        manager.load("audio/select_disabled.wav", Sound.class);
        manager.load("audio/switch.wav", Sound.class);
        manager.load("audio/wide_shot.wav", Sound.class);

        manager.load("audio/Bergamot.ogg", Music.class);
        manager.load("audio/Bergamot_Intro.ogg", Music.class);
        manager.load("audio/Intro.ogg", Music.class);
        manager.load("audio/Item.ogg", Music.class);
        manager.load("audio/World0.ogg", Music.class);
        manager.load("audio/World1.ogg", Music.class);
        manager.load("audio/World2.ogg", Music.class);
        manager.load("audio/World3.ogg", Music.class);
        manager.load("audio/World4.ogg", Music.class);

        manager.load("skin/font-export.fnt", BitmapFont.class);
        manager.load("skin/font-title-export.fnt", BitmapFont.class);
    }

    /** Loads a bit more, and returns true once everything is there. */
    public boolean update() {
        return manager.update();
    }

    /** How much is loaded, from 0 to 1. */
    public float getProgress() {
        return manager.getProgress();
    }

    public boolean isLoaded(String fileName, Class<?> type) {
        return manager.isLoaded(fileName, type);
    }

    public <T> T getResource(String fileName, Class<T> type) {
        return manager.get(fileName, type);
    }

    @Override
    public void dispose() {
        manager.dispose();
    }
}
