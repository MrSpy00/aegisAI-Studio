package com.aegissoft.aegisai.ui;

import com.aegissoft.aegisai.model.Persona;
import com.aegissoft.aegisai.model.ProviderProfile;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.SVGPath;
import javafx.stage.Stage;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

public class MainView extends BorderPane {
    private final SidebarPane sidebarPane;
    private final InnerVoicePane innerVoicePane;
    private final ComboBox<ProviderProfile> brainCombo = new ComboBox<>();
    private final ComboBox<String> modelCombo = new ComboBox<>();
    private final ComboBox<Persona> personaCombo = new ComboBox<>();
    private final ComboBox<ThemeManager.MaterialTheme> themeCombo = new ComboBox<>();
    private final Circle statusDot = new Circle(5.0, Color.web("#81C995"));
    private final Label statusLabel = new Label("Hazır");
    private final Timeline breathingPulse;
    private WindowChromeHelper windowChromeHelper;

    private final Button innerVoiceBtn = new Button("İç Ses");
    private final List<String> cachedModelNames = new ArrayList<>();

    private boolean innerVoiceOpen = true;
    private boolean updatingSelectors = false;
    private boolean filteringModel = false;

    public MainView(
        Stage primaryStage,
        SidebarPane sidebarPane,
        ChatPane chatPane,
        InnerVoicePane innerVoicePane,
        Consumer<ProviderProfile> onBrainSelected,
        Consumer<String> onModelSelected,
        Consumer<Persona> onPersonaSelected,
        Runnable onProbeModelsAndHealth,
        Runnable onOpenCouncilRoom,
        Runnable onOpenSettings,
        Runnable onOpenCommandPalette,
        Runnable onWindowClosing,
        Consumer<ThemeManager.MaterialTheme> onThemeSelected
    ) {
        this.sidebarPane = sidebarPane;
        this.innerVoicePane = innerVoicePane;
        this.breathingPulse = MotionEngine.createBreathingPulse(statusDot);

        innerVoicePane.setOnClose(() -> setInnerVoiceVisible(false));

        HBox windowTitleBar = buildWindowTitleBar(
            primaryStage,
            onWindowClosing
        );

        HBox controlBar = buildControlBar(
            onBrainSelected,
            onModelSelected,
            onPersonaSelected,
            onProbeModelsAndHealth,
            onOpenCouncilRoom,
            onOpenSettings,
            onOpenCommandPalette,
            onThemeSelected
        );

        VBox topChrome = new VBox(0, windowTitleBar, controlBar);
        setTop(topChrome);
        setLeft(sidebarPane);
        setCenter(chatPane);
        setRight(innerVoicePane);

        MotionEngine.playSoftEntrance(chatPane, 40);
        MotionEngine.playSoftEntrance(innerVoicePane, 90);
    }

    private HBox buildWindowTitleBar(
        Stage primaryStage,
        Runnable onWindowClosing
    ) {
        HBox bar = new HBox(10);
        bar.getStyleClass().add("window-titlebar");
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(6, 10, 6, 12));

        KrakenLogoView logo = new KrakenLogoView(22);
        Label appTitle = new Label("aegisAI Studio");
        appTitle.getStyleClass().add("window-title-text");
        appTitle.setMinWidth(Region.USE_PREF_SIZE);

        HBox statusPill = new HBox(6, statusDot, statusLabel);
        statusPill.setAlignment(Pos.CENTER_LEFT);
        statusPill.setPadding(new Insets(2, 8, 2, 8));
        statusPill.getStyleClass().add("m3-banner-pill");
        statusLabel.setMinWidth(60);
        statusLabel.setMaxWidth(300);
        statusLabel.setTextOverrun(javafx.scene.control.OverrunStyle.ELLIPSIS);
        HBox.setHgrow(statusPill, Priority.NEVER);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button minBtn = new Button();
        minBtn.getStyleClass().add("window-control-btn");
        SVGPath minIcon = new SVGPath();
        minIcon.setContent("M 0 5 H 10");
        minBtn.setGraphic(minIcon);
        minBtn.setMinWidth(42);
        minBtn.setPrefWidth(42);
        minBtn.setMinHeight(28);
        minBtn.setPrefHeight(28);
        minBtn.setTooltip(new Tooltip("Simge Durumuna Küçült"));
        minBtn.setOnAction(e -> {
            if (primaryStage != null) {
                primaryStage.setIconified(true);
            }
        });

        Button maxRestoreBtn = new Button();
        maxRestoreBtn.getStyleClass().add("window-control-btn");
        SVGPath maxIcon = new SVGPath();
        maxIcon.setContent("M 0.5 0.5 H 9.5 V 9.5 H 0.5 Z");
        maxRestoreBtn.setGraphic(maxIcon);
        maxRestoreBtn.setMinWidth(42);
        maxRestoreBtn.setPrefWidth(42);
        maxRestoreBtn.setMinHeight(28);
        maxRestoreBtn.setPrefHeight(28);
        maxRestoreBtn.setTooltip(new Tooltip("Ekranı Kapla / Geri Yükle"));
        maxRestoreBtn.setOnAction(e -> {
            if (windowChromeHelper != null) {
                windowChromeHelper.toggleMaximize();
            }
        });

        Button closeBtn = new Button();
        closeBtn.getStyleClass().addAll("window-control-btn", "window-close-btn");
        SVGPath closeIcon = new SVGPath();
        closeIcon.setContent("M 0 0 L 9 9 M 9 0 L 0 9");
        closeBtn.setGraphic(closeIcon);
        closeBtn.setMinWidth(44);
        closeBtn.setPrefWidth(44);
        closeBtn.setMinHeight(28);
        closeBtn.setPrefHeight(28);
        closeBtn.setTooltip(new Tooltip("Uygulamayı Kapat"));
        closeBtn.setOnAction(e -> {
            if (onWindowClosing != null) {
                onWindowClosing.run();
            }
            if (primaryStage != null) {
                primaryStage.close();
            }
            Platform.exit();
        });

        HBox windowControls = new HBox(2, minBtn, maxRestoreBtn, closeBtn);
        windowControls.setAlignment(Pos.CENTER_RIGHT);
        windowControls.setMinWidth(Region.USE_PREF_SIZE);

        bar.getChildren().addAll(
            logo,
            appTitle,
            statusPill,
            spacer,
            windowControls
        );

        if (primaryStage != null) {
            this.windowChromeHelper = new WindowChromeHelper(primaryStage, this, bar, maxRestoreBtn);
        }

        return bar;
    }

    private HBox buildControlBar(
        Consumer<ProviderProfile> onBrainSelected,
        Consumer<String> onModelSelected,
        Consumer<Persona> onPersonaSelected,
        Runnable onProbeModelsAndHealth,
        Runnable onOpenCouncilRoom,
        Runnable onOpenSettings,
        Runnable onOpenCommandPalette,
        Consumer<ThemeManager.MaterialTheme> onThemeSelected
    ) {
        HBox bar = new HBox(8);
        bar.getStyleClass().add("m3-top-bar");
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(6, 12, 6, 12));

        Label brainLbl = new Label("Beyin:");
        brainLbl.setMinWidth(Region.USE_PREF_SIZE);

        brainCombo.setPrefWidth(210);
        brainCombo.setMinWidth(160);
        brainCombo.setOnAction(e -> {
            if (!updatingSelectors && brainCombo.getValue() != null) {
                onBrainSelected.accept(brainCombo.getValue());
            }
        });

        Label modelLbl = new Label("Model:");
        modelLbl.setMinWidth(Region.USE_PREF_SIZE);

        modelCombo.setEditable(true);
        modelCombo.setPrefWidth(210);
        modelCombo.setMinWidth(150);
        modelCombo.setOnAction(e -> {
            if (!updatingSelectors && modelCombo.getValue() != null) {
                onModelSelected.accept(modelCombo.getValue());
            }
        });
        modelCombo.getEditor().textProperty().addListener((obs, oldVal, newVal) -> {
            if (updatingSelectors || filteringModel || !modelCombo.getEditor().isFocused()) {
                return;
            }
            filteringModel = true;
            try {
                if (newVal == null || newVal.isBlank()) {
                    if (modelCombo.getItems().size() != cachedModelNames.size()) {
                        modelCombo.setItems(FXCollections.observableArrayList(cachedModelNames));
                    }
                    return;
                }
                String filter = newVal.trim().toLowerCase();
                List<String> matches = new ArrayList<>();
                for (String m : cachedModelNames) {
                    if (m.toLowerCase().contains(filter)) {
                        matches.add(m);
                    }
                }
                if (!matches.isEmpty() && !matches.equals(modelCombo.getItems())) {
                    String currentText = modelCombo.getEditor().getText();
                    int caret = modelCombo.getEditor().getCaretPosition();
                    modelCombo.setItems(FXCollections.observableArrayList(matches));
                    modelCombo.getEditor().setText(currentText);
                    if (caret <= currentText.length()) {
                        modelCombo.getEditor().positionCaret(caret);
                    }
                    if (!modelCombo.isShowing()) {
                        modelCombo.show();
                    }
                }
            } finally {
                filteringModel = false;
            }
        });
        modelCombo.getEditor().setOnAction(e -> {
            String typed = modelCombo.getEditor().getText();
            if (typed != null && !typed.isBlank()) {
                String clean = typed.trim();
                modelCombo.setValue(clean);
                onModelSelected.accept(clean);
            }
        });

        Button probeBtn = new Button("Test");
        probeBtn.setGraphic(AegisIcons.icon(AegisIcons.SPARKLES, 0.72, "#81C995"));
        probeBtn.getStyleClass().add("m3-btn-tonal");
        probeBtn.setMinWidth(Region.USE_PREF_SIZE);
        probeBtn.setTooltip(new Tooltip("Aktif sağlayıcı bağlantısını test et ve gerçek aktif modelleri çek"));
        MotionEngine.attachTactilePhysics(probeBtn);
        probeBtn.setOnAction(e -> onProbeModelsAndHealth.run());

        Label personaLbl = new Label("Persona:");
        personaLbl.setMinWidth(Region.USE_PREF_SIZE);

        personaCombo.setPrefWidth(170);
        personaCombo.setMinWidth(130);
        personaCombo.setOnAction(e -> {
            if (!updatingSelectors && personaCombo.getValue() != null) {
                onPersonaSelected.accept(personaCombo.getValue());
            }
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        innerVoiceBtn.setGraphic(AegisIcons.icon(AegisIcons.BRAIN, 0.78, "#81C995"));
        innerVoiceBtn.getStyleClass().add("m3-btn-tonal");
        innerVoiceBtn.setMinWidth(Region.USE_PREF_SIZE);
        innerVoiceBtn.setTooltip(new Tooltip("İç Ses, Ruh Hali ve Hafıza Panelini Aç/Kapat"));
        MotionEngine.attachTactilePhysics(innerVoiceBtn);
        innerVoiceBtn.setOnAction(e -> {
            innerVoiceOpen = !innerVoiceOpen;
            setInnerVoiceVisible(innerVoiceOpen);
        });

        Button settingsBtn = new Button("Ayarlar");
        settingsBtn.setGraphic(AegisIcons.icon(AegisIcons.SETTINGS, 0.78, "#81C995"));
        settingsBtn.getStyleClass().add("m3-btn-tonal");
        settingsBtn.setMinWidth(Region.USE_PREF_SIZE);
        settingsBtn.setTooltip(new Tooltip("Sistem, Sağlayıcı ve Kriptografik Kasa Ayarları"));
        MotionEngine.attachTactilePhysics(settingsBtn);
        settingsBtn.setOnAction(e -> onOpenSettings.run());

        bar.getChildren().addAll(
            brainLbl, brainCombo,
            modelLbl, modelCombo, probeBtn,
            personaLbl, personaCombo,
            spacer,
            innerVoiceBtn,
            settingsBtn
        );
        return bar;
    }

    public void setSidebarVisible(boolean visible) {
        sidebarPane.setVisible(visible);
        sidebarPane.setManaged(visible);
        setLeft(visible ? sidebarPane : null);
    }

    public void setInnerVoiceVisible(boolean visible) {
        this.innerVoiceOpen = visible;
        innerVoicePane.setVisible(visible);
        innerVoicePane.setManaged(visible);
        setRight(visible ? innerVoicePane : null);
        if (visible) {
            innerVoiceBtn.setStyle("");
            innerVoiceBtn.setTooltip(new Tooltip("İç Ses Panelini Gizle"));
        } else {
            innerVoiceBtn.setStyle("-fx-opacity: 0.65;");
            innerVoiceBtn.setTooltip(new Tooltip("İç Ses Panelini Aç"));
        }
    }

    public void setSelectedTheme(ThemeManager.MaterialTheme theme) {
        updatingSelectors = true;
        try {
            themeCombo.getSelectionModel().select(theme);
        } finally {
            updatingSelectors = false;
        }
    }

    public void populateBrainProfiles(List<ProviderProfile> profiles, String selectedProfileId) {
        populateBrainProfiles(profiles, selectedProfileId, java.util.Collections.emptySet());
    }

    public void populateBrainProfiles(List<ProviderProfile> profiles, String selectedProfileId, java.util.Set<String> readyProfileIds) {
        updatingSelectors = true;
        try {
            brainCombo.setCellFactory(lv -> new ListCell<>() {
                @Override
                protected void updateItem(ProviderProfile item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setText(null);
                        setGraphic(null);
                    } else {
                        boolean ready = readyProfileIds != null && readyProfileIds.contains(item.getId());
                        Label dot = new Label(ready ? "●" : "○");
                        dot.setStyle(ready ? "-fx-text-fill: -m3-success; -fx-font-size: 11px;" : "-fx-text-fill: -m3-text-muted; -fx-font-size: 11px;");
                        Label name = new Label(item.getDisplayName() + (ready ? (item.isLocalEndpoint() ? " [Yerel]" : " [Hazır]") : ""));
                        name.setStyle(ready ? "-fx-font-weight: 700; -fx-text-fill: -m3-text-primary;" : "-fx-text-fill: -m3-text-secondary;");
                        HBox box = new HBox(6, dot, name);
                        box.setAlignment(Pos.CENTER_LEFT);
                        setGraphic(box);
                        setText(null);
                    }
                }
            });
            brainCombo.setButtonCell(new ListCell<>() {
                @Override
                protected void updateItem(ProviderProfile item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setText(null);
                        setGraphic(null);
                    } else {
                        boolean ready = readyProfileIds != null && readyProfileIds.contains(item.getId());
                        Label dot = new Label(ready ? "●" : "○");
                        dot.setStyle(ready ? "-fx-text-fill: -m3-success; -fx-font-size: 11px;" : "-fx-text-fill: -m3-text-muted; -fx-font-size: 11px;");
                        Label name = new Label(item.getDisplayName());
                        name.setStyle(ready ? "-fx-font-weight: 700; -fx-text-fill: -m3-text-primary;" : "-fx-text-fill: -m3-text-secondary;");
                        HBox box = new HBox(6, dot, name);
                        box.setAlignment(Pos.CENTER_LEFT);
                        setGraphic(box);
                        setText(null);
                    }
                }
            });

            brainCombo.setItems(FXCollections.observableArrayList(profiles));
            for (ProviderProfile p : profiles) {
                if (p.getId().equals(selectedProfileId)) {
                    brainCombo.getSelectionModel().select(p);
                    break;
                }
            }
            if (brainCombo.getSelectionModel().getSelectedItem() == null && !profiles.isEmpty()) {
                brainCombo.getSelectionModel().selectFirst();
            }
        } finally {
            updatingSelectors = false;
        }
    }

    public void populateModels(List<String> models, String activeModel) {
        updatingSelectors = true;
        try {
            Set<String> set = new LinkedHashSet<>();
            if (activeModel != null && !activeModel.isBlank()) {
                set.add(activeModel);
            }
            if (models != null) {
                set.addAll(models);
            }
            cachedModelNames.clear();
            cachedModelNames.addAll(set);
            modelCombo.setItems(FXCollections.observableArrayList(cachedModelNames));
            if (activeModel != null && !activeModel.isBlank()) {
                modelCombo.setValue(activeModel);
            } else if (!cachedModelNames.isEmpty()) {
                modelCombo.getSelectionModel().selectFirst();
            }
        } finally {
            updatingSelectors = false;
        }
    }

    public void populatePersonas(List<Persona> personas, String selectedPersonaId) {
        updatingSelectors = true;
        try {
            personaCombo.setItems(FXCollections.observableArrayList(personas));
            for (Persona p : personas) {
                if (p.getId().equals(selectedPersonaId)) {
                    personaCombo.getSelectionModel().select(p);
                    break;
                }
            }
            if (personaCombo.getSelectionModel().getSelectedItem() == null && !personas.isEmpty()) {
                personaCombo.getSelectionModel().selectFirst();
            }
        } finally {
            updatingSelectors = false;
        }
    }

    public void setConnectionStatus(boolean ok, boolean streaming, String message) {
        statusLabel.setText(message);
        if (streaming) {
            statusDot.setFill(Color.web("#FFB3B0"));
            breathingPulse.play();
        } else {
            breathingPulse.stop();
            statusDot.setScaleX(1.0);
            statusDot.setScaleY(1.0);
            statusDot.setOpacity(1.0);
            statusDot.setFill(ok ? Color.web("#81C995") : Color.web("#F28B82"));
        }
    }
}
