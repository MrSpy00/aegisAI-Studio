package com.aegissoft.aegisai;

import com.aegissoft.aegisai.ui.ChatController;
import com.aegissoft.aegisai.ui.KrakenLogoView;
import com.aegissoft.aegisai.ui.MainView;
import com.aegissoft.aegisai.ui.ThemeManager;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.util.Objects;

/**
 * JavaFX Application Entry Point for aegisAI Studio.
 */
public class App extends Application {
    private ChatController controller;

    @Override
    public void start(Stage stage) {
        this.controller = new ChatController(stage);
        MainView root = controller.getMainView();

        Scene scene = new Scene(root, 1420, 860);
        String stylesheet = Objects.requireNonNull(
            getClass().getResource("/styles/material-you-base.css"),
            "Material You stylesheet bulunamadı"
        ).toExternalForm();
        scene.getStylesheets().add(stylesheet);
        ThemeManager.applyTheme(root, ThemeManager.MaterialTheme.CRIMSON_KRAKEN);

        stage.setTitle("aegisAI Studio — Kalıcı Persona Varlığı & Çoklu Beyin Çalışma İstasyonu");
        stage.setMinWidth(1080);
        stage.setMinHeight(680);
        stage.getIcons().addAll(
            KrakenLogoView.createStageIcon(64),
            KrakenLogoView.createStageIcon(128)
        );
        stage.setScene(scene);
        stage.setOnCloseRequest(e -> controller.onApplicationStopping());
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
