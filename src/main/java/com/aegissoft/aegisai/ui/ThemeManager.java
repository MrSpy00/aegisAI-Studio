package com.aegissoft.aegisai.ui;

import javafx.animation.FadeTransition;
import javafx.scene.Parent;
import javafx.util.Duration;

import java.util.List;

public final class ThemeManager {
    public enum MaterialTheme {
        CRIMSON_KRAKEN("Crimson Kraken (Koyu Tonal)", "theme-crimson-kraken"),
        ALABASTER_MONET("Alabaster Monet (Açık Krem)", "theme-alabaster-monet"),
        MIDNIGHT_LAVENDER("Midnight Lavender (Gece İrisi)", "theme-midnight-lavender"),
        SAGE_FOREST("Sage Forest (Organik Zümrüt)", "theme-sage-forest");

        private final String displayName;
        private final String styleClass;

        MaterialTheme(String displayName, String styleClass) {
            this.displayName = displayName;
            this.styleClass = styleClass;
        }

        public String getDisplayName() {
            return displayName;
        }

        public String getStyleClass() {
            return styleClass;
        }

        @Override
        public String toString() {
            return displayName;
        }
    }

    private static final List<String> ALL_THEME_CLASSES = List.of(
        MaterialTheme.CRIMSON_KRAKEN.getStyleClass(),
        MaterialTheme.ALABASTER_MONET.getStyleClass(),
        MaterialTheme.MIDNIGHT_LAVENDER.getStyleClass(),
        MaterialTheme.SAGE_FOREST.getStyleClass()
    );

    private ThemeManager() {
    }

    public static MaterialTheme fromName(String themeName) {
        if (themeName == null || themeName.isBlank()) {
            return MaterialTheme.CRIMSON_KRAKEN;
        }
        try {
            return MaterialTheme.valueOf(themeName.trim().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return MaterialTheme.CRIMSON_KRAKEN;
        }
    }

    public static void applyTheme(Parent root, MaterialTheme theme) {
        applyTheme(root, theme, true);
    }

    public static void applyThemeQuiet(Parent root, MaterialTheme theme) {
        applyTheme(root, theme, false);
    }

    private static void applyTheme(Parent root, MaterialTheme theme, boolean animate) {
        if (root == null || theme == null) {
            return;
        }
        root.getStyleClass().removeAll(ALL_THEME_CLASSES);
        root.getStyleClass().add(theme.getStyleClass());

        if (animate) {
            FadeTransition ft = new FadeTransition(Duration.millis(180), root);
            ft.setFromValue(0.92);
            ft.setToValue(1.0);
            ft.setInterpolator(MotionEngine.M3_STANDARD);
            ft.play();
        }
    }
}
