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
    private static final double SIDEBAR_WIDTH = 266;
    private static final double INSPECTOR_WIDTH = 352;

    private final SidebarPane sidebarPane;
    private final InnerVoicePane innerVoicePane;
    private final ComboBox<ProviderProfile> brainCombo = new ComboBox<>();
    private final ComboBox<String> modelCombo = new ComboBox<>();
    private final ComboBox<Persona> personaCombo = new ComboBox<>();
    private final Circle statusDot = new Circle(4.0);
    private final Label statusLabel = new Label("Hazır");
    private final Timeline breathingPulse;
    private WindowChromeHelper windowChromeHelper;

    private final Button sidebarToggleBtn = new Button();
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
        HBox bar = new HBox(8);
        bar.getStyleClass().add("window-titlebar");
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(4, 8, 4, 12));

        KrakenLogoView logo = new KrakenLogoView(18);
        Label appTitle = new Label("aegisAI Studio");
        appTitle.getStyleClass().add("m3-title-md");
        appTitle.setMinWidth(Region.USE_PREF_SIZE);

        HBox statusPill = new HBox(6, statusDot, statusLabel);
        statusPill.setAlignment(Pos.CENTER_LEFT);
        statusPill.getStyleClass().add("m3-status-chip");
        statusLabel.setStyle("-fx-font-size: 11px;");
        statusLabel.setMinWidth(48);
        statusLabel.setMaxWidth(280);
        statusLabel.setTextOverrun(javafx.scene.control.OverrunStyle.ELLIPSIS);
        HBox.setHgrow(statusPill, Priority.NEVER);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button minBtn = new Button();
        minBtn.getStyleClass().add("window-control-btn");
        SVGPath minIcon = new SVGPath();
        minIcon.setContent("M 0 4 H 9");
        minBtn.setGraphic(minIcon);
        minBtn.setMinWidth(36);
        minBtn.setPrefWidth(36);
        minBtn.setMinHeight(24);
        minBtn.setPrefHeight(24);
        minBtn.setTooltip(new Tooltip("Simge Durumuna Küçült"));
        minBtn.setOnAction(e -> {
            if (primaryStage != null) {
                primaryStage.setIconified(true);
            }
        });

        Button maxRestoreBtn = new Button();
        maxRestoreBtn.getStyleClass().add("window-control-btn");
        SVGPath maxIcon = new SVGPath();
        maxIcon.setContent("M 0.5 0.5 H 8.5 V 8.5 H 0.5 Z");
        maxRestoreBtn.setGraphic(maxIcon);
        maxRestoreBtn.setMinWidth(36);
        maxRestoreBtn.setPrefWidth(36);
        maxRestoreBtn.setMinHeight(24);
        maxRestoreBtn.setPrefHeight(24);
        maxRestoreBtn.setTooltip(new Tooltip("Ekranı Kapla / Geri Yükle"));
        maxRestoreBtn.setOnAction(e -> {
            if (windowChromeHelper != null) {
                windowChromeHelper.toggleMaximize();
            }
        });

        Button closeBtn = new Button();
        closeBtn.getStyleClass().addAll("window-control-btn", "window-close-btn");
        SVGPath closeIcon = new SVGPath();
        closeIcon.setContent("M 0 0 L 8 8 M 8 0 L 0 8");
        closeBtn.setGraphic(closeIcon);
        closeBtn.setMinWidth(38);
        closeBtn.setPrefWidth(38);
        closeBtn.setMinHeight(24);
        closeBtn.setPrefHeight(24);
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

    private Region createToolbarSeparator() {
        Region sep = new Region();
        sep.getStyleClass().add("m3-toolbar-sep");
        return sep;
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
        HBox bar = new HBox(6);
        bar.getStyleClass().add("m3-top-bar");
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(5, 10, 5, 10));

        sidebarToggleBtn.setGraphic(AegisIcons.styledIcon(AegisIcons.SIDEBAR_TOGGLE, 0.64));
        sidebarToggleBtn.getStyleClass().add("m3-btn-ghost-active");
        sidebarToggleBtn.setMinWidth(28);
        sidebarToggleBtn.setPrefWidth(28);
        sidebarToggleBtn.setMinHeight(28);
        sidebarToggleBtn.setPrefHeight(28);
        sidebarToggleBtn.setPadding(Insets.EMPTY);
        sidebarToggleBtn.setTooltip(new Tooltip("Kenar Çubuğunu Aç/Kapat (Ctrl+B)"));
        MotionEngine.attachTactilePhysics(sidebarToggleBtn);
        sidebarToggleBtn.setOnAction(e -> toggleSidebar());

        brainCombo.setPrefWidth(205);
        brainCombo.setMinWidth(155);
        brainCombo.setTooltip(new Tooltip("Aktif Beyin (Yapay Zeka Sağlayıcısı)"));
        brainCombo.setOnAction(e -> {
            if (!updatingSelectors && brainCombo.getValue() != null) {
                onBrainSelected.accept(brainCombo.getValue());
            }
        });

        modelCombo.setEditable(true);
        modelCombo.setPrefWidth(220);
        modelCombo.setMinWidth(160);
        modelCombo.setTooltip(new Tooltip("Aktif Model (Seçin veya yazarak filtreleyin)"));
        modelCombo.setOnAction(e -> {
            if (!updatingSelectors && modelCombo.getValue() != null) {
                onModelSelected.accept(modelCombo.getValue());
            }
        });
        modelCombo.getEditor().setPromptText("Model seçin...");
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
        probeBtn.setGraphic(AegisIcons.styledIcon(AegisIcons.SPARKLES, 0.60, "m3-icon-primary"));
        probeBtn.getStyleClass().add("m3-btn-outlined");
        probeBtn.setMinWidth(Region.USE_PREF_SIZE);
        probeBtn.setTooltip(new Tooltip("Bağlantıyı test et ve güncel modelleri çek"));
        MotionEngine.attachTactilePhysics(probeBtn);
        probeBtn.setOnAction(e -> onProbeModelsAndHealth.run());

        personaCombo.setPrefWidth(180);
        personaCombo.setMinWidth(135);
        personaCombo.setTooltip(new Tooltip("Aktif Persona Kişiliği"));
        personaCombo.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Persona item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    Label n = new Label(item.getName());
                    n.setStyle("-fx-font-weight: 700; -fx-font-size: 12px; -fx-text-fill: -m3-text-primary;");
                    Label r = new Label(item.getRoleTitle() != null ? item.getRoleTitle() : "");
                    r.getStyleClass().add("muted-label");
                    r.setStyle("-fx-font-size: 10.5px;");
                    VBox box = new VBox(1, n, r);
                    setGraphic(box);
                    setText(null);
                }
            }
        });
        personaCombo.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(Persona item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    Circle dot = new Circle(3.5);
                    dot.getStyleClass().add("m3-status-dot");
                    Label name = new Label(item.getName());
                    name.setStyle("-fx-font-weight: 700; -fx-text-fill: -m3-text-primary;");
                    name.setTextOverrun(javafx.scene.control.OverrunStyle.ELLIPSIS);
                    HBox box = new HBox(6, dot, name);
                    box.setAlignment(Pos.CENTER_LEFT);
                    setGraphic(box);
                    setText(null);
                }
            }
        });
        personaCombo.setOnAction(e -> {
            if (!updatingSelectors && personaCombo.getValue() != null) {
                onPersonaSelected.accept(personaCombo.getValue());
            }
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button cmdPaletteBtn = new Button("Ctrl+K");
        cmdPaletteBtn.setGraphic(AegisIcons.styledIcon(AegisIcons.SEARCH, 0.60));
        cmdPaletteBtn.getStyleClass().add("m3-btn-ghost");
        cmdPaletteBtn.setMinWidth(Region.USE_PREF_SIZE);
        cmdPaletteBtn.setTooltip(new Tooltip("Hızlı Komut Paleti (Ctrl+K)"));
        MotionEngine.attachTactilePhysics(cmdPaletteBtn);
        cmdPaletteBtn.setOnAction(e -> onOpenCommandPalette.run());

        Button councilBtn = new Button("Konsey");
        councilBtn.setGraphic(AegisIcons.styledIcon(AegisIcons.COUNCIL, 0.62, "m3-icon-tertiary"));
        councilBtn.getStyleClass().add("m3-btn-ghost");
        councilBtn.setMinWidth(Region.USE_PREF_SIZE);
        councilBtn.setTooltip(new Tooltip("Çoklu Persona Konsey Odası"));
        MotionEngine.attachTactilePhysics(councilBtn);
        councilBtn.setOnAction(e -> onOpenCouncilRoom.run());

        innerVoiceBtn.setGraphic(AegisIcons.styledIcon(AegisIcons.BRAIN, 0.62, "m3-icon-primary"));
        innerVoiceBtn.getStyleClass().add("m3-btn-ghost-active");
        innerVoiceBtn.setMinWidth(Region.USE_PREF_SIZE);
        innerVoiceBtn.setTooltip(new Tooltip("İç Ses & Hafıza Panelini Aç/Kapat (F9)"));
        MotionEngine.attachTactilePhysics(innerVoiceBtn);
        innerVoiceBtn.setOnAction(e -> toggleInnerVoice());

        Button settingsBtn = new Button("Ayarlar");
        settingsBtn.setGraphic(AegisIcons.styledIcon(AegisIcons.SETTINGS, 0.62));
        settingsBtn.getStyleClass().add("m3-btn-ghost");
        settingsBtn.setMinWidth(Region.USE_PREF_SIZE);
        settingsBtn.setTooltip(new Tooltip("Ayarlar & Sistem Kontrol Merkezi (Ctrl+,)"));
        MotionEngine.attachTactilePhysics(settingsBtn);
        settingsBtn.setOnAction(e -> onOpenSettings.run());

        bar.getChildren().addAll(
            sidebarToggleBtn,
            createToolbarSeparator(),
            brainCombo,
            modelCombo,
            probeBtn,
            createToolbarSeparator(),
            personaCombo,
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
        sidebarToggleBtn.getStyleClass().removeAll("m3-btn-ghost", "m3-btn-ghost-active");
        sidebarToggleBtn.getStyleClass().add(visible ? "m3-btn-ghost-active" : "m3-btn-ghost");
        if (visible) {
            setLeft(sidebarPane);
            if (animate) {
                sidebarPane.setPrefWidth(0);
                sidebarPane.setOpacity(0);
                MotionEngine.animateDrawerWidth(sidebarPane, true, SIDEBAR_WIDTH);
            } else {
                sidebarPane.setPrefWidth(SIDEBAR_WIDTH);
                sidebarPane.setOpacity(1.0);
                sidebarPane.setVisible(true);
                sidebarPane.setManaged(true);
            }
        } else {
            if (animate) {
                MotionEngine.animateDrawerWidth(sidebarPane, false, SIDEBAR_WIDTH);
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
        innerVoiceBtn.getStyleClass().removeAll("m3-btn-ghost", "m3-btn-ghost-active");
        innerVoiceBtn.getStyleClass().add(visible ? "m3-btn-ghost-active" : "m3-btn-ghost");
        if (visible) {
            setRight(innerVoicePane);
            if (animate) {
                innerVoicePane.setPrefWidth(0);
                innerVoicePane.setOpacity(0);
                MotionEngine.animateDrawerWidth(innerVoicePane, true, INSPECTOR_WIDTH);
            } else {
                innerVoicePane.setPrefWidth(INSPECTOR_WIDTH);
                innerVoicePane.setOpacity(1.0);
                innerVoicePane.setVisible(true);
                innerVoicePane.setManaged(true);
            }
            innerVoiceBtn.setTooltip(new Tooltip("İç Ses Panelini Gizle (F9)"));
        } else {
            if (animate) {
                MotionEngine.animateDrawerWidth(innerVoicePane, false, INSPECTOR_WIDTH);
            } else {
                innerVoicePane.setVisible(false);
                innerVoicePane.setManaged(false);
                setRight(null);
            }
            innerVoiceBtn.setTooltip(new Tooltip("İç Ses Panelini Aç (F9)"));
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
                        dot.getStyleClass().setAll("m3-status-dot", ready ? "m3-status-ready" : "m3-status-error");
                        if (!ready) {
                            dot.setOpacity(0.55);
                        }
                        String tag = ready ? (item.isLocalEndpoint() ? " [Yerel]" : " [Hazır]") : " [Anahtar Yok]";
                        Label name = new Label(item.getDisplayName() + tag);
                        name.setStyle(ready
                                ? "-fx-font-weight: 700; -fx-text-fill: -m3-text-primary;"
                                : "-fx-text-fill: -m3-text-muted; -fx-opacity: 0.75;");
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
                        dot.getStyleClass().setAll("m3-status-dot", ready ? "m3-status-ready" : "m3-status-error");
                        if (!ready) {
                            dot.setOpacity(0.60);
                        }
                        Label name = new Label(item.getDisplayName());
                        name.setStyle(ready
                                ? "-fx-font-weight: 700; -fx-text-fill: -m3-text-primary;"
                                : "-fx-text-fill: -m3-text-muted;");
                        HBox box = new HBox(6, dot, name);
                        box.setAlignment(Pos.CENTER_LEFT);
                        setGraphic(box);
                        setText(null);
                    }
                }
            });

            List<ProviderProfile> ordered = new ArrayList<>(profiles);
            ordered.sort((a, b) -> {
                boolean ra = readyProfileIds != null && readyProfileIds.contains(a.getId());
                boolean rb = readyProfileIds != null && readyProfileIds.contains(b.getId());
                if (ra != rb) {
                    return ra ? -1 : 1;
                }
                return a.getDisplayName().compareToIgnoreCase(b.getDisplayName());
            });
            brainCombo.setItems(FXCollections.observableArrayList(ordered));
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
