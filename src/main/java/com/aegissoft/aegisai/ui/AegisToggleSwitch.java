package com.aegissoft.aegisai.ui;

import javafx.animation.TranslateTransition;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.geometry.Pos;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;

import java.util.function.Consumer;

public final class AegisToggleSwitch extends StackPane {
    private final BooleanProperty selected = new SimpleBooleanProperty(false);
    private final Region track = new Region();
    private final Region thumb = new Region();

    public AegisToggleSwitch(boolean initialValue, Consumer<Boolean> onChanged) {
        setMinSize(46, 24);
        setPrefSize(46, 24);
        setMaxSize(46, 24);
        setAlignment(Pos.CENTER_LEFT);

        track.setMinSize(46, 24);
        track.setPrefSize(46, 24);
        track.setMaxSize(46, 24);

        thumb.setMinSize(16, 16);
        thumb.setPrefSize(16, 16);
        thumb.setMaxSize(16, 16);

        getChildren().addAll(track, thumb);

        selected.set(initialValue);
        applyVisualState(initialValue, false);

        selected.addListener((obs, oldVal, newVal) -> {
            applyVisualState(newVal, true);
            if (onChanged != null) {
                onChanged.accept(newVal);
            }
        });

        setOnMouseClicked(e -> setSelected(!isSelected()));
    }

    private void applyVisualState(boolean isOn, boolean animate) {
        track.getStyleClass().removeAll("aegis-toggle-track-on", "aegis-toggle-track-off");
        thumb.getStyleClass().removeAll("aegis-toggle-thumb-on", "aegis-toggle-thumb-off");

        track.getStyleClass().add(isOn ? "aegis-toggle-track-on" : "aegis-toggle-track-off");
        thumb.getStyleClass().add(isOn ? "aegis-toggle-thumb-on" : "aegis-toggle-thumb-off");

        double targetX = isOn ? 25.0 : 5.0;
        if (animate) {
            TranslateTransition tt = new TranslateTransition(Duration.millis(150), thumb);
            tt.setToX(targetX);
            tt.setInterpolator(MotionEngine.M3_STANDARD);
            tt.play();
        } else {
            thumb.setTranslateX(targetX);
        }
    }

    public boolean isSelected() {
        return selected.get();
    }

    public void setSelected(boolean value) {
        selected.set(value);
    }

    public BooleanProperty selectedProperty() {
        return selected;
    }
}
