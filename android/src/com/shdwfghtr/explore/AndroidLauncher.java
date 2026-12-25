package com.shdwfghtr.explore;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.Display;
import android.view.WindowManager;

import com.badlogic.gdx.backends.android.AndroidApplication;
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration;

public class AndroidLauncher extends AndroidApplication implements ActionResolver {
	@Override
	protected void onCreate (Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		if (BuildConfig.DEBUG) reportCrashes();
		preferSixtyHertz();
		Cheats.available = BuildConfig.DEBUG;
		AndroidApplicationConfiguration config = new AndroidApplicationConfiguration();
		initialize(new SixtyFpsGame(this), config);
	}

	/**
	 * The game moves everything a fixed distance per frame (#5), so a 120 Hz phone would play it at
	 * double speed. Wait for each frame's turn until movement uses the time that passed.
	 */
	private static class SixtyFpsGame extends GdxGame {
		private static final long FRAME = 16400000L; // nanoseconds; a little under 1/60 s, so 60 Hz screens never wait
		private long last = 0;

		SixtyFpsGame(ActionResolver resolver) { super(resolver); }

		@Override
		public void render() {
			long wait = last + FRAME - System.nanoTime();
			if (wait > 0 && wait <= FRAME) {
				try { Thread.sleep(wait / 1000000L, (int) (wait % 1000000L)); }
				catch (InterruptedException e) { Thread.currentThread().interrupt(); }
			}
			last = System.nanoTime();
			super.render();
		}
	}

	/** Asks the screen to run at 60 Hz, which is smoother than waiting. The phone may say no. */
	private void preferSixtyHertz() {
		if (Build.VERSION.SDK_INT < 23) return;
		Display.Mode now = getWindowManager().getDefaultDisplay().getMode();
		for (Display.Mode mode : getWindowManager().getDefaultDisplay().getSupportedModes()) {
			if (Math.abs(mode.getRefreshRate() - 60) > 1 || mode.getPhysicalWidth() != now.getPhysicalWidth()
					|| mode.getPhysicalHeight() != now.getPhysicalHeight()) continue;
			WindowManager.LayoutParams params = getWindow().getAttributes();
			params.preferredDisplayModeId = mode.getModeId();
			getWindow().setAttributes(params);
			return;
		}
	}

	/** Test builds only: remembers a crash, and offers to share it the next time the game opens. Sends nothing by itself. */
	private void reportCrashes() {
		final SharedPreferences saved = getSharedPreferences("crash", Context.MODE_PRIVATE);
		final String crash = saved.getString("text", null);
		if (crash != null) {
			saved.edit().remove("text").apply();
			new AlertDialog.Builder(this).setTitle("The game crashed last time")
					.setMessage(crash.length() > 1500 ? crash.substring(0, 1500) + "..." : crash)
					.setPositiveButton("Share", new DialogInterface.OnClickListener() {
						@Override
						public void onClick(DialogInterface dialog, int which) {
							startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain")
									.putExtra(Intent.EXTRA_TEXT, crash), "Share crash report"));
						}
					}).setNegativeButton("Close", null).show();
		}
		final Thread.UncaughtExceptionHandler usual = Thread.getDefaultUncaughtExceptionHandler();
		Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
			@Override
			public void uncaughtException(Thread thread, Throwable error) {
				String text = "Android " + Build.VERSION.RELEASE + ", " + Build.MODEL + "\n" + Log.getStackTraceString(error);
				saved.edit().putString("text", text.length() > 8000 ? text.substring(0, 8000) : text).commit();
				if (usual != null) usual.uncaughtException(thread, error);
			}
		});
	}

	@Override
	public void signIn() {

	}

	@Override
	public void signOut() {

	}

	@Override
	public void rateGame() {

	}

	@Override
	public void submitScore(long score) {

	}

	@Override
	public void unlockAchievement(String id) {

	}

	@Override
	public void showScores() {

	}

	@Override
	public void showAchievements() {

	}

	@Override
	public boolean isSignedIn() {
		return false;
	}
}
