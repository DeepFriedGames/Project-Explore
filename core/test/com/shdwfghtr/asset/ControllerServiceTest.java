package com.shdwfghtr.asset;

import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.controllers.Controller;
import com.badlogic.gdx.controllers.ControllerMapping;
import com.shdwfghtr.FakeGdx;
import com.shdwfghtr.input.GamepadButtons;
import com.shdwfghtr.input.GamepadButtons.MenuAction;
import com.shdwfghtr.input.GamepadHandler;

import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/** The saved controls, with a gamepad that has Android's numbers and settings that can't be read until they're flushed. */
public class ControllerServiceTest {
    private static final ControllerMapping ANDROID = new ControllerMapping(0, 1, 2, 3,
            Keys.BUTTON_A, Keys.BUTTON_B, Keys.BUTTON_X, Keys.BUTTON_Y, Keys.BACK, Keys.BUTTON_START,
            Keys.BUTTON_L1, Keys.BUTTON_L2, Keys.BUTTON_R1, Keys.BUTTON_R2, Keys.BUTTON_THUMBL, Keys.BUTTON_THUMBR,
            Keys.DPAD_UP, Keys.DPAD_DOWN, Keys.DPAD_LEFT, Keys.DPAD_RIGHT) {};
    private static final ControllerMapping COMPUTER = new ControllerMapping(0, 1, 2, 3,
            0, 1, 2, 3, 4, 6, 9, -1, 10, -1, 7, 8, 11, 12, 13, 14) {};
    private Preferences controls;
    private ControllerMapping mapping = ANDROID;

    @Before
    public void setUp() {
        FakeGdx.install();
        Text.load();
        controls = FakeGdx.preferences("controls");
        controls.clear();
        controls.flush();
        GamepadHandler.GAMEPAD = (Controller) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{Controller.class},
                new InvocationHandler() {
            @Override
            public Object invoke(Object proxy, Method method, Object[] args) {
                if(method.getName().equals("getMapping")) return mapping;
                throw new UnsupportedOperationException(method.getName());
            }
        });
    }

    private static void assertNothingShared() {
        Set<Integer> used = new HashSet<Integer>();
        for(int i = 0; i < 10; i++) used.add(ControllerService.getInput(ControllerService.INPUT_LIST[i]));
        assertEquals("buttons in use", 10, used.size());
    }

    @Test
    public void swapsBothActionsAtOnce() {
        ControllerService.setController("gamepad");
        ControllerService.swapInput("jump", Keys.BUTTON_X);
        assertEquals(Keys.BUTTON_X, ControllerService.getInput("jump"));
        assertEquals(Keys.BUTTON_A, ControllerService.getInput("dash"));
        assertNothingShared();
    }

    @Test
    public void anotherDeviceStartsWithItsOwnButtons() {
        ControllerService.setController("touch");
        ControllerService.setController("gamepad");
        assertEquals(Keys.BUTTON_A, ControllerService.getInput("jump"));
        assertEquals(Keys.DPAD_UP, ControllerService.getInput("up"));
        assertNothingShared();
        ControllerService.swapInput("jump", Keys.BUTTON_R1);
        ControllerService.setController("touch");
        assertEquals(4, ControllerService.getInput("jump"));
        ControllerService.setController("gamepad");
        assertEquals(Keys.BUTTON_R1, ControllerService.getInput("jump"));
    }

    @Test
    public void repairsSharedButtons() {
        controls.putInteger("gamepad.jump", Keys.BUTTON_X);
        controls.putInteger("gamepad.dash", Keys.BUTTON_X);
        controls.flush();
        ControllerService.setController("gamepad");
        assertEquals("dash keeps its usual button", Keys.BUTTON_X, ControllerService.getInput("dash"));
        assertEquals("jump gets its own back", Keys.BUTTON_A, ControllerService.getInput("jump"));
        assertNothingShared();
    }

    @Test
    public void selectIsAButtonLikeAnyOther() {
        ControllerService.setController("gamepad");
        assertEquals("leave", Keys.BUTTON_SELECT, ControllerService.getInput("back"));
        ControllerService.swapInput("jump", Keys.BUTTON_SELECT);
        assertEquals(Keys.BUTTON_SELECT, ControllerService.getInput("jump"));
        assertEquals(Keys.BUTTON_A, ControllerService.getInput("back"));
        assertNothingShared();
    }

    /** Earlier versions saved Android's Back key for leaving, and could swap it with another action. */
    @Test
    public void noActionKeepsAndroidsBackKey() {
        int[][] saves = {{Keys.BUTTON_A, Keys.BUTTON_Y, Keys.BACK}, {Keys.BUTTON_SELECT, Keys.BUTTON_Y, Keys.BACK},
                {Keys.BUTTON_A, Keys.BACK, Keys.BUTTON_Y}};
        int[][] repaired = {{Keys.BUTTON_A, Keys.BUTTON_Y, Keys.BUTTON_SELECT}, {Keys.BUTTON_SELECT, Keys.BUTTON_Y, Keys.BUTTON_A},
                {Keys.BUTTON_A, Keys.BUTTON_SELECT, Keys.BUTTON_Y}};
        String[] actions = {"jump", "switch", "back"};
        for(int save = 0; save < saves.length; save++) {
            controls.clear();
            controls.flush();
            for(int i = 0; i < actions.length; i++) controls.putInteger("gamepad." + actions[i], saves[save][i]);
            controls.flush();
            ControllerService.setController("gamepad");
            for(int i = 0; i < actions.length; i++)
                assertEquals("save " + save + ", " + actions[i], repaired[save][i], ControllerService.getInput(actions[i]));
            assertNothingShared();
        }
    }

    /** A computer's number for Back happens to be the same as that of Android's Back key. */
    @Test
    public void aComputersBackButtonIsKept() {
        mapping = COMPUTER;
        ControllerService.setController("gamepad");
        assertEquals(4, ControllerService.getInput("back"));
        ControllerService.swapInput("jump", 4);
        ControllerService.setController("touch");
        ControllerService.setController("gamepad");
        assertEquals(4, ControllerService.getInput("jump"));
        assertEquals(0, ControllerService.getInput("back"));
        assertEquals("Back", GamepadButtons.getName(COMPUTER, 4));
    }

    @Test
    public void restoresTheUsualButtons() {
        ControllerService.setController("gamepad");
        ControllerService.swapInput("jump", Keys.BUTTON_X);
        ControllerService.swapInput("start", Keys.BUTTON_B);
        ControllerService.restoreDefaults();
        assertEquals(Keys.BUTTON_A, ControllerService.getInput("jump"));
        assertEquals(Keys.BUTTON_START, ControllerService.getInput("start"));
        assertNothingShared();
    }

    @Test
    public void menusAndNamesGoByTheButtonItself() {
        assertEquals(MenuAction.CONFIRM, GamepadButtons.getMenuAction(ANDROID, Keys.BUTTON_A));
        assertEquals(MenuAction.CANCEL, GamepadButtons.getMenuAction(ANDROID, Keys.BUTTON_B));
        assertEquals(MenuAction.CANCEL, GamepadButtons.getMenuAction(ANDROID, Keys.BUTTON_SELECT));
        assertNull(GamepadButtons.getMenuAction(ANDROID, Keys.BUTTON_X));
        assertEquals("X", GamepadButtons.getName(ANDROID, Keys.BUTTON_X));
        assertEquals("L1", GamepadButtons.getName(ANDROID, Keys.BUTTON_L1));
        assertEquals("Select", GamepadButtons.getName(ANDROID, Keys.BUTTON_SELECT));
        assertEquals("Button 188", GamepadButtons.getName(ANDROID, 188));
        assertEquals("Left stick Y", GamepadButtons.getAxisName(ANDROID, 1));
    }
}
