package com.shdwfghtr.explore.desktop;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** macOS only lets the first thread of a program open a window, and Java runs a program on another one unless it's
 *  started with -XstartOnFirstThread. A double-clicked jar isn't, so the game starts itself once more. */
class MacStarter {
    private static final String RESTARTED = "explore.restarted";

    /** Returns true after running the game in a second Java, so that this one only has to end. */
    static boolean restarted(String[] args) {
        if(!System.getProperty("os.name").toLowerCase(Locale.ROOT).contains("mac")) return false;
        //Java sets this when it was started on the first thread
        String process = ManagementFactory.getRuntimeMXBean().getName().split("@")[0];
        if("1".equals(System.getenv("JAVA_STARTED_ON_FIRST_THREAD_" + process))) return false;
        if(System.getProperty(RESTARTED) != null) return false; //never more than once

        try {
            int result = new ProcessBuilder(command(args)).inheritIO().start().waitFor();
            if(result != 0) System.exit(result);
            return true;
        } catch(IOException e) {
            e.printStackTrace();
        } catch(InterruptedException e) {
            e.printStackTrace();
        }
        return false;
    }

    /** The same program, with the same settings, on the first thread. */
    static List<String> command(String[] args) {
        List<String> command = new ArrayList<String>();
        command.add(System.getProperty("java.home") + "/bin/java");
        command.add("-XstartOnFirstThread");
        command.addAll(ManagementFactory.getRuntimeMXBean().getInputArguments());
        command.add("-D" + RESTARTED + "=true");
        command.add("-cp");
        command.add(System.getProperty("java.class.path"));
        command.add(DesktopLauncher.class.getName());
        command.addAll(Arrays.asList(args));
        return command;
    }
}
