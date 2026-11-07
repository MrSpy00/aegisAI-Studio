package com.aegissoft.aegisai;

/**
 * Non-Application launcher wrapper so that classpath and fat-JAR executions
 * work seamlessly without requiring JavaFX module-path flags.
 */
public final class Launcher {
    private Launcher() {
    }

    public static void main(String[] args) {
        App.main(args);
    }
}
