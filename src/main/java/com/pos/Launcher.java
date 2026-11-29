package com.pos;

import com.pos.presentation.MainApp;

/**
 * Plain entry point. JavaFX applications started from a class that extends
 * {@code Application} need the JavaFX modules on the module path; launching through this
 * helper class lets the app run from the classpath (Maven, IDE or a fat jar).
 */
public final class Launcher {
    private Launcher() { }

    public static void main(String[] args) {
        MainApp.main(args);
    }
}
