package com.aegissoft.aegisai.ui;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;

import java.util.List;
import java.util.Objects;

public class CommandPaletteDialog {
    public record CommandEntry(String command, String description, Runnable action) {
        @Override
        public String toString() {
            return command + "  —  " + description;
        }
    }

    public static void show(Stage owner, ThemeManager.MaterialTheme activeTheme, List<CommandEntry> commands) {
        Stage stage = new Stage(StageStyle.TRANSPARENT);
        if (owner != null) {
            stage.initOwner(owner);
        }
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.setTitle("Hızlı Komut Paleti (Ctrl+K)");
        KrakenLogoView.applyStageIcons(stage);

        VBox root = new VBox(0);
        root.getStyleClass().addAll("root", "m3-card-elevated");
        root.setStyle("-fx-background-color: -m3-surface; -fx-background-radius: 16px; -fx-border-color: -m3-outline-subtle; -fx-border-radius: 16px; -fx-border-width: 1px; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.60), 24, 0.25, 0, 8);");
        if (activeTheme != null) {
            ThemeManager.applyTheme(root, activeTheme);
        }

        HBox titleBar = new HBox(10);
        titleBar.setAlignment(Pos.CENTER_LEFT);
        titleBar.setPadding(new Insets(10, 14, 10, 14));
        titleBar.setStyle("-fx-background-color: -m3-surface-low; -fx-background-radius: 16px 16px 0 0; -fx-border-color: transparent transparent -m3-outline-subtle transparent; -fx-border-width: 0 0 1 0;");

        KrakenLogoView logo = new KrakenLogoView(20);
        Label titleLabel = new Label("Hızlı Komut Paleti");
        titleLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 13.5px; -fx-text-fill: -m3-text-primary;");

        Label shortcutBadge = new Label("Ctrl+K");
        shortcutBadge.setStyle("-fx-background-color: -m3-surface-high; -fx-text-fill: -m3-primary; -fx-background-radius: 6px; -fx-padding: 2 6 2 6; -fx-font-size: 11px; -fx-font-weight: bold;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button closeBtn = new Button();
        closeBtn.getStyleClass().addAll("window-control-btn", "window-close-btn");
        SVGPath closeIcon = new SVGPath();
        closeIcon.setContent("M 0 0 L 8 8 M 8 0 L 0 8");
        closeIcon.setStyle("-fx-stroke: -m3-text-secondary; -fx-stroke-width: 1.3px; -fx-fill: transparent;");
        closeBtn.setGraphic(closeIcon);
        closeBtn.setOnAction(e -> stage.close());

        titleBar.getChildren().addAll(logo, titleLabel, shortcutBadge, spacer, closeBtn);

        final double[] dragOffset = new double[2];
        titleBar.addEventFilter(MouseEvent.MOUSE_PRESSED, e -> {
            dragOffset[0] = e.getScreenX() - stage.getX();
            dragOffset[1] = e.getScreenY() - stage.getY();
        });
        titleBar.addEventFilter(MouseEvent.MOUSE_DRAGGED, e -> {
            stage.setX(e.getScreenX() - dragOffset[0]);
            stage.setY(e.getScreenY() - dragOffset[1]);
        });

        VBox contentBox = new VBox(10);
        contentBox.setPadding(new Insets(14, 16, 10, 16));

        TextField filterField = new TextField();
        filterField.setPromptText("Komut ara (/settings, /probe, /reflect, /council)...");
        filterField.setStyle("-fx-background-color: -m3-surface-low; -fx-text-fill: -m3-text-primary; -fx-prompt-text-fill: -m3-text-muted; -fx-background-radius: 10px; -fx-border-color: -m3-outline-subtle; -fx-border-radius: 10px; -fx-padding: 9 12 9 12; -fx-font-size: 13.5px;");

        ObservableList<CommandEntry> filtered = FXCollections.observableArrayList(commands);
        ListView<CommandEntry> listView = new ListView<>(filtered);
        listView.setStyle("-fx-background-color: transparent; -fx-background-insets: 0; -fx-padding: 2;");
        listView.getStyleClass().add("m3-nav-list");
        VBox.setVgrow(listView, Priority.ALWAYS);

        listView.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(CommandEntry item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                    setStyle("-fx-background-color: transparent;");
                } else {
                    HBox row = new HBox(12);
                    row.setAlignment(Pos.CENTER_LEFT);
                    row.setPadding(new Insets(6, 10, 6, 10));

                    Label cmdLabel = new Label(item.command());
                    cmdLabel.setStyle("-fx-font-family: 'Consolas', 'Courier New', monospace; -fx-font-weight: bold; -fx-text-fill: -m3-primary; -fx-background-color: -m3-surface-low; -fx-background-radius: 6px; -fx-padding: 3 8 3 8; -fx-font-size: 12.5px;");

                    Label descLabel = new Label(item.description());
                    descLabel.setStyle("-fx-text-fill: -m3-text-primary; -fx-font-size: 12.5px;");
                    HBox.setHgrow(descLabel, Priority.ALWAYS);

                    row.getChildren().addAll(cmdLabel, descLabel);
                    setGraphic(row);
                    setText(null);
                }
            }
        });

        if (!filtered.isEmpty()) {
            listView.getSelectionModel().selectFirst();
        }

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
            if (e.getClickCount() >= 1) {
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

        HBox footerBar = new HBox(8);
        footerBar.setPadding(new Insets(6, 16, 12, 16));
        footerBar.setAlignment(Pos.CENTER_RIGHT);

        Label hints = new Label("↑↓ Gezin  ·  Enter Çalıştır  ·  Esc Kapat");
        hints.setStyle("-fx-text-fill: -m3-text-muted; -fx-font-size: 11px;");
        footerBar.getChildren().add(hints);

        contentBox.getChildren().addAll(filterField, listView);
        VBox.setVgrow(contentBox, Priority.ALWAYS);

        root.getChildren().addAll(titleBar, contentBox, footerBar);

        Scene scene = new Scene(root, 620, 440);
        scene.setFill(Color.TRANSPARENT);
        scene.getStylesheets().add(Objects.requireNonNull(CommandPaletteDialog.class.getResource("/styles/material-you-base.css")).toExternalForm());

        scene.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ESCAPE) {
                stage.close();
            }
        });

        stage.setScene(scene);
        stage.setOnShown(e -> {
            centerOnOwner(stage, owner);
            filterField.requestFocus();
        });
        stage.show();
    }

    private static void centerOnOwner(Stage stage, Window owner) {
        if (owner != null && owner.isShowing()) {
            double x = owner.getX() + (owner.getWidth() - stage.getWidth()) / 2.0;
            double y = owner.getY() + (owner.getHeight() - stage.getHeight()) / 2.0;
            stage.setX(Math.max(10, x));
            stage.setY(Math.max(10, y));
        } else {
            stage.centerOnScreen();
        }
    }
}
