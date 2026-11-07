package com.aegissoft.aegisai.ui;

import com.aegissoft.aegisai.exception.StorageException;
import com.aegissoft.aegisai.model.KeySourceType;
import com.aegissoft.aegisai.model.ProviderPreset;
import com.aegissoft.aegisai.model.ProviderProbeResult;
import com.aegissoft.aegisai.model.ProviderProfile;
import com.aegissoft.aegisai.provider.LLMProvider;
import com.aegissoft.aegisai.service.KeyVaultService;
import com.aegissoft.aegisai.service.ProviderRegistry;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.PasswordField;
import javafx.scene.control.Slider;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import java.util.concurrent.CompletableFuture;

public class ProfileDialog {
    private final ProviderRegistry providerRegistry;
    private final KeyVaultService keyVaultService;
    private final Runnable onProfilesUpdated;

    public ProfileDialog(
        ProviderRegistry providerRegistry,
        KeyVaultService keyVaultService,
        Runnable onProfilesUpdated
    ) {
        this.providerRegistry = providerRegistry;
        this.keyVaultService = keyVaultService;
        this.onProfilesUpdated = onProfilesUpdated;
    }

    public void show(Stage owner, ThemeManager.MaterialTheme activeTheme) {
        Stage stage = new Stage(StageStyle.UNDECORATED);
        stage.initOwner(owner);
        stage.initModality(Modality.WINDOW_MODAL);
        stage.setTitle("Beyin (Sağlayıcı Profil) & Anahtar Kasası Yönetimi");
        KrakenLogoView.applyStageIcons(stage);

        BorderPane root = new BorderPane();
        root.getStyleClass().add("app-root-frame");
        root.setPrefSize(900, 600);

        HBox titleBar = new HBox(12);
        titleBar.getStyleClass().add("window-titlebar");
        titleBar.setAlignment(Pos.CENTER_LEFT);

        KrakenLogoView logo = new KrakenLogoView(20);
        Label titleLabel = new Label("Beyin & Anahtar Kasası Yönetimi");
        titleLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 13.5px; -fx-text-fill: -m3-text-primary;");

        Label subtitleLabel = new Label("42 Sağlayıcı · AES-256-GCM Kasa");
        subtitleLabel.getStyleClass().add("muted-label");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button closeTopBtn = new Button("✕");
        closeTopBtn.getStyleClass().add("window-close-btn");
        closeTopBtn.setOnAction(e -> stage.close());

        titleBar.getChildren().addAll(logo, titleLabel, subtitleLabel, spacer, closeTopBtn);

        WindowChromeHelper chromeHelper = new WindowChromeHelper(stage, 720, 500);
        chromeHelper.attachHeaderDrag(titleBar, null);
        chromeHelper.attachEdgeResize(root);
        root.setTop(titleBar);

        ListView<ProviderProfile> profileListView = new ListView<>(
            FXCollections.observableArrayList(providerRegistry.getAllProfiles())
        );
        profileListView.setPrefWidth(275);
        profileListView.getStyleClass().add("m3-nav-list");

        Button addFromPresetBtn = new Button("+ Yeni Beyin Profili");
        addFromPresetBtn.getStyleClass().add("m3-btn-tonal");
        addFromPresetBtn.setMaxWidth(Double.MAX_VALUE);

        Button deleteProfileBtn = new Button("Seçili Profili Sil");
        deleteProfileBtn.getStyleClass().add("m3-btn-danger");
        deleteProfileBtn.setMaxWidth(Double.MAX_VALUE);

        VBox leftPane = new VBox(10, new Label("Kayıtlı Beyin Profilleri (42 Sağlayıcı)"), profileListView, addFromPresetBtn, deleteProfileBtn);
        VBox.setVgrow(profileListView, Priority.ALWAYS);
        leftPane.getStyleClass().add("m3-card");
        leftPane.setPadding(new Insets(12));

        ComboBox<ProviderPreset> presetCombo = new ComboBox<>(FXCollections.observableArrayList(ProviderPreset.values()));
        TextField nameField = new TextField();
        TextField urlField = new TextField();
        ComboBox<String> modelField = new ComboBox<>();
        modelField.setEditable(true);
        modelField.setMaxWidth(Double.MAX_VALUE);
        TextField reflectionModelField = new TextField();
        Slider tempSlider = new Slider(0.0, 2.0, 0.7);
        tempSlider.setShowTickLabels(true);
        tempSlider.setShowTickMarks(true);
        Label tempValueLbl = new Label("0.70");

        TextField maxTokensField = new TextField("4096");
        ComboBox<KeySourceType> keySourceCombo = new ComboBox<>(FXCollections.observableArrayList(KeySourceType.values()));
        TextField envVarField = new TextField();
        PasswordField secretKeyField = new PasswordField();
        secretKeyField.setPromptText("Oturum RAM veya AES-256-GCM Kasasına yazılacak anahtar (İsteğe bağlı)");

        Label probeStatusLbl = new Label("Bağlantı ve aktif modeller henüz sorgulanmadı.");
        probeStatusLbl.getStyleClass().add("m3-text-secondary");

        tempSlider.valueProperty().addListener((obs, oldV, newV) ->
            tempValueLbl.setText(String.format("%.2f", newV.doubleValue()))
        );

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(10);

        int r = 0;
        grid.add(new Label("Hazır Şablon (Preset):"), 0, r);
        grid.add(presetCombo, 1, r++);
        grid.add(new Label("Profil Adı:"), 0, r);
        grid.add(nameField, 1, r++);
        grid.add(new Label("Sunucu Base URL:"), 0, r);
        grid.add(urlField, 1, r++);
        grid.add(new Label("Varsayılan Model:"), 0, r);
        grid.add(modelField, 1, r++);
        grid.add(new Label("Yansıma (Reflection) Modeli:"), 0, r);
        grid.add(reflectionModelField, 1, r++);

        HBox tempBox = new HBox(10, tempSlider, tempValueLbl);
        HBox.setHgrow(tempSlider, Priority.ALWAYS);
        grid.add(new Label("Sıcaklık (Temperature):"), 0, r);
        grid.add(tempBox, 1, r++);

        grid.add(new Label("Maksimum Token:"), 0, r);
        grid.add(maxTokensField, 1, r++);
        grid.add(new Label("Anahtar Kaynağı:"), 0, r);
        grid.add(keySourceCombo, 1, r++);
        grid.add(new Label("Ortam Değişkeni Adı (ENV):"), 0, r);
        grid.add(envVarField, 1, r++);
        grid.add(new Label("API Anahtarı (RAM / Kasa):"), 0, r);
        grid.add(secretKeyField, 1, r++);

        GridPane.setHgrow(nameField, Priority.ALWAYS);
        GridPane.setHgrow(urlField, Priority.ALWAYS);
        GridPane.setHgrow(modelField, Priority.ALWAYS);

        Label securityNote = new Label(
            "Güvenlik Garantisi: API anahtarları asla sohbet veya persona dosyalarına yazılmaz. "
            + "ENV, geçici RAM veya AES-256-GCM şifreli kasa üzerinden çözülür."
        );
        securityNote.setWrapText(true);
        securityNote.getStyleClass().add("m3-text-muted");

        Button probeBtn = new Button("⚡ Bağlantıyı Test Et & Aktif Modelleri Sorgula");
        probeBtn.getStyleClass().add("m3-btn-tonal");
        probeBtn.setMinWidth(Region.USE_PREF_SIZE);
        MotionEngine.attachTactilePhysics(probeBtn);

        Button saveBtn = new Button("Profili ve Anahtarı Kaydet");
        saveBtn.getStyleClass().add("m3-btn-filled");
        saveBtn.setMinWidth(Region.USE_PREF_SIZE);
        MotionEngine.attachTactilePhysics(saveBtn);

        Button closeBtn = new Button("Kapat");
        closeBtn.setMinWidth(Region.USE_PREF_SIZE);
        HBox bottomBar = new HBox(10, probeBtn, new Region(), closeBtn, saveBtn);
        HBox.setHgrow(bottomBar.getChildren().get(1), Priority.ALWAYS);
        bottomBar.setAlignment(Pos.CENTER_RIGHT);

        VBox rightPane = new VBox(12, new Label("Beyin Yapılandırma Detayları"), grid, probeStatusLbl, securityNote, new Region(), bottomBar);
        VBox.setVgrow(rightPane.getChildren().get(4), Priority.ALWAYS);
        rightPane.getStyleClass().add("m3-card-elevated");
        rightPane.setPadding(new Insets(16));
        BorderPane.setMargin(rightPane, new Insets(0, 0, 0, 14));

        profileListView.getSelectionModel().selectedItemProperty().addListener((obs, oldP, selected) -> {
            if (selected == null) {
                return;
            }
            presetCombo.setValue(selected.getPreset());
            nameField.setText(selected.getDisplayName());
            urlField.setText(selected.getBaseUrl());
            modelField.setItems(FXCollections.observableArrayList(selected.getCachedModels()));
            modelField.setValue(selected.getDefaultModel());
            reflectionModelField.setText(selected.getReflectionModel());
            tempSlider.setValue(selected.getTemperature());
            maxTokensField.setText(String.valueOf(selected.getMaxTokens()));
            keySourceCombo.setValue(selected.getKeySourceType());
            envVarField.setText(selected.getEnvVarName());
            secretKeyField.clear();
            probeStatusLbl.setText(selected.getCachedModels().size() + " model önbellekte hazır.");
        });

        presetCombo.setOnAction(e -> {
            ProviderPreset p = presetCombo.getValue();
            if (p != null && profileListView.getSelectionModel().getSelectedItem() == null) {
                nameField.setText(p.getDisplayName());
                urlField.setText(p.getDefaultBaseUrl());
                modelField.setItems(FXCollections.observableArrayList(p.getSuggestedModels()));
                modelField.setValue(p.getDefaultModel());
                keySourceCombo.setValue(p.getDefaultKeySource());
                envVarField.setText(p.getDefaultEnvVar());
            }
        });

        addFromPresetBtn.setOnAction(e -> {
            ProviderProfile created = ProviderProfile.fromPreset(null, ProviderPreset.CUSTOM_ENDPOINT);
            created.setDisplayName("Özel Beyin Profili");
            providerRegistry.saveProfile(created);
            profileListView.setItems(FXCollections.observableArrayList(providerRegistry.getAllProfiles()));
            profileListView.getSelectionModel().select(created);
            onProfilesUpdated.run();
        });

        deleteProfileBtn.setOnAction(e -> {
            ProviderProfile sel = profileListView.getSelectionModel().getSelectedItem();
            if (sel != null) {
                if (!providerRegistry.deleteProfile(sel.getId())) {
                    MaterialDialog.showWarning(stage, "Profil Uyarısı", "Profil silinemez", "Sistemde en az bir sağlayıcı profili bulunmalıdır.");
                    return;
                }
                profileListView.setItems(FXCollections.observableArrayList(providerRegistry.getAllProfiles()));
                if (!profileListView.getItems().isEmpty()) {
                    profileListView.getSelectionModel().selectFirst();
                }
                onProfilesUpdated.run();
            }
        });

        Runnable persistCurrentForm = () -> {
            ProviderProfile target = profileListView.getSelectionModel().getSelectedItem();
            if (target == null) {
                target = new ProviderProfile();
            }
            ProviderPreset chosenPreset = presetCombo.getValue() != null ? presetCombo.getValue() : ProviderPreset.OPENROUTER;
            target.setPreset(chosenPreset);
            target.setProtocol(chosenPreset.getProtocol());
            target.setLocalEndpoint(chosenPreset.isLocalEndpoint());
            target.setDisplayName(nameField.getText());
            target.setBaseUrl(urlField.getText());
            String mdl = modelField.getEditor().getText() != null && !modelField.getEditor().getText().isBlank()
                ? modelField.getEditor().getText().trim()
                : modelField.getValue();
            target.setDefaultModel(mdl);
            target.setReflectionModel(reflectionModelField.getText());
            target.setTemperature(tempSlider.getValue());
            target.setMaxTokens(Integer.parseInt(maxTokensField.getText().trim()));
            target.setKeySourceType(keySourceCombo.getValue());
            target.setEnvVarName(envVarField.getText());

            String enteredSecret = secretKeyField.getText();
            if (enteredSecret != null && !enteredSecret.isBlank()) {
                if (target.getKeySourceType() == KeySourceType.ENCRYPTED_VAULT) {
                    try {
                        keyVaultService.putVaultKey(target.getId(), enteredSecret.trim());
                    } catch (StorageException se) {
                        throw new IllegalArgumentException(se.getMessage(), se);
                    }
                } else {
                    target.setKeySourceType(KeySourceType.SESSION_MEMORY);
                    keyVaultService.putSessionKey(target.getId(), enteredSecret.trim());
                }
                secretKeyField.clear();
            }

            providerRegistry.saveProfile(target);
            profileListView.setItems(FXCollections.observableArrayList(providerRegistry.getAllProfiles()));
            profileListView.getSelectionModel().select(target);
            onProfilesUpdated.run();
        };

        saveBtn.setOnAction(e -> {
            try {
                persistCurrentForm.run();
                probeStatusLbl.setText("✓ Profil ve anahtar kaydedildi.");
            } catch (NumberFormatException nfe) {
                MaterialDialog.showError(stage, "Biçim Hatası", "Geçersiz Sayı", "Maksimum token alanı geçerli bir tam sayı olmalıdır.");
            } catch (IllegalArgumentException ex) {
                MaterialDialog.showError(stage, "Doğrulama Hatası", "Profil kaydedilemedi", ex.getMessage());
            }
        });

        probeBtn.setOnAction(e -> {
            try {
                persistCurrentForm.run();
            } catch (Exception ex) {
                MaterialDialog.showError(stage, "Doğrulama Hatası", "İşlem başarısız", ex.getMessage());
                return;
            }
            ProviderProfile target = profileListView.getSelectionModel().getSelectedItem();
            if (target == null) {
                return;
            }
            probeBtn.setDisable(true);
            probeStatusLbl.setText("⏳ Sunucu sorgulanıyor: " + target.getBaseUrl() + " ...");
            LLMProvider provider = providerRegistry.getProvider(target.getId());
            CompletableFuture.supplyAsync(provider::probeModelsAndHealth)
                .thenAccept(result -> Platform.runLater(() -> {
                    probeBtn.setDisable(false);
                    if (result.reachable()) {
                        target.setLastLatencyMs(result.latencyMs());
                        if (!result.models().isEmpty()) {
                            target.setCachedModels(result.models());
                            modelField.setItems(FXCollections.observableArrayList(result.models()));
                            if (modelField.getValue() == null || modelField.getValue().isBlank()) {
                                modelField.setValue(result.models().get(0));
                                target.setDefaultModel(result.models().get(0));
                            }
                        }
                        providerRegistry.saveProfile(target);
                        onProfilesUpdated.run();
                        probeStatusLbl.setText("● " + result.statusSummary());
                    } else {
                        probeStatusLbl.setText("✕ " + result.statusSummary());
                    }
                }));
        });

        closeBtn.setOnAction(e -> stage.close());

        if (!profileListView.getItems().isEmpty()) {
            profileListView.getSelectionModel().selectFirst();
        }

        HBox bodyBox = new HBox(12, leftPane, rightPane);
        bodyBox.setPadding(new Insets(14, 16, 16, 16));
        HBox.setHgrow(rightPane, Priority.ALWAYS);
        root.setCenter(bodyBox);

        Scene scene = new Scene(root);
        String css = getClass().getResource("/styles/material-you-base.css").toExternalForm();
        scene.getStylesheets().add(css);
        ThemeManager.applyTheme(root, activeTheme);
        stage.setScene(scene);
        stage.show();
    }
}
