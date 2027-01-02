package com.shdwfghtr;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.ApplicationListener;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;
import com.badlogic.gdx.utils.GdxNativesLoader;
import com.shdwfghtr.asset.AssetManagerService;
import com.shdwfghtr.asset.TextureAtlasService;
import com.shdwfghtr.explore.GdxGame;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

/** Just enough of libGDX to test the game without a window: the game's files, saves that are kept in memory, and
 *  graphics calls that do nothing. Call install() before the class under test is used for the first time. */
public class FakeGdx {
    private static final Map<String, Preferences> PREFERENCES = new HashMap<String, Preferences>();
    private static ApplicationListener game;
    /** How many times any of the saves were written. */
    public static int flushes;

    public static void install() {
        if(Gdx.app != null) return;
        GdxNativesLoader.load();
        final File assets = new File(System.getProperty("assets", "../android/assets"));

        Gdx.files = fake(Files.class, new InvocationHandler() {
            @Override
            public Object invoke(Object proxy, Method method, Object[] args) {
                if(method.getName().equals("internal")) return new FileHandle(new File(assets, (String) args[0]));
                throw new UnsupportedOperationException(method.getName());
            }
        });
        Gdx.gl = Gdx.gl20 = fake(GL20.class, new InvocationHandler() {
            @Override
            public Object invoke(Object proxy, Method method, Object[] args) {
                return nothing(method.getReturnType());
            }
        });
        Gdx.graphics = fake(Graphics.class, new InvocationHandler() {
            @Override
            public Object invoke(Object proxy, Method method, Object[] args) {
                return nothing(method.getReturnType());
            }
        });
        Gdx.app = fake(Application.class, new InvocationHandler() {
            @Override
            public Object invoke(Object proxy, Method method, Object[] args) {
                if(method.getName().equals("getPreferences")) return preferences((String) args[0]);
                if(method.getName().equals("getApplicationListener")) return game;
                if(method.getName().equals("getType")) return Application.ApplicationType.HeadlessDesktop;
                return nothing(method.getReturnType());
            }
        });
    }

    /** Also a game that has its pictures, for tests that make doors, items or creatures. */
    public static void installWithPictures() throws Exception {
        install();
        if(game != null) return;
        GdxGame made = new GdxGame(null);
        Field pictures = GdxGame.class.getDeclaredField("textureAtlasService");
        pictures.setAccessible(true);
        pictures.set(made, new TextureAtlasService(new AssetManagerService() {
            @Override
            public <T> T getResource(String fileName, Class<T> type) {
                return type.cast(new TextureAtlas(fileName)); //without waiting for the sounds and the rest
            }
        }));
        game = made;
    }

    public static Preferences preferences(String name) {
        Preferences preferences = PREFERENCES.get(name);
        if(preferences == null) PREFERENCES.put(name, preferences = memory());
        return preferences;
    }

    /** Saves that live only as long as the tests. As on Android, a change can't be read back until it's flushed. */
    private static Preferences memory() {
        final Map<String, Object> values = new HashMap<String, Object>(), unsaved = new HashMap<String, Object>();
        return fake(Preferences.class, new InvocationHandler() {
            @Override
            public Object invoke(Object proxy, Method method, Object[] args) {
                String name = method.getName();
                if(name.equals("get")) return values;
                if(name.equals("contains")) return values.containsKey(args[0]);
                if(name.equals("remove")) unsaved.put((String) args[0], null);
                else if(name.equals("clear")) {
                    for(String key : values.keySet())
                        if(!unsaved.containsKey(key)) unsaved.put(key, null); //it goes first, whatever the order
                } else if(name.equals("flush")) {
                    flushes++;
                    for(Map.Entry<String, Object> change : unsaved.entrySet())
                        if(change.getValue() == null) values.remove(change.getKey());
                        else values.put(change.getKey(), change.getValue());
                    unsaved.clear();
                }
                else if(name.startsWith("put")) {
                    unsaved.put((String) args[0], args[1]);
                    return proxy;
                } else if(name.startsWith("get")) {
                    Object value = values.get(args[0]);
                    if(value != null) return value;
                    return args.length > 1 ? args[1] : nothing(method.getReturnType());
                } else throw new UnsupportedOperationException(name);
                return null;
            }
        });
    }

    private static Object nothing(Class<?> type) {
        if(type == boolean.class) return false;
        if(type == int.class) return 0;
        if(type == long.class) return 0L;
        if(type == float.class) return 0f;
        if(type == String.class) return "";
        return null;
    }

    private static <T> T fake(Class<T> type, InvocationHandler handler) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, handler));
    }
}
