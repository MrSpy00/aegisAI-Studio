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
    private final Circle statusDot = new Circle(5.0);
    private final Label statusLabel = new Label("Hazır");
    private final Timeline breathingPulse;
    private WindowChromeHelper windowChromeHelper;

    private final Button innerVoiceBtn = new Button("İç Ses");
    private final List<String> cachedModelNames = new ArrayList<>();

    private boolean innerVoiceOpen = true;
    private boolean sidebarOpen = true;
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
        this.statusDot.getStyleClass().addAll("m3-status-dot", "m3-status-ready");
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

        Button sidebarToggleBtn = new Button();
        sidebarToggleBtn.setGraphic(AegisIcons.styledIcon(AegisIcons.SIDEBAR_TOGGLE, 0.75));
        sidebarToggleBtn.getStyleClass().add("m3-btn-tonal");
        sidebarToggleBtn.setMinWidth(Region.USE_PREF_SIZE);
        sidebarToggleBtn.setTooltip(new Tooltip("Kenar Çubuğunu Aç/Kapat (Ctrl+B)"));
        MotionEngine.attachTactilePhysics(sidebarToggleBtn);
        sidebarToggleBtn.setOnAction(e -> toggleSidebar());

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
        probeBtn.setGraphic(AegisIcons.styledIcon(AegisIcons.SPARKLES, 0.72, "m3-icon-primary"));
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

        Button cmdPaletteBtn = new Button();
        cmdPaletteBtn.setGraphic(AegisIcons.styledIcon(AegisIcons.SEARCH, 0.72));
        cmdPaletteBtn.getStyleClass().add("m3-btn-tonal");
        cmdPaletteBtn.setMinWidth(Region.USE_PREF_SIZE);
        cmdPaletteBtn.setTooltip(new Tooltip("Komut Paleti (Ctrl+K)"));
        MotionEngine.attachTactilePhysics(cmdPaletteBtn);
        cmdPaletteBtn.setOnAction(e -> onOpenCommandPalette.run());

        Button councilBtn = new Button("Konsey");
        councilBtn.setGraphic(AegisIcons.styledIcon(AegisIcons.COUNCIL, 0.75, "m3-icon-tertiary"));
        councilBtn.getStyleClass().add("m3-btn-tonal");
        councilBtn.setMinWidth(Region.USE_PREF_SIZE);
        councilBtn.setTooltip(new Tooltip("Çoklu Persona Konsey Odası"));
        MotionEngine.attachTactilePhysics(councilBtn);
        councilBtn.setOnAction(e -> onOpenCouncilRoom.run());

        innerVoiceBtn.setGraphic(AegisIcons.styledIcon(AegisIcons.BRAIN, 0.78, "m3-icon-primary"));
        innerVoiceBtn.getStyleClass().add("m3-btn-tonal");
        innerVoiceBtn.setMinWidth(Region.USE_PREF_SIZE);
        innerVoiceBtn.setTooltip(new Tooltip("İç Ses, Ruh Hali ve Hafıza Panelini Aç/Kapat"));
        MotionEngine.attachTactilePhysics(innerVoiceBtn);
        innerVoiceBtn.setOnAction(e -> toggleInnerVoice());

        Button settingsBtn = new Button("Ayarlar");
        settingsBtn.setGraphic(AegisIcons.styledIcon(AegisIcons.SETTINGS, 0.78, "m3-icon-primary"));
        settingsBtn.getStyleClass().add("m3-btn-tonal");
        settingsBtn.setMinWidth(Region.USE_PREF_SIZE);
        settingsBtn.setTooltip(new Tooltip("Sistem, Sağlayıcı ve Kriptografik Kasa Ayarları (Ctrl+,)"));
        MotionEngine.attachTactilePhysics(settingsBtn);
        settingsBtn.setOnAction(e -> onOpenSettings.run());

        bar.getChildren().addAll(
            sidebarToggleBtn,
            brainLbl, brainCombo,
            modelLbl, modelCombo, probeBtn,
            personaLbl, personaCombo,
            spacer,
            cmdPaletteBtn,
            councilBtn,
            innerVoiceBtn,
            settingsBtn
        );
        return bar;
    }

    public void toggleSidebar() {
        setSidebarVisible(!sidebarOpen, true);
    }

    public void setSidebarVisible(boolean visible) {
        setSidebarVisible(visible, false);
    }

    private void setSidebarVisible(boolean visible, boolean animate) {
        this.sidebarOpen = visible;
        if (visible) {
            setLeft(sidebarPane);
            if (animate) {
                sidebarPane.setPrefWidth(0);
                sidebarPane.setOpacity(0);
                MotionEngine.animateDrawerWidth(sidebarPane, true, 275);
            } else {
                sidebarPane.setPrefWidth(275);
                sidebarPane.setOpacity(1.0);
                sidebarPane.setVisible(true);
                sidebarPane.setManaged(true);
            }
        } else {
            if (animate) {
                MotionEngine.animateDrawerWidth(sidebarPane, false, 275);
            } else {
                sidebarPane.setVisible(false);
                sidebarPane.setManaged(false);
                setLeft(null);
            }
        }
    }

    public void toggleInnerVoice() {
        setInnerVoiceVisible(!innerVoiceOpen, true);
    }

    public void setInnerVoiceVisible(boolean visible) {
        setInnerVoiceVisible(visible, false);
    }

    private void setInnerVoiceVisible(boolean visible, boolean animate) {
        this.innerVoiceOpen = visible;
        if (visible) {
            setRight(innerVoicePane);
            if (animate) {
                innerVoicePane.setPrefWidth(0);
                innerVoicePane.setOpacity(0);
                MotionEngine.animateDrawerWidth(innerVoicePane, true, 375);
            } else {
                innerVoicePane.setPrefWidth(375);
                innerVoicePane.setOpacity(1.0);
                innerVoicePane.setVisible(true);
                innerVoicePane.setManaged(true);
            }
            innerVoiceBtn.setOpacity(1.0);
            innerVoiceBtn.setTooltip(new Tooltip("İç Ses Panelini Gizle"));
        } else {
            if (animate) {
                MotionEngine.animateDrawerWidth(innerVoicePane, false, 375);
            } else {
                innerVoicePane.setVisible(false);
                innerVoicePane.setManaged(false);
                setRight(null);
            }
            innerVoiceBtn.setOpacity(0.65);
            innerVoiceBtn.setTooltip(new Tooltip("İç Ses Panelini Aç"));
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
                        Circle dot = new Circle(4.0);
                        dot.getStyleClass().addAll("m3-status-dot", ready ? "m3-status-ready" : "m3-status-dot");
                        if (!ready) {
                            dot.setOpacity(0.45);
                        }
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
                        Circle dot = new Circle(4.0);
                        dot.getStyleClass().addAll("m3-status-dot", ready ? "m3-status-ready" : "m3-status-dot");
                        if (!ready) {
                            dot.setOpacity(0.45);
                        }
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
        statusDot.getStyleClass().removeAll("m3-status-ready", "m3-status-busy", "m3-status-error");
        if (streaming) {
            statusDot.getStyleClass().add("m3-status-busy");
            breathingPulse.play();
        } else {
            breathingPulse.stop();
            statusDot.setScaleX(1.0);
            statusDot.setScaleY(1.0);
            statusDot.setOpacity(1.0);
            statusDot.getStyleClass().add(ok ? "m3-status-ready" : "m3-status-error");
        }
    }
}
