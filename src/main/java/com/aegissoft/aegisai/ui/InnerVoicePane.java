package com.aegissoft.aegisai.ui;

import com.aegissoft.aegisai.memory.MemoryStore;
import com.aegissoft.aegisai.model.MemoryEntry;
import com.aegissoft.aegisai.model.MemoryType;
import com.aegissoft.aegisai.model.Mood;
import com.aegissoft.aegisai.model.Opinion;
import com.aegissoft.aegisai.model.Persona;
import com.aegissoft.aegisai.model.PersonaSnapshot;
import com.aegissoft.aegisai.persona.PersonaPromptBuilder;
import com.aegissoft.aegisai.service.StatsService;
import com.aegissoft.aegisai.storage.JsonPersonaRepository;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public class InnerVoicePane extends BorderPane {
    private final JsonPersonaRepository personaRepository;
    private final MemoryStore memoryStore;
    private final PersonaPromptBuilder promptBuilder;
    private final StatsService statsService;
    private final Runnable onTriggerReflection;

    private Persona activePersona;

    private final Label personaHeaderLabel = new Label("İç Ses: aegisAI");
    private final Label personaSubLabel = new Label("Evrim Nesli #1 · Odaklı");
    private final ProgressBar valenceBar = new ProgressBar(0.75);
    private final ProgressBar energyBar = new ProgressBar(0.82);
    private final ProgressBar trustBar = new ProgressBar(0.80);
    private final ProgressBar curiosityBar = new ProgressBar(0.88);
    private final Label valenceValLbl = new Label("%75");
    private final Label energyValLbl = new Label("%82");
    private final Label trustValLbl = new Label("%80");
    private final Label curiosityValLbl = new Label("%88");

    private final ListView<Opinion> opinionListView = new ListView<>();
    private final ComboBox<String> memoryFilterCombo = new ComboBox<>();
    private final ListView<MemoryEntry> memoryListView = new ListView<>();

    private final ListView<String> journalListView = new ListView<>();
    private final ComboBox<PersonaSnapshot> snapshotCombo = new ComboBox<>();
    private final TextArea matrixPreviewArea = new TextArea();
    private final VBox statsBox = new VBox(8);

    public InnerVoicePane(
        JsonPersonaRepository personaRepository,
        MemoryStore memoryStore,
        PersonaPromptBuilder promptBuilder,
        StatsService statsService,
        Runnable onTriggerReflection
    ) {
        this.personaRepository = personaRepository;
        this.memoryStore = memoryStore;
        this.promptBuilder = promptBuilder;
        this.statsService = statsService;
        this.onTriggerReflection = onTriggerReflection;

        getStyleClass().add("m3-drawer");
        setPrefWidth(375);
        setMinWidth(335);

        buildLayout();
    }

    private Runnable onClose;

    public void setOnClose(Runnable onClose) {
        this.onClose = onClose;
    }

    private void buildLayout() {
        HBox topHeader = new HBox(8);
        topHeader.setAlignment(Pos.CENTER_LEFT);
        topHeader.setPadding(new Insets(0, 0, 10, 0));

        VBox titleBox = new VBox(2);
        personaHeaderLabel.getStyleClass().add("m3-title-lg");
        personaSubLabel.getStyleClass().add("m3-text-secondary");
        titleBox.getChildren().addAll(personaHeaderLabel, personaSubLabel);
        HBox.setHgrow(titleBox, Priority.ALWAYS);

        Button closeBtn = new Button("✕");
        closeBtn.getStyleClass().add("m3-btn-tonal");
        closeBtn.setStyle("-fx-min-width: 28px; -fx-max-width: 28px; -fx-min-height: 28px; -fx-max-height: 28px; -fx-padding: 0; -fx-font-size: 11px;");
        closeBtn.setTooltip(new Tooltip("İç Ses Panelini Kapat"));
        closeBtn.setOnAction(e -> {
            if (onClose != null) {
                onClose.run();
            }
        });
        MotionEngine.attachTactilePhysics(closeBtn);

        topHeader.getChildren().addAll(titleBox, closeBtn);
        setTop(topHeader);

        TabPane tabPane = new TabPane();
        tabPane.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);

        Tab mindTab = new Tab("İç Ses & Hafıza", buildMindTab());
        Tab journalTab = new Tab("Günlük & Evrim", buildJournalAndSnapshotTab());
        Tab statsTab = new Tab("Telemetri & Matris", buildTelemetryAndMatrixTab());

        tabPane.getTabs().addAll(mindTab, journalTab, statsTab);
        setCenter(tabPane);
    }

    private ScrollPane buildMindTab() {
        VBox content = new VBox(12);
        content.setPadding(new Insets(10, 4, 10, 4));

        VBox moodCard = new VBox(8);
        moodCard.getStyleClass().add("m3-card");
        Label moodTitle = new Label("CANLI RUH HALİ VE İLİŞKİSEL GÜVEN (MOOD)");
        moodTitle.getStyleClass().add("m3-section-header");

        GridPane moodGrid = new GridPane();
        moodGrid.setHgap(10);
        moodGrid.setVgap(7);

        valenceBar.setMaxWidth(Double.MAX_VALUE);
        energyBar.setMaxWidth(Double.MAX_VALUE);
        trustBar.setMaxWidth(Double.MAX_VALUE);
        curiosityBar.setMaxWidth(Double.MAX_VALUE);
        GridPane.setHgrow(valenceBar, Priority.ALWAYS);
        GridPane.setHgrow(energyBar, Priority.ALWAYS);
        GridPane.setHgrow(trustBar, Priority.ALWAYS);
        GridPane.setHgrow(curiosityBar, Priority.ALWAYS);

        moodGrid.add(new Label("Olumluluk:"), 0, 0);
        moodGrid.add(valenceBar, 1, 0);
        moodGrid.add(valenceValLbl, 2, 0);

        moodGrid.add(new Label("Zihinsel Enerji:"), 0, 1);
        moodGrid.add(energyBar, 1, 1);
        moodGrid.add(energyValLbl, 2, 1);

        moodGrid.add(new Label("İlişkisel Güven:"), 0, 2);
        moodGrid.add(trustBar, 1, 2);
        moodGrid.add(trustValLbl, 2, 2);

        moodGrid.add(new Label("Analitik Merak:"), 0, 3);
        moodGrid.add(curiosityBar, 1, 3);
        moodGrid.add(curiosityValLbl, 2, 3);

        Button relaxMoodBtn = new Button("Dengele");
        relaxMoodBtn.setMinWidth(Region.USE_PREF_SIZE);
        relaxMoodBtn.setOnAction(e -> {
            if (activePersona != null) {
                activePersona.getMood().relaxTowardNeutral();
                personaRepository.save(activePersona);
                refreshPersona(activePersona);
            }
        });

        Button reflectNowBtn = new Button("Şimdi Yansıt (Reflect)");
        reflectNowBtn.getStyleClass().add("m3-btn-tonal");
        reflectNowBtn.setMinWidth(Region.USE_PREF_SIZE);
        MotionEngine.attachTactilePhysics(reflectNowBtn);
        reflectNowBtn.setOnAction(e -> onTriggerReflection.run());

        HBox moodBtnRow = new HBox(8, relaxMoodBtn, new Region(), reflectNowBtn);
        HBox.setHgrow(moodBtnRow.getChildren().get(1), Priority.ALWAYS);
        moodCard.getChildren().addAll(moodTitle, moodGrid, moodBtnRow);

        VBox opinionCard = new VBox(8);
        opinionCard.getStyleClass().add("m3-card");
        Label opTitle = new Label("EVRİLEN GÖRÜŞLER (OPINIONS)");
        opTitle.getStyleClass().add("m3-section-header");

        opinionListView.setPrefHeight(130);
        opinionListView.getStyleClass().add("m3-nav-list");
        opinionListView.setCellFactory(lv -> new ListCell<>() {
            private final Label label = new Label();
            {
                label.setWrapText(true);
                label.prefWidthProperty().bind(lv.widthProperty().subtract(28));
            }
            @Override
            protected void updateItem(Opinion item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    label.setText(item.toString());
                    setText(null);
                    setGraphic(label);
                }
            }
        });

        Button addOpinionBtn = new Button("+ Görüş Ekle");
        addOpinionBtn.setMinWidth(Region.USE_PREF_SIZE);
        addOpinionBtn.setOnAction(e -> promptAddOpinion());

        Button removeOpinionBtn = new Button("Sil");
        removeOpinionBtn.getStyleClass().add("m3-btn-danger");
        removeOpinionBtn.setMinWidth(Region.USE_PREF_SIZE);
        removeOpinionBtn.setOnAction(e -> {
            Opinion sel = opinionListView.getSelectionModel().getSelectedItem();
            if (sel != null && activePersona != null) {
                List<Opinion> updated = activePersona.getOpinions().stream()
                    .filter(o -> !o.getId().equals(sel.getId()))
                    .toList();
                activePersona.setOpinions(updated);
                personaRepository.save(activePersona);
                refreshPersona(activePersona);
            }
        });

        HBox opActions = new HBox(8, addOpinionBtn, removeOpinionBtn);
        opinionCard.getChildren().addAll(opTitle, opinionListView, opActions);

        VBox memCard = new VBox(8);
        memCard.getStyleClass().add("m3-card");
        Label memTitle = new Label("KALICI ÇOK KATMANLI HAFIZA (MEMORY STORE)");
        memTitle.getStyleClass().add("m3-section-header");

        memoryFilterCombo.getItems().add("Tüm Anı Katmanları");
        for (MemoryType mt : MemoryType.values()) {
            memoryFilterCombo.getItems().add(mt.name() + " — " + mt.getTitle());
        }
        memoryFilterCombo.getSelectionModel().selectFirst();
        memoryFilterCombo.setMaxWidth(Double.MAX_VALUE);
        memoryFilterCombo.setOnAction(e -> refreshMemoriesList());

        memoryListView.setPrefHeight(175);
        memoryListView.getStyleClass().add("m3-nav-list");
        memoryListView.setCellFactory(lv -> new ListCell<>() {
            private final Label label = new Label();
            {
                label.setWrapText(true);
                label.prefWidthProperty().bind(lv.widthProperty().subtract(28));
            }
            @Override
            protected void updateItem(MemoryEntry item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    label.setText(item.toString());
                    setText(null);
                    setGraphic(label);
                }
            }
        });

        Button addMemBtn = new Button("+ Anı");
        addMemBtn.getStyleClass().add("m3-btn-tonal");
        addMemBtn.setMinWidth(Region.USE_PREF_SIZE);
        addMemBtn.setOnAction(e -> promptAddMemory());

        Button editMemBtn = new Button("Düzenle");
        editMemBtn.setMinWidth(Region.USE_PREF_SIZE);
        editMemBtn.setOnAction(e -> promptEditMemory());

        Button pinMemBtn = new Button("Sabitle");
        pinMemBtn.setMinWidth(Region.USE_PREF_SIZE);
        pinMemBtn.setOnAction(e -> {
            MemoryEntry sel = memoryListView.getSelectionModel().getSelectedItem();
            if (sel != null && activePersona != null) {
                sel.setPinned(!sel.isPinned());
                memoryStore.update(activePersona.getId(), sel);
                refreshMemoriesList();
            }
        });

        Button delMemBtn = new Button("Sil");
        delMemBtn.getStyleClass().add("m3-btn-danger");
        delMemBtn.setMinWidth(Region.USE_PREF_SIZE);
        delMemBtn.setOnAction(e -> {
            MemoryEntry sel = memoryListView.getSelectionModel().getSelectedItem();
            if (sel != null && activePersona != null) {
                memoryStore.delete(activePersona.getId(), sel.getId());
                refreshMemoriesList();
            }
        });

        HBox memBtnRow1 = new HBox(6, addMemBtn, editMemBtn, pinMemBtn, delMemBtn);

        Button clearMemBtn = new Button("Hafızayı Temizle");
        clearMemBtn.setMinWidth(Region.USE_PREF_SIZE);
        clearMemBtn.setOnAction(e -> {
            if (activePersona != null) {
                memoryStore.clearAll(activePersona.getId());
                refreshMemoriesList();
            }
        });

        Button resetPersonaBtn = new Button("Fabrika Ayarına Sıfırla");
        resetPersonaBtn.setMinWidth(Region.USE_PREF_SIZE);
        resetPersonaBtn.setOnAction(e -> {
            if (activePersona != null) {
                Persona reset = personaRepository.resetToFactoryIfSeed(activePersona.getId());
                refreshPersona(reset);
            }
        });

        HBox memBtnRow2 = new HBox(6, clearMemBtn, resetPersonaBtn);

        CheckBox cloudPrivacyCheck = new CheckBox("Bulut beyinlerde USER_FACT anılarını maskele");
        cloudPrivacyCheck.setSelected(promptBuilder.isMaskPersonalFactsForCloud());
        cloudPrivacyCheck.setOnAction(e -> {
            promptBuilder.setMaskPersonalFactsForCloud(cloudPrivacyCheck.isSelected());
            refreshMatrixPreview();
        });

        memCard.getChildren().addAll(memTitle, memoryFilterCombo, memoryListView, memBtnRow1, memBtnRow2, cloudPrivacyCheck);

        content.getChildren().addAll(moodCard, opinionCard, memCard);
        ScrollPane sp = new ScrollPane(content);
        sp.setFitToWidth(true);
        return sp;
    }

    private VBox buildJournalAndSnapshotTab() {
        VBox box = new VBox(12);
        box.setPadding(new Insets(10, 4, 10, 4));

        VBox journalCard = new VBox(8);
        journalCard.getStyleClass().add("m3-card");
        Label jTitle = new Label("YANSIMA GÜNLÜĞÜ (REFLECTION JOURNAL)");
        jTitle.getStyleClass().add("m3-section-header");
        journalListView.setPrefHeight(220);
        journalListView.setCellFactory(lv -> new ListCell<>() {
            private final Label label = new Label();
            {
                label.setWrapText(true);
                label.prefWidthProperty().bind(lv.widthProperty().subtract(28));
            }
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    label.setText(item);
                    setText(null);
                    setGraphic(label);
                }
            }
        });
        journalCard.getChildren().addAll(jTitle, journalListView);

        VBox snapCard = new VBox(8);
        snapCard.getStyleClass().add("m3-card");
        Label sTitle = new Label("ZAMAN YOLCULUĞU (SNAPSHOT ROLLBACK)");
        sTitle.getStyleClass().add("m3-section-header");
        snapshotCombo.setMaxWidth(Double.MAX_VALUE);

        Button takeSnapBtn = new Button("Anlık Görüntü Al");
        takeSnapBtn.setMinWidth(Region.USE_PREF_SIZE);
        takeSnapBtn.setOnAction(e -> {
            if (activePersona != null) {
                activePersona.captureSnapshot("Manuel Kayıt");
                personaRepository.save(activePersona);
                refreshPersona(activePersona);
            }
        });

        Button restoreSnapBtn = new Button("Seçili Duruma Geri Dön");
        restoreSnapBtn.getStyleClass().add("m3-btn-tonal");
        restoreSnapBtn.setMinWidth(Region.USE_PREF_SIZE);
        restoreSnapBtn.setOnAction(e -> {
            PersonaSnapshot snap = snapshotCombo.getValue();
            if (snap != null && activePersona != null) {
                activePersona.restoreSnapshot(snap);
                personaRepository.save(activePersona);
                refreshPersona(activePersona);
            }
        });

        HBox snapBtns = new HBox(8, takeSnapBtn, restoreSnapBtn);
        snapCard.getChildren().addAll(sTitle, snapshotCombo, snapBtns);

        box.getChildren().addAll(journalCard, snapCard);
        return box;
    }

    private VBox buildTelemetryAndMatrixTab() {
        VBox box = new VBox(12);
        box.setPadding(new Insets(10, 4, 10, 4));

        VBox telemetryCard = new VBox(8);
        telemetryCard.getStyleClass().add("m3-card");
        Label tTitle = new Label("BEYİN (SAĞLAYICI) TELEMETRİSİ");
        tTitle.getStyleClass().add("m3-section-header");
        telemetryCard.getChildren().addAll(tTitle, statsBox);

        VBox matrixCard = new VBox(8);
        matrixCard.getStyleClass().add("m3-card");
        Label mTitle = new Label("DERLENEN SİSTEM BAĞLAMI (<aegis_persona_matrix>)");
        mTitle.getStyleClass().add("m3-section-header");
        matrixPreviewArea.setEditable(false);
        matrixPreviewArea.setWrapText(true);
        matrixPreviewArea.setPrefRowCount(12);
        matrixPreviewArea.getStyleClass().add("m3-mono");
        matrixCard.getChildren().addAll(mTitle, matrixPreviewArea);
        VBox.setVgrow(matrixCard, Priority.ALWAYS);

        box.getChildren().addAll(telemetryCard, matrixCard);
        return box;
    }

    public void refreshPersona(Persona persona) {
        if (persona == null) {
            return;
        }
        this.activePersona = persona;

        personaHeaderLabel.setText("İç Ses: " + persona.getName());
        Mood m = persona.getMood();
        personaSubLabel.setText("Evrim Nesli #" + persona.getEvolutionGeneration() + " · " + m.getStatusSummary());

        MotionEngine.animateProgress(valenceBar, m.getValence());
        MotionEngine.animateProgress(energyBar, m.getEnergy());
        MotionEngine.animateProgress(trustBar, m.getTrust());
        MotionEngine.animateProgress(curiosityBar, m.getCuriosity());

        valenceValLbl.setText("%" + (int) Math.round(m.getValence() * 100));
        energyValLbl.setText("%" + (int) Math.round(m.getEnergy() * 100));
        trustValLbl.setText("%" + (int) Math.round(m.getTrust() * 100));
        curiosityValLbl.setText("%" + (int) Math.round(m.getCuriosity() * 100));

        opinionListView.setItems(FXCollections.observableArrayList(persona.getOpinions()));
        refreshMemoriesList();

        List<String> journalItems = persona.getReflectionJournal().stream()
            .map(r -> "[" + r.getBrainUsed() + "] " + r.getJournalNarrative()
                + " (+" + r.getMemoriesAdded() + " anı, " + r.getOpinionsUpdated() + " görüş)")
            .toList();
        journalListView.setItems(FXCollections.observableArrayList(journalItems));

        snapshotCombo.setItems(FXCollections.observableArrayList(persona.getSnapshots()));
        if (!snapshotCombo.getItems().isEmpty()) {
            snapshotCombo.getSelectionModel().selectFirst();
        }

        refreshTelemetry();
        refreshMatrixPreview();
    }

    private void refreshMemoriesList() {
        if (activePersona == null) {
            return;
        }
        List<MemoryEntry> all = memoryStore.all(activePersona.getId());
        String filter = memoryFilterCombo.getValue();
        if (filter != null && filter.contains(" — ")) {
            String typePrefix = filter.substring(0, filter.indexOf(" — ")).trim();
            all = all.stream().filter(e -> e.getType().name().equals(typePrefix)).toList();
        }
        memoryListView.setItems(FXCollections.observableArrayList(all));
        refreshMatrixPreview();
    }

    public void refreshTelemetry() {
        statsBox.getChildren().clear();
        StatsService.GlobalStats gs = statsService.computeStats();
        Label summary = new Label(String.format(
            "Toplam Sohbet: %d  |  Mesaj: %d  |  Tahmini Token: %d",
            gs.totalConversations(), gs.totalMessages(), gs.totalEstimatedTokens()
        ));
        summary.getStyleClass().add("m3-text-secondary");
        statsBox.getChildren().add(summary);

        if (gs.byProvider().isEmpty()) {
            Label empty = new Label("Henüz sağlayıcı yanıt telemetrisi oluşmadı.");
            empty.getStyleClass().add("m3-text-muted");
            statsBox.getChildren().add(empty);
        } else {
            for (Map.Entry<String, StatsService.ProviderMetric> entry : gs.byProvider().entrySet()) {
                StatsService.ProviderMetric pm = entry.getValue();
                Label row = new Label(String.format(
                    "• %s → %d yanıt | Ort. Süre: %.0f ms | %d tok",
                    pm.providerId(), pm.responseCount(), pm.averageLatencyMs(), pm.totalEstimatedTokens()
                ));
                row.getStyleClass().add("m3-mono");
                statsBox.getChildren().add(row);
            }
        }
    }

    private void refreshMatrixPreview() {
        if (activePersona == null) {
            return;
        }
        List<MemoryEntry> topMemories = memoryStore.all(activePersona.getId()).stream().limit(5).toList();
        String compiled = promptBuilder.buildSystemContext(activePersona, topMemories, "", true);
        matrixPreviewArea.setText(compiled);
    }

    private void promptAddOpinion() {
        if (activePersona == null) {
            return;
        }
        var owner = getScene() != null ? getScene().getWindow() : null;
        Optional<String> topicOpt = MaterialDialog.showTextInput(
            owner,
            "Yeni Görüş Ekle",
            "Görüş Konusu Belirleyin:",
            "Örn: Mikroservis vs Monolit, Güvenlik, vb.",
            ""
        );
        if (topicOpt.isEmpty() || topicOpt.get().isBlank()) {
            return;
        }

        Optional<String> stanceOpt = MaterialDialog.showTextInput(
            owner,
            "Görüş Duruşu",
            "Personanın Bu Konudaki Duruşu & İlkesi:",
            "Örn: Güvenlik asla konfora feda edilmemelidir.",
            ""
        );
        if (stanceOpt.isEmpty() || stanceOpt.get().isBlank()) {
            return;
        }

        activePersona.upsertOpinion(topicOpt.get().trim(), stanceOpt.get().trim(), 0.88, "Kullanıcı tarafından eklendi");
        personaRepository.save(activePersona);
        refreshPersona(activePersona);
    }

    private void promptAddMemory() {
        if (activePersona == null) {
            return;
        }
        var owner = getScene() != null ? getScene().getWindow() : null;
        MaterialDialog.showTextInput(
            owner,
            "Kalıcı Hafızaya Yeni Anı Ekle",
            "Personanın her beyinde hatırlayacağı kritik bilgiyi girin:",
            "Anı / Teknik gerçek...",
            ""
        ).ifPresent(text -> {
            if (!text.isBlank()) {
                MemoryEntry entry = new MemoryEntry(
                    activePersona.getId(),
                    MemoryType.USER_FACT,
                    text.trim(),
                    0.90,
                    List.of("manuel", "kullanıcı-bilgisi")
                );
                entry.setPinned(true);
                memoryStore.add(activePersona.getId(), entry);
                refreshMemoriesList();
            }
        });
    }

    private void promptEditMemory() {
        var owner = getScene() != null ? getScene().getWindow() : null;
        MemoryEntry sel = memoryListView.getSelectionModel().getSelectedItem();
        if (sel == null || activePersona == null) {
            MaterialDialog.showInfo(owner, "Anı Seçimi", "Lütfen bir anı seçin", "Düzenlemek için listeden bir anı kaydı seçmelisiniz.");
            return;
        }
        MaterialDialog.showTextInput(
            owner,
            "Anıyı Düzenle",
            "Anı içeriğini güncelleyin:",
            "Anı metni...",
            sel.getContent()
        ).ifPresent(newText -> {
            if (!newText.isBlank()) {
                sel.setContent(newText.trim());
                memoryStore.update(activePersona.getId(), sel);
                refreshMemoriesList();
            }
        });
    }
}
