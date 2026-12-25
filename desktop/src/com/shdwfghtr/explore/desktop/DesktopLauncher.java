package com.shdwfghtr.explore.desktop;

import com.badlogic.gdx.backends.lwjgl.LwjglApplication;
import com.badlogic.gdx.backends.lwjgl.LwjglApplicationConfiguration;
import com.shdwfghtr.asset.UserInterfaceService;
import com.shdwfghtr.explore.Cheats;
import com.shdwfghtr.explore.DesktopServices;
import com.shdwfghtr.explore.GdxGame;

import java.util.Arrays;

class DesktopLauncher {
	public static void main (String[] arg) {
		Cheats.available = Arrays.asList(arg).contains("cheats");
		Cheats.generatedRooms = Arrays.asList(arg).contains("newrooms"); //does nothing without "cheats"
		LwjglApplicationConfiguration config = new LwjglApplicationConfiguration();
		int scale = 3;
		config.width = UserInterfaceService.CAM_WIDTH * scale;
		config.height = UserInterfaceService.CAM_HEIGHT * scale;
		new LwjglApplication(new GdxGame(new DesktopServices()), config);
	}
}
