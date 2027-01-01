package com.shdwfghtr.explore.desktop;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.shdwfghtr.asset.UserInterfaceService;
import com.shdwfghtr.explore.Cheats;
import com.shdwfghtr.explore.DesktopServices;
import com.shdwfghtr.explore.GdxGame;
import com.shdwfghtr.explore.Version;

import org.lwjgl.glfw.GLFW;

import java.util.Arrays;
import java.util.Locale;

class DesktopLauncher {
	/** The window is this many times the size of the camera, on a screen at 100%. */
	private static final int SCALE = 3;

	public static void main (String[] arg) {
		if(MacStarter.restarted(arg)) return;

		Cheats.available = Arrays.asList(arg).contains("cheats");
		Cheats.generatedRooms = Arrays.asList(arg).contains("newrooms"); //does nothing without "cheats"
		Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
		config.setTitle("Project Explore " + Version.get());
		config.setWindowIcon(Files.FileType.Internal, "icon/icon48.png", "icon/icon96.png");
		config.setForegroundFPS(60);
		UserInterfaceService.windowScale = chooseScale();
		config.setWindowedMode(UserInterfaceService.CAM_WIDTH * UserInterfaceService.windowScale,
				UserInterfaceService.CAM_HEIGHT * UserInterfaceService.windowScale);
		config.setWindowSizeLimits(UserInterfaceService.SMALLEST_WIDTH, UserInterfaceService.SMALLEST_HEIGHT, -1, -1); //-1: no limit
		//the saves stay where the game has always kept them: the .prefs folder in the player's own folder
		new Lwjgl3Application(new GdxGame(new DesktopServices()), config);
	}

	/** On Windows and Linux, a window is measured in the screen's own dots, so on a screen set to 150% or 200% it has
	 *  to be that much larger to look the same size. macOS takes care of this itself. */
	private static int chooseScale() {
		Graphics.DisplayMode screen = Lwjgl3ApplicationConfiguration.getDisplayMode(); //also starts GLFW
		if(System.getProperty("os.name").toLowerCase(Locale.ROOT).contains("mac")) return SCALE;

		float[] x = new float[1], y = new float[1];
		GLFW.glfwGetMonitorContentScale(GLFW.glfwGetPrimaryMonitor(), x, y);
		int scale = Math.round(SCALE * Math.max(x[0], 1));
		//never larger than the screen
		while(scale > SCALE && (UserInterfaceService.CAM_WIDTH * scale > screen.width
				|| UserInterfaceService.CAM_HEIGHT * scale > screen.height * 0.9f))
			scale--;
		return scale;
	}
}
