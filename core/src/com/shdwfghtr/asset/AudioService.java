package com.shdwfghtr.asset;

import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;

/** The music and the sounds. */
public class AudioService {
    private final AssetManagerService assets;
    private Music music;
    private float fadeTime = 3;
    private float MAX_VOLUME = OptionsService.getMusicVolume(); //of the music
    private float volume = MAX_VOLUME;
    private float sfxVolume = OptionsService.getSfxVolume(); //every sound has to be scaled by this
    private MusicState currentState, previousState;

    public AudioService(AssetManagerService assets) {
        this.assets = assets;
    }

    public void setMusic(String name) {
        Music m = null;
        if(assets.isLoaded("audio/" + name + ".ogg", Music.class))
            m = assets.getResource("audio/" + name + ".ogg", Music.class);
        else System.out.println("audio/" + name + ".ogg not loaded!");
        setMusic(m, true);
    }

    public void setMusic(Music m, boolean loop) {
        if(m == null) {
            setState(MusicState.EJECTED);
            System.out.println("music is null");
        } else if(m == music) {
            System.out.println(m + " is already playing!");
        } else {
            if(music != null) music.stop();
            if(loop) setState(MusicState.LOOPING);
            else setState(MusicState.PLAYING);
            music = m;
            music.setVolume(volume);
            music.play();
        }
    }

    public void playSound(String name) {
        if(assets.isLoaded("audio/" + name + ".wav", Sound.class)) {
            Sound s = assets.getResource("audio/" + name + ".wav", Sound.class);
            s.play(sfxVolume);
        } else System.out.println("audio/" + name + ".wav not loaded!");
    }

    public void playSound(String name, float vol) {
        if(assets.isLoaded("audio/" + name + ".wav", Sound.class)) {
            Sound s = assets.getResource("audio/" + name + ".wav", Sound.class);
            s.play(vol * sfxVolume);
        } else System.out.println("audio/" + name + ".wav not loaded!");
    }

    public void playSound(String name, float vol, float pitch, float pan) {
        if(assets.isLoaded("audio/" + name + ".wav", Sound.class)) {
            Sound s = assets.getResource("audio/" + name + ".wav", Sound.class);
            s.play(vol * sfxVolume, pitch, pan);
        } else System.out.println("audio/" + name + ".wav not loaded!");
    }

    public long playSound(String name, float vol, float pitch, float pan, boolean loop) {
        if(assets.isLoaded("audio/" + name + ".wav", Sound.class)) {
            Sound s = assets.getResource("audio/" + name + ".wav", Sound.class);
            long id = s.play(vol * sfxVolume, pitch, pan);
            s.setLooping(id, loop);
            return id;
        } else System.out.println("audio/" + name + ".wav not loaded!");
        return 0;
    }

    public void update(float delta) {
        if(music != null) {
            switch(currentState) {
                case EJECTED:
                    break;
                case LOOPING:
                    if(!music.isLooping()) {
                        music.setLooping(true);
                    }
                    if(!music.isPlaying())
                        music.play();
                    break;
                case STOPPED:
                    if(music.isLooping() || music.isPlaying())
                        music.stop();
                    break;
                case PAUSED:
                    if(music.isLooping() || music.isPlaying())
                        music.pause();
                    break;
                case PLAYING:
                    if(!music.isPlaying())
                        music.play();
                    break;
                case FADEOUT:
                    if(music.isLooping() || music.isPlaying()) {
                        if(volume > 0.00f)
                            volume -= delta / fadeTime;
                        else
                            volume = 0.0f;
                        music.setVolume(Math.abs(volume));
                    }
                    break;
                case FADEIN:
                    if(music.isLooping() || music.isPlaying()) {
                        if(volume < MAX_VOLUME)
                            volume += delta / fadeTime;
                        else {
                            volume = MAX_VOLUME;
                            setState(previousState);
                        }
                        music.setVolume(Math.abs(volume));
                    }
                    break;
            }
        }
    }

    private void setState(MusicState state) {
        previousState = currentState;
        currentState = state;
    }

    public void fadeIn(float duration) {
        fadeTime = duration;
        setState(MusicState.FADEIN);
    }

    public void fadeOut(float duration) {
        fadeTime = duration;
        setState(MusicState.FADEOUT);
    }

    public void setVolume(float amount) {
        volume = amount * MAX_VOLUME;
        if(music != null) music.setVolume(volume);
    }

    public void setMaxVolume(float amount) {
        MAX_VOLUME = amount;
        volume = MAX_VOLUME;
        if(music != null) music.setVolume(MAX_VOLUME);
        OptionsService.setMusicVolume(MAX_VOLUME);
    }

    public float getMaxVolume() { return MAX_VOLUME; }

    public void setSfxVolume(float amount) {
        sfxVolume = amount;
        OptionsService.setSfxVolume(amount);
    }

    public float getSfxVolume() { return sfxVolume; }

    public enum MusicState {
        EJECTED, PAUSED, FADEIN, FADEOUT, PLAYING, STOPPED, LOOPING
    }
}
