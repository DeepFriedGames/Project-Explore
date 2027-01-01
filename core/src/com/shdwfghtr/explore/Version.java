package com.shdwfghtr.explore;

import java.io.IOException;
import java.io.InputStream;
import java.util.Scanner;

/** Which version of the game this is, such as 0.1.0, so that a report of a problem can name it.
 *  GitHub's Release workflow chooses the number, and the build writes it into version.txt. */
public class Version {
    private static final String NUMBER = read();

    public static String get() {
        return NUMBER;
    }

    private static String read() {
        try(InputStream file = Version.class.getResourceAsStream("/version.txt")) {
            if(file != null) return new Scanner(file, "UTF-8").next();
        } catch(IOException e) {
            e.printStackTrace();
        }
        return "?"; //not built by Gradle
    }
}
