package com.aegissoft.aegisai.ui;

import com.aegissoft.aegisai.exception.StorageException;
import com.aegissoft.aegisai.model.AppSettings;
import com.aegissoft.aegisai.model.KeySourceType;
import com.aegissoft.aegisai.model.Persona;
import com.aegissoft.aegisai.model.ProviderPreset;
import com.aegissoft.aegisai.model.ProviderProfile;
import com.aegissoft.aegisai.model.ProviderProtocol;
import com.aegissoft.aegisai.provider.LLMProvider;
import com.aegissoft.aegisai.service.KeyVaultService;
import com.aegissoft.aegisai.service.ProviderRegistry;
import com.aegissoft.aegisai.service.WorkspaceIdentityService;
import com.aegissoft.aegisai.storage.AppPaths;
import com.aegissoft.aegisai.storage.JsonPersonaRepository;
import com.aegissoft.aegisai.storage.Repository;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Slider;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import java.awt.Desktop;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;

public final class SettingsDialog {
    private final Stage dialogStage;
    private final AppSettings settings;
    private final ProviderRegistry providerRegistry;
    private final KeyVaultService keyVaultService;
    private final AppPaths appPaths;
    private final WorkspaceIdentityService workspaceIdentityService;
    private final Repository<Persona, String> personaRepository;
    private final List<Persona> personas;
    private final Runnable onSettingsSaved;
    private final BiConsumer<ProviderProfile, String> onApplyActiveBrain;

    private final List<Button> navButtons = new ArrayList<>();
    private final StackPane contentArea = new StackPane();
    private final BorderPane rootPane = new BorderPane();

    private final ObservableList<ProviderProfile> filteredProfiles = FXCollections.observableArrayList();
    private final ListView<ProviderProfile> profileListView = new ListView<>(filteredProfiles);
    private final ObservableList<String> discoveredModelsList = FXCollections.observableArrayList();
    private final ListView<String> discoveredModelsView = new ListView<>(discoveredModelsList);

    private TextField searchProfileField;
    private ComboBox<String> categoryFilterCombo;
    private TextField nameField;
    private ComboBox<ProviderProtocol> protocolCombo;
    private TextField baseUrlField;
    private TextField defaultModelField;
    private TextField reflectionModelField;
    private TextField temperatureField;
    private TextField maxTokensField;
    private TextField envVarField;
    private TextField timeoutField;
    private ComboBox<KeySourceType> keySourceCombo;
    private PasswordField apiKeyField;
    private TextArea customHeadersArea;
    private Label keyStatusBadge;
    private Label probeResultLabel;
    private Hyperlink portalLink;

    public SettingsDialog(
        Stage owner,
        AppSettings settings,
        ProviderRegistry providerRegistry,
        KeyVaultService keyVaultService,
        AppPaths appPaths,
        List<Persona> personas,
        Runnable onSettingsSaved,
        BiConsumer<ProviderProfile, String> onApplyActiveBrain
    ) {
        this(
            owner,
            settings,
            providerRegistry,
            keyVaultService,
            appPaths,
            new WorkspaceIdentityService(appPaths),
            personas,
            onSettingsSaved,
            onApplyActiveBrain
        );
    }

    public SettingsDialog(
        Stage owner,
        AppSettings settings,
        ProviderRegistry providerRegistry,
        KeyVaultService keyVaultService,
        AppPaths appPaths,
        WorkspaceIdentityService workspaceIdentityService,
        List<Persona> personas,
        Runnable onSettingsSaved,
        BiConsumer<ProviderProfile, String> onApplyActiveBrain
    ) {
        this(
            owner,
            settings,
            providerRegistry,
            keyVaultService,
            appPaths,
            workspaceIdentityService,
            new JsonPersonaRepository(appPaths),
            personas,
            onSettingsSaved,
            onApplyActiveBrain
        );
    }

    public SettingsDialog(
        Stage owner,
        AppSettings settings,
        ProviderRegistry providerRegistry,
        KeyVaultService keyVaultService,
        AppPaths appPaths,
        WorkspaceIdentityService workspaceIdentityService,
        Repository<Persona, String> personaRepository,
        List<Persona> personas,
        Runnable onSettingsSaved,
        BiConsumer<ProviderProfile, String> onApplyActiveBrain
    ) {
        this.settings = settings;
        this.providerRegistry = providerRegistry;
        this.keyVaultService = keyVaultService;
        this.appPaths = appPaths;
        this.workspaceIdentityService = workspaceIdentityService != null
            ? workspaceIdentityService
            : new WorkspaceIdentityService(appPaths);
        this.personaRepository = personaRepository != null
            ? personaRepository
            : new JsonPersonaRepository(appPaths);
        this.personas = new ArrayList<>(personas != null ? personas : this.personaRepository.findAll());
        this.onSettingsSaved = onSettingsSaved;
        this.onApplyActiveBrain = onApplyActiveBrain;

        this.dialogStage = new Stage(StageStyle.UNDECORATED);
        this.dialogStage.initOwner(owner);
        this.dialogStage.initModality(Modality.APPLICATION_MODAL);
        this.dialogStage.setTitle("aegisAI Studio — Ayarlar & Sistem Kontrol Merkezi");
        KrakenLogoView.applyStageIcons(this.dialogStage);

        rootPane.getStyleClass().add("app-root-frame");
        applyCurrentThemeClass(rootPane);

        HBox titleBar = buildCustomDialogTitleBar();
        rootPane.setTop(titleBar);

        VBox leftNav = buildNavigationSidebar();
        rootPane.setLeft(leftNav);

        contentArea.setPadding(new Insets(12));
        rootPane.setCenter(contentArea);

        HBox footerBar = buildFooterBar();
        rootPane.setBottom(footerBar);

        WindowChromeHelper chromeHelper = new WindowChromeHelper(dialogStage, 940, 640);
        chromeHelper.attachHeaderDrag(titleBar, null);
        chromeHelper.attachEdgeResize(rootPane);

        Scene scene = new Scene(rootPane, 1160, 760);
        String css = Objects.requireNonNull(getClass().getResource("/styles/material-you-base.css")).toExternalForm();
        scene.getStylesheets().add(css);
        dialogStage.setScene(scene);

        selectCategory(0);
    }

    private void applyCurrentThemeClass(Region target) {
        for (ThemeManager.MaterialTheme t : ThemeManager.MaterialTheme.values()) {
            if (t.name().equalsIgnoreCase(settings.getThemePreset())) {
                ThemeManager.applyTheme(target, t);
                return;
            }
        }
        ThemeManager.applyTheme(target, ThemeManager.MaterialTheme.CRIMSON_KRAKEN);
    }

    private HBox buildCustomDialogTitleBar() {
        HBox bar = new HBox(12);
        bar.getStyleClass().add("window-titlebar");
        bar.setAlignment(Pos.CENTER_LEFT);

        KrakenLogoView logo = new KrakenLogoView(26);
        Label title = new Label("Ayarlar & Sistem Kontrol Merkezi");
        title.getStyleClass().add("m3-title-medium");
        title.setMinWidth(Region.USE_PREF_SIZE);

        Label subtitle = new Label(ProviderPreset.values().length + " Küresel/Yerel Sağlayıcı · Canlı Model Sorgulama · Kriptografik Kasa · Otonom Persona");
        subtitle.getStyleClass().add("muted-label");
        subtitle.setMinWidth(Region.USE_PREF_SIZE);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button closeBtn = new Button();
        closeBtn.setGraphic(AegisIcons.styledIcon(AegisIcons.CLOSE, 0.72));
        closeBtn.getStyleClass().add("window-close-btn");
        closeBtn.setMinWidth(Region.USE_PREF_SIZE);
        closeBtn.setOnAction(e -> saveAndClose());

        bar.getChildren().addAll(logo, title, subtitle, spacer, closeBtn);
        return bar;
    }

    private VBox buildNavigationSidebar() {
        VBox nav = new VBox(4);
        nav.setPrefWidth(246);
        nav.setMinWidth(240);
        nav.setPadding(new Insets(12, 10, 12, 12));
        nav.setStyle("-fx-background-color: -m3-surface-low; -fx-border-color: transparent -m3-outline-subtle transparent transparent; -fx-border-width: 0 1 0 0;");

        Label navHeader = new Label("AYAR KATEGORİLERİ");
        navHeader.getStyleClass().add("section-title");
        navHeader.setPadding(new Insets(0, 0, 6, 6));

        String[] categories = {
            "Sağlayıcılar & Canlı Modeller",
            "Yapay Zeka & Çıkarım Motoru",
            "Persona, Hafıza & Otonomi",
            "Profil & Kimlik (USER/SOUL)",
            "Görünüm, Tema & Arayüz",
            "Güvenlik, .env & AES Kasa",
            "Eklentiler & Araçlar",
            "Depolama, Kısayollar & Hakkında"
        };
        String[] categoryIcons = {
            AegisIcons.GLOBE,
            AegisIcons.SPARKLES,
            AegisIcons.BRAIN,
            AegisIcons.USER_AVATAR,
            AegisIcons.PALETTE,
            AegisIcons.SHIELD,
            AegisIcons.PLUG,
            AegisIcons.DATABASE
        };

        nav.getChildren().add(navHeader);
        for (int i = 0; i < categories.length; i++) {
            final int index = i;
            Button btn = new Button(categories[i]);
            btn.setGraphic(AegisIcons.styledIcon(categoryIcons[i], 0.74, "m3-icon-primary"));
            btn.setGraphicTextGap(10);
            btn.setMaxWidth(Double.MAX_VALUE);
            btn.setMinWidth(Region.USE_PREF_SIZE);
            btn.getStyleClass().add("settings-nav-btn");
            btn.setOnAction(e -> selectCategory(index));
            navButtons.add(btn);
            nav.getChildren().add(btn);
        }

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        VBox summaryCard = new VBox(4);
        summaryCard.getStyleClass().add("surface-card");
        Label sumTitle = new Label("Kişi Kalır, Model Değişir");
        sumTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 12px;");
        Label sumDesc = new Label("Tüm ayarlar ve şifreli API anahtarları yerel diskinizde (~/.aegisai) atomik olarak saklanır.");
        sumDesc.getStyleClass().add("muted-label");
        sumDesc.setWrapText(true);
        sumDesc.setMinHeight(Region.USE_PREF_SIZE);
        summaryCard.getChildren().addAll(sumTitle, sumDesc);

        nav.getChildren().addAll(spacer, summaryCard);
        return nav;
    }

    private HBox buildFooterBar() {
        HBox footer = new HBox(12);
        footer.setAlignment(Pos.CENTER_RIGHT);
        footer.setPadding(new Insets(10, 18, 12, 18));
        footer.setStyle("-fx-background-color: -m3-surface-low; -fx-border-color: -m3-outline-subtle transparent transparent transparent; -fx-border-width: 1 0 0 0;");

        Label infoLabel = new Label("Değişiklikler anında uygulanır ve ~/.aegisai/settings.json dosyasına kaydedilir.");
        infoLabel.getStyleClass().add("muted-label");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button saveCloseBtn = new Button("Ayarları Kaydet ve Kapat");
        saveCloseBtn.getStyleClass().add("m3-btn-filled");
        saveCloseBtn.setMinWidth(Region.USE_PREF_SIZE);
        saveCloseBtn.setOnAction(e -> saveAndClose());

        footer.getChildren().addAll(infoLabel, spacer, saveCloseBtn);
        return footer;
    }

    public void selectCategory(int index) {
        for (int i = 0; i < navButtons.size(); i++) {
            Button btn = navButtons.get(i);
            btn.getStyleClass().removeAll("settings-nav-btn", "settings-nav-btn-active");
            btn.getStyleClass().add(i == index ? "settings-nav-btn-active" : "settings-nav-btn");
        }

        Node view = switch (index) {
            case 0 -> buildProvidersAndLiveModelsTab();
            case 1 -> wrapScroll(buildInferenceParametersTab());
            case 2 -> wrapScroll(buildPersonaAndMemoryTab());
            case 3 -> wrapScroll(buildProfileAndIdentityTab());
            case 4 -> wrapScroll(buildAppearanceAndThemeTab());
            case 5 -> wrapScroll(buildSecurityAndVaultTab());
            case 6 -> wrapScroll(buildPluginsAndToolsTab());
            default -> wrapScroll(buildStorageAndAboutTab());
        };

        contentArea.getChildren().setAll(view);
    }

    private ScrollPane wrapScroll(Node content) {
        ScrollPane sp = new ScrollPane(content);
        sp.setFitToWidth(true);
        sp.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        return sp;
    }

    private Node buildProvidersAndLiveModelsTab() {
        BorderPane pane = new BorderPane();
        pane.setPadding(new Insets(0));

        VBox leftCol = new VBox(8);
        leftCol.setPrefWidth(292);
        leftCol.setMinWidth(272);
        leftCol.setMaxWidth(310);
        leftCol.setPadding(new Insets(0, 12, 0, 0));

        Label listHeader = new Label("SAĞLAYICI PROFİLLERİ (" + providerRegistry.getAllProfiles().size() + ")");
        listHeader.getStyleClass().add("section-title");

        categoryFilterCombo = new ComboBox<>();
        categoryFilterCombo.getItems().addAll(
            "Tüm Kategoriler",
            "Global Bulut",
            "Yüksek Hızlı Bulut",
            "Ağ Geçidi & Router",
            "Kodlama & Ajan Ağları",
            "Asya & Küresel Bulut",
            "Arama & Araştırma",
            "Özel & Ulusal Bulut",
            "Yerel GPU Motoru"
        );
        categoryFilterCombo.getSelectionModel().selectFirst();
        categoryFilterCombo.setMaxWidth(Double.MAX_VALUE);
        categoryFilterCombo.setOnAction(e -> refreshProfileFilter());

        searchProfileField = new TextField();
        searchProfileField.setPromptText("Sağlayıcı veya URL ara...");
        searchProfileField.textProperty().addListener((obs, oldV, newV) -> refreshProfileFilter());

        profileListView.getStyleClass().add("m3-nav-list");
        profileListView.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(ProviderProfile item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }
                VBox cellBox = new VBox(2);
                cellBox.setMinWidth(0);
                cellBox.prefWidthProperty().bind(lv.widthProperty().subtract(28));
                cellBox.maxWidthProperty().bind(lv.widthProperty().subtract(28));

                HBox topRow = new HBox(6);
                topRow.setAlignment(Pos.CENTER_LEFT);

                boolean ready = keyVaultService.hasConfiguredKey(item);
                javafx.scene.shape.Circle dot = new javafx.scene.shape.Circle(4);
                dot.getStyleClass().setAll("m3-status-dot", ready ? "m3-status-ready" : "m3-status-error");
                if (!ready) {
                    dot.setOpacity(0.55);
                }

                Label nameLbl = new Label(item.getDisplayName());
                nameLbl.setStyle(ready
                    ? "-fx-font-weight: bold; -fx-font-size: 12px; -fx-text-fill: -m3-text-primary;"
                    : "-fx-font-weight: bold; -fx-font-size: 12px; -fx-text-fill: -m3-text-muted;");
                nameLbl.setWrapText(true);
                nameLbl.setMinHeight(Region.USE_PREF_SIZE);
                HBox.setHgrow(nameLbl, Priority.ALWAYS);

                Label stateBadge = new Label(ready ? (item.isLocalEndpoint() ? "Yerel" : "Hazır") : "Kapalı");
                stateBadge.getStyleClass().add(ready ? "m3-status-badge-ready" : "m3-status-badge-off");
                stateBadge.setMinWidth(Region.USE_PREF_SIZE);

                topRow.getChildren().addAll(dot, nameLbl, stateBadge);

                String meta = item.getDefaultModel() + (item.getCachedModels().isEmpty()
                    ? ""
                    : " · " + item.getCachedModels().size() + " model");
                Label subLbl = new Label(meta);
                subLbl.getStyleClass().add("muted-label");
                subLbl.setStyle("-fx-font-size: 10.5px;");
                subLbl.setTextOverrun(javafx.scene.control.OverrunStyle.ELLIPSIS);

                cellBox.getChildren().addAll(topRow, subLbl);
                setGraphic(cellBox);
                setText(null);
            }
        });
        VBox.setVgrow(profileListView, Priority.ALWAYS);

        HBox addRemoveRow = new HBox(6);
        Button addCustomBtn = new Button("+ Özel API Ekle");
        addCustomBtn.getStyleClass().add("m3-btn-filled");
        addCustomBtn.setMinWidth(Region.USE_PREF_SIZE);
        addCustomBtn.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(addCustomBtn, Priority.ALWAYS);
        addCustomBtn.setOnAction(e -> createNewCustomProfile());

        Button deleteProfileBtn = new Button("Sil");
        deleteProfileBtn.getStyleClass().add("m3-btn-danger");
        deleteProfileBtn.setMinWidth(Region.USE_PREF_SIZE);
        deleteProfileBtn.setOnAction(e -> deleteSelectedProfile());
        addRemoveRow.getChildren().addAll(addCustomBtn, deleteProfileBtn);

        leftCol.getChildren().addAll(listHeader, categoryFilterCombo, searchProfileField, profileListView, addRemoveRow);

        VBox rightCol = new VBox(12);
        rightCol.setMinWidth(0);
        rightCol.setFillWidth(true);
        ScrollPane rightScroll = new ScrollPane(rightCol);
        rightScroll.setFitToWidth(true);
        rightScroll.setMinWidth(0);
        rightScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);

        VBox configCard = new VBox(10);
        configCard.getStyleClass().add("settings-section-card");
        configCard.setMinWidth(0);

        HBox cardHeader = new HBox(10);
        cardHeader.setAlignment(Pos.CENTER_LEFT);
        Label cardTitle = new Label("Sağlayıcı Yapılandırması & API Anahtarı");
        cardTitle.setStyle("-fx-font-size: 14.5px; -fx-font-weight: bold;");
        cardTitle.setWrapText(true);

        Region headerSpacer = new Region();
        HBox.setHgrow(headerSpacer, Priority.ALWAYS);

        portalLink = new Hyperlink("Anahtar Portalı ↗");
        portalLink.getStyleClass().add("md-link");
        portalLink.setMinWidth(Region.USE_PREF_SIZE);
        cardHeader.getChildren().addAll(cardTitle, headerSpacer, portalLink);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(8);
        grid.setMinWidth(0);
        ColumnConstraints labelCol = new ColumnConstraints(158, 168, 185);
        labelCol.setHgrow(Priority.NEVER);
        ColumnConstraints inputCol = new ColumnConstraints(180, 320, Double.MAX_VALUE);
        inputCol.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(labelCol, inputCol);

        nameField = new TextField();
        nameField.setMinWidth(0);
        protocolCombo = new ComboBox<>(FXCollections.observableArrayList(ProviderProtocol.values()));
        protocolCombo.setMaxWidth(Double.MAX_VALUE);
        protocolCombo.setMinWidth(0);
        baseUrlField = new TextField();
        baseUrlField.setMinWidth(0);
        defaultModelField = new TextField();
        defaultModelField.setMinWidth(0);
        reflectionModelField = new TextField();
        reflectionModelField.setMinWidth(0);
        reflectionModelField.setPromptText("(Opsiyonel — boşsa varsayılan model)");
        temperatureField = new TextField("0.7");
        temperatureField.setMinWidth(0);
        maxTokensField = new TextField("4096");
        maxTokensField.setMinWidth(0);
        keySourceCombo = new ComboBox<>(FXCollections.observableArrayList(KeySourceType.values()));
        keySourceCombo.setMaxWidth(Double.MAX_VALUE);
        keySourceCombo.setMinWidth(0);
        envVarField = new TextField();
        envVarField.setMinWidth(0);
        timeoutField = new TextField("90");
        timeoutField.setMinWidth(0);

        int r = 0;
        grid.add(createGridLabel("Profil Adı:"), 0, r);
        grid.add(nameField, 1, r++);
        grid.add(createGridLabel("Ağ Protokolü:"), 0, r);
        grid.add(protocolCombo, 1, r++);
        grid.add(createGridLabel("Base URL (Uç Nokta):"), 0, r);
        grid.add(baseUrlField, 1, r++);
        grid.add(createGridLabel("Varsayılan Model ID:"), 0, r);
        grid.add(defaultModelField, 1, r++);
        grid.add(createGridLabel("Yansıma Modeli:"), 0, r);
        grid.add(reflectionModelField, 1, r++);
        grid.add(createGridLabel("Sıcaklık / Maks Token:"), 0, r);
        HBox genParamsRow = new HBox(8, temperatureField, maxTokensField);
        HBox.setHgrow(temperatureField, Priority.ALWAYS);
        HBox.setHgrow(maxTokensField, Priority.ALWAYS);
        grid.add(genParamsRow, 1, r++);
        grid.add(createGridLabel("Anahtar Kaynağı:"), 0, r);
        grid.add(keySourceCombo, 1, r++);
        grid.add(createGridLabel("Ortam Değişkeni (.env):"), 0, r);
        grid.add(envVarField, 1, r++);
        grid.add(createGridLabel("Zaman Aşımı (Saniye):"), 0, r);
        grid.add(timeoutField, 1, r);

        VBox vaultBox = new VBox(8);
        vaultBox.getStyleClass().add("surface-card");
        vaultBox.setMinWidth(0);
        FlowPane vaultTop = new FlowPane(8, 6);
        vaultTop.setAlignment(Pos.CENTER_LEFT);
        Label vaultTitle = new Label("AES-256-GCM Kriptografik Kasa Anahtarı");
        vaultTitle.setGraphic(AegisIcons.styledIcon(AegisIcons.KEY_VAULT, 0.72, "m3-icon-primary"));
        vaultTitle.setGraphicTextGap(8);
        vaultTitle.setStyle("-fx-font-weight: bold;");
        keyStatusBadge = new Label("Kontrol ediliyor...");
        keyStatusBadge.getStyleClass().add("badge-pill");
        vaultTop.getChildren().addAll(vaultTitle, keyStatusBadge);

        HBox keyInputRow = new HBox(8);
        keyInputRow.setMinWidth(0);
        apiKeyField = new PasswordField();
        apiKeyField.setMinWidth(0);
        apiKeyField.setPromptText("API anahtarınızı buraya yapıştırın (sk-..., nvapi-..., AIza...)");
        HBox.setHgrow(apiKeyField, Priority.ALWAYS);

        Button saveKeyBtn = new Button("Kasaya Kaydet");
        saveKeyBtn.getStyleClass().add("m3-btn-filled");
        saveKeyBtn.setMinWidth(Region.USE_PREF_SIZE);
        saveKeyBtn.setOnAction(e -> saveCurrentProfileAndKey());
        keyInputRow.getChildren().addAll(apiKeyField, saveKeyBtn);
        vaultBox.getChildren().addAll(vaultTop, keyInputRow);

        Label headersLbl = new Label("Özel HTTP Başlıkları (İsteğe Bağlı — 'Header-Adi: Değer'):");
        headersLbl.getStyleClass().add("muted-label");
        headersLbl.setWrapText(true);
        customHeadersArea = new TextArea();
        customHeadersArea.setPrefRowCount(2);
        customHeadersArea.setPromptText("X-Custom-Auth: token\nCF-Access-Client-Id: id");

        FlowPane actionButtonsRow = new FlowPane(8, 8);
        actionButtonsRow.setAlignment(Pos.CENTER_LEFT);

        Button saveProfileBtn = new Button("Profili Kaydet");
        saveProfileBtn.getStyleClass().add("m3-btn-tonal");
        saveProfileBtn.setMinWidth(Region.USE_PREF_SIZE);
        saveProfileBtn.setOnAction(e -> saveCurrentProfileAndKey());

        Button probeLiveBtn = new Button("Test Et & Modelleri Çek");
        probeLiveBtn.setGraphic(AegisIcons.styledIcon(AegisIcons.ZAP, 0.72, "m3-icon-on-primary"));
        probeLiveBtn.getStyleClass().add("m3-btn-filled");
        probeLiveBtn.setMinWidth(Region.USE_PREF_SIZE);
        probeLiveBtn.setOnAction(e -> runLiveProbeAndModelDiscovery());

        Button setActiveBrainBtn = new Button("Aktif Beyin Yap");
        setActiveBrainBtn.getStyleClass().add("m3-btn-tonal");
        setActiveBrainBtn.setMinWidth(Region.USE_PREF_SIZE);
        setActiveBrainBtn.setOnAction(e -> {
            saveCurrentProfileAndKey();
            ProviderProfile sel = profileListView.getSelectionModel().getSelectedItem();
            if (sel != null && onApplyActiveBrain != null) {
                String chosenModel = discoveredModelsView.getSelectionModel().getSelectedItem();
                if (chosenModel == null || chosenModel.isBlank()) {
                    chosenModel = defaultModelField.getText().trim();
                }
                onApplyActiveBrain.accept(sel, chosenModel);
                probeResultLabel.setText("Aktif beyin atandı: " + sel.getDisplayName() + " (" + chosenModel + ")");
            }
        });

        actionButtonsRow.getChildren().addAll(saveProfileBtn, probeLiveBtn, setActiveBrainBtn);
        configCard.getChildren().addAll(cardHeader, grid, vaultBox, headersLbl, customHeadersArea, actionButtonsRow);

        VBox modelsExplorerCard = new VBox(8);
        modelsExplorerCard.getStyleClass().add("settings-section-card");
        modelsExplorerCard.setMinWidth(0);

        Label modelsHeader = new Label("CANLI SORGULANAN AKTİF MODELLER (LIVE MODEL DISCOVERY)");
        modelsHeader.getStyleClass().add("section-title");

        probeResultLabel = new Label("Sağlayıcının sunduğu gerçek aktif modelleri çekmek için 'Test Et & Modelleri Çek' butonuna tıklayın.");
        probeResultLabel.getStyleClass().add("muted-label");
        probeResultLabel.setWrapText(true);
        probeResultLabel.setMinHeight(Region.USE_PREF_SIZE);

        TextField filterDiscoveredField = new TextField();
        filterDiscoveredField.setPromptText("Sorgulanan modeller içinde filtrele (örn: qwen, claude, deepseek, llama, gemini)...");

        discoveredModelsView.setPrefHeight(195);
        filterDiscoveredField.textProperty().addListener((obs, oldV, newV) -> {
            ProviderProfile sel = profileListView.getSelectionModel().getSelectedItem();
            if (sel == null) {
                return;
            }
            List<String> source = sel.getCachedModels().isEmpty()
                ? sel.getPreset().getSuggestedModels()
                : sel.getCachedModels();
            String q = newV != null ? newV.trim().toLowerCase(Locale.ROOT) : "";
            discoveredModelsList.setAll(source.stream()
                .filter(m -> q.isEmpty() || m.toLowerCase(Locale.ROOT).contains(q))
                .toList());
        });

        discoveredModelsView.getSelectionModel().selectedItemProperty().addListener((obs, oldM, newM) -> {
            if (newM != null && !newM.isBlank()) {
                defaultModelField.setText(newM);
            }
        });

        modelsExplorerCard.getChildren().addAll(modelsHeader, probeResultLabel, filterDiscoveredField, discoveredModelsView);
        rightCol.getChildren().addAll(configCard, modelsExplorerCard);

        profileListView.getSelectionModel().selectedItemProperty().addListener((obs, oldP, newP) -> populateProfileForm(newP));
        refreshProfileFilter();
        if (!filteredProfiles.isEmpty()) {
            profileListView.getSelectionModel().selectFirst();
        }

        pane.setLeft(leftCol);
        pane.setCenter(rightScroll);
        return pane;
    }

    private void refreshProfileFilter() {
        String query = searchProfileField != null && searchProfileField.getText() != null
            ? searchProfileField.getText().trim().toLowerCase(Locale.ROOT)
            : "";
        String cat = categoryFilterCombo != null && categoryFilterCombo.getValue() != null
            ? categoryFilterCombo.getValue()
            : "Tüm Kategoriler";

        List<ProviderProfile> all = providerRegistry.getAllProfiles();
        List<ProviderProfile> matched = new ArrayList<>();
        for (ProviderProfile p : all) {
            if (!"Tüm Kategoriler".equals(cat)) {
                String pCat = p.getPreset() != null ? p.getPreset().getCategory() : "Özel & Ulusal Bulut";
                if (!cat.equalsIgnoreCase(pCat)) {
                    continue;
                }
            }
            if (!query.isEmpty()) {
                String hay = (p.getDisplayName() + " " + p.getBaseUrl() + " " + p.getDefaultModel() + " " + p.getEnvVarName())
                    .toLowerCase(Locale.ROOT);
                if (!hay.contains(query)) {
                    continue;
                }
            }
            matched.add(p);
        }
        matched.sort((a, b) -> {
            boolean ra = keyVaultService.hasConfiguredKey(a);
            boolean rb = keyVaultService.hasConfiguredKey(b);
            if (ra != rb) {
                return ra ? -1 : 1;
            }
            return a.getDisplayName().compareToIgnoreCase(b.getDisplayName());
        });
        filteredProfiles.setAll(matched);
    }

    private static Label createGridLabel(String text) {
        Label lbl = new Label(text);
        lbl.setWrapText(true);
        return lbl;
    }

    private void populateProfileForm(ProviderProfile profile) {
        if (profile == null) {
            return;
        }
        nameField.setText(profile.getDisplayName());
        protocolCombo.setValue(profile.getProtocol());
        baseUrlField.setText(profile.getBaseUrl());
        defaultModelField.setText(profile.getDefaultModel());
        reflectionModelField.setText(profile.getReflectionModel());
        temperatureField.setText(String.valueOf(profile.getTemperature()));
        maxTokensField.setText(String.valueOf(profile.getMaxTokens()));
        keySourceCombo.setValue(profile.getKeySourceType());
        envVarField.setText(profile.getEnvVarName());
        timeoutField.setText(String.valueOf(profile.getTimeoutSeconds()));
        apiKeyField.clear();

        StringBuilder headersBuilder = new StringBuilder();
        for (Map.Entry<String, String> entry : profile.getCustomHeaders().entrySet()) {
            headersBuilder.append(entry.getKey()).append(": ").append(entry.getValue()).append("\n");
        }
        customHeadersArea.setText(headersBuilder.toString().trim());

        String portalUrl = profile.getPreset() != null && !profile.getPreset().getPortalUrl().isBlank()
            ? profile.getPreset().getPortalUrl()
            : profile.getBaseUrl();
        portalLink.setOnAction(e -> MarkdownRenderer.openExternalUrl(portalUrl));

        Optional<String> existingKey = keyVaultService.resolveKey(profile);
        if (profile.getKeySourceType() == KeySourceType.NONE) {
            keyStatusBadge.setText("Yerel / Anahtarsız Uç Nokta");
        } else if (existingKey.isPresent()) {
            keyStatusBadge.setText("Anahtar Hazır (" + KeyVaultService.maskSecret(existingKey.get()) + ")");
        } else {
            keyStatusBadge.setText("Anahtar Tanımlanmamış");
        }

        List<String> cached = profile.getCachedModels();
        if (cached != null && !cached.isEmpty()) {
            discoveredModelsList.setAll(cached);
            probeResultLabel.setText("Listede " + cached.size() + " model mevcut" +
                (profile.getLastLatencyMs() > 0 ? " (Son gecikme: " + profile.getLastLatencyMs() + " ms)" : "") + ".");
        } else {
            List<String> suggested = profile.getPreset().getSuggestedModels();
            discoveredModelsList.setAll(suggested);
            probeResultLabel.setText("Varsayılan model: " + profile.getDefaultModel() + ". Canlı modelleri çekmek için yukarıdaki sorgula butonuna basın.");
        }
    }

    private void saveCurrentProfileAndKey() {
        ProviderProfile selected = profileListView.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        selected.setDisplayName(nameField.getText().trim().isEmpty() ? "Sağlayıcı" : nameField.getText().trim());
        selected.setProtocol(protocolCombo.getValue() != null ? protocolCombo.getValue() : ProviderProtocol.OPENAI_COMPATIBLE);
        selected.setBaseUrl(baseUrlField.getText().trim());
        selected.setDefaultModel(defaultModelField.getText().trim().isEmpty() ? "default" : defaultModelField.getText().trim());
        selected.setReflectionModel(reflectionModelField.getText() != null ? reflectionModelField.getText().trim() : "");
        try {
            double temp = Double.parseDouble(temperatureField.getText().trim().replace(',', '.'));
            selected.setTemperature(Math.max(0.0, Math.min(2.0, temp)));
        } catch (Exception ignored) {
            selected.setTemperature(0.7);
        }
        try {
            int maxTok = Integer.parseInt(maxTokensField.getText().trim());
            if (maxTok > 0) {
                selected.setMaxTokens(maxTok);
            }
        } catch (Exception ignored) {
            selected.setMaxTokens(4096);
        }
        selected.setKeySourceType(keySourceCombo.getValue() != null ? keySourceCombo.getValue() : KeySourceType.ENV_VAR);
        selected.setEnvVarName(envVarField.getText().trim());
        selected.setLocalEndpoint(selected.getBaseUrl().contains("127.0.0.1") || selected.getBaseUrl().contains("localhost"));

        try {
            selected.setTimeoutSeconds(Math.max(10, Integer.parseInt(timeoutField.getText().trim())));
        } catch (Exception ignored) {
            selected.setTimeoutSeconds(90);
        }

        Map<String, String> parsedHeaders = new LinkedHashMap<>();
        if (customHeadersArea.getText() != null && !customHeadersArea.getText().isBlank()) {
            for (String line : customHeadersArea.getText().split("\\r?\\n")) {
                int idx = line.indexOf(':');
                if (idx > 0) {
                    String k = line.substring(0, idx).trim();
                    String v = line.substring(idx + 1).trim();
                    if (!k.isEmpty()) {
                        parsedHeaders.put(k, v);
                    }
                }
            }
        }
        selected.setCustomHeaders(parsedHeaders);

        String enteredKey = apiKeyField.getText();
        if (enteredKey != null && !enteredKey.isBlank()) {
            try {
                selected.setKeySourceType(KeySourceType.ENCRYPTED_VAULT);
                keySourceCombo.setValue(KeySourceType.ENCRYPTED_VAULT);
                keyVaultService.putVaultKey(selected.getId(), enteredKey.trim());
            } catch (StorageException ex) {
                keyVaultService.putSessionKey(selected.getId(), enteredKey.trim());
            }
            apiKeyField.clear();
        }

        providerRegistry.saveProfile(selected);
        profileListView.refresh();
        populateProfileForm(selected);
        if (onSettingsSaved != null) {
            onSettingsSaved.run();
        }
    }

    private void runLiveProbeAndModelDiscovery() {
        saveCurrentProfileAndKey();
        ProviderProfile selected = profileListView.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        probeResultLabel.setText("'" + selected.getDisplayName() + "' (" + selected.getBaseUrl() + ") uç noktasına bağlanılıyor ve aktif modeller sorgulanıyor...");
        LLMProvider provider = providerRegistry.getProvider(selected.getId());
        CompletableFuture.supplyAsync(provider::probeModelsAndHealth)
            .thenAccept(result -> Platform.runLater(() -> {
                if (result.isReachable()) {
                    selected.setCachedModels(result.getModels());
                    selected.setLastLatencyMs(result.getLatencyMs());
                    providerRegistry.saveProfile(selected);
                    discoveredModelsList.setAll(result.getModels());
                    if (!result.getModels().isEmpty() &&
                        (selected.getDefaultModel() == null || selected.getDefaultModel().isBlank())) {
                        defaultModelField.setText(result.getModels().get(0));
                    }
                    probeResultLabel.setText("Bağlantı Başarılı — " + result.getMessage());
                } else {
                    probeResultLabel.setText("Bağlantı Başarısız — " + result.getMessage());
                }
                profileListView.refresh();
                if (onSettingsSaved != null) {
                    onSettingsSaved.run();
                }
            }));
    }

    private void createNewCustomProfile() {
        ProviderProfile custom = ProviderProfile.fromPreset(
            "profile-custom-" + (System.currentTimeMillis() % 100000),
            ProviderPreset.CUSTOM_ENDPOINT
        );
        custom.setDisplayName("Özel API Sunucusu #" + (providerRegistry.getAllProfiles().size() + 1));
        providerRegistry.saveProfile(custom);
        refreshProfileFilter();
        profileListView.getSelectionModel().select(custom);
    }

    private void deleteSelectedProfile() {
        ProviderProfile selected = profileListView.getSelectionModel().getSelectedItem();
        if (selected == null || providerRegistry.getAllProfiles().size() <= 1) {
            return;
        }
        boolean ok = MaterialDialog.showConfirm(
            dialogStage,
            "Sağlayıcı Profilini Sil",
            "\"" + selected.getDisplayName() + "\" profili silinsin mi?",
            "Seçili sağlayıcı yapılandırması listeden kaldırılacak (şifreli kasadaki diğer anahtarlar korunur)."
        );
        if (!ok) {
            return;
        }
        providerRegistry.deleteProfile(selected.getId());
        refreshProfileFilter();
        if (!filteredProfiles.isEmpty()) {
            profileListView.getSelectionModel().selectFirst();
        }
        if (onSettingsSaved != null) {
            onSettingsSaved.run();
        }
    }

    private Node buildInferenceParametersTab() {
        VBox box = new VBox(14);
        box.getStyleClass().add("settings-section-card");

        Label title = new Label("Yapay Zeka & Çıkarım Parametreleri");
        title.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

        Label tempValLbl = new Label(String.format(Locale.US, "Varsayılan Yaratıcılık (Temperature): %.2f", settings.getGlobalTemperature()));
        Slider tempSlider = new Slider(0.0, 2.0, settings.getGlobalTemperature());
        tempSlider.valueProperty().addListener((obs, o, n) -> {
            double v = Math.round(n.doubleValue() * 100.0) / 100.0;
            settings.setGlobalTemperature(v);
            tempValLbl.setText(String.format(Locale.US, "Varsayılan Yaratıcılık (Temperature): %.2f", v));
        });

        HBox tokensRow = new HBox(12);
        tokensRow.setAlignment(Pos.CENTER_LEFT);
        Label maxTokLbl = new Label("Maksimum Çıktı Token Sınırı (Max Tokens):");
        TextField maxTokField = new TextField(String.valueOf(settings.getGlobalMaxTokens()));
        maxTokField.setPrefWidth(140);
        maxTokField.textProperty().addListener((obs, o, n) -> {
            try {
                settings.setGlobalMaxTokens(Integer.parseInt(n.trim()));
            } catch (NumberFormatException ignored) {
            }
        });
        tokensRow.getChildren().addAll(maxTokLbl, maxTokField);

        HBox timeoutRow = new HBox(12);
        timeoutRow.setAlignment(Pos.CENTER_LEFT);
        Label timeoutLbl = new Label("Ağ İsteği Zaman Aşımı (Saniye):");
        TextField reqTimeoutField = new TextField(String.valueOf(settings.getRequestTimeoutSeconds()));
        reqTimeoutField.setPrefWidth(140);
        reqTimeoutField.textProperty().addListener((obs, o, n) -> {
            try {
                settings.setRequestTimeoutSeconds(Integer.parseInt(n.trim()));
            } catch (NumberFormatException ignored) {
            }
        });
        timeoutRow.getChildren().addAll(timeoutLbl, reqTimeoutField);

        HBox streamRow = buildToggleRow(
            "Canlı Akış (SSE / NDJSON Token Streaming)",
            "Yanıtları beklemeden üretildiği anda kelime kelime ekrana aktarır.",
            settings.isStreamResponses(),
            settings::setStreamResponses
        );

        HBox autoDiscoverRow = buildToggleRow(
            "Sağlayıcı Seçildiğinde Aktif Modelleri Otomatik Sorgula",
            "Üst çubuktan farklı bir beyin seçildiğinde sunucudaki gerçek aktif modelleri arka planda otomatik yeniler.",
            settings.isAutoDiscoverModelsOnSelect(),
            settings::setAutoDiscoverModelsOnSelect
        );

        HBox autoCompressRow = buildToggleRow(
            "Akıllı Sohbet Sıkıştırma (Auto Context Compression)",
            "Uzun sohbetlerde token sınırına yaklaşıldığında önceki mesajları anlamsal matris halinde özetler ve hafızaya aktarır.",
            settings.isAutoCompressEnabled(),
            settings::setAutoCompressEnabled
        );

        FlowPane compressThresholdsRow = new FlowPane(10, 8);
        compressThresholdsRow.setAlignment(Pos.CENTER_LEFT);
        Label msgThreshLbl = new Label("Sıkıştırma Mesaj Eşiği:");
        TextField msgThreshField = new TextField(String.valueOf(settings.getAutoCompressMessageThreshold()));
        msgThreshField.setPrefWidth(82);
        msgThreshField.textProperty().addListener((obs, o, n) -> {
            try {
                settings.setAutoCompressMessageThreshold(Integer.parseInt(n.trim()));
            } catch (NumberFormatException ignored) {
            }
        });
        Label tokenThreshLbl = new Label("Token Eşiği:");
        TextField tokenThreshField = new TextField(String.valueOf(settings.getAutoCompressTokenThreshold()));
        tokenThreshField.setPrefWidth(100);
        tokenThreshField.textProperty().addListener((obs, o, n) -> {
            try {
                settings.setAutoCompressTokenThreshold(Integer.parseInt(n.trim()));
            } catch (NumberFormatException ignored) {
            }
        });
        compressThresholdsRow.getChildren().addAll(msgThreshLbl, msgThreshField, tokenThreshLbl, tokenThreshField);

        HBox autoRetryRow = buildToggleRow(
            "HTTP 429 & Geçici Hatalarda Akıllı Tekrar Dene (Smart Backoff)",
            "İstek sınırı (429) veya geçici ağ kesintilerinde Retry-After / üstel bekleme süresiyle yanıtı otomatik kurtarır.",
            settings.isAutoRetryOnRateLimitEnabled(),
            settings::setAutoRetryOnRateLimitEnabled
        );

        HBox retryCountRow = new HBox(12);
        retryCountRow.setAlignment(Pos.CENTER_LEFT);
        Label retryCountLbl = new Label("Maksimum Otomatik Yeniden Deneme (0 – 4):");
        TextField retryCountField = new TextField(String.valueOf(settings.getMaxRateLimitRetries()));
        retryCountField.setPrefWidth(76);
        retryCountField.textProperty().addListener((obs, o, n) -> {
            try {
                settings.setMaxRateLimitRetries(Integer.parseInt(n.trim()));
            } catch (NumberFormatException ignored) {
            }
        });
        retryCountRow.getChildren().addAll(retryCountLbl, retryCountField);

        HBox autoFallbackRow = buildToggleRow(
            "Kota / Hata Durumunda Yedek Beyne Otomatik Geç (Auto Fallback)",
            "Birincil model yanıt veremediğinde veya 429 kotası dolduğunda hazır başka bir aktif sağlayıcıya kesintisiz geçer.",
            settings.isAutoFallbackEnabled(),
            settings::setAutoFallbackEnabled
        );

        HBox autoTitleRow = buildToggleRow(
            "İlk Mesajdan Otomatik Sohbet Başlığı Üret (Auto-Title)",
            "Yeni bir sohbet başlatıldığında ilk sorunuzu analiz edip kenar çubuğu başlığını anlamlı hale getirir.",
            settings.isAutoGenerateChatTitle(),
            settings::setAutoGenerateChatTitle
        );

        HBox autoScrollRow = buildToggleRow(
            "Canlı Akış Sırasında En Alta Otomatik Sabitle (Auto-Scroll)",
            "Kullanıcı yukarı kaydırmadığı sürece akış ve Markdown tabloları büyüdükçe sohbeti pürüzsüzce en altta tutar.",
            settings.isAutoScrollDuringStream(),
            settings::setAutoScrollDuringStream
        );

        Label sysPrefixLbl = new Label("Küresel Sistem Yönergesi Öneki (Tüm Personaların Önüne Eklenir):");
        sysPrefixLbl.setStyle("-fx-font-weight: bold;");
        TextArea sysPrefixArea = new TextArea(settings.getGlobalSystemInstructionPrefix());
        sysPrefixArea.getStyleClass().add("m3-settings-textarea");
        sysPrefixArea.setPrefRowCount(4);
        sysPrefixArea.setPromptText("Örn: Yanıtlarında her zaman temiz mimari prensiplerini gözet ve gereksiz dolgu cümlelerinden kaçın...");
        sysPrefixArea.textProperty().addListener((obs, o, n) -> settings.setGlobalSystemInstructionPrefix(n));

        Button applyAllProfilesBtn = new Button("Varsayılan Sıcaklık / Token / Zaman Aşımını Tüm Profillere Uygula");
        applyAllProfilesBtn.getStyleClass().add("m3-btn-tonal");
        applyAllProfilesBtn.setMinWidth(Region.USE_PREF_SIZE);
        applyAllProfilesBtn.setOnAction(e -> {
            for (ProviderProfile p : providerRegistry.getAllProfiles()) {
                p.setTemperature(settings.getGlobalTemperature());
                p.setMaxTokens(settings.getGlobalMaxTokens());
                p.setTimeoutSeconds(settings.getRequestTimeoutSeconds());
                providerRegistry.saveProfile(p);
            }
            if (onSettingsSaved != null) {
                onSettingsSaved.run();
            }
            MaterialDialog.showInfo(dialogStage, "Parametreler Uygulandı", "Küresel çıkarım varsayılanları tüm profillere yazıldı",
                String.format(Locale.US, "Temperature: %.2f · Max Tokens: %d · Zaman Aşımı: %d sn",
                    settings.getGlobalTemperature(), settings.getGlobalMaxTokens(), settings.getRequestTimeoutSeconds()));
        });

        box.getChildren().addAll(
            title,
            tempValLbl, tempSlider,
            tokensRow,
            timeoutRow,
            applyAllProfilesBtn,
            streamRow,
            autoDiscoverRow,
            autoCompressRow,
            compressThresholdsRow,
            autoRetryRow,
            retryCountRow,
            autoFallbackRow,
            autoTitleRow,
            autoScrollRow,
            sysPrefixLbl, sysPrefixArea
        );
        return box;
    }

    private Node buildPersonaAndMemoryTab() {
        VBox box = new VBox(14);
        box.getStyleClass().add("settings-section-card");

        Label title = new Label("Persona Varlığı, Çok Katmanlı Hafıza & Otonomi Motoru");
        title.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

        HBox defaultPersonaRow = new HBox(12);
        defaultPersonaRow.setAlignment(Pos.CENTER_LEFT);
        Label defPersonaLbl = new Label("Varsayılan Başlangıç Personası:");
        ComboBox<Persona> personaCombo = new ComboBox<>(FXCollections.observableArrayList(personas));
        for (Persona p : personas) {
            if (p.getId().equals(settings.getDefaultPersonaId())) {
                personaCombo.getSelectionModel().select(p);
                break;
            }
        }
        personaCombo.setOnAction(e -> {
            Persona sel = personaCombo.getValue();
            if (sel != null) {
                settings.setDefaultPersonaId(sel.getId());
            }
        });
        defaultPersonaRow.getChildren().addAll(defPersonaLbl, personaCombo);

        HBox reflectionRow = buildToggleRow(
            "Otonom İç Ses & Yansıma Motoru (Autonomous Reflection)",
            "Her sohbet turundan sonra personanın ruh halini (Mood), ilişkisel güvenini ve teknik görüşlerini (Opinions) otonom günceller.",
            settings.isAutonomousReflectionEnabled(),
            settings::setAutonomousReflectionEnabled
        );

        HBox memoryExtractRow = buildToggleRow(
            "Otonom Çok Katmanlı Hafıza Çıkarımı (Auto Memory Extraction)",
            "Sohbetlerdeki önemli mimari kararları ve kullanıcı tercihlerini kalıcı hafıza deposuna otomatik kaydeder.",
            settings.isAutoMemoryExtractionEnabled(),
            settings::setAutoMemoryExtractionEnabled
        );

        HBox transplantBannerRow = buildToggleRow(
            "Beyin Nakli Sistem Kayıtlarını Sohbette Göster",
            "Sohbet ortasında model veya sağlayıcı değiştirildiğinde geçiş bilgisini sohbette kayıt altına alır.",
            settings.isShowBrainTransplantNotification(),
            settings::setShowBrainTransplantNotification
        );

        Label memCountLbl = new Label("Her İstemde (Prompt) Enjekte Edilecek Maksimum Hafıza Kaydı: " + settings.getMaxInjectedMemories());
        Slider memSlider = new Slider(1, 25, settings.getMaxInjectedMemories());
        memSlider.valueProperty().addListener((obs, o, n) -> {
            int count = (int) Math.round(n.doubleValue());
            settings.setMaxInjectedMemories(count);
            memCountLbl.setText("Her İstemde (Prompt) Enjekte Edilecek Maksimum Hafıza Kaydı: " + count);
        });

        VBox studioCard = new VBox(10);
        studioCard.getStyleClass().add("surface-card");
        Label studioHeader = new Label("PERSONA STÜDYOSU (OLUŞTUR · DÜZENLE · SİL)");
        studioHeader.getStyleClass().add("section-title");

        ComboBox<Persona> editPersonaCombo = new ComboBox<>(FXCollections.observableArrayList(personas));
        editPersonaCombo.setMaxWidth(Double.MAX_VALUE);

        TextField pNameField = new TextField();
        pNameField.setPromptText("Persona adı (örn: aegis, Sentinel, Mimar)");
        TextField pRoleField = new TextField();
        pRoleField.setPromptText("Uzmanlık rolü (örn: Sistem Güvenlik Mimarı)");
        TextField pStyleField = new TextField();
        pStyleField.setPromptText("İletişim üslubu (örn: Keskin, kanıta dayalı, yüksek sinyalli)");

        TextArea pIdentityArea = new TextArea();
        pIdentityArea.getStyleClass().add("m3-settings-textarea");
        pIdentityArea.setPrefRowCount(4);
        pIdentityArea.setWrapText(true);
        pIdentityArea.setPromptText("Kimlik çerçevesi (Identity Frame)...");

        TextArea pValuesArea = new TextArea();
        pValuesArea.getStyleClass().add("m3-settings-textarea");
        pValuesArea.setPrefRowCount(3);
        pValuesArea.setWrapText(true);
        pValuesArea.setPromptText("Çekirdek değerler (her satıra bir değer)...");

        final boolean[] autoObjFlag = { true };
        AegisToggleSwitch autoObjSwitch = new AegisToggleSwitch(true, v -> autoObjFlag[0] = v);
        HBox autoObjRow = new HBox(10, new Label("Yapıcı Teknik İtiraz (AutonomyPolicy):"), new Region(), autoObjSwitch);
        autoObjRow.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(autoObjRow.getChildren().get(1), Priority.ALWAYS);

        Runnable loadPersonaIntoStudio = () -> {
            Persona sel = editPersonaCombo.getValue();
            if (sel == null) {
                return;
            }
            pNameField.setText(sel.getName());
            pRoleField.setText(sel.getRoleTitle());
            pStyleField.setText(sel.getCommunicationStyle());
            pIdentityArea.setText(sel.getIdentityFrame());
            pValuesArea.setText(String.join("\n", sel.getCoreValues()));
            autoObjFlag[0] = sel.isAutonomousObjectionEnabled();
            autoObjSwitch.setSelected(sel.isAutonomousObjectionEnabled());
        };
        editPersonaCombo.setOnAction(e -> loadPersonaIntoStudio.run());
        if (!personas.isEmpty()) {
            editPersonaCombo.getSelectionModel().selectFirst();
            loadPersonaIntoStudio.run();
        }

        Button newPersonaBtn = new Button("+ Yeni Persona");
        newPersonaBtn.getStyleClass().add("m3-btn-tonal");
        newPersonaBtn.setMinWidth(Region.USE_PREF_SIZE);
        newPersonaBtn.setOnAction(e -> {
            Persona created = new Persona(
                "persona-custom-" + (System.currentTimeMillis() % 100000),
                "Yeni Uzman",
                "Yazılım & Sistem Uzmanı",
                "Sen bağımsız, yerel hafızasını koruyan ve kanıta dayalı analiz üreten kalıcı bir yapay zeka uzmanısın."
            );
            personaRepository.save(created);
            personas.clear();
            personas.addAll(personaRepository.findAll());
            editPersonaCombo.setItems(FXCollections.observableArrayList(personas));
            editPersonaCombo.getSelectionModel().select(created);
            personaCombo.setItems(FXCollections.observableArrayList(personas));
            loadPersonaIntoStudio.run();
            if (onSettingsSaved != null) {
                onSettingsSaved.run();
            }
        });

        Button savePersonaBtn = new Button("Personayı Kaydet");
        savePersonaBtn.getStyleClass().add("m3-btn-filled");
        savePersonaBtn.setMinWidth(Region.USE_PREF_SIZE);
        savePersonaBtn.setOnAction(e -> {
            Persona sel = editPersonaCombo.getValue();
            if (sel == null) {
                return;
            }
            try {
                if (!pNameField.getText().isBlank()) {
                    sel.setName(pNameField.getText().trim());
                }
                sel.setRoleTitle(pRoleField.getText() != null ? pRoleField.getText().trim() : "");
                sel.setCommunicationStyle(pStyleField.getText() != null ? pStyleField.getText().trim() : "");
                if (!pIdentityArea.getText().isBlank()) {
                    sel.setIdentityFrame(pIdentityArea.getText().trim());
                }
                List<String> vals = new ArrayList<>();
                if (pValuesArea.getText() != null) {
                    for (String line : pValuesArea.getText().split("\\r?\\n")) {
                        if (!line.isBlank()) {
                            vals.add(line.trim());
                        }
                    }
                }
                sel.setCoreValues(vals);
                sel.setAutonomousObjectionEnabled(autoObjFlag[0]);
                personaRepository.save(sel);
                personas.clear();
                personas.addAll(personaRepository.findAll());
                editPersonaCombo.setItems(FXCollections.observableArrayList(personas));
                editPersonaCombo.getSelectionModel().select(sel);
                personaCombo.setItems(FXCollections.observableArrayList(personas));
                if (onSettingsSaved != null) {
                    onSettingsSaved.run();
                }
                MaterialDialog.showInfo(dialogStage, "Persona Kaydedildi", sel.getName() + " güncellendi", "Kimlik çerçevesi ve çekirdek değerler diske kaydedildi.");
            } catch (Exception ex) {
                MaterialDialog.showWarning(dialogStage, "Doğrulama Hatası", "Persona kaydedilemedi", ex.getMessage());
            }
        });

        Button delPersonaBtn = new Button("Sil");
        delPersonaBtn.getStyleClass().add("m3-btn-danger");
        delPersonaBtn.setMinWidth(Region.USE_PREF_SIZE);
        delPersonaBtn.setOnAction(e -> {
            Persona sel = editPersonaCombo.getValue();
            if (sel == null || personas.size() <= 1) {
                return;
            }
            if (MaterialDialog.showConfirm(dialogStage, "Personayı Sil", "\"" + sel.getName() + "\" silinsin mi?", "Seçili persona kalıcı olarak kaldırılacaktır.")) {
                personaRepository.deleteById(sel.getId());
                personas.clear();
                personas.addAll(personaRepository.findAll());
                editPersonaCombo.setItems(FXCollections.observableArrayList(personas));
                personaCombo.setItems(FXCollections.observableArrayList(personas));
                if (!personas.isEmpty()) {
                    editPersonaCombo.getSelectionModel().selectFirst();
                    loadPersonaIntoStudio.run();
                }
                if (onSettingsSaved != null) {
                    onSettingsSaved.run();
                }
            }
        });

        FlowPane studioBtns = new FlowPane(8, 6, newPersonaBtn, savePersonaBtn, delPersonaBtn);
        studioCard.getChildren().addAll(
            studioHeader,
            editPersonaCombo,
            createGridLabel("Ad:"), pNameField,
            createGridLabel("Rol Unvanı:"), pRoleField,
            createGridLabel("İletişim Tarzı:"), pStyleField,
            createGridLabel("Kimlik Çerçevesi (Identity Frame):"), pIdentityArea,
            createGridLabel("Çekirdek Değerler (Her satıra bir ilke):"), pValuesArea,
            autoObjRow,
            studioBtns
        );

        box.getChildren().addAll(
            title,
            defaultPersonaRow,
            reflectionRow,
            memoryExtractRow,
            transplantBannerRow,
            memCountLbl,
            memSlider,
            studioCard
        );
        return box;
    }

    private Node buildProfileAndIdentityTab() {
        VBox box = new VBox(14);
        box.getStyleClass().add("settings-section-card");

        Label title = new Label("Kullanıcı Profili, Avatar & Hermes Kimlik Dosyaları (USER.md / SOUL.md)");
        title.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");
        title.setWrapText(true);

        VBox profileCard = new VBox(12);
        profileCard.getStyleClass().add("surface-card");

        HBox avatarAndFields = new HBox(16);
        avatarAndFields.setAlignment(Pos.CENTER_LEFT);

        StackPane avatarPreviewHolder = new StackPane();
        avatarPreviewHolder.setStyle("-fx-min-width: 64px; -fx-pref-width: 64px; -fx-max-width: 64px; -fx-min-height: 64px; -fx-pref-height: 64px; -fx-max-height: 64px; -fx-background-color: -m3-surface-highest; -fx-background-radius: 999; -fx-border-color: -m3-outline; -fx-border-radius: 999;");

        Runnable refreshAvatarPreview = () -> {
            avatarPreviewHolder.getChildren().clear();
            String pathStr = settings.getUserAvatarPath();
            boolean loadedImage = false;
            if (pathStr != null && !pathStr.isBlank()) {
                try {
                    Path p = Path.of(pathStr);
                    if (Files.isRegularFile(p)) {
                        Image img = new Image(p.toUri().toString(), 64, 64, true, true, false);
                        if (!img.isError()) {
                            ImageView iv = new ImageView(img);
                            iv.setFitWidth(60);
                            iv.setFitHeight(60);
                            iv.setPreserveRatio(false);
                            iv.setSmooth(true);
                            iv.setClip(new Circle(30, 30, 30));
                            avatarPreviewHolder.getChildren().add(iv);
                            loadedImage = true;
                        }
                    }
                } catch (Exception ignored) {
                }
            }
            if (!loadedImage) {
                avatarPreviewHolder.getChildren().add(AegisIcons.styledIcon(AegisIcons.USER_AVATAR, 1.35, "m3-icon-primary"));
            }
        };
        refreshAvatarPreview.run();

        VBox profileFieldsCol = new VBox(8);
        HBox.setHgrow(profileFieldsCol, Priority.ALWAYS);

        GridPane profileGrid = new GridPane();
        profileGrid.setHgap(10);
        profileGrid.setVgap(8);
        ColumnConstraints pCol0 = new ColumnConstraints(135, 145, 165);
        pCol0.setHgrow(Priority.NEVER);
        ColumnConstraints pCol1 = new ColumnConstraints(180, 340, Double.MAX_VALUE);
        pCol1.setHgrow(Priority.ALWAYS);
        profileGrid.getColumnConstraints().addAll(pCol0, pCol1);

        TextField nicknameField = new TextField(settings.getUserNickname());
        nicknameField.setMinWidth(0);
        nicknameField.setPromptText("Örn: Ada, Deniz, Takma Adınız...");
        nicknameField.textProperty().addListener((obs, o, n) -> settings.setUserNickname(n));

        TextField bioField = new TextField(settings.getUserRoleOrBio());
        bioField.setMinWidth(0);
        bioField.setPromptText("Örn: Güvenlik Araştırmacısı · Sistem Programcısı");
        bioField.textProperty().addListener((obs, o, n) -> settings.setUserRoleOrBio(n));

        profileGrid.add(createGridLabel("Takma Ad (Nickname):"), 0, 0);
        profileGrid.add(nicknameField, 1, 0);
        profileGrid.add(createGridLabel("Rol / Kısa Özet:"), 0, 1);
        profileGrid.add(bioField, 1, 1);

        FlowPane photoActions = new FlowPane(8, 8);
        Button choosePhotoBtn = new Button("Profil Fotoğrafı Seç...");
        choosePhotoBtn.getStyleClass().add("m3-btn-tonal");
        choosePhotoBtn.setMinWidth(Region.USE_PREF_SIZE);
        choosePhotoBtn.setOnAction(e -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("Profil Fotoğrafı Seç");
            chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Görsel Dosyaları", "*.png", "*.jpg", "*.jpeg", "*.webp", "*.gif")
            );
            File chosen = chooser.showOpenDialog(dialogStage);
            if (chosen != null) {
                try {
                    String storedPath = workspaceIdentityService.copyAvatarToWorkspace(chosen.toPath());
                    settings.setUserAvatarPath(storedPath);
                    refreshAvatarPreview.run();
                    if (onSettingsSaved != null) {
                        onSettingsSaved.run();
                    }
                } catch (Exception ex) {
                    MaterialDialog.showError(dialogStage, "Profil Fotoğrafı Hatası", "Görsel yüklenemedi", ex.getMessage());
                }
            }
        });

        Button clearPhotoBtn = new Button("Fotoğrafı Kaldır");
        clearPhotoBtn.getStyleClass().add("m3-btn-ghost");
        clearPhotoBtn.setMinWidth(Region.USE_PREF_SIZE);
        clearPhotoBtn.setOnAction(e -> {
            settings.setUserAvatarPath("");
            refreshAvatarPreview.run();
            if (onSettingsSaved != null) {
                onSettingsSaved.run();
            }
        });

        photoActions.getChildren().addAll(choosePhotoBtn, clearPhotoBtn);
        profileFieldsCol.getChildren().addAll(profileGrid, photoActions);
        avatarAndFields.getChildren().addAll(avatarPreviewHolder, profileFieldsCol);
        profileCard.getChildren().add(avatarAndFields);

        HBox injectMdRow = buildToggleRow(
            "USER.md ve SOUL.md Bağlam Dosyalarını Sisteme Enjekte Et",
            "Hermes ajan mimarisi gibi sohbet ve konsey başlangıcında kalıcı kullanıcı profilinizi (USER.md) ve çekirdek ruh yönergenizi (SOUL.md) enjekte eder.",
            settings.isInjectHermesMdFiles(),
            settings::setInjectHermesMdFiles
        );

        HBox enrichUserMdRow = buildToggleRow(
            "Öğrenilen Kullanıcı Gerçeklerini USER.md'ye Otomatik İşle",
            "Sohbetlerde yakalanan kalıcı USER_FACT kayıtlarını yerel USER.md dosyanıza otomatik ekleyerek uzun süreli bağlam oluşturur.",
            settings.isAutoEnrichUserMd(),
            settings::setAutoEnrichUserMd
        );

        Label mdStatusLabel = new Label("Yerel Kimlik Konumu: " + appPaths.getUserMdFile().toAbsolutePath());
        mdStatusLabel.getStyleClass().add("muted-label");
        mdStatusLabel.setWrapText(true);

        VBox userMdCard = new VBox(8);
        userMdCard.getStyleClass().add("surface-card");
        Label userMdHeader = new Label("USER.md — Kalıcı Kullanıcı Profili & Tercih Matrisi");
        userMdHeader.setStyle("-fx-font-weight: bold;");
        TextArea userMdArea = new TextArea(workspaceIdentityService.loadUserMd());
        userMdArea.setPrefRowCount(8);
        userMdArea.setWrapText(true);
        userMdArea.setStyle("-fx-font-family: \"JetBrains Mono\", \"Cascadia Code\", \"Consolas\", monospace; -fx-font-size: 12px;");

        FlowPane userMdBtns = new FlowPane(8, 6);
        Button saveUserMdBtn = new Button("USER.md Kaydet");
        saveUserMdBtn.getStyleClass().add("m3-btn-filled");
        saveUserMdBtn.setMinWidth(Region.USE_PREF_SIZE);
        saveUserMdBtn.setOnAction(e -> {
            workspaceIdentityService.saveUserMd(userMdArea.getText());
            mdStatusLabel.setText("USER.md diske atomik olarak kaydedildi.");
            if (onSettingsSaved != null) {
                onSettingsSaved.run();
            }
        });
        Button resetUserMdBtn = new Button("Varsayılana Sıfırla");
        resetUserMdBtn.getStyleClass().add("m3-btn-ghost");
        resetUserMdBtn.setMinWidth(Region.USE_PREF_SIZE);
        resetUserMdBtn.setOnAction(e -> {
            userMdArea.setText(workspaceIdentityService.resetUserMd());
            mdStatusLabel.setText("USER.md varsayılan şablona sıfırlandı.");
        });
        userMdBtns.getChildren().addAll(saveUserMdBtn, resetUserMdBtn);
        userMdCard.getChildren().addAll(userMdHeader, userMdArea, userMdBtns);

        VBox soulMdCard = new VBox(8);
        soulMdCard.getStyleClass().add("surface-card");
        Label soulMdHeader = new Label("SOUL.md — Ajan Çekirdek Ruhu & Etik / Üslup İlkeleri");
        soulMdHeader.setStyle("-fx-font-weight: bold;");
        TextArea soulMdArea = new TextArea(workspaceIdentityService.loadSoulMd());
        soulMdArea.setPrefRowCount(8);
        soulMdArea.setWrapText(true);
        soulMdArea.setStyle("-fx-font-family: \"JetBrains Mono\", \"Cascadia Code\", \"Consolas\", monospace; -fx-font-size: 12px;");

        FlowPane soulMdBtns = new FlowPane(8, 6);
        Button saveSoulMdBtn = new Button("SOUL.md Kaydet");
        saveSoulMdBtn.getStyleClass().add("m3-btn-filled");
        saveSoulMdBtn.setMinWidth(Region.USE_PREF_SIZE);
        saveSoulMdBtn.setOnAction(e -> {
            workspaceIdentityService.saveSoulMd(soulMdArea.getText());
            mdStatusLabel.setText("SOUL.md diske atomik olarak kaydedildi.");
            if (onSettingsSaved != null) {
                onSettingsSaved.run();
            }
        });
        Button resetSoulMdBtn = new Button("Varsayılana Sıfırla");
        resetSoulMdBtn.getStyleClass().add("m3-btn-ghost");
        resetSoulMdBtn.setMinWidth(Region.USE_PREF_SIZE);
        resetSoulMdBtn.setOnAction(e -> {
            soulMdArea.setText(workspaceIdentityService.resetSoulMd());
            mdStatusLabel.setText("SOUL.md varsayılan şablona sıfırlandı.");
        });
        soulMdBtns.getChildren().addAll(saveSoulMdBtn, resetSoulMdBtn);
        soulMdCard.getChildren().addAll(soulMdHeader, soulMdArea, soulMdBtns);

        box.getChildren().addAll(
            title,
            profileCard,
            injectMdRow,
            enrichUserMdRow,
            mdStatusLabel,
            userMdCard,
            soulMdCard
        );
        return box;
    }

    private Node buildAppearanceAndThemeTab() {
        VBox box = new VBox(14);
        box.getStyleClass().add("settings-section-card");

        Label title = new Label("Görünüm, Material You Temaları & Arayüz Düzeni");
        title.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

        Label themeSub = new Label("Aktif Tema Paleti (Seçtiğiniz anda tüm stüdyoya uygulanır):");
        themeSub.getStyleClass().add("muted-label");

        javafx.scene.layout.FlowPane themeCardsRow = new javafx.scene.layout.FlowPane(10, 10);
        List<VBox> themeCards = new ArrayList<>();
        for (ThemeManager.MaterialTheme theme : ThemeManager.MaterialTheme.values()) {
            VBox card = new VBox(4);
            card.getStyleClass().add("m3-theme-card");
            card.setPrefWidth(215);
            if (theme.name().equalsIgnoreCase(settings.getThemePreset())) {
                card.getStyleClass().add("m3-theme-card-active");
            }
            Label cardTitle = new Label(theme.getDisplayName());
            cardTitle.getStyleClass().add("m3-title-medium");
            Label cardDesc = new Label(switch (theme) {
                case CRIMSON_KRAKEN -> "Koyu Bordo & Sıcak Mercan";
                case ALABASTER_MONET -> "Açık Kaymak & Kırmızı Ton";
                case MIDNIGHT_LAVENDER -> "Gece Laciverti & Ametist";
                case SAGE_FOREST -> "Organik Adaçayı & Zümrüt";
            });
            cardDesc.getStyleClass().add("m3-label-muted");
            card.getChildren().addAll(cardTitle, cardDesc);
            card.setOnMouseClicked(e -> {
                settings.setThemePreset(theme.name());
                ThemeManager.applyTheme(rootPane, theme);
                for (VBox c : themeCards) {
                    c.getStyleClass().remove("m3-theme-card-active");
                }
                card.getStyleClass().add("m3-theme-card-active");
                if (onSettingsSaved != null) {
                    onSettingsSaved.run();
                }
            });
            themeCards.add(card);
            themeCardsRow.getChildren().add(card);
        }

        HBox compactRow = buildToggleRow(
            "Yoğun (Kompakt) Arayüz Modu",
            "Mesaj balonları, kenar çubuğu ve kartların iç boşluklarını daraltarak aynı ekranda daha fazla içerik gösterir.",
            settings.isCompactMode(),
            val -> {
                settings.setCompactMode(val);
                if (val) {
                    if (!rootPane.getStyleClass().contains("m3-compact")) {
                        rootPane.getStyleClass().add("m3-compact");
                    }
                } else {
                    rootPane.getStyleClass().remove("m3-compact");
                }
            }
        );

        HBox mdRow = buildToggleRow(
            "Zengin Markdown & Kod Bloğu İşleme (MarkdownRenderer)",
            "Başlıkları (#), kalın/italik metinleri, tabloları ve kopyalanabilir kod bloklarını zengin bileşenlerle işler.",
            settings.isEnableMarkdownRendering(),
            settings::setEnableMarkdownRendering
        );

        HBox telemetryRow = buildToggleRow(
            "Mesaj Gecikme (ms) ve Token Telemetri Rozetlerini Göster",
            "Her yanıt balonunun üstünde yanıt süresi ve tahmini token kullanımını gösterir.",
            settings.isShowMessageTelemetry(),
            settings::setShowMessageTelemetry
        );

        HBox leftPanelRow = buildToggleRow(
            "Başlangıçta Sol Sohbet Geçmişi Panelini Göster",
            "Uygulama açıldığında sol kenar çubuğunu görünür başlatır.",
            settings.isShowLeftSidebarByDefault(),
            settings::setShowLeftSidebarByDefault
        );

        HBox rightPanelRow = buildToggleRow(
            "Başlangıçta Sağ İç Ses & Hafıza Panelini Göster",
            "Uygulama açıldığında sağdaki canlı Persona telemetri panelini görünür başlatır.",
            settings.isShowInnerVoiceByDefault(),
            settings::setShowInnerVoiceByDefault
        );

        HBox enterToSendRow = buildToggleRow(
            "Enter Tuşu ile Gönder (Shift+Enter ile Yeni Satır)",
            "Mesaj kutusunda Enter tuşuna basıldığında mesajı doğrudan gönderir; Shift+Enter ile yeni satıra geçer. Kapalıyken Ctrl+Enter ile gönderilir.",
            settings.isEnterToSend(),
            settings::setEnterToSend
        );

        Label fontLbl = new Label("Arayüz Yazı Tipi Boyutu: " + settings.getUiFontSizePx() + " px");
        Slider fontSlider = new Slider(11, 18, settings.getUiFontSizePx());
        fontSlider.setMajorTickUnit(1);
        fontSlider.setMinorTickCount(0);
        fontSlider.setSnapToTicks(true);
        fontSlider.valueProperty().addListener((obs, o, n) -> {
            int px = (int) Math.round(n.doubleValue());
            settings.setUiFontSizePx(px);
            fontLbl.setText("Arayüz Yazı Tipi Boyutu: " + px + " px");
            rootPane.setStyle("-fx-font-size: " + px + "px;");
        });

        box.getChildren().addAll(
            title,
            themeSub,
            themeCardsRow,
            fontLbl,
            fontSlider,
            compactRow,
            enterToSendRow,
            mdRow,
            telemetryRow,
            leftPanelRow,
            rightPanelRow
        );
        return box;
    }

    private Node buildSecurityAndVaultTab() {
        VBox box = new VBox(14);
        box.getStyleClass().add("settings-section-card");

        Label title = new Label("Güvenlik Mimarisi, .env & AES-256-GCM Kriptografik Kasa");
        title.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

        VBox archCard = new VBox(6);
        archCard.getStyleClass().add("surface-card");
        Label archTitle = new Label("4 Katmanlı Sıfır-Sızıntı (Zero-Leak) Kimlik Doğrulama");
        archTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 13.5px;");
        Label archDesc = new Label(
            "1. Katman: AES-256-GCM Kriptografik Kasa (~/.aegisai/vault.enc) — PBKDF2-HMAC-SHA256 (256-bit anahtar, 96-bit rastgele IV).\n" +
            "2. Katman: Yerel .env Dosyası (.gitignore ile Git'ten izole edilmiştir).\n" +
            "3. Katman: İşletim Sistemi Ortam Değişkenleri (System.getenv).\n" +
            "4. Katman: Uçucu Oturum Belleği (RAM) — yalnızca oturum boyunca tutulur, uygulama kapanınca silinir.\n" +
            "Kaynak kodda veya GitHub deposunda hiçbir zaman düz metin (plaintext) API anahtarı bulunmaz."
        );
        archDesc.getStyleClass().add("muted-label");
        archDesc.setWrapText(true);
        archCard.getChildren().addAll(archTitle, archDesc);

        HBox vaultPriorityRow = buildToggleRow(
            "Kriptografik Kasa (.enc) Anahtarlarına .env Üzerinde Öncelik Ver",
            "Aktif olduğunda önce şifreli kasadaki anahtar kullanılır; bulunamazsa .env ve ortam değişkenlerine bakılır.",
            settings.isPreferVaultOverEnv(),
            settings::setPreferVaultOverEnv
        );

        HBox redactRow = buildToggleRow(
            "Hata Raporlarında ve Telemetride Hassas Anahtarları Maskele",
            "API anahtarlarının hata mesajlarında veya günlüklerde görünmesini engeller.",
            settings.isRedactSecretsInLogs(),
            settings::setRedactSecretsInLogs
        );

        HBox strictTlsRow = buildToggleRow(
            "Sıkı TLS / SSL Sertifika Doğrulaması (Önerilen)",
            "Tüm uzak sağlayıcı bağlantılarında sistem güven deposuyla TLS sertifikasını doğrular. Yalnızca kendinden imzalı yerel ağ sunucuları için kapatın.",
            settings.isStrictTlsVerification(),
            settings::setStrictTlsVerification
        );

        VBox passphraseCard = new VBox(8);
        passphraseCard.getStyleClass().add("surface-card");
        Label ppTitle = new Label("AES-256-GCM Kasa Ana Parolası (Master Passphrase)");
        ppTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 13px;");
        Label ppStatus = new Label(
            keyVaultService.isVaultLocked()
                ? "Durum: Kasa kilitli (özel ana parolanızı girerek kilidi açın)"
                : (keyVaultService.isUsingDefaultPassphrase()
                    ? "Durum: Varsayılan yerel anahtar devrede (" + keyVaultService.getVaultKeyCount() + " anahtar yüklü)"
                    : "Durum: Özel ana parola aktif (" + keyVaultService.getVaultKeyCount() + " anahtar şifreli)")
        );
        ppStatus.getStyleClass().add("muted-label");

        PasswordField masterPassField = new PasswordField();
        masterPassField.setPromptText("Yeni veya mevcut kasa ana parolanızı girin...");
        HBox.setHgrow(masterPassField, Priority.ALWAYS);

        Button unlockBtn = new Button("Kasayı Aç");
        unlockBtn.getStyleClass().add("m3-btn-tonal");
        unlockBtn.setMinWidth(Region.USE_PREF_SIZE);
        unlockBtn.setOnAction(e -> {
            String p = masterPassField.getText();
            if (p == null || p.isBlank()) {
                return;
            }
            try {
                keyVaultService.setMasterPassphrase(p);
                masterPassField.clear();
                ppStatus.setText("Durum: Kasa başarıyla açıldı (" + keyVaultService.getVaultKeyCount() + " anahtar yüklü).");
                if (onSettingsSaved != null) {
                    onSettingsSaved.run();
                }
            } catch (StorageException ex) {
                MaterialDialog.showError(dialogStage, "Kasa Kilidi Açılamadı", "Parola doğrulanamadı", ex.getMessage());
            }
        });

        Button rotatePassBtn = new Button("Parolayı Değiştir & Yeniden Şifrele");
        rotatePassBtn.getStyleClass().add("m3-btn-filled");
        rotatePassBtn.setMinWidth(Region.USE_PREF_SIZE);
        rotatePassBtn.setOnAction(e -> {
            String p = masterPassField.getText();
            if (p == null || p.trim().length() < 4) {
                MaterialDialog.showWarning(dialogStage, "Zayıf Parola", "En az 4 karakterlik bir parola girin", "Güvenliğiniz için daha güçlü bir parola belirleyin.");
                return;
            }
            try {
                keyVaultService.changeMasterPassphrase(p.trim());
                masterPassField.clear();
                ppStatus.setText("Durum: Kasa yeni ana parolayla yeniden şifrelendi (" + keyVaultService.getVaultKeyCount() + " anahtar).");
                if (onSettingsSaved != null) {
                    onSettingsSaved.run();
                }
            } catch (StorageException ex) {
                MaterialDialog.showError(dialogStage, "Parola Değiştirme Hatası", "Kasa yeniden şifrelenemedi", ex.getMessage());
            }
        });

        HBox ppInputRow = new HBox(8, masterPassField, unlockBtn, rotatePassBtn);
        ppInputRow.setAlignment(Pos.CENTER_LEFT);
        passphraseCard.getChildren().addAll(ppTitle, ppStatus, ppInputRow);

        Label statusListTitle = new Label("SAĞLAYICI ANAHTAR DURUM ÖZETİ (MASKELENMİŞ)");
        statusListTitle.getStyleClass().add("section-title");

        ListView<String> vaultSummaryList = new ListView<>();
        vaultSummaryList.setPrefHeight(220);
        for (ProviderProfile p : providerRegistry.getAllProfiles()) {
            Optional<String> sec = keyVaultService.resolveKey(p);
            String state = p.getKeySourceType() == KeySourceType.NONE
                ? "[Yerel · Anahtar Gerekmiyor]"
                : (sec.isPresent() ? "[Kasa Hazır · " + KeyVaultService.maskSecret(sec.get()) + "]" : "[Tanımlanmamış · " + p.getEnvVarName() + "]");
            vaultSummaryList.getItems().add(p.getDisplayName() + "  —  " + state);
        }

        box.getChildren().addAll(title, archCard, passphraseCard, vaultPriorityRow, redactRow, strictTlsRow, statusListTitle, vaultSummaryList);
        return box;
    }

    private Node buildStorageAndAboutTab() {
        VBox box = new VBox(14);
        box.getStyleClass().add("settings-section-card");

        Label title = new Label("Yerel Depolama, Kısayollar & Hakkında");
        title.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

        VBox pathsCard = new VBox(6);
        pathsCard.getStyleClass().add("surface-card");
        Label pTitle = new Label("Atomik Yerel Veri Dizinleri (~/.aegisai)");
        pTitle.setStyle("-fx-font-weight: bold;");
        Label pDetails = new Label(
            "• Ana Dizin: " + appPaths.getBaseDir().toAbsolutePath() + "\n" +
            "• Sağlayıcı Profilleri: " + appPaths.getProfilesFile().toAbsolutePath() + "\n" +
            "• Uygulama Ayarları: " + appPaths.getSettingsFile().toAbsolutePath() + "\n" +
            "• Şifreli Kasa (AES-256-GCM): " + appPaths.getVaultFile().toAbsolutePath() + "\n" +
            "• Persona Profilleri: " + appPaths.getPersonasDir().toAbsolutePath() + "\n" +
            "• Çok Katmanlı Hafıza: " + appPaths.getMemoriesDir().toAbsolutePath() + "\n" +
            "• Hermes Kimlik Dosyaları: " + appPaths.getUserMdFile().toAbsolutePath() + " / " + appPaths.getSoulMdFile().toAbsolutePath()
        );
        pDetails.getStyleClass().add("muted-label");
        pDetails.setWrapText(true);
        pDetails.setMinHeight(Region.USE_PREF_SIZE);

        Button openDirBtn = new Button("Yerel Veri Klasörünü Aç (~/.aegisai)");
        openDirBtn.getStyleClass().add("m3-btn-tonal");
        openDirBtn.setMinWidth(Region.USE_PREF_SIZE);
        openDirBtn.setOnAction(e -> {
            try {
                if (Desktop.isDesktopSupported()) {
                    Desktop.getDesktop().open(appPaths.getBaseDir().toFile());
                }
            } catch (Exception ignored) {
            }
        });
        pathsCard.getChildren().addAll(pTitle, pDetails, openDirBtn);

        VBox shortcutsCard = new VBox(6);
        shortcutsCard.getStyleClass().add("surface-card");
        Label sTitle = new Label("Klavye Kısayolları");
        sTitle.setStyle("-fx-font-weight: bold;");
        Label sDetails = new Label(
            "• Ctrl + K  →  Hızlı Komut & Eylem Paleti\n" +
            "• Ctrl + ,  →  Ayarlar & Sistem Kontrol Merkezi\n" +
            "• Ctrl + N  →  Yeni Sohbet Başlat\n" +
            "• Ctrl + Enter  →  Mesajı Gönder"
        );
        sDetails.getStyleClass().add("muted-label");
        shortcutsCard.getChildren().addAll(sTitle, sDetails);

        VBox aboutCard = new VBox(8);
        aboutCard.getStyleClass().add("surface-card");
        HBox aboutHeader = new HBox(12);
        aboutHeader.setAlignment(Pos.CENTER_LEFT);
        aboutHeader.getChildren().add(new KrakenLogoView(42));
        VBox aboutTitles = new VBox(2);
        Label appName = new Label("aegisAI Studio v1.0.0 — Kalıcı Persona & Çoklu Sağlayıcı Çalışma İstasyonu");
        appName.setStyle("-fx-font-weight: bold; -fx-font-size: 14px;");
        Label authorLbl = new Label("Geliştirici: MrSpy (aegisSoft)");
        authorLbl.getStyleClass().add("muted-label");
        aboutTitles.getChildren().addAll(appName, authorLbl);
        aboutHeader.getChildren().add(aboutTitles);

        FlowPane linksRow = new FlowPane(8, 8);
        Button siteLink = new Button("aegisSoft Resmi Web Sitesi");
        siteLink.setGraphic(AegisIcons.styledIcon(AegisIcons.GLOBE, 0.72, "m3-icon-primary"));
        siteLink.getStyleClass().add("m3-btn-tonal");
        siteLink.setMinWidth(Region.USE_PREF_SIZE);
        MotionEngine.attachTactilePhysics(siteLink);
        siteLink.setOnAction(e -> MarkdownRenderer.openExternalUrl("https://aegissoft.com.tr"));

        Button ghLink = new Button("GitHub Deposu (aegisAI-Studio)");
        ghLink.setGraphic(AegisIcons.styledIcon(AegisIcons.COMMAND, 0.72, "m3-icon-primary"));
        ghLink.getStyleClass().add("m3-btn-tonal");
        ghLink.setMinWidth(Region.USE_PREF_SIZE);
        MotionEngine.attachTactilePhysics(ghLink);
        ghLink.setOnAction(e -> MarkdownRenderer.openExternalUrl("https://github.com/MrSpy00/aegisAI-Studio"));

        Button profileLink = new Button("Geliştirici Profili (@MrSpy00)");
        profileLink.setGraphic(AegisIcons.styledIcon(AegisIcons.USER_AVATAR, 0.72, "m3-icon-primary"));
        profileLink.getStyleClass().add("m3-btn-tonal");
        profileLink.setMinWidth(Region.USE_PREF_SIZE);
        MotionEngine.attachTactilePhysics(profileLink);
        profileLink.setOnAction(e -> MarkdownRenderer.openExternalUrl("https://github.com/MrSpy00"));

        linksRow.getChildren().addAll(siteLink, ghLink, profileLink);
        aboutCard.getChildren().addAll(aboutHeader, linksRow);

        box.getChildren().addAll(title, pathsCard, shortcutsCard, aboutCard);
        return box;
    }

    private Node buildPluginsAndToolsTab() {
        VBox box = new VBox(14);
        box.getStyleClass().add("settings-section-card");

        Label title = new Label("Eklentiler, Ajan Döngüsü & Sistem Araçları");
        title.setStyle("-fx-font-weight: bold; -fx-font-size: 16px;");

        Label intro = new Label("Modellerin çalışma alanınızda gerçek araçları (Web Arama, Matematik, Dosya Okuma, Terminal/Shell) çalıştırmasını denetleyin.");
        intro.getStyleClass().add("muted-label");

        Label builtinHeader = new Label("YERLEŞİK EKLENTİ AYARLARI (BUILT-IN PLUGINS)");
        builtinHeader.getStyleClass().add("section-title");

        HBox subagentRow = buildPluginRow(
            AegisIcons.ROBOT_AVATAR,
            "Alt Ajan (Subagent)",
            "Alt ajan derinliğini, paralel çalışma sınırını ve devredilen modelleri yapılandırır.",
            false,
            settings.isPluginSubagentEnabled(),
            settings::setPluginSubagentEnabled
        );

        HBox webSearchRow = buildPluginRow(
            AegisIcons.SEARCH,
            "Web Araması",
            "Canlı internet araması ve güncel teknik doküman özeti araçlarını etkinleştirir.",
            false,
            settings.isPluginWebSearchEnabled(),
            settings::setPluginWebSearchEnabled
        );

        HBox agentLoopRow = buildPluginRow(
            AegisIcons.SPARKLES,
            "Ajan Döngüsü (Agent Loop)",
            "Ajanın çok adımlı araç çağrılarını ve ardışık akıl yürütme adımlarını yönetmesini sağlar.",
            false,
            settings.isPluginAgentLoopEnabled(),
            settings::setPluginAgentLoopEnabled
        );

        HBox shellRow = buildPluginRow(
            AegisIcons.TERMINAL,
            "Kabuk & Çalışma Alanı (Shell)",
            "Çalışma dizininde komut çalıştırma süresi ve çıktı sınırlarını koruyarak erişim verir.",
            false,
            settings.isPluginShellEnabled(),
            settings::setPluginShellEnabled
        );

        Label expHeader = new Label("DENEYSEL EKLENTİLER (EXPERIMENTAL PLUGINS)");
        expHeader.getStyleClass().add("section-title");

        HBox agentTeamsRow = buildPluginRow(
            AegisIcons.COUNCIL,
            "Ajan Takımları (Agent Teams)",
            "Çoklu persona uzman takımını gerçek paralel LLM çağrılarıyla ortak analiz için çalıştırır.",
            true,
            settings.isPluginAgentTeamsEnabled(),
            settings::setPluginAgentTeamsEnabled
        );

        HBox autoAuthRow = buildPluginRow(
            AegisIcons.SHIELD,
            "Otonom Yetki Denetimi",
            "Kabuk ve sistem araçlarında yüksek riskli veya yıkıcı komutları çalıştırmadan önce engeller.",
            false,
            settings.isPluginAutoAuthReviewEnabled(),
            settings::setPluginAutoAuthReviewEnabled
        );

        HBox persistTermRow = buildPluginRow(
            AegisIcons.ZAP,
            "Kalıcı Çalışma Dizini (Terminal Oturumu)",
            "Kabuk araç çağrıları arasında çalışma dizinini (cd) oturum boyunca canlı tutar.",
            false,
            settings.isPluginPersistentTerminalsEnabled(),
            settings::setPluginPersistentTerminalsEnabled
        );

        HBox sessionSearchRow = buildPluginRow(
            AegisIcons.DATABASE,
            "Oturum & Hafıza Araması",
            "Ajanların önceki sohbet oturumları ve kalıcı hafıza kayıtları arasında arama yapmasına izin verir.",
            false,
            settings.isPluginSessionSearchEnabled(),
            settings::setPluginSessionSearchEnabled
        );

        box.getChildren().addAll(
            title, intro,
            builtinHeader,
            subagentRow, webSearchRow, agentLoopRow, shellRow,
            expHeader,
            agentTeamsRow, autoAuthRow, persistTermRow, sessionSearchRow
        );
        return box;
    }

    private HBox buildPluginRow(
        String iconPath,
        String title,
        String subtitle,
        boolean isExperimental,
        boolean initialValue,
        java.util.function.Consumer<Boolean> onToggle
    ) {
        HBox row = new HBox(14);
        row.getStyleClass().add("settings-row-card");
        row.setAlignment(Pos.CENTER_LEFT);

        javafx.scene.layout.StackPane iconContainer = new javafx.scene.layout.StackPane(
            AegisIcons.styledIcon(iconPath, 0.85, "m3-icon-primary")
        );
        iconContainer.setStyle("-fx-min-width: 36px; -fx-pref-width: 36px; -fx-min-height: 36px; -fx-pref-height: 36px; -fx-background-color: -m3-surface-high; -fx-background-radius: 10px;");

        VBox texts = new VBox(3);
        HBox titleRow = new HBox(8);
        titleRow.setAlignment(Pos.CENTER_LEFT);

        Label tLbl = new Label(title);
        tLbl.setStyle("-fx-font-weight: bold; -fx-font-size: 13px;");
        titleRow.getChildren().add(tLbl);

        if (isExperimental) {
            Label expBadge = new Label("Deneysel");
            expBadge.setStyle("-fx-font-size: 10px; -fx-text-fill: -m3-tertiary; -fx-background-color: -m3-surface-highest; -fx-background-radius: 999; -fx-padding: 1 6 1 6;");
            titleRow.getChildren().add(expBadge);
        }

        Label sLbl = new Label(subtitle);
        sLbl.getStyleClass().add("muted-label");
        sLbl.setWrapText(true);
        sLbl.setMinHeight(Region.USE_PREF_SIZE);
        texts.getChildren().addAll(titleRow, sLbl);
        HBox.setHgrow(texts, Priority.ALWAYS);

        AegisToggleSwitch toggle = new AegisToggleSwitch(initialValue, val -> {
            if (onToggle != null) {
                onToggle.accept(val);
            }
            if (onSettingsSaved != null) {
                onSettingsSaved.run();
            }
        });

        row.getChildren().addAll(iconContainer, texts, toggle);
        return row;
    }

    private HBox buildToggleRow(String title, String subtitle, boolean initialValue, java.util.function.Consumer<Boolean> onToggle) {
        HBox row = new HBox(14);
        row.getStyleClass().add("settings-row-card");
        row.setAlignment(Pos.CENTER_LEFT);

        VBox texts = new VBox(3);
        Label tLbl = new Label(title);
        tLbl.setStyle("-fx-font-weight: bold; -fx-font-size: 13px;");
        Label sLbl = new Label(subtitle);
        sLbl.getStyleClass().add("muted-label");
        sLbl.setWrapText(true);
        sLbl.setMinHeight(Region.USE_PREF_SIZE);
        texts.getChildren().addAll(tLbl, sLbl);
        HBox.setHgrow(texts, Priority.ALWAYS);

        AegisToggleSwitch toggle = new AegisToggleSwitch(initialValue, val -> {
            if (onToggle != null) {
                onToggle.accept(val);
            }
            if (onSettingsSaved != null) {
                onSettingsSaved.run();
            }
        });

        row.getChildren().addAll(texts, toggle);
        return row;
    }

    private void saveAndClose() {
        if (onSettingsSaved != null) {
            onSettingsSaved.run();
        }
        dialogStage.close();
    }

    public void showAndWait() {
        dialogStage.showAndWait();
    }

    public void showAndWait(int initialCategory) {
        selectCategory(initialCategory);
        dialogStage.showAndWait();
    }
}
