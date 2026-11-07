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
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.Stage;

import java.util.List;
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

    private boolean innerVoiceOpen = true;
    private boolean updatingSelectors = false;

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

        HBox windowTitleBar = buildWindowTitleBar(
            primaryStage,
            onOpenCommandPalette,
            onOpenCouncilRoom,
            onOpenSettings,
            onWindowClosing
        );

        HBox controlBar = buildControlBar(
            onBrainSelected,
            onModelSelected,
            onPersonaSelected,
            onProbeModelsAndHealth,
            onOpenSettings,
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
        Runnable onOpenCommandPalette,
        Runnable onOpenCouncilRoom,
        Runnable onOpenSettings,
        Runnable onWindowClosing
    ) {
        HBox bar = new HBox(10);
        bar.getStyleClass().add("window-titlebar");
        bar.setAlignment(Pos.CENTER_LEFT);

        KrakenLogoView logo = new KrakenLogoView(26);
        Label appTitle = new Label("aegisAI Studio");
        appTitle.getStyleClass().add("window-title-text");
        appTitle.setMinWidth(Region.USE_PREF_SIZE);

        Label appSub = new Label("Kişi Kalır · Model Değişir — Kalıcı Persona & 42 Sağlayıcılı Çalışma İstasyonu");
        appSub.getStyleClass().add("window-subtitle-text");
        appSub.setMinWidth(Region.USE_PREF_SIZE);

        HBox statusPill = new HBox(6, statusDot, statusLabel);
        statusPill.setAlignment(Pos.CENTER_LEFT);
        statusPill.setPadding(new Insets(3, 10, 3, 10));
        statusPill.getStyleClass().add("m3-banner-pill");
        statusLabel.setMinWidth(Region.USE_PREF_SIZE);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button cmdBtn = new Button("⚡ Komutlar (Ctrl+K)");
        cmdBtn.getStyleClass().add("titlebar-pill-btn");
        cmdBtn.setMinWidth(Region.USE_PREF_SIZE);
        cmdBtn.setOnAction(e -> onOpenCommandPalette.run());

        Button councilBtn = new Button("🏛 Konsey Odası");
        councilBtn.getStyleClass().add("titlebar-pill-btn");
        councilBtn.setMinWidth(Region.USE_PREF_SIZE);
        councilBtn.setOnAction(e -> onOpenCouncilRoom.run());

        Button settingsTopBtn = new Button("⚙ Ayarlar");
        settingsTopBtn.getStyleClass().add("titlebar-pill-btn");
        settingsTopBtn.setMinWidth(Region.USE_PREF_SIZE);
        settingsTopBtn.setOnAction(e -> onOpenSettings.run());

        Button toggleInnerVoiceBtn = new Button("🧠 İç Ses Paneli");
        toggleInnerVoiceBtn.getStyleClass().add("titlebar-pill-btn");
        toggleInnerVoiceBtn.setMinWidth(Region.USE_PREF_SIZE);
        toggleInnerVoiceBtn.setOnAction(e -> {
            innerVoiceOpen = !innerVoiceOpen;
            setInnerVoiceVisible(innerVoiceOpen);
        });

        Button minBtn = new Button("─");
        minBtn.getStyleClass().add("window-control-btn");
        minBtn.setMinWidth(Region.USE_PREF_SIZE);
        minBtn.setTooltip(new Tooltip("Simge Durumuna Küçült"));
        minBtn.setOnAction(e -> {
            if (primaryStage != null) {
                primaryStage.setIconified(true);
            }
        });

        Button maxRestoreBtn = new Button("□");
        maxRestoreBtn.getStyleClass().add("window-control-btn");
        maxRestoreBtn.setMinWidth(Region.USE_PREF_SIZE);
        maxRestoreBtn.setTooltip(new Tooltip("Ekranı Kapla / Geri Yükle"));
        maxRestoreBtn.setOnAction(e -> {
            if (windowChromeHelper != null) {
                windowChromeHelper.toggleMaximize();
            }
        });

        Button closeBtn = new Button("✕");
        closeBtn.getStyleClass().addAll("window-control-btn", "window-close-btn");
        closeBtn.setMinWidth(Region.USE_PREF_SIZE);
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

        HBox windowControls = new HBox(4, minBtn, maxRestoreBtn, closeBtn);
        windowControls.setAlignment(Pos.CENTER_RIGHT);

        bar.getChildren().addAll(
            logo,
            appTitle,
            appSub,
            statusPill,
            spacer,
            cmdBtn,
            councilBtn,
            settingsTopBtn,
            toggleInnerVoiceBtn,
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
        Runnable onOpenSettings,
        Consumer<ThemeManager.MaterialTheme> onThemeSelected
    ) {
        HBox bar = new HBox(10);
        bar.getStyleClass().add("m3-top-bar");
        bar.setAlignment(Pos.CENTER_LEFT);

        Label brainLbl = new Label("Beyin (Sağlayıcı):");
        brainLbl.setMinWidth(Region.USE_PREF_SIZE);

        brainCombo.setPrefWidth(235);
        brainCombo.setMinWidth(185);
        brainCombo.setOnAction(e -> {
            if (!updatingSelectors && brainCombo.getValue() != null) {
                onBrainSelected.accept(brainCombo.getValue());
            }
        });

        Label modelLbl = new Label("Model:");
        modelLbl.setMinWidth(Region.USE_PREF_SIZE);

        modelCombo.setEditable(true);
        modelCombo.setPrefWidth(250);
        modelCombo.setMinWidth(190);
        modelCombo.setOnAction(e -> {
            if (!updatingSelectors && modelCombo.getValue() != null) {
                onModelSelected.accept(modelCombo.getValue());
            }
        });

        Button probeBtn = new Button("⚡ Sorgula & Test Et");
        probeBtn.getStyleClass().add("m3-btn-tonal");
        probeBtn.setMinWidth(Region.USE_PREF_SIZE);
        probeBtn.setTooltip(new Tooltip("Aktif sağlayıcı bağlantısını test et ve sunucudaki gerçek aktif modelleri çek"));
        MotionEngine.attachTactilePhysics(probeBtn);
        probeBtn.setOnAction(e -> onProbeModelsAndHealth.run());

        Label personaLbl = new Label("Persona:");
        personaLbl.setMinWidth(Region.USE_PREF_SIZE);

        personaCombo.setPrefWidth(220);
        personaCombo.setMinWidth(175);
        personaCombo.setOnAction(e -> {
            if (!updatingSelectors && personaCombo.getValue() != null) {
                onPersonaSelected.accept(personaCombo.getValue());
            }
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label themeLbl = new Label("Tema:");
        themeLbl.setMinWidth(Region.USE_PREF_SIZE);

        themeCombo.setItems(FXCollections.observableArrayList(ThemeManager.MaterialTheme.values()));
        themeCombo.getSelectionModel().select(ThemeManager.MaterialTheme.CRIMSON_KRAKEN);
        themeCombo.setPrefWidth(195);
        themeCombo.setMinWidth(165);
        themeCombo.setOnAction(e -> {
            if (!updatingSelectors && themeCombo.getValue() != null) {
                onThemeSelected.accept(themeCombo.getValue());
            }
        });

        Button settingsBtn = new Button("⚙ Ayarlar");
        settingsBtn.getStyleClass().add("m3-btn-tonal");
        settingsBtn.setMinWidth(Region.USE_PREF_SIZE);
        MotionEngine.attachTactilePhysics(settingsBtn);
        settingsBtn.setOnAction(e -> onOpenSettings.run());

        bar.getChildren().addAll(
            brainLbl, brainCombo,
            modelLbl, modelCombo, probeBtn,
            personaLbl, personaCombo,
            spacer,
            themeLbl, themeCombo,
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
    }

    public void setSelectedTheme(ThemeManager.MaterialTheme theme) {
        updatingSelectors = true;
        try {
            themeCombo.setValue(theme);
        } finally {
            updatingSelectors = false;
        }
    }

    public void populateBrainProfiles(List<ProviderProfile> profiles, String selectedProfileId) {
        updatingSelectors = true;
        try {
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
            modelCombo.setItems(FXCollections.observableArrayList(models));
            if (activeModel != null && !activeModel.isBlank()) {
                modelCombo.setValue(activeModel);
            } else if (!models.isEmpty()) {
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
