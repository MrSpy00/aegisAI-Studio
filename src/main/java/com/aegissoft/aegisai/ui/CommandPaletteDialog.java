package com.aegissoft.aegisai.ui;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.util.List;

/**
 * Ctrl+K Quick Command Palette inspired by OpenCode / CommandCode / Antigravity workflows.
 */
public class CommandPaletteDialog {
    public record CommandEntry(String command, String description, Runnable action) {
        @Override
        public String toString() {
            return command + "  —  " + description;
        }
    }

    public static void show(Stage owner, ThemeManager.MaterialTheme activeTheme, List<CommandEntry> commands) {
        Stage stage = new Stage();
        stage.initOwner(owner);
        stage.initModality(Modality.WINDOW_MODAL);
        stage.setTitle("Hızlı Komut Paleti (Ctrl+K)");

        VBox root = new VBox(10);
        root.setPadding(new Insets(16));
        root.setPrefSize(560, 380);
        root.getStyleClass().add("m3-card-elevated");

        Label title = new Label("Komut Çalıştır (/brain, /persona, /reflect, /council, /export)");
        title.getStyleClass().add("m3-title-md");

        TextField filterField = new TextField();
        filterField.setPromptText("Komut ara ve Enter'a bas...");

        ObservableList<CommandEntry> filtered = FXCollections.observableArrayList(commands);
        ListView<CommandEntry> listView = new ListView<>(filtered);
        listView.getStyleClass().add("m3-nav-list");
        listView.getSelectionModel().selectFirst();

        filterField.textProperty().addListener((obs, oldV, q) -> {
            String lower = q == null ? "" : q.toLowerCase();
            filtered.setAll(commands.stream()
                .filter(c -> c.command().toLowerCase().contains(lower) || c.description().toLowerCase().contains(lower))
                .toList());
            if (!filtered.isEmpty()) {
                listView.getSelectionModel().selectFirst();
            }
        });

        Runnable executeSelected = () -> {
            CommandEntry selected = listView.getSelectionModel().getSelectedItem();
            if (selected != null) {
                stage.close();
                selected.action().run();
            }
        };

        filterField.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                executeSelected.run();
            } else if (e.getCode() == KeyCode.DOWN) {
                listView.requestFocus();
                listView.getSelectionModel().selectNext();
            } else if (e.getCode() == KeyCode.ESCAPE) {
                stage.close();
            }
        });

        listView.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) {
                executeSelected.run();
            }
        });

        listView.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                executeSelected.run();
            } else if (e.getCode() == KeyCode.ESCAPE) {
                stage.close();
            }
        });

        root.getChildren().addAll(title, filterField, listView);
        Scene scene = new Scene(root);
        scene.getStylesheets().add(CommandPaletteDialog.class.getResource("/styles/material-you-base.css").toExternalForm());
        ThemeManager.applyTheme(root, activeTheme);
        stage.setScene(scene);
        stage.show();
        filterField.requestFocus();
    }
}
