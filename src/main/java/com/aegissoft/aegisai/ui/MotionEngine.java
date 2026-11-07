package com.aegissoft.aegisai.ui;

import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.ParallelTransition;
import javafx.animation.ScaleTransition;
import javafx.animation.Timeline;
import javafx.animation.TranslateTransition;
import javafx.scene.Node;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.Region;
import javafx.util.Duration;

/**
 * Material You (M3) Fluid Motion Engine.
 * Uses Material Design 3 emphasized and standard cubic-bezier spline interpolators
 * for buttery-smooth 60 FPS entrance transitions, tactile button physics, and live gauge animations.
 */
public final class MotionEngine {
    public static final Interpolator M3_EMPHASIZED_DECELERATE = Interpolator.SPLINE(0.05, 0.7, 0.1, 1.0);
    public static final Interpolator M3_STANDARD = Interpolator.SPLINE(0.2, 0.0, 0.0, 1.0);

    private MotionEngine() {
    }

    /**
     * Smoothly slides and fades a component into view using M3 emphasized deceleration.
     */
    public static void playSoftEntrance(Node node, int delayMs) {
        if (node == null) {
            return;
        }
        node.setOpacity(0.0);
        node.setTranslateY(10.0);

        FadeTransition fade = new FadeTransition(Duration.millis(260), node);
        fade.setFromValue(0.0);
        fade.setToValue(1.0);
        fade.setInterpolator(M3_EMPHASIZED_DECELERATE);

        TranslateTransition slide = new TranslateTransition(Duration.millis(260), node);
        slide.setFromY(10.0);
        slide.setToY(0.0);
        slide.setInterpolator(M3_EMPHASIZED_DECELERATE);

        ParallelTransition pt = new ParallelTransition(fade, slide);
        if (delayMs > 0) {
            pt.setDelay(Duration.millis(delayMs));
        }
        pt.play();
    }

    /**
     * Attaches tactile spring-like hover and press scaling to interactive buttons and pills.
     */
    public static void attachTactilePhysics(Node node) {
        if (node == null) {
            return;
        }
        node.setOnMouseEntered(e -> scaleTo(node, 1.025, 140));
        node.setOnMouseExited(e -> scaleTo(node, 1.0, 160));
        node.setOnMousePressed(e -> scaleTo(node, 0.965, 90));
        node.setOnMouseReleased(e -> scaleTo(node, 1.02, 140));
    }

    /**
     * Smoothly tweens a ProgressBar (e.g., Mood / Confidence gauge) to a new target value.
     */
    public static void animateProgress(ProgressBar bar, double targetValue) {
        if (bar == null) {
            return;
        }
        double clamped = Math.max(0.0, Math.min(1.0, targetValue));
        Timeline timeline = new Timeline(
            new KeyFrame(
                Duration.millis(380),
                new KeyValue(bar.progressProperty(), clamped, M3_EMPHASIZED_DECELERATE)
            )
        );
        timeline.play();
    }

    /**
     * Smoothly opens or collapses a side drawer panel.
     */
    public static void animateDrawerWidth(Region drawer, boolean open, double expandedWidth) {
        if (drawer == null) {
            return;
        }
        if (open) {
            drawer.setManaged(true);
            drawer.setVisible(true);
            Timeline tl = new Timeline(
                new KeyFrame(Duration.millis(260),
                    new KeyValue(drawer.prefWidthProperty(), expandedWidth, M3_EMPHASIZED_DECELERATE),
                    new KeyValue(drawer.opacityProperty(), 1.0, M3_EMPHASIZED_DECELERATE)
                )
            );
            tl.play();
        } else {
            Timeline tl = new Timeline(
                new KeyFrame(Duration.millis(220),
                    new KeyValue(drawer.prefWidthProperty(), 0.0, M3_STANDARD),
                    new KeyValue(drawer.opacityProperty(), 0.0, M3_STANDARD)
                )
            );
            tl.setOnFinished(e -> {
                drawer.setVisible(false);
                drawer.setManaged(false);
            });
            tl.play();
        }
    }

    /**
     * Creates a gentle breathing animation for active streaming indicators.
     */
    public static Timeline createBreathingPulse(Node indicator) {
        Timeline pulse = new Timeline(
            new KeyFrame(Duration.ZERO,
                new KeyValue(indicator.scaleXProperty(), 1.0, M3_STANDARD),
                new KeyValue(indicator.scaleYProperty(), 1.0, M3_STANDARD),
                new KeyValue(indicator.opacityProperty(), 0.95, M3_STANDARD)
            ),
            new KeyFrame(Duration.millis(700),
                new KeyValue(indicator.scaleXProperty(), 1.25, M3_STANDARD),
                new KeyValue(indicator.scaleYProperty(), 1.25, M3_STANDARD),
                new KeyValue(indicator.opacityProperty(), 0.45, M3_STANDARD)
            )
        );
        pulse.setAutoReverse(true);
        pulse.setCycleCount(Timeline.INDEFINITE);
        return pulse;
    }

    private static void scaleTo(Node node, double target, int durationMs) {
        ScaleTransition st = new ScaleTransition(Duration.millis(durationMs), node);
        st.setToX(target);
        st.setToY(target);
        st.setInterpolator(M3_STANDARD);
        st.play();
    }
}
