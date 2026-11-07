package com.aegissoft.aegisai;

import com.aegissoft.aegisai.ui.ChatController;
import com.aegissoft.aegisai.ui.KrakenLogoView;
import com.aegissoft.aegisai.ui.MainView;
import com.aegissoft.aegisai.ui.ThemeManager;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import java.util.Objects;

public class App extends Application {
    private ChatController controller;

    @Override
    public void start(Stage stage) {
        stage.initStyle(StageStyle.UNDECORATED);
        KrakenLogoView.applyStageIcons(stage);

        this.controller = new ChatController(stage);
        MainView root = controller.getMainView();

        Scene scene = new Scene(root, 1480, 900);
        String stylesheet = Objects.requireNonNull(
            getClass().getResource("/styles/material-you-base.css"),
            "Material You stylesheet bulunamadı"
        ).toExternalForm();
        scene.getStylesheets().add(stylesheet);
        ThemeManager.applyTheme(root, controller.getActiveTheme());

        scene.getAccelerators().put(
            new KeyCodeCombination(KeyCode.K, KeyCombination.CONTROL_DOWN),
            controller::openCommandPalette
        );
        scene.getAccelerators().put(
            new KeyCodeCombination(KeyCode.COMMA, KeyCombination.CONTROL_DOWN),
            controller::openSettingsDialog
        );
        scene.getAccelerators().put(
            new KeyCodeCombination(KeyCode.N, KeyCombination.CONTROL_DOWN),
            controller::createNewConversation
        );

        stage.setTitle("aegisAI Studio — Kalıcı Persona Varlığı & Çoklu Beyin Çalışma İstasyonu");
        stage.setMinWidth(1160);
        stage.setMinHeight(720);
        stage.setScene(scene);
        stage.setOnCloseRequest(e -> controller.onApplicationStopping());
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
