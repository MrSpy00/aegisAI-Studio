package com.aegissoft.aegisai.ui;

import com.aegissoft.aegisai.exception.StorageException;
import com.aegissoft.aegisai.model.KeySourceType;
import com.aegissoft.aegisai.model.ProviderPreset;
import com.aegissoft.aegisai.model.ProviderProfile;
import com.aegissoft.aegisai.service.KeyVaultService;
import com.aegissoft.aegisai.service.ProviderRegistry;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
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

/**
 * Material You Dialog for managing Provider Profiles ("Brains") and the Zero-Leakage Key Vault.
 */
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
        Stage stage = new Stage();
        stage.initOwner(owner);
        stage.initModality(Modality.WINDOW_MODAL);
        stage.setTitle("Beyin (Sağlayıcı Profil) & Anahtar Kasası Yönetimi");

        BorderPane root = new BorderPane();
        root.setPadding(new Insets(18));
        root.setPrefSize(820, 540);

        ListView<ProviderProfile> profileListView = new ListView<>(
            FXCollections.observableArrayList(providerRegistry.getAllProfiles())
        );
        profileListView.setPrefWidth(250);
        profileListView.getStyleClass().add("m3-nav-list");

        Button addFromPresetBtn = new Button("+ Yeni Beyin Profili");
        addFromPresetBtn.getStyleClass().add("m3-btn-tonal");
        addFromPresetBtn.setMaxWidth(Double.MAX_VALUE);

        Button deleteProfileBtn = new Button("Seçili Profili Sil");
        deleteProfileBtn.getStyleClass().add("m3-btn-danger");
        deleteProfileBtn.setMaxWidth(Double.MAX_VALUE);

        VBox leftPane = new VBox(10, new Label("Kayıtlı Beyin Profilleri"), profileListView, addFromPresetBtn, deleteProfileBtn);
        VBox.setVgrow(profileListView, Priority.ALWAYS);
        leftPane.getStyleClass().add("m3-card");
        leftPane.setPadding(new Insets(12));

        // Form fields
        ComboBox<ProviderPreset> presetCombo = new ComboBox<>(FXCollections.observableArrayList(ProviderPreset.values()));
        TextField nameField = new TextField();
        TextField urlField = new TextField();
        TextField modelField = new TextField();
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

        Button saveBtn = new Button("Profili ve Anahtarı Kaydet");
        saveBtn.getStyleClass().add("m3-btn-filled");
        MotionEngine.attachTactilePhysics(saveBtn);

        Button closeBtn = new Button("Kapat");
        HBox bottomBar = new HBox(10, new Region(), closeBtn, saveBtn);
        HBox.setHgrow(bottomBar.getChildren().get(0), Priority.ALWAYS);
        bottomBar.setAlignment(Pos.CENTER_RIGHT);

        VBox rightPane = new VBox(14, new Label("Beyin Yapılandırma Detayları"), grid, securityNote, new Region(), bottomBar);
        VBox.setVgrow(rightPane.getChildren().get(3), Priority.ALWAYS);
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
            modelField.setText(selected.getDefaultModel());
            reflectionModelField.setText(selected.getReflectionModel());
            tempSlider.setValue(selected.getTemperature());
            maxTokensField.setText(String.valueOf(selected.getMaxTokens()));
            keySourceCombo.setValue(selected.getKeySourceType());
            envVarField.setText(selected.getEnvVarName());
            secretKeyField.clear();
        });

        presetCombo.setOnAction(e -> {
            ProviderPreset p = presetCombo.getValue();
            if (p != null && profileListView.getSelectionModel().getSelectedItem() == null) {
                nameField.setText(p.getDisplayName());
                urlField.setText(p.getDefaultBaseUrl());
                modelField.setText(p.getDefaultModel());
                keySourceCombo.setValue(p.getDefaultKeySource());
                envVarField.setText(p.getDefaultEnvVar());
            }
        });

        addFromPresetBtn.setOnAction(e -> {
            ProviderProfile created = ProviderProfile.fromPreset(null, ProviderPreset.LM_STUDIO);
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
                    new Alert(Alert.AlertType.WARNING, "Varsayılan Offline Mock profili silinemez.").showAndWait();
                    return;
                }
                profileListView.setItems(FXCollections.observableArrayList(providerRegistry.getAllProfiles()));
                if (!profileListView.getItems().isEmpty()) {
                    profileListView.getSelectionModel().selectFirst();
                }
                onProfilesUpdated.run();
            }
        });

        saveBtn.setOnAction(e -> {
            ProviderProfile target = profileListView.getSelectionModel().getSelectedItem();
            if (target == null) {
                target = new ProviderProfile();
            }
            try {
                ProviderPreset chosenPreset = presetCombo.getValue() != null ? presetCombo.getValue() : ProviderPreset.LM_STUDIO;
                target.setPreset(chosenPreset);
                target.setProtocol(chosenPreset.getProtocol());
                target.setLocalEndpoint(chosenPreset.isLocalEndpoint());
                target.setDisplayName(nameField.getText());
                target.setBaseUrl(urlField.getText());
                target.setDefaultModel(modelField.getText());
                target.setReflectionModel(reflectionModelField.getText());
                target.setTemperature(tempSlider.getValue());
                target.setMaxTokens(Integer.parseInt(maxTokensField.getText().trim()));
                target.setKeySourceType(keySourceCombo.getValue());
                target.setEnvVarName(envVarField.getText());

                String enteredSecret = secretKeyField.getText();
                if (enteredSecret != null && !enteredSecret.isBlank()) {
                    if (target.getKeySourceType() == KeySourceType.ENCRYPTED_VAULT) {
                        keyVaultService.putVaultKey(target.getId(), enteredSecret);
                    } else {
                        target.setKeySourceType(KeySourceType.SESSION_MEMORY);
                        keyVaultService.putSessionKey(target.getId(), enteredSecret);
                    }
                }

                providerRegistry.saveProfile(target);
                profileListView.setItems(FXCollections.observableArrayList(providerRegistry.getAllProfiles()));
                profileListView.getSelectionModel().select(target);
                onProfilesUpdated.run();
            } catch (NumberFormatException nfe) {
                new Alert(Alert.AlertType.ERROR, "Maksimum token alanı geçerli bir tam sayı olmalıdır.").showAndWait();
            } catch (IllegalArgumentException | StorageException ex) {
                new Alert(Alert.AlertType.ERROR, ex.getMessage()).showAndWait();
            }
        });

        closeBtn.setOnAction(e -> stage.close());

        if (!profileListView.getItems().isEmpty()) {
            profileListView.getSelectionModel().selectFirst();
        }

        root.setLeft(leftPane);
        root.setCenter(rightPane);

        Scene scene = new Scene(root);
        String css = getClass().getResource("/styles/material-you-base.css").toExternalForm();
        scene.getStylesheets().add(css);
        ThemeManager.applyTheme(root, activeTheme);
        stage.setScene(scene);
        stage.show();
    }
}
