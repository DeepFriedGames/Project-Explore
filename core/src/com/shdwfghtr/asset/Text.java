package com.shdwfghtr.asset;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.utils.I18NBundle;

import java.util.Locale;
import java.util.TreeSet;

/** Everything the player reads, from assets/text.properties. */
public class Text {
    private static I18NBundle bundle;

    public static void load() {
        I18NBundle.setSimpleFormatter(true); //or 1234 would be written 1,234
        I18NBundle.setExceptionOnMissingKey(false); //an unknown item in an old save mustn't crash a run
        bundle = I18NBundle.createBundle(Gdx.files.internal("text"), Locale.ROOT, "UTF-8");
    }

    public static String get(String key) {
        return bundle.get(key);
    }

    public static String get(String key, Object... args) {
        return bundle.format(key, args);
    }

    /** An entry that holds several words, with commas between them. */
    public static String[] list(String key) {
        String[] words = get(key).split(",");
        for(int i = 0; i < words.length; i++) words[i] = words[i].trim();
        return words;
    }

    /** The text of every entry whose name starts this way, in the order of the names. */
    public static String[] startingWith(String prefix) {
        TreeSet<String> keys = new TreeSet<String>();
        for(String key : bundle.keys())
            if(key.startsWith(prefix)) keys.add(key);
        String[] found = new String[keys.size()];
        int i = 0;
        for(String key : keys) found[i++] = get(key);
        return found;
    }
}
