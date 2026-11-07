package com.aegissoft.aegisai.ui;

import com.aegissoft.aegisai.exception.ProviderException;
import com.aegissoft.aegisai.model.Persona;
import com.aegissoft.aegisai.model.ProviderProfile;
import com.aegissoft.aegisai.model.Role;
import com.aegissoft.aegisai.persona.PersonaRoomService;
import com.aegissoft.aegisai.provider.LLMProvider;
import com.aegissoft.aegisai.provider.StreamListener;
import com.aegissoft.aegisai.service.ProviderRegistry;
import com.aegissoft.aegisai.storage.JsonPersonaRepository;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import java.util.List;

public class PersonaRoomPane {
    private final PersonaRoomService roomService;
    private final JsonPersonaRepository personaRepository;
    private final ProviderRegistry providerRegistry;

    private int currentTurnIndex = 0;

    public PersonaRoomPane(
        PersonaRoomService roomService,
        JsonPersonaRepository personaRepository,
        ProviderRegistry providerRegistry
    ) {
        this.roomService = roomService;
        this.personaRepository = personaRepository;
        this.providerRegistry = providerRegistry;
    }

    public void show(Stage owner, ThemeManager.MaterialTheme activeTheme) {
        Stage stage = new Stage(StageStyle.UNDECORATED);
        stage.initOwner(owner);
        stage.initModality(Modality.NONE);
        stage.setTitle("Çoklu Persona Konsey Odası (Farklı Beyinlerle Tartışma Arenası)");
        KrakenLogoView.applyStageIcons(stage);

        BorderPane root = new BorderPane();
        root.getStyleClass().add("app-root-frame");
        root.setPrefSize(980, 660);

        HBox titleBar = new HBox(12);
        titleBar.getStyleClass().add("window-titlebar");
        titleBar.setAlignment(Pos.CENTER_LEFT);

        KrakenLogoView logo = new KrakenLogoView(22);
        Label titleLabel = new Label("Çoklu Persona Konsey Odası");
        titleLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 13.5px; -fx-text-fill: -m3-text-primary;");

        Label subtitleLabel = new Label("Farklı Beyin & Kişilik Tartışma Arenası");
        subtitleLabel.getStyleClass().add("muted-label");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button closeBtn = new Button("✕");
        closeBtn.getStyleClass().add("window-close-btn");
        closeBtn.setOnAction(e -> stage.close());

        titleBar.getChildren().addAll(logo, titleLabel, subtitleLabel, spacer, closeBtn);

        WindowChromeHelper chromeHelper = new WindowChromeHelper(stage, 780, 520);
        chromeHelper.attachHeaderDrag(titleBar, null);
        chromeHelper.attachEdgeResize(root);

        List<Persona> personas = personaRepository.findAll();
        List<ProviderProfile> profiles = providerRegistry.getAllProfiles();

        ComboBox<Persona> personaACombo = new ComboBox<>(FXCollections.observableArrayList(personas));
        ComboBox<ProviderProfile> brainACombo = new ComboBox<>(FXCollections.observableArrayList(profiles));

        ComboBox<Persona> personaBCombo = new ComboBox<>(FXCollections.observableArrayList(personas));
        ComboBox<ProviderProfile> brainBCombo = new ComboBox<>(FXCollections.observableArrayList(profiles));

        if (!personas.isEmpty()) {
            personaACombo.getSelectionModel().select(0);
            personaBCombo.getSelectionModel().select(personas.size() > 1 ? 1 : 0);
        }
        if (!profiles.isEmpty()) {
            brainACombo.getSelectionModel().select(0);
            brainBCombo.getSelectionModel().select(profiles.size() > 1 ? 1 : 0);
        }

        HBox participantsBar = new HBox(
            12,
            new Label("1. Konsey Üyesi:"), personaACombo, new Label("Beyin:"), brainACombo,
            new Label("   2. Konsey Üyesi:"), personaBCombo, new Label("Beyin:"), brainBCombo
        );
        participantsBar.setAlignment(Pos.CENTER_LEFT);
        participantsBar.getStyleClass().add("m3-card");

        TextField topicField = new TextField(
            "Bir yapay zeka uygulamasında 'Persona' neden yalnızca bir system prompt olmamalı, diskte yaşayan kalıcı bir varlık olmalıdır?"
        );
        HBox.setHgrow(topicField, Priority.ALWAYS);

        ObservableList<MessageViewModel> roomMessages = FXCollections.observableArrayList();
        ListView<MessageViewModel> transcriptView = new ListView<>(roomMessages);
        transcriptView.setCellFactory(lv -> new MessageCell());

        Button startTopicBtn = new Button("Konuyu Başlat / Sıfırla");
        startTopicBtn.getStyleClass().add("m3-btn-tonal");
        startTopicBtn.setMinWidth(Region.USE_PREF_SIZE);

        Button nextTurnBtn = new Button("Sıradaki Konsey Üyesi Konuşsun");
        nextTurnBtn.getStyleClass().add("m3-btn-filled");
        nextTurnBtn.setMinWidth(Region.USE_PREF_SIZE);
        MotionEngine.attachTactilePhysics(nextTurnBtn);

        HBox topicBar = new HBox(10, new Label("Konu:"), topicField, startTopicBtn, nextTurnBtn);
        topicBar.setAlignment(Pos.CENTER_LEFT);

        VBox topSection = new VBox(10, participantsBar, topicBar);
        topSection.setPadding(new Insets(10, 16, 12, 16));

        TextField interjectField = new TextField();
        interjectField.setPromptText("Moderatör olarak tartışmaya müdahale edin veya soru ekleyin...");
        HBox.setHgrow(interjectField, Priority.ALWAYS);
        Button interjectBtn = new Button("Araya Gir");
        interjectBtn.setMinWidth(Region.USE_PREF_SIZE);

        HBox bottomBar = new HBox(10, interjectField, interjectBtn);
        bottomBar.setAlignment(Pos.CENTER_LEFT);
        bottomBar.setPadding(new Insets(10, 16, 14, 16));

        Runnable resetTopic = () -> {
            currentTurnIndex = 0;
            roomMessages.clear();
            String topic = topicField.getText().trim();
            roomService.startTopic(topic);
            roomMessages.add(new MessageViewModel(
                Role.USER,
                topic,
                "",
                "Moderatör (Konsey Gündemi)",
                "",
                0L,
                List.of()
            ));
        };

        startTopicBtn.setOnAction(e -> resetTopic.run());

        interjectBtn.setOnAction(e -> {
            String text = interjectField.getText().trim();
            if (!text.isEmpty()) {
                roomService.addUserInterjection(text);
                roomMessages.add(new MessageViewModel(Role.USER, text, "", "Moderatör", "", 0L, List.of()));
                interjectField.clear();
            }
        });

        nextTurnBtn.setOnAction(e -> {
            if (roomMessages.isEmpty()) {
                resetTopic.run();
            }
            boolean turnA = (currentTurnIndex % 2 == 0);
            currentTurnIndex++;

            Persona speaker = turnA ? personaACombo.getValue() : personaBCombo.getValue();
            ProviderProfile profile = turnA ? brainACombo.getValue() : brainBCombo.getValue();
            if (speaker == null || profile == null) {
                return;
            }
            LLMProvider brain = providerRegistry.getProvider(profile.getId());
            PersonaRoomService.CouncilParticipant participant = new PersonaRoomService.CouncilParticipant(
                speaker,
                brain,
                profile.getDefaultModel()
            );

            MessageViewModel vm = new MessageViewModel(
                Role.COUNCIL_MEMBER,
                "",
                "",
                speaker.getName() + " (" + speaker.getRoleTitle() + ")",
                "Beyin: " + profile.getDisplayName() + " · " + profile.getDefaultModel(),
                0L,
                List.of()
            );
            vm.streamingProperty().set(true);
            roomMessages.add(vm);
            transcriptView.scrollTo(roomMessages.size() - 1);
            nextTurnBtn.setDisable(true);

            roomService.executeParticipantTurn(participant, new StreamListener() {
                @Override
                public void onToken(String token) {
                    Platform.runLater(() -> vm.appendToken(token));
                }

                @Override
                public void onReasoningToken(String thinkingToken) {
                    Platform.runLater(() -> vm.appendReasoningToken(thinkingToken));
                }

                @Override
                public void onComplete(String fullText, long elapsedMs) {
                    Platform.runLater(() -> {
                        vm.streamingProperty().set(false);
                        vm.elapsedMsProperty().set(elapsedMs);
                        nextTurnBtn.setDisable(false);
                    });
                }

                @Override
                public void onError(ProviderException exception) {
                    Platform.runLater(() -> {
                        vm.streamingProperty().set(false);
                        vm.appendToken("\n[Hata: " + exception.getMessage() + "]");
                        nextTurnBtn.setDisable(false);
                    });
                }
            });
        });

        resetTopic.run();

        VBox headerContainer = new VBox(0, titleBar, topSection);
        root.setTop(headerContainer);

        VBox centerBox = new VBox(transcriptView);
        centerBox.setPadding(new Insets(0, 16, 0, 16));
        VBox.setVgrow(transcriptView, Priority.ALWAYS);
        root.setCenter(centerBox);

        root.setBottom(bottomBar);

        Scene scene = new Scene(root);
        scene.getStylesheets().add(getClass().getResource("/styles/material-you-base.css").toExternalForm());
        ThemeManager.applyTheme(root, activeTheme);
        stage.setScene(scene);
        stage.show();
    }
}
