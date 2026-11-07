package com.aegissoft.aegisai.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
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

import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

public final class MaterialDialog {

    public enum DialogType {
        INFO,
        WARNING,
        ERROR,
        INPUT,
        CONFIRM
    }

    private MaterialDialog() {
    }

    public static Optional<String> showTextInput(Window owner, String title, String header, String prompt, String defaultValue) {
        AtomicReference<String> result = new AtomicReference<>(null);
        Stage stage = new Stage(StageStyle.TRANSPARENT);
        stage.initModality(Modality.APPLICATION_MODAL);
        if (owner != null) {
            stage.initOwner(owner);
        }
        stage.setTitle(title != null ? title : "aegisAI Studio");
        KrakenLogoView.applyStageIcons(stage);

        VBox root = new VBox(0);
        root.getStyleClass().add("m3-card-elevated");
        root.setStyle("-fx-background-color: -m3-surface; -fx-background-radius: 16px; -fx-border-color: -m3-outline-subtle; -fx-border-radius: 16px; -fx-border-width: 1px; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.55), 24, 0.25, 0, 8);");
        inheritTheme(owner, root);

        HBox titleBar = buildTitleBar(stage, title != null ? title : "Giriş", "✎");

        VBox contentBox = new VBox(12);
        contentBox.setPadding(new Insets(16, 20, 14, 20));

        if (header != null && !header.isBlank()) {
            Label headerLabel = new Label(header);
            headerLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 14px; -fx-text-fill: -m3-text-primary;");
            headerLabel.setWrapText(true);
            headerLabel.setMaxWidth(460);
            contentBox.getChildren().add(headerLabel);
        }

        TextField textField = new TextField(defaultValue != null ? defaultValue : "");
        textField.setPromptText(prompt != null ? prompt : "");
        textField.getStyleClass().add("m3-text-field");
        textField.setStyle("-fx-background-color: -m3-surface-low; -fx-text-fill: -m3-text-primary; -fx-prompt-text-fill: -m3-text-muted; -fx-background-radius: 10px; -fx-border-color: -m3-outline-subtle; -fx-border-radius: 10px; -fx-padding: 9 12 9 12; -fx-font-size: 13px;");
        textField.setPrefWidth(460);
        contentBox.getChildren().add(textField);

        Button cancelBtn = new Button("İptal");
        cancelBtn.getStyleClass().add("m3-btn-tonal");
        MotionEngine.attachTactilePhysics(cancelBtn);
        cancelBtn.setOnAction(e -> stage.close());

        Button saveBtn = new Button("Tamam");
        saveBtn.getStyleClass().add("m3-btn-filled");
        MotionEngine.attachTactilePhysics(saveBtn);
        saveBtn.setOnAction(e -> {
            result.set(textField.getText());
            stage.close();
        });

        HBox buttonBar = new HBox(10, cancelBtn, saveBtn);
        buttonBar.setAlignment(Pos.CENTER_RIGHT);
        buttonBar.setPadding(new Insets(6, 20, 18, 20));

        root.getChildren().addAll(titleBar, contentBox, buttonBar);

        Scene scene = new Scene(root);
        scene.setFill(Color.TRANSPARENT);
        scene.getStylesheets().add(Objects.requireNonNull(MaterialDialog.class.getResource("/styles/material-you-base.css")).toExternalForm());

        scene.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                saveBtn.fire();
            } else if (e.getCode() == KeyCode.ESCAPE) {
                cancelBtn.fire();
            }
        });

        stage.setScene(scene);
        stage.setOnShown(e -> {
            centerOnOwner(stage, owner);
            textField.requestFocus();
            textField.positionCaret(textField.getText().length());
        });

        stage.showAndWait();
        return Optional.ofNullable(result.get());
    }

    public static void showInfo(Window owner, String title, String header, String content) {
        showAlertDialog(owner, DialogType.INFO, title, header, content);
    }

    public static void showWarning(Window owner, String title, String header, String content) {
        showAlertDialog(owner, DialogType.WARNING, title, header, content);
    }

    public static void showError(Window owner, String title, String header, String content) {
        showAlertDialog(owner, DialogType.ERROR, title, header, content);
    }

    public static boolean showConfirm(Window owner, String title, String header, String content) {
        AtomicBoolean confirmed = new AtomicBoolean(false);
        Stage stage = new Stage(StageStyle.TRANSPARENT);
        stage.initModality(Modality.APPLICATION_MODAL);
        if (owner != null) {
            stage.initOwner(owner);
        }
        stage.setTitle(title != null ? title : "Onay — aegisAI Studio");
        KrakenLogoView.applyStageIcons(stage);

        VBox root = new VBox(0);
        root.getStyleClass().add("m3-card-elevated");
        root.setStyle("-fx-background-color: -m3-surface; -fx-background-radius: 16px; -fx-border-color: -m3-outline-subtle; -fx-border-radius: 16px; -fx-border-width: 1px; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.55), 24, 0.25, 0, 8);");
        inheritTheme(owner, root);

        HBox titleBar = buildTitleBar(stage, title != null ? title : "Onay", "?");

        VBox contentBox = new VBox(10);
        contentBox.setPadding(new Insets(16, 20, 14, 20));

        HBox headerBox = new HBox(12);
        headerBox.setAlignment(Pos.CENTER_LEFT);

        Label iconLabel = new Label("?");
        iconLabel.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: -m3-primary; -fx-background-color: -m3-surface-low; -fx-background-radius: 50%; -fx-min-width: 34px; -fx-pref-width: 34px; -fx-min-height: 34px; -fx-pref-height: 34px; -fx-alignment: center;");

        Label headerLabel = new Label(header != null ? header : "Bu işlemi gerçekleştirmek istediğinize emin misiniz?");
        headerLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 14px; -fx-text-fill: -m3-text-primary;");
        headerLabel.setWrapText(true);
        headerLabel.setMaxWidth(440);

        headerBox.getChildren().addAll(iconLabel, headerLabel);
        contentBox.getChildren().add(headerBox);

        if (content != null && !content.isBlank()) {
            Label bodyLabel = new Label(content);
            bodyLabel.setStyle("-fx-text-fill: -m3-text-secondary; -fx-font-size: 12.5px; -fx-line-spacing: 2.5px;");
            bodyLabel.setWrapText(true);
            bodyLabel.setMaxWidth(480);
            contentBox.getChildren().add(bodyLabel);
        }

        Button cancelBtn = new Button("Vazgeç");
        cancelBtn.getStyleClass().add("m3-btn-tonal");
        MotionEngine.attachTactilePhysics(cancelBtn);
        cancelBtn.setOnAction(e -> stage.close());

        Button confirmBtn = new Button("Onayla");
        confirmBtn.getStyleClass().add("m3-btn-filled");
        MotionEngine.attachTactilePhysics(confirmBtn);
        confirmBtn.setOnAction(e -> {
            confirmed.set(true);
            stage.close();
        });

        HBox buttonBar = new HBox(10, cancelBtn, confirmBtn);
        buttonBar.setAlignment(Pos.CENTER_RIGHT);
        buttonBar.setPadding(new Insets(6, 20, 18, 20));

        root.getChildren().addAll(titleBar, contentBox, buttonBar);

        Scene scene = new Scene(root);
        scene.setFill(Color.TRANSPARENT);
        scene.getStylesheets().add(Objects.requireNonNull(MaterialDialog.class.getResource("/styles/material-you-base.css")).toExternalForm());

        scene.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                confirmBtn.fire();
            } else if (e.getCode() == KeyCode.ESCAPE) {
                cancelBtn.fire();
            }
        });

        stage.setScene(scene);
        stage.setOnShown(e -> {
            centerOnOwner(stage, owner);
            confirmBtn.requestFocus();
        });

        stage.showAndWait();
        return confirmed.get();
    }

    private static void showAlertDialog(Window owner, DialogType type, String title, String header, String content) {
        Stage stage = new Stage(StageStyle.TRANSPARENT);
        stage.initModality(Modality.APPLICATION_MODAL);
        if (owner != null) {
            stage.initOwner(owner);
        }
        stage.setTitle(title != null ? title : "aegisAI Studio Bildirim");
        KrakenLogoView.applyStageIcons(stage);

        VBox root = new VBox(0);
        root.getStyleClass().add("m3-card-elevated");
        root.setStyle("-fx-background-color: -m3-surface; -fx-background-radius: 16px; -fx-border-color: -m3-outline-subtle; -fx-border-radius: 16px; -fx-border-width: 1px; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.55), 24, 0.25, 0, 8);");
        inheritTheme(owner, root);

        String glyph = switch (type) {
            case INFO -> "ℹ";
            case WARNING -> "⚠";
            case ERROR -> "✖";
            default -> "●";
        };
        String glyphColor = switch (type) {
            case INFO -> "-m3-primary";
            case WARNING -> "#F59E0B";
            case ERROR -> "#EF4444";
            default -> "-m3-primary";
        };

        HBox titleBar = buildTitleBar(stage, title != null ? title : "Bildirim", glyph);

        VBox contentBox = new VBox(12);
        contentBox.setPadding(new Insets(16, 20, 14, 20));

        HBox headerBox = new HBox(12);
        headerBox.setAlignment(Pos.CENTER_LEFT);

        Label iconBadge = new Label(glyph);
        iconBadge.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: " + glyphColor + "; -fx-background-color: -m3-surface-low; -fx-background-radius: 50%; -fx-min-width: 32px; -fx-pref-width: 32px; -fx-min-height: 32px; -fx-pref-height: 32px; -fx-alignment: center;");

        Label headerLabel = new Label(header != null ? header : (type == DialogType.ERROR ? "İşlem Hatası Oluştu" : "Bilgi"));
        headerLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 14px; -fx-text-fill: -m3-text-primary;");
        headerLabel.setWrapText(true);
        headerLabel.setMaxWidth(440);

        headerBox.getChildren().addAll(iconBadge, headerLabel);
        contentBox.getChildren().add(headerBox);

        if (content != null && !content.isBlank()) {
            Label bodyLabel = new Label(content);
            bodyLabel.setStyle("-fx-text-fill: -m3-text-secondary; -fx-font-size: 12.5px; -fx-line-spacing: 2.5px;");
            bodyLabel.setWrapText(true);
            bodyLabel.setMaxWidth(480);

            if (content.length() > 240) {
                ScrollPane scrollPane = new ScrollPane(bodyLabel);
                scrollPane.setStyle("-fx-background-color: transparent; -fx-background-insets: 0; -fx-padding: 0;");
                scrollPane.setFitToWidth(true);
                scrollPane.setMaxHeight(180);
                contentBox.getChildren().add(scrollPane);
            } else {
                contentBox.getChildren().add(bodyLabel);
            }
        }

        Button okBtn = new Button("Tamam");
        okBtn.getStyleClass().add("m3-btn-filled");
        MotionEngine.attachTactilePhysics(okBtn);
        okBtn.setOnAction(e -> stage.close());

        HBox buttonBar = new HBox(10, okBtn);
        buttonBar.setAlignment(Pos.CENTER_RIGHT);
        buttonBar.setPadding(new Insets(6, 20, 18, 20));

        root.getChildren().addAll(titleBar, contentBox, buttonBar);

        Scene scene = new Scene(root);
        scene.setFill(Color.TRANSPARENT);
        scene.getStylesheets().add(Objects.requireNonNull(MaterialDialog.class.getResource("/styles/material-you-base.css")).toExternalForm());

        scene.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER || e.getCode() == KeyCode.ESCAPE) {
                stage.close();
            }
        });

        stage.setScene(scene);
        stage.setOnShown(e -> {
            centerOnOwner(stage, owner);
            okBtn.requestFocus();
        });

        stage.showAndWait();
    }

    private static HBox buildTitleBar(Stage stage, String title, String glyph) {
        HBox bar = new HBox(10);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(8, 12, 8, 14));
        bar.setStyle("-fx-background-color: -m3-surface-low; -fx-background-radius: 16px 16px 0 0; -fx-border-color: transparent transparent -m3-outline-subtle transparent; -fx-border-width: 0 0 1 0;");

        KrakenLogoView logo = new KrakenLogoView(18);
        Label titleLabel = new Label(title);
        titleLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 13px; -fx-text-fill: -m3-text-primary;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button closeBtn = new Button();
        closeBtn.getStyleClass().addAll("window-control-btn", "window-close-btn");
        SVGPath closeIcon = new SVGPath();
        closeIcon.setContent("M 0 0 L 8 8 M 8 0 L 0 8");
        closeIcon.setStyle("-fx-stroke: -m3-text-secondary; -fx-stroke-width: 1.3px; -fx-fill: transparent;");
        closeBtn.setGraphic(closeIcon);
        closeBtn.setOnAction(e -> stage.close());

        bar.getChildren().addAll(logo, titleLabel, spacer, closeBtn);

        final double[] dragOffset = new double[2];
        bar.addEventFilter(MouseEvent.MOUSE_PRESSED, e -> {
            dragOffset[0] = e.getScreenX() - stage.getX();
            dragOffset[1] = e.getScreenY() - stage.getY();
        });
        bar.addEventFilter(MouseEvent.MOUSE_DRAGGED, e -> {
            stage.setX(e.getScreenX() - dragOffset[0]);
            stage.setY(e.getScreenY() - dragOffset[1]);
        });

        return bar;
    }

    private static void inheritTheme(Window owner, Region target) {
        if (owner != null && owner.getScene() != null && owner.getScene().getRoot() != null) {
            for (String sc : owner.getScene().getRoot().getStyleClass()) {
                if (sc.startsWith("theme-")) {
                    target.getStyleClass().add(sc);
                    return;
                }
            }
        }
        target.getStyleClass().add("theme-crimson-kraken");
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
