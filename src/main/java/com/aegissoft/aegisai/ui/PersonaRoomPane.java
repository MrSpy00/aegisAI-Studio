package com.aegissoft.aegisai.ui;

import com.aegissoft.aegisai.exception.ProviderException;
import com.aegissoft.aegisai.model.Persona;
import com.aegissoft.aegisai.model.ProviderProfile;
import com.aegissoft.aegisai.model.Role;
import com.aegissoft.aegisai.persona.PersonaRoomService;
import com.aegissoft.aegisai.provider.StreamListener;
import com.aegissoft.aegisai.provider.StreamSession;
import com.aegissoft.aegisai.service.ProviderRegistry;
import com.aegissoft.aegisai.storage.JsonPersonaRepository;
import javafx.animation.PauseTransition;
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
import javafx.scene.input.KeyCode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.util.Duration;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class PersonaRoomPane {
    private final PersonaRoomService roomService;
    private final JsonPersonaRepository personaRepository;
    private final ProviderRegistry providerRegistry;

    private int currentTurnIndex = 0;
    private boolean autoDebating = false;
    private StreamSession activeTurnSession;
    private PauseTransition autoTurnTimer;

    public PersonaRoomPane(
        PersonaRoomService roomService,
        JsonPersonaRepository personaRepository,
        ProviderRegistry providerRegistry
    ) {
        this.roomService = roomService;
        this.personaRepository = personaRepository;
        this.providerRegistry = providerRegistry;
    }

    private void cancelActiveTurnAndDebate() {
        autoDebating = false;
        if (autoTurnTimer != null) {
            autoTurnTimer.stop();
        }
        if (activeTurnSession != null) {
            activeTurnSession.cancel();
            activeTurnSession = null;
        }
    }

    public void show(Stage owner, ThemeManager.MaterialTheme activeTheme) {
        Stage stage = new Stage(StageStyle.UNDECORATED);
        stage.initOwner(owner);
        stage.initModality(Modality.NONE);
        stage.setTitle("Çoklu Persona Konsey Odası (Farklı Beyinlerle Tartışma Arenası)");
        KrakenLogoView.applyStageIcons(stage);

        BorderPane root = new BorderPane();
        root.getStyleClass().add("app-root-frame");
        root.setPrefSize(1020, 680);

        HBox titleBar = new HBox(12);
        titleBar.getStyleClass().add("window-titlebar");
        titleBar.setAlignment(Pos.CENTER_LEFT);

        KrakenLogoView logo = new KrakenLogoView(22);
        Label titleLabel = new Label("Çoklu Persona Konsey Odası");
        titleLabel.getStyleClass().add("m3-title-medium");

        Label subtitleLabel = new Label("Farklı Beyin & Kişilik Tartışma Arenası");
        subtitleLabel.getStyleClass().add("muted-label");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button closeBtn = new Button();
        closeBtn.setGraphic(AegisIcons.styledIcon(AegisIcons.CLOSE, 0.72));
        closeBtn.getStyleClass().add("window-close-btn");
        closeBtn.setOnAction(e -> {
            cancelActiveTurnAndDebate();
            stage.close();
        });
        stage.setOnCloseRequest(e -> cancelActiveTurnAndDebate());
        stage.setOnHidden(e -> cancelActiveTurnAndDebate());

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

        List<Persona> personasWithEmpty = new ArrayList<>();
        personasWithEmpty.add(null);
        personasWithEmpty.addAll(personas);

        List<ProviderProfile> profilesWithEmpty = new ArrayList<>();
        profilesWithEmpty.add(null);
        profilesWithEmpty.addAll(profiles);

        ComboBox<Persona> personaCCombo = new ComboBox<>(FXCollections.observableArrayList(personasWithEmpty));
        personaCCombo.setPromptText("(3. Üye - Opsiyonel)");
        ComboBox<ProviderProfile> brainCCombo = new ComboBox<>(FXCollections.observableArrayList(profilesWithEmpty));
        brainCCombo.setPromptText("(3. Beyin)");

        if (!personas.isEmpty()) {
            personaACombo.getSelectionModel().select(0);
            personaBCombo.getSelectionModel().select(personas.size() > 1 ? 1 : 0);
        }
        if (!profiles.isEmpty()) {
            brainACombo.getSelectionModel().select(0);
            brainBCombo.getSelectionModel().select(profiles.size() > 1 ? 1 : 0);
        }

        HBox slot1 = new HBox(6, new Label("1. Üye:"), personaACombo, brainACombo);
        slot1.setAlignment(Pos.CENTER_LEFT);
        HBox slot2 = new HBox(6, new Label("2. Üye:"), personaBCombo, brainBCombo);
        slot2.setAlignment(Pos.CENTER_LEFT);
        HBox slot3 = new HBox(6, new Label("3. Üye:"), personaCCombo, brainCCombo);
        slot3.setAlignment(Pos.CENTER_LEFT);

        FlowPane participantsBar = new FlowPane(12, 8, slot1, slot2, slot3);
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

        Button nextTurnBtn = new Button("Sıradaki Konuşsun");
        nextTurnBtn.getStyleClass().add("m3-btn-filled");
        nextTurnBtn.setMinWidth(Region.USE_PREF_SIZE);
        MotionEngine.attachTactilePhysics(nextTurnBtn);

        Button stopTurnBtn = new Button("Turu Durdur");
        stopTurnBtn.setGraphic(AegisIcons.filledIcon(AegisIcons.STOP, 0.68, "#FFFFFF"));
        stopTurnBtn.getStyleClass().add("m3-btn-danger");
        stopTurnBtn.setMinWidth(Region.USE_PREF_SIZE);
        stopTurnBtn.setDisable(true);
        MotionEngine.attachTactilePhysics(stopTurnBtn);

        Button autoDebateBtn = new Button("Otomatik Tartışma");
        autoDebateBtn.getStyleClass().add("m3-btn-tonal");
        autoDebateBtn.setMinWidth(Region.USE_PREF_SIZE);
        MotionEngine.attachTactilePhysics(autoDebateBtn);

        Button exportBtn = new Button("Tutanağı Dışa Aktar (.md)");
        exportBtn.setGraphic(AegisIcons.styledIcon(AegisIcons.EXPORT, 0.72, "m3-icon-primary"));
        exportBtn.getStyleClass().add("m3-btn-tonal");
        exportBtn.setMinWidth(Region.USE_PREF_SIZE);

        HBox topicBar = new HBox(8, new Label("Konu:"), topicField, startTopicBtn, nextTurnBtn, stopTurnBtn, autoDebateBtn, exportBtn);
        topicBar.setAlignment(Pos.CENTER_LEFT);

        VBox topSection = new VBox(10, participantsBar, topicBar);
        topSection.setPadding(new Insets(10, 16, 12, 16));

        TextField interjectField = new TextField();
        interjectField.setPromptText("Moderatör olarak tartışmaya müdahale edin veya soru ekleyin... (Enter gönderir)");
        HBox.setHgrow(interjectField, Priority.ALWAYS);
        Button interjectBtn = new Button("Araya Gir");
        interjectBtn.getStyleClass().add("m3-btn-tonal");
        interjectBtn.setMinWidth(Region.USE_PREF_SIZE);

        HBox bottomBar = new HBox(10, interjectField, interjectBtn);
        bottomBar.setAlignment(Pos.CENTER_LEFT);
        bottomBar.setPadding(new Insets(10, 16, 14, 16));

        Runnable updateAutoBtnIdle = () -> {
            autoDebateBtn.setText("Otomatik Tartışma");
            autoDebateBtn.setGraphic(null);
            autoDebateBtn.getStyleClass().remove("m3-btn-danger");
        };

        Runnable resetTopic = () -> {
            cancelActiveTurnAndDebate();
            updateAutoBtnIdle.run();
            nextTurnBtn.setDisable(false);
            stopTurnBtn.setDisable(true);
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

        Runnable sendInterjection = () -> {
            String text = interjectField.getText().trim();
            if (!text.isEmpty()) {
                roomService.addUserInterjection(text);
                roomMessages.add(new MessageViewModel(Role.USER, text, "", "Moderatör", "", 0L, List.of()));
                interjectField.clear();
                transcriptView.scrollTo(roomMessages.size() - 1);
            }
        };
        interjectBtn.setOnAction(e -> sendInterjection.run());
        interjectField.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                e.consume();
                sendInterjection.run();
            }
        });

        stopTurnBtn.setOnAction(e -> {
            cancelActiveTurnAndDebate();
            updateAutoBtnIdle.run();
            nextTurnBtn.setDisable(false);
            stopTurnBtn.setDisable(true);
        });

        Runnable[] executeTurnRef = new Runnable[1];
        executeTurnRef[0] = () -> {
            if (roomMessages.isEmpty()) {
                resetTopic.run();
            }
            List<PersonaRoomService.CouncilParticipant> activeList = new ArrayList<>();
            if (personaACombo.getValue() != null && brainACombo.getValue() != null) {
                activeList.add(new PersonaRoomService.CouncilParticipant(
                    personaACombo.getValue(),
                    providerRegistry.getProvider(brainACombo.getValue().getId()),
                    brainACombo.getValue().getDefaultModel()
                ));
            }
            if (personaBCombo.getValue() != null && brainBCombo.getValue() != null) {
                activeList.add(new PersonaRoomService.CouncilParticipant(
                    personaBCombo.getValue(),
                    providerRegistry.getProvider(brainBCombo.getValue().getId()),
                    brainBCombo.getValue().getDefaultModel()
                ));
            }
            if (personaCCombo.getValue() != null && brainCCombo.getValue() != null) {
                activeList.add(new PersonaRoomService.CouncilParticipant(
                    personaCCombo.getValue(),
                    providerRegistry.getProvider(brainCCombo.getValue().getId()),
                    brainCCombo.getValue().getDefaultModel()
                ));
            }
            if (activeList.isEmpty()) {
                return;
            }

            int index = currentTurnIndex % activeList.size();
            currentTurnIndex++;

            PersonaRoomService.CouncilParticipant participant = activeList.get(index);
            Persona speaker = participant.persona();
            String brainName = participant.modelName();

            MessageViewModel vm = new MessageViewModel(
                Role.COUNCIL_MEMBER,
                "",
                "",
                speaker.getName() + " (" + speaker.getRoleTitle() + ")",
                "Model: " + brainName,
                0L,
                List.of()
            );
            vm.streamingProperty().set(true);
            roomMessages.add(vm);
            transcriptView.scrollTo(roomMessages.size() - 1);
            nextTurnBtn.setDisable(true);
            stopTurnBtn.setDisable(false);

            activeTurnSession = roomService.executeParticipantTurn(participant, new StreamListener() {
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
                        activeTurnSession = null;
                        vm.streamingProperty().set(false);
                        vm.elapsedMsProperty().set(elapsedMs);
                        nextTurnBtn.setDisable(false);
                        stopTurnBtn.setDisable(!autoDebating);
                        if (autoDebating) {
                            autoTurnTimer = new PauseTransition(Duration.seconds(2));
                            autoTurnTimer.setOnFinished(ev -> {
                                if (autoDebating && currentTurnIndex < 12) {
                                    executeTurnRef[0].run();
                                } else {
                                    autoDebating = false;
                                    stopTurnBtn.setDisable(true);
                                    updateAutoBtnIdle.run();
                                }
                            });
                            autoTurnTimer.play();
                        }
                    });
                }

                @Override
                public void onError(ProviderException exception) {
                    Platform.runLater(() -> {
                        activeTurnSession = null;
                        vm.streamingProperty().set(false);
                        vm.appendToken("\n[Hata: " + exception.getMessage() + "]");
                        nextTurnBtn.setDisable(false);
                        stopTurnBtn.setDisable(true);
                        autoDebating = false;
                        updateAutoBtnIdle.run();
                    });
                }
            });
        };

        nextTurnBtn.setOnAction(e -> executeTurnRef[0].run());

        autoDebateBtn.setOnAction(e -> {
            autoDebating = !autoDebating;
            if (autoDebating) {
                autoDebateBtn.setText("Otomatik Durdur");
                autoDebateBtn.setGraphic(AegisIcons.filledIcon(AegisIcons.STOP, 0.68, "#FFFFFF"));
                autoDebateBtn.getStyleClass().add("m3-btn-danger");
                stopTurnBtn.setDisable(false);
                if (activeTurnSession == null) {
                    executeTurnRef[0].run();
                }
            } else {
                cancelActiveTurnAndDebate();
                updateAutoBtnIdle.run();
                nextTurnBtn.setDisable(false);
                stopTurnBtn.setDisable(true);
            }
        });

        exportBtn.setOnAction(e -> {
            FileChooser chooser = new FileChooser();
            chooser.setInitialFileName("konsey_tutanagi.md");
            chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Markdown (*.md)", "*.md"));
            File f = chooser.showSaveDialog(stage);
            if (f != null) {
                try {
                    StringBuilder sb = new StringBuilder();
                    sb.append("# Çoklu Persona Konsey Odası Tutanağı\n\n");
                    sb.append("- **Gündem:** ").append(topicField.getText()).append("\n");
                    sb.append("- **Tarih:** ").append(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").format(LocalDateTime.now())).append("\n\n---\n\n");
                    for (MessageViewModel msg : roomMessages) {
                        sb.append("### ").append(msg.getAuthorLabel()).append("\n");
                        if (!msg.getReasoning().isBlank()) {
                            sb.append("> **Bilişsel Düşünce:** ").append(msg.getReasoning().replace("\n", "\n> ")).append("\n\n");
                        }
                        sb.append(msg.getContent()).append("\n\n---\n\n");
                    }
                    Files.writeString(f.toPath(), sb.toString(), StandardCharsets.UTF_8);
                    MaterialDialog.showInfo(stage, "Dışa Aktarıldı", "Konsey tutanağı kaydedildi", f.getAbsolutePath());
                } catch (Exception ex) {
                    MaterialDialog.showError(stage, "Dışa Aktarma Hatası", "Tutanak kaydedilemedi", ex.getMessage());
                }
            }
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
