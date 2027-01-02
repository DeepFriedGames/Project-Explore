package com.shdwfghtr.asset;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.ParticleEffect;
import com.badlogic.gdx.graphics.g2d.ParticleEffectPool;
import com.badlogic.gdx.graphics.g2d.ParticleEmitter;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Disposable;

import java.util.HashMap;

/** Sparks, dust, explosions and the like. */
public class ParticleService implements Disposable {
    private final HashMap<String, ParticleEffectPool> POOLS = new HashMap<String, ParticleEffectPool>();
    private final Array<ParticleEffectPool.PooledEffect> ADDITIVE_EFFECTS = new Array<ParticleEffectPool.PooledEffect>();
    private final Array<ParticleEffectPool.PooledEffect> NORMAL_EFFECTS = new Array<ParticleEffectPool.PooledEffect>();
    private final TextureAtlas atlas = new TextureAtlas("atlas/particle.atlas");

    public ParticleService() {
        String[] names = {"boss_explosion", "break", "bullet", "damage", "disrupt", "dust", "explosion", "flame", "glibber",
                "gnats", "lava", "midasium", "oxygen", "slick", "spark", "stars", "step"};
        for(String name : names) addParticleEffect(Gdx.files.internal("particle/" + name + ".p"));
    }

    private void addParticleEffect(FileHandle handle) {
        ParticleEffect effect = new ParticleEffect();
        effect.load(handle, atlas);
        POOLS.put(handle.nameWithoutExtension(), new ParticleEffectPool(effect, 1, 5));
    }

    /** One of the pictures that the effects are made of. */
    public TextureRegion getPicture(String name) {
        TextureRegion picture = atlas.findRegion(name);
        if(picture == null) throw new IllegalArgumentException("no particle picture called " + name);
        return picture;
    }

    public ParticleEffectPool.PooledEffect obtain(String key, Boolean add) {
        ParticleEffectPool.PooledEffect effect = POOLS.get(key).obtain();
        if(add) add(effect);
        return effect;
    }

    public void add(ParticleEffectPool.PooledEffect effect) {
        if(OptionsService.areParticlesEnabled()) {
            if(effect.getEmitters().first().isAdditive()) {
                if (!ADDITIVE_EFFECTS.contains(effect, true)) {
                    ADDITIVE_EFFECTS.add(effect);
                    effect.setEmittersCleanUpBlendFunction(false);
                }
            } else {
                if (!NORMAL_EFFECTS.contains(effect, true))  NORMAL_EFFECTS.add(effect);
            }
            effect.start();
        }
    }

    public void remove(ParticleEffectPool.PooledEffect effect) {
        if(NORMAL_EFFECTS.contains(effect, true)) {
            NORMAL_EFFECTS.removeValue(effect, true);
            effect.free();
        } else if(ADDITIVE_EFFECTS.contains(effect, true)) {
            ADDITIVE_EFFECTS.removeValue(effect, true);
            effect.free();
        }
    }

    /** Ends every effect at once, when the planet they belong to closes. */
    public void clear() {
        for(ParticleEffectPool.PooledEffect effect : getEffects()) remove(effect);
    }

    public void update(float delta) {
        for(ParticleEffectPool.PooledEffect effect : getEffects()) {
            if(effect.isComplete()) remove(effect);
            else effect.update(delta);
        }
    }

    public static void colorEffect(ParticleEffectPool.PooledEffect effect, Color color) {
        ParticleEmitter[] emitters = effect.getEmitters().toArray(ParticleEmitter.class);
        for(ParticleEmitter emitter : emitters) {
            float[] colors = emitter.getTint().getColors();
            colors[0] = color.r;
            colors[1] = color.g;
            colors[2] = color.b;

        }
    }

    public void draw(Batch batch) {
        //draw all additive blended effects
        ParticleEffectPool.PooledEffect[] additives = ADDITIVE_EFFECTS.toArray(ParticleEffectPool.PooledEffect.class);
        for (ParticleEffectPool.PooledEffect additiveEffect : additives)
            additiveEffect.draw(batch);

        //We need to reset the batch to the original blend state as we have setEmittersCleanUpBlendFunction as false in additiveEffect
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        //draw all 'normal alpha' blended effects
        ParticleEffectPool.PooledEffect[] normies = NORMAL_EFFECTS.toArray(ParticleEffectPool.PooledEffect.class);
        for (ParticleEffectPool.PooledEffect normalEffect : normies)
            normalEffect.draw(batch);
    }

    private ParticleEffectPool.PooledEffect[] getEffects() {
        Array<ParticleEffectPool.PooledEffect> all = new Array<ParticleEffectPool.PooledEffect>();
        all.addAll(ADDITIVE_EFFECTS);
        all.addAll(NORMAL_EFFECTS);

        return all.toArray(ParticleEffectPool.PooledEffect.class);
    }

    @Override
    public void dispose() {
        atlas.dispose();
    }
}
