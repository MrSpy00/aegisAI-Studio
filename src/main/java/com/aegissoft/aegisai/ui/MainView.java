package com.aegissoft.aegisai.ui;

import com.aegissoft.aegisai.model.Persona;
import com.aegissoft.aegisai.model.ProviderProfile;
import javafx.animation.Timeline;
import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

import java.util.List;
import java.util.function.Consumer;

/**
 * Root JavaFX Material You Application Shell (MainView).
 * Combines the Top Control Bar (Kraken Emblem, Brain Selector, Model Selector, Persona Selector,
 * Connection Test, Council Room, Material You Theme Selector, and Inner Voice Drawer Toggle)
 * with SidebarPane, ChatPane, and InnerVoicePane.
 */
public class MainView extends BorderPane {
    private final ComboBox<ProviderProfile> brainCombo = new ComboBox<>();
    private final ComboBox<String> modelCombo = new ComboBox<>();
    private final ComboBox<Persona> personaCombo = new ComboBox<>();
    private final ComboBox<ThemeManager.MaterialTheme> themeCombo = new ComboBox<>();
    private final Circle statusDot = new Circle(5.5, Color.web("#81C995"));
    private final Label statusLabel = new Label("Hazır");
    private final Timeline breathingPulse;

    private boolean innerVoiceOpen = true;
    private boolean updatingSelectors = false;

    public MainView(
        SidebarPane sidebarPane,
        ChatPane chatPane,
        InnerVoicePane innerVoicePane,
        Consumer<ProviderProfile> onBrainSelected,
        Consumer<String> onModelSelected,
        Consumer<Persona> onPersonaSelected,
        Runnable onRefreshModels,
        Runnable onTestConnection,
        Runnable onOpenCouncilRoom,
        Consumer<ThemeManager.MaterialTheme> onThemeSelected
    ) {
        this.breathingPulse = MotionEngine.createBreathingPulse(statusDot);

        HBox topBar = buildTopBar(
            innerVoicePane,
            onBrainSelected,
            onModelSelected,
            onPersonaSelected,
            onRefreshModels,
            onTestConnection,
            onOpenCouncilRoom,
            onThemeSelected
        );

        setTop(topBar);
        setLeft(sidebarPane);
        setCenter(chatPane);
        setRight(innerVoicePane);

        MotionEngine.playSoftEntrance(chatPane, 40);
        MotionEngine.playSoftEntrance(innerVoicePane, 90);
    }

    private HBox buildTopBar(
        InnerVoicePane innerVoicePane,
        Consumer<ProviderProfile> onBrainSelected,
        Consumer<String> onModelSelected,
        Consumer<Persona> onPersonaSelected,
        Runnable onRefreshModels,
        Runnable onTestConnection,
        Runnable onOpenCouncilRoom,
        Consumer<ThemeManager.MaterialTheme> onThemeSelected
    ) {
        HBox bar = new HBox(10);
        bar.getStyleClass().add("m3-top-bar");
        bar.setAlignment(Pos.CENTER_LEFT);

        KrakenLogoView logo = new KrakenLogoView(36);
        VBox brandBox = new VBox(0);
        Label titleLbl = new Label("aegisAI Studio");
        titleLbl.getStyleClass().add("m3-title-lg");
        Label subLbl = new Label("Kişi Kalır · Model Değişir");
        subLbl.getStyleClass().add("m3-text-muted");
        brandBox.getChildren().addAll(titleLbl, subLbl);

        HBox brandGroup = new HBox(10, logo, brandBox);
        brandGroup.setAlignment(Pos.CENTER_LEFT);

        brainCombo.setPrefWidth(195);
        brainCombo.setOnAction(e -> {
            if (!updatingSelectors && brainCombo.getValue() != null) {
                onBrainSelected.accept(brainCombo.getValue());
            }
        });

        modelCombo.setEditable(true);
        modelCombo.setPrefWidth(185);
        modelCombo.setOnAction(e -> {
            if (!updatingSelectors && modelCombo.getValue() != null) {
                onModelSelected.accept(modelCombo.getValue());
            }
        });

        Button fetchModelsBtn = new Button("Modelleri Çek");
        fetchModelsBtn.setOnAction(e -> onRefreshModels.run());

        personaCombo.setPrefWidth(210);
        personaCombo.setOnAction(e -> {
            if (!updatingSelectors && personaCombo.getValue() != null) {
                onPersonaSelected.accept(personaCombo.getValue());
            }
        });

        HBox statusBox = new HBox(6, statusDot, statusLabel);
        statusBox.setAlignment(Pos.CENTER_LEFT);

        Button testConnBtn = new Button("Bağlantı Testi");
        MotionEngine.attachTactilePhysics(testConnBtn);
        testConnBtn.setOnAction(e -> onTestConnection.run());

        Button councilBtn = new Button("Konsey Odası");
        councilBtn.getStyleClass().add("m3-btn-tonal");
        MotionEngine.attachTactilePhysics(councilBtn);
        councilBtn.setOnAction(e -> onOpenCouncilRoom.run());

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        themeCombo.setItems(FXCollections.observableArrayList(ThemeManager.MaterialTheme.values()));
        themeCombo.getSelectionModel().select(ThemeManager.MaterialTheme.CRIMSON_KRAKEN);
        themeCombo.setPrefWidth(175);
        themeCombo.setOnAction(e -> {
            if (themeCombo.getValue() != null) {
                onThemeSelected.accept(themeCombo.getValue());
            }
        });

        Button toggleInnerVoiceBtn = new Button("İç Ses Paneli");
        toggleInnerVoiceBtn.getStyleClass().add("m3-btn-tonal");
        MotionEngine.attachTactilePhysics(toggleInnerVoiceBtn);
        toggleInnerVoiceBtn.setOnAction(e -> {
            innerVoiceOpen = !innerVoiceOpen;
            MotionEngine.animateDrawerWidth(innerVoicePane, innerVoiceOpen, 365);
        });

        bar.getChildren().addAll(
            brandGroup,
            new Label("Beyin:"), brainCombo,
            new Label("Model:"), modelCombo, fetchModelsBtn,
            new Label("Persona:"), personaCombo,
            statusBox, testConnBtn, councilBtn,
            spacer,
            themeCombo, toggleInnerVoiceBtn
        );
        return bar;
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
