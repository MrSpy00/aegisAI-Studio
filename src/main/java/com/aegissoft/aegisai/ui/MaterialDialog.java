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
import javafx.scene.layout.StackPane;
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
        root.getStyleClass().add("m3-dialog-card");
        inheritTheme(owner, root);

        HBox titleBar = buildTitleBar(stage, title != null ? title : "Giriş");

        VBox contentBox = new VBox(12);
        contentBox.setPadding(new Insets(16, 20, 14, 20));

        if (header != null && !header.isBlank()) {
            Label headerLabel = new Label(header);
            headerLabel.getStyleClass().add("m3-title-medium");
            headerLabel.setWrapText(true);
            headerLabel.setMaxWidth(460);
            contentBox.getChildren().add(headerLabel);
        }

        TextField textField = new TextField(defaultValue != null ? defaultValue : "");
        textField.setPromptText(prompt != null ? prompt : "");
        textField.getStyleClass().add("m3-text-field");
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
        root.getStyleClass().add("m3-dialog-card");
        inheritTheme(owner, root);

        HBox titleBar = buildTitleBar(stage, title != null ? title : "Onay");

        VBox contentBox = new VBox(10);
        contentBox.setPadding(new Insets(16, 20, 14, 20));

        HBox headerBox = new HBox(12);
        headerBox.setAlignment(Pos.TOP_LEFT);

        StackPane iconBadge = new StackPane(AegisIcons.styledIcon(AegisIcons.WARNING, 0.85, "m3-icon-warning"));
        iconBadge.setStyle("-fx-background-color: -m3-warning-bg; -fx-background-radius: 999; -fx-min-width: 36px; -fx-pref-width: 36px; -fx-max-width: 36px; -fx-min-height: 36px; -fx-pref-height: 36px; -fx-max-height: 36px;");

        Label headerLabel = new Label(header != null ? header : "Bu işlemi gerçekleştirmek istediğinize emin misiniz?");
        headerLabel.getStyleClass().add("m3-title-medium");
        headerLabel.setWrapText(true);
        headerLabel.setMinHeight(Region.USE_PREF_SIZE);
        headerLabel.setMaxWidth(450);

        headerBox.getChildren().addAll(iconBadge, headerLabel);
        contentBox.getChildren().add(headerBox);

        if (content != null && !content.isBlank()) {
            Label bodyLabel = new Label(content);
            bodyLabel.getStyleClass().add("m3-text-secondary");
            bodyLabel.setStyle("-fx-font-size: 12.5px; -fx-line-spacing: 2.5px;");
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
        root.getStyleClass().add("m3-dialog-card");
        inheritTheme(owner, root);

        HBox titleBar = buildTitleBar(stage, title != null ? title : "Bildirim");

        VBox contentBox = new VBox(12);
        contentBox.setPadding(new Insets(16, 20, 14, 20));

        HBox headerBox = new HBox(12);
        headerBox.setAlignment(Pos.TOP_LEFT);

        String iconPath = switch (type) {
            case WARNING -> AegisIcons.WARNING;
            case ERROR -> AegisIcons.CLOSE;
            default -> AegisIcons.INFO;
        };
        String iconClass = switch (type) {
            case WARNING -> "m3-icon-warning";
            case ERROR -> "m3-icon-danger";
            default -> "m3-icon-primary";
        };
        String badgeBg = switch (type) {
            case WARNING -> "-m3-warning-bg";
            case ERROR -> "-m3-danger-bg";
            default -> "-m3-surface-low";
        };

        StackPane iconBadge = new StackPane(AegisIcons.styledIcon(iconPath, 0.85, iconClass));
        iconBadge.setStyle("-fx-background-color: " + badgeBg + "; -fx-background-radius: 999; -fx-min-width: 36px; -fx-pref-width: 36px; -fx-max-width: 36px; -fx-min-height: 36px; -fx-pref-height: 36px; -fx-max-height: 36px;");

        String rawHeader = header != null ? header : (type == DialogType.ERROR ? "İşlem Hatası Oluştu" : "Bilgi");
        String displayHeader = rawHeader;
        String extraDetail = null;
        if (rawHeader.length() > 140) {
            int splitIdx = rawHeader.indexOf(": {");
            if (splitIdx > 12) {
                displayHeader = rawHeader.substring(0, splitIdx).trim();
                extraDetail = rawHeader.substring(splitIdx + 2).trim();
            } else {
                displayHeader = type == DialogType.ERROR ? "Sağlayıcı Yanıt Hatası" : "Ayrıntılı Bildirim";
                extraDetail = rawHeader;
            }
        }

        Label headerLabel = new Label(displayHeader);
        headerLabel.getStyleClass().add("m3-title-medium");
        headerLabel.setWrapText(true);
        headerLabel.setMinHeight(Region.USE_PREF_SIZE);
        headerLabel.setMaxWidth(450);

        headerBox.getChildren().addAll(iconBadge, headerLabel);
        contentBox.getChildren().add(headerBox);

        String combinedContent;
        if (extraDetail != null && content != null && !content.isBlank()) {
            combinedContent = content + "\n\nTeknik Detay:\n" + extraDetail;
        } else if (extraDetail != null) {
            combinedContent = extraDetail;
        } else {
            combinedContent = content;
        }

        if (combinedContent != null && !combinedContent.isBlank()) {
            Label bodyLabel = new Label(combinedContent);
            bodyLabel.getStyleClass().add("m3-text-secondary");
            bodyLabel.setStyle("-fx-font-size: 12.5px; -fx-line-spacing: 2.5px;");
            bodyLabel.setWrapText(true);
            bodyLabel.setMinHeight(Region.USE_PREF_SIZE);
            bodyLabel.setMaxWidth(470);

            if (combinedContent.length() > 180) {
                ScrollPane scrollPane = new ScrollPane(bodyLabel);
                scrollPane.setStyle("-fx-background-color: transparent; -fx-background-insets: 0; -fx-padding: 0;");
                scrollPane.setFitToWidth(true);
                scrollPane.setMinHeight(72);
                scrollPane.setMaxHeight(200);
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

    private static HBox buildTitleBar(Stage stage, String title) {
        HBox bar = new HBox(10);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.getStyleClass().add("m3-dialog-header");

        KrakenLogoView logo = new KrakenLogoView(18);
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("m3-title-medium");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button closeBtn = new Button();
        closeBtn.getStyleClass().add("m3-close-btn");
        SVGPath closeIcon = AegisIcons.styledIcon(AegisIcons.CLOSE, 0.70);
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
