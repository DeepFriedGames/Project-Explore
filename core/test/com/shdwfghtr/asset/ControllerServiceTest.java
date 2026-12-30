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
    private Preferences controls;

    @Before
    public void setUp() {
        FakeGdx.install();
        controls = FakeGdx.preferences("controls");
        controls.clear();
        controls.flush();
        GamepadHandler.GAMEPAD = (Controller) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{Controller.class},
                new InvocationHandler() {
            @Override
            public Object invoke(Object proxy, Method method, Object[] args) {
                if(method.getName().equals("getMapping")) return ANDROID;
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
    public void selectIsTheBackButton() {
        ControllerService.setController("gamepad");
        ControllerService.swapInput("jump", Keys.BUTTON_SELECT);
        assertEquals("jump is on Select", ControllerService.getGamepadButton(Keys.BUTTON_SELECT), ControllerService.getInput("jump"));
        assertEquals("back gets jump's button", Keys.BUTTON_A, ControllerService.getInput("back"));
        assertNothingShared();
    }

    @Test
    public void whatSwapsWithBackIsOnSelect() {
        ControllerService.setController("gamepad");
        ControllerService.swapInput("back", Keys.BUTTON_Y);
        assertEquals(ControllerService.getGamepadButton(Keys.BUTTON_SELECT), ControllerService.getInput("switch"));
        assertEquals(Keys.BUTTON_Y, ControllerService.getInput("back"));
    }

    @Test
    public void repairsSelectSharedWithBack() {
        controls.putInteger("gamepad.jump", Keys.BUTTON_SELECT);
        controls.putInteger("gamepad.back", Keys.BACK);
        controls.flush();
        ControllerService.setController("gamepad");
        assertEquals(Keys.BUTTON_A, ControllerService.getInput("jump"));
        assertEquals(Keys.BACK, ControllerService.getInput("back"));
        assertNothingShared();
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
