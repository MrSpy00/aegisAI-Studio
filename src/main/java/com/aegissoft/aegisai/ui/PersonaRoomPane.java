package com.aegissoft.aegisai.ui;

import com.aegissoft.aegisai.exception.ProviderException;
import com.aegissoft.aegisai.model.KeySourceType;
import com.aegissoft.aegisai.model.Persona;
import com.aegissoft.aegisai.model.ProviderProfile;
import com.aegissoft.aegisai.model.Role;
import com.aegissoft.aegisai.persona.PersonaRoomService;
import com.aegissoft.aegisai.provider.LLMProvider;
import com.aegissoft.aegisai.provider.StreamListener;
import com.aegissoft.aegisai.provider.StreamSession;
import com.aegissoft.aegisai.service.KeyVaultService;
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
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollBar;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.ScrollEvent;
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
import javafx.util.Duration;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

public class PersonaRoomPane {
    private final PersonaRoomService roomService;
    private final JsonPersonaRepository personaRepository;
    private final ProviderRegistry providerRegistry;
    private final KeyVaultService keyVaultService;
    private java.util.function.BiConsumer<String, List<com.aegissoft.aegisai.model.ChatMessage>> onImportTranscriptToChat;

    private int currentTurnIndex = 0;
    private int completedTurnsCount = 0;
    private boolean autoDebating = false;
    private StreamSession activeTurnSession;
    private PauseTransition autoTurnTimer;

    private boolean transcriptUserScrolledUp = false;
    private boolean transcriptProgrammaticScroll = false;
    private ScrollBar transcriptScrollBar;

    private static final class CouncilSeatControls {
        final int seatNumber;
        final CheckBox activeCheck;
        final Label readinessPill;
        final ComboBox<Persona> personaCombo;
        final ComboBox<ProviderProfile> brainCombo;
        final ComboBox<String> modelCombo;
        final Button refreshModelsBtn;

        CouncilSeatControls(
            int seatNumber,
            CheckBox activeCheck,
            Label readinessPill,
            ComboBox<Persona> personaCombo,
            ComboBox<ProviderProfile> brainCombo,
            ComboBox<String> modelCombo,
            Button refreshModelsBtn
        ) {
            this.seatNumber = seatNumber;
            this.activeCheck = activeCheck;
            this.readinessPill = readinessPill;
            this.personaCombo = personaCombo;
            this.brainCombo = brainCombo;
            this.modelCombo = modelCombo;
            this.refreshModelsBtn = refreshModelsBtn;
        }
    }

    public PersonaRoomPane(
        PersonaRoomService roomService,
        JsonPersonaRepository personaRepository,
        ProviderRegistry providerRegistry
    ) {
        this(roomService, personaRepository, providerRegistry, null);
    }

    public PersonaRoomPane(
        PersonaRoomService roomService,
        JsonPersonaRepository personaRepository,
        ProviderRegistry providerRegistry,
        KeyVaultService keyVaultService
    ) {
        this.roomService = roomService;
        this.personaRepository = personaRepository;
        this.providerRegistry = providerRegistry;
        this.keyVaultService = keyVaultService;
    }

    public void setOnImportTranscriptToChat(java.util.function.BiConsumer<String, List<com.aegissoft.aegisai.model.ChatMessage>> callback) {
        this.onImportTranscriptToChat = callback;
    }

    private boolean isProfileReady(ProviderProfile p) {
        if (p == null) {
            return false;
        }
        if (keyVaultService != null) {
            return keyVaultService.hasConfiguredKey(p);
        }
        return p.isLocalEndpoint() || p.getKeySourceType() == KeySourceType.NONE;
    }

    private List<ProviderProfile> getSortedProfiles() {
        List<ProviderProfile> all = new ArrayList<>(providerRegistry.getAllProfiles());
        all.sort((a, b) -> {
            boolean ra = isProfileReady(a);
            boolean rb = isProfileReady(b);
            if (ra != rb) {
                return ra ? -1 : 1;
            }
            return a.getDisplayName().compareToIgnoreCase(b.getDisplayName());
        });
        return all;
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
        stage.setTitle("Çoklu Persona & Model Konsey Odası");
        KrakenLogoView.applyStageIcons(stage);

        BorderPane root = new BorderPane();
        root.getStyleClass().add("app-root-frame");
        root.setPrefSize(1140, 740);

        HBox titleBar = new HBox(12);
        titleBar.getStyleClass().add("window-titlebar");
        titleBar.setAlignment(Pos.CENTER_LEFT);

        KrakenLogoView logo = new KrakenLogoView(22);
        Label titleLabel = new Label("Çoklu Persona & Model Konsey Odası");
        titleLabel.getStyleClass().add("m3-title-medium");

        Label subtitleLabel = new Label("Modeller birbirini görür, yanıtlar ve ortak sentez üretir");
        subtitleLabel.getStyleClass().add("muted-label");

        Label roundStatusBadge = new Label("Tur #0 · Hazır");
        roundStatusBadge.getStyleClass().add("m3-badge-pill");
        roundStatusBadge.setMinWidth(Region.USE_PREF_SIZE);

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

        titleBar.getChildren().addAll(logo, titleLabel, subtitleLabel, roundStatusBadge, spacer, closeBtn);

        WindowChromeHelper chromeHelper = new WindowChromeHelper(stage, 880, 580);
        chromeHelper.attachHeaderDrag(titleBar, null);
        chromeHelper.attachEdgeResize(root);

        List<Persona> personas = personaRepository.findAll();
        List<ProviderProfile> profiles = getSortedProfiles();
        List<ProviderProfile> readyProfiles = profiles.stream().filter(this::isProfileReady).toList();

        CouncilSeatControls seat1 = createSeatCard(1, true, personas, profiles, readyProfiles, 0, 0);
        CouncilSeatControls seat2 = createSeatCard(2, true, personas, profiles, readyProfiles, 1, 1);
        CouncilSeatControls seat3 = createSeatCard(3, readyProfiles.size() >= 3, personas, profiles, readyProfiles, 2, 2);
        List<CouncilSeatControls> allSeats = List.of(seat1, seat2, seat3);

        GridPane seatsGrid = new GridPane();
        seatsGrid.setHgap(10);
        seatsGrid.setVgap(8);
        for (int i = 0; i < 3; i++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(33.333);
            cc.setHgrow(Priority.ALWAYS);
            cc.setMinWidth(230);
            seatsGrid.getColumnConstraints().add(cc);
        }
        seatsGrid.add(buildSeatBox(seat1), 0, 0);
        seatsGrid.add(buildSeatBox(seat2), 1, 0);
        seatsGrid.add(buildSeatBox(seat3), 2, 0);

        TextField topicField = new TextField(
            "Bir yapay zeka uygulamasında asistan kimliği ve hafızası neden tek bir modelden ayrılıp yerel diskte saklanmalıdır?"
        );
        topicField.setMinWidth(0);
        HBox.setHgrow(topicField, Priority.ALWAYS);

        ObservableList<MessageViewModel> roomMessages = FXCollections.observableArrayList();
        ListView<MessageViewModel> transcriptView = new ListView<>(roomMessages);
        transcriptView.setCellFactory(lv -> new MessageCell());

        Button scrollBottomBtn = new Button("En alta in");
        scrollBottomBtn.getStyleClass().add("m3-scroll-bottom-fab");
        scrollBottomBtn.setGraphic(AegisIcons.styledIcon(AegisIcons.ARROW_DOWN, 0.62, "m3-icon-primary"));
        scrollBottomBtn.setVisible(false);
        scrollBottomBtn.setManaged(false);
        StackPane.setAlignment(scrollBottomBtn, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(scrollBottomBtn, new Insets(0, 14, 12, 0));

        PauseTransition scrollSettle = new PauseTransition(Duration.millis(48));
        Runnable pinTranscriptBottom = () -> {
            if (roomMessages.isEmpty()) {
                return;
            }
            transcriptProgrammaticScroll = true;
            try {
                if (transcriptScrollBar != null && transcriptScrollBar.isVisible()) {
                    transcriptScrollBar.setValue(transcriptScrollBar.getMax());
                } else {
                    transcriptView.scrollTo(roomMessages.size() - 1);
                }
            } finally {
                transcriptProgrammaticScroll = false;
            }
        };
        scrollSettle.setOnFinished(e -> {
            if (!transcriptUserScrolledUp) {
                pinTranscriptBottom.run();
            }
        });
        Runnable forceScrollTranscript = () -> {
            transcriptUserScrolledUp = false;
            scrollBottomBtn.setVisible(false);
            scrollBottomBtn.setManaged(false);
            if (roomMessages.isEmpty()) {
                return;
            }
            transcriptProgrammaticScroll = true;
            try {
                transcriptView.scrollTo(roomMessages.size() - 1);
            } finally {
                transcriptProgrammaticScroll = false;
            }
            Platform.runLater(() -> {
                if (!transcriptUserScrolledUp) {
                    pinTranscriptBottom.run();
                }
            });
            scrollSettle.playFromStart();
        };
        scrollBottomBtn.setOnAction(e -> forceScrollTranscript.run());

        transcriptView.skinProperty().addListener((obs, oldS, newS) -> Platform.runLater(() -> {
            if (transcriptScrollBar != null) {
                return;
            }
            var node = transcriptView.lookup(".scroll-bar:vertical");
            if (node instanceof ScrollBar sb) {
                transcriptScrollBar = sb;
                sb.valueProperty().addListener((o, ov, nv) -> {
                    if (transcriptProgrammaticScroll) {
                        return;
                    }
                    boolean atBottom = !sb.isVisible() || sb.getMax() <= sb.getMin() || sb.getValue() >= (sb.getMax() - 0.04);
                    if (atBottom) {
                        transcriptUserScrolledUp = false;
                        scrollBottomBtn.setVisible(false);
                        scrollBottomBtn.setManaged(false);
                    } else if (sb.isPressed() || sb.isHover()) {
                        transcriptUserScrolledUp = true;
                        scrollBottomBtn.setVisible(!roomMessages.isEmpty());
                        scrollBottomBtn.setManaged(!roomMessages.isEmpty());
                    }
                });
                sb.maxProperty().addListener((o, ov, nv) -> {
                    if (!transcriptUserScrolledUp && !roomMessages.isEmpty()) {
                        Platform.runLater(pinTranscriptBottom);
                    }
                });
            }
        }));
        transcriptView.addEventFilter(ScrollEvent.SCROLL, ev -> {
            if (ev.getDeltaY() > 0.0) {
                transcriptUserScrolledUp = true;
                scrollBottomBtn.setVisible(!roomMessages.isEmpty());
                scrollBottomBtn.setManaged(!roomMessages.isEmpty());
            } else if (ev.getDeltaY() < 0.0 && transcriptScrollBar != null
                    && transcriptScrollBar.getValue() >= (transcriptScrollBar.getMax() - 0.04)) {
                transcriptUserScrolledUp = false;
                scrollBottomBtn.setVisible(false);
                scrollBottomBtn.setManaged(false);
            }
        });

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

        Button synthesisBtn = new Button("Ortak Sentez Üret");
        synthesisBtn.setGraphic(AegisIcons.styledIcon(AegisIcons.SPARKLES, 0.68, "m3-icon-primary"));
        synthesisBtn.getStyleClass().add("m3-btn-tonal");
        synthesisBtn.setMinWidth(Region.USE_PREF_SIZE);
        MotionEngine.attachTactilePhysics(synthesisBtn);

        Button exportBtn = new Button("Tutanağı Dışa Aktar (.md)");
        exportBtn.setGraphic(AegisIcons.styledIcon(AegisIcons.EXPORT, 0.72, "m3-icon-primary"));
        exportBtn.getStyleClass().add("m3-btn-tonal");
        exportBtn.setMinWidth(Region.USE_PREF_SIZE);

        Button sendToChatBtn = new Button("Sohbete Aktar");
        sendToChatBtn.setGraphic(AegisIcons.styledIcon(AegisIcons.MESSAGE, 0.70, "m3-icon-primary"));
        sendToChatBtn.getStyleClass().add("m3-btn-tonal");
        sendToChatBtn.setMinWidth(Region.USE_PREF_SIZE);
        sendToChatBtn.setTooltip(new Tooltip("Konsey tartışmasını yeni bir sohbet oturumu olarak ana stüdyoya aktar"));
        sendToChatBtn.setOnAction(e -> {
            List<com.aegissoft.aegisai.model.ChatMessage> transcript = roomService.getRoomTranscript();
            if (transcript.isEmpty()) {
                MaterialDialog.showInfo(stage, "Konsey Odası", "Aktarılacak konuşma yok", "Önce en az bir konsey turu başlatın.");
                return;
            }
            if (onImportTranscriptToChat != null) {
                onImportTranscriptToChat.accept(topicField.getText().trim(), transcript);
                MaterialDialog.showInfo(stage, "Sohbete Aktarıldı", "Konsey tutanağı ana çalışma alanına eklendi", "Yeni sohbet oturumundan tartışmayı sürdürebilirsiniz.");
            }
        });

        HBox topicRow = new HBox(8, new Label("Gündem:"), topicField);
        topicRow.setAlignment(Pos.CENTER_LEFT);

        FlowPane actionsBar = new FlowPane(8, 6, startTopicBtn, nextTurnBtn, stopTurnBtn, autoDebateBtn, synthesisBtn, sendToChatBtn, exportBtn);
        actionsBar.setAlignment(Pos.CENTER_LEFT);

        VBox topSection = new VBox(8, seatsGrid, topicRow, actionsBar);
        topSection.setPadding(new Insets(10, 16, 10, 16));

        TextField interjectField = new TextField();
        interjectField.setPromptText("Moderatör olarak tartışmaya müdahale edin veya tüm modellere soru yöneltin... (Enter gönderir)");
        HBox.setHgrow(interjectField, Priority.ALWAYS);
        Button interjectBtn = new Button("Konseye İlet");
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
            synthesisBtn.setDisable(false);
            stopTurnBtn.setDisable(true);
            currentTurnIndex = 0;
            completedTurnsCount = 0;
            roundStatusBadge.setText("Tur #0 · Hazır");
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
            forceScrollTranscript.run();
        };

        startTopicBtn.setOnAction(e -> resetTopic.run());

        Runnable sendInterjection = () -> {
            String text = interjectField.getText().trim();
            if (!text.isEmpty()) {
                roomService.addUserInterjection(text);
                roomMessages.add(new MessageViewModel(Role.USER, text, "", "Moderatör", "", 0L, List.of()));
                interjectField.clear();
                forceScrollTranscript.run();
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
            synthesisBtn.setDisable(false);
            stopTurnBtn.setDisable(true);
            roundStatusBadge.setText("Tur #" + completedTurnsCount + " · Durduruldu");
        });

        java.util.function.Supplier<List<PersonaRoomService.CouncilParticipant>> collectActiveParticipants = () -> {
            List<PersonaRoomService.CouncilParticipant> activeList = new ArrayList<>();
            for (CouncilSeatControls seat : allSeats) {
                if (!seat.activeCheck.isSelected()) {
                    continue;
                }
                Persona persona = seat.personaCombo.getValue();
                ProviderProfile profile = seat.brainCombo.getValue();
                if (persona == null || profile == null) {
                    continue;
                }
                String chosenModel = seat.modelCombo.getEditor().getText();
                if (chosenModel == null || chosenModel.isBlank()) {
                    chosenModel = seat.modelCombo.getValue();
                }
                if (chosenModel == null || chosenModel.isBlank()) {
                    chosenModel = profile.getDefaultModel();
                }
                activeList.add(new PersonaRoomService.CouncilParticipant(
                    persona,
                    providerRegistry.getProvider(profile.getId()),
                    chosenModel.trim()
                ));
            }
            return activeList;
        };

        Runnable[] executeTurnRef = new Runnable[1];
        executeTurnRef[0] = () -> {
            if (roomMessages.isEmpty()) {
                resetTopic.run();
            }
            List<PersonaRoomService.CouncilParticipant> activeList = collectActiveParticipants.get();
            if (activeList.isEmpty()) {
                MaterialDialog.showWarning(stage, "Aktif Konsey Üyesi Yok", "Katılımcı Seçimi Gerekli", "Lütfen en az bir aktif koltuk seçip persona ve sağlayıcı atayın.");
                autoDebating = false;
                updateAutoBtnIdle.run();
                return;
            }

            int index = currentTurnIndex % activeList.size();
            int roundNum = (currentTurnIndex / activeList.size()) + 1;
            currentTurnIndex++;

            PersonaRoomService.CouncilParticipant participant = activeList.get(index);
            Persona speaker = participant.persona();
            String providerTitle = participant.brain().getProfile().getDisplayName();
            String brainName = participant.modelName();

            roundStatusBadge.setText("Tur #" + roundNum + " · Konuşan: " + speaker.getName());

            MessageViewModel vm = new MessageViewModel(
                Role.COUNCIL_MEMBER,
                "",
                "",
                speaker.getName() + " (" + speaker.getRoleTitle() + ")",
                providerTitle + " · " + brainName,
                0L,
                List.of()
            );
            vm.streamingProperty().set(true);
            roomMessages.add(vm);
            forceScrollTranscript.run();
            nextTurnBtn.setDisable(true);
            synthesisBtn.setDisable(true);
            stopTurnBtn.setDisable(false);

            activeTurnSession = roomService.executeParticipantTurn(participant, activeList, roundNum, new StreamListener() {
                @Override
                public void onToken(String token) {
                    Platform.runLater(() -> {
                        vm.appendToken(token);
                        if (!transcriptUserScrolledUp) {
                            pinTranscriptBottom.run();
                        }
                    });
                }

                @Override
                public void onReasoningToken(String thinkingToken) {
                    Platform.runLater(() -> vm.appendReasoningToken(thinkingToken));
                }

                @Override
                public void onComplete(String fullText, long elapsedMs) {
                    Platform.runLater(() -> {
                        activeTurnSession = null;
                        completedTurnsCount++;
                        vm.streamingProperty().set(false);
                        vm.elapsedMsProperty().set(elapsedMs);
                        nextTurnBtn.setDisable(false);
                        synthesisBtn.setDisable(false);
                        stopTurnBtn.setDisable(!autoDebating);
                        roundStatusBadge.setText("Tur #" + roundNum + " tamamlandı · " + completedTurnsCount + " konuşma");
                        if (!transcriptUserScrolledUp) {
                            scrollSettle.playFromStart();
                        }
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
                        synthesisBtn.setDisable(false);
                        stopTurnBtn.setDisable(true);
                        autoDebating = false;
                        updateAutoBtnIdle.run();
                        roundStatusBadge.setText("Tur hatası — başka model/sağlayıcı seçebilirsiniz");
                    });
                }
            });
        };

        nextTurnBtn.setOnAction(e -> executeTurnRef[0].run());

        synthesisBtn.setOnAction(e -> {
            if (activeTurnSession != null) {
                return;
            }
            List<PersonaRoomService.CouncilParticipant> activeList = collectActiveParticipants.get();
            if (activeList.isEmpty()) {
                return;
            }
            PersonaRoomService.CouncilParticipant synthesizer = activeList.get(0);
            roundStatusBadge.setText("Ortak Sentez Üretiliyor...");

            MessageViewModel vm = new MessageViewModel(
                Role.COUNCIL_MEMBER,
                "",
                "",
                synthesizer.persona().getName() + " [Ortak Konsey Sentezi]",
                synthesizer.brain().getProfile().getDisplayName() + " · " + synthesizer.modelName(),
                0L,
                List.of()
            );
            vm.streamingProperty().set(true);
            roomMessages.add(vm);
            forceScrollTranscript.run();
            nextTurnBtn.setDisable(true);
            synthesisBtn.setDisable(true);
            stopTurnBtn.setDisable(false);

            activeTurnSession = roomService.executeModeratorSynthesis(synthesizer, activeList, new StreamListener() {
                @Override
                public void onToken(String token) {
                    Platform.runLater(() -> {
                        vm.appendToken(token);
                        if (!transcriptUserScrolledUp) {
                            pinTranscriptBottom.run();
                        }
                    });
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
                        synthesisBtn.setDisable(false);
                        stopTurnBtn.setDisable(true);
                        roundStatusBadge.setText("Ortak Sentez Tamamlandı");
                        if (!transcriptUserScrolledUp) {
                            scrollSettle.playFromStart();
                        }
                    });
                }

                @Override
                public void onError(ProviderException exception) {
                    Platform.runLater(() -> {
                        activeTurnSession = null;
                        vm.streamingProperty().set(false);
                        vm.appendToken("\n[Sentez Hatası: " + exception.getMessage() + "]");
                        nextTurnBtn.setDisable(false);
                        synthesisBtn.setDisable(false);
                        stopTurnBtn.setDisable(true);
                        roundStatusBadge.setText("Sentez Hatası");
                    });
                }
            });
        });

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
                synthesisBtn.setDisable(false);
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
                    sb.append("# Çoklu Persona & Model Konsey Odası Tutanağı\n\n");
                    sb.append("- **Gündem:** ").append(topicField.getText()).append("\n");
                    sb.append("- **Tarih:** ").append(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").format(LocalDateTime.now())).append("\n\n---\n\n");
                    for (MessageViewModel msg : roomMessages) {
                        sb.append("### ").append(msg.getAuthorLabel());
                        if (!msg.getBrainBadge().isBlank()) {
                            sb.append(" (").append(msg.getBrainBadge()).append(")");
                        }
                        sb.append("\n");
                        if (!msg.getReasoning().isBlank()) {
                            sb.append("> **Düşünme Süreci:** ").append(msg.getReasoning().replace("\n", "\n> ")).append("\n\n");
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

        StackPane centerStack = new StackPane(transcriptView, scrollBottomBtn);
        centerStack.setPadding(new Insets(0, 16, 0, 16));
        root.setCenter(centerStack);

        root.setBottom(bottomBar);

        Scene scene = new Scene(root);
        scene.getStylesheets().add(getClass().getResource("/styles/material-you-base.css").toExternalForm());
        ThemeManager.applyTheme(root, activeTheme);
        stage.setScene(scene);
        stage.show();
    }

    private CouncilSeatControls createSeatCard(
        int seatNumber,
        boolean enabledByDefault,
        List<Persona> personas,
        List<ProviderProfile> allProfiles,
        List<ProviderProfile> readyProfiles,
        int defaultPersonaIdx,
        int defaultBrainIdx
    ) {
        CheckBox activeCheck = new CheckBox(seatNumber + ". Koltuk");
        activeCheck.setSelected(enabledByDefault);
        activeCheck.setStyle("-fx-font-weight: 700; -fx-font-size: 12px;");

        Label readinessPill = new Label();
        readinessPill.setMinWidth(Region.USE_PREF_SIZE);

        ComboBox<Persona> personaCombo = new ComboBox<>(FXCollections.observableArrayList(personas));
        personaCombo.setMaxWidth(Double.MAX_VALUE);
        personaCombo.setMinWidth(0);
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
                    setGraphic(new VBox(1, n, r));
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
                } else {
                    setText(item.getName());
                    setTextOverrun(javafx.scene.control.OverrunStyle.ELLIPSIS);
                }
            }
        });
        if (!personas.isEmpty()) {
            personaCombo.getSelectionModel().select(Math.min(defaultPersonaIdx, personas.size() - 1));
        }

        ComboBox<ProviderProfile> brainCombo = new ComboBox<>(FXCollections.observableArrayList(allProfiles));
        brainCombo.setMaxWidth(Double.MAX_VALUE);
        brainCombo.setMinWidth(0);
        configureBrainComboCells(brainCombo);

        ComboBox<String> modelCombo = new ComboBox<>();
        modelCombo.setEditable(true);
        modelCombo.setMaxWidth(Double.MAX_VALUE);
        modelCombo.setMinWidth(0);

        Button refreshModelsBtn = new Button();
        refreshModelsBtn.setGraphic(AegisIcons.styledIcon(AegisIcons.REFRESH, 0.56, "m3-icon-primary"));
        refreshModelsBtn.getStyleClass().add("m3-btn-icon");
        refreshModelsBtn.setTooltip(new Tooltip("Bu sağlayıcının aktif modellerini canlı sorgula"));

        Runnable syncSeatState = () -> {
            ProviderProfile chosen = brainCombo.getValue();
            boolean ready = isProfileReady(chosen);
            readinessPill.setText(chosen == null ? "Seçilmedi" : (ready ? (chosen.isLocalEndpoint() ? "Yerel Hazır" : "Aktif & Hazır") : "Anahtar Yok"));
            readinessPill.getStyleClass().setAll(ready ? "m3-status-badge-ready" : "m3-status-badge-off");
            populateSeatModels(modelCombo, chosen);
        };

        brainCombo.setOnAction(e -> syncSeatState.run());

        refreshModelsBtn.setOnAction(e -> {
            ProviderProfile chosen = brainCombo.getValue();
            if (chosen == null) {
                return;
            }
            refreshModelsBtn.setDisable(true);
            LLMProvider provider = providerRegistry.getProvider(chosen.getId());
            CompletableFuture.supplyAsync(provider::probeModelsAndHealth).whenComplete((result, err) -> Platform.runLater(() -> {
                refreshModelsBtn.setDisable(false);
                if (result != null && result.isReachable() && result.getModels() != null && !result.getModels().isEmpty()) {
                    chosen.setCachedModels(result.getModels());
                    providerRegistry.saveProfile(chosen);
                    populateSeatModels(modelCombo, chosen);
                }
            }));
        });

        List<ProviderProfile> selectionPool = !readyProfiles.isEmpty() ? readyProfiles : allProfiles;
        if (!selectionPool.isEmpty()) {
            brainCombo.getSelectionModel().select(selectionPool.get(defaultBrainIdx % selectionPool.size()));
        }
        syncSeatState.run();

        Runnable applyEnableState = () -> {
            boolean en = activeCheck.isSelected();
            personaCombo.setDisable(!en);
            brainCombo.setDisable(!en);
            modelCombo.setDisable(!en);
            refreshModelsBtn.setDisable(!en);
        };
        activeCheck.selectedProperty().addListener((o, ov, nv) -> applyEnableState.run());
        applyEnableState.run();

        return new CouncilSeatControls(
            seatNumber,
            activeCheck,
            readinessPill,
            personaCombo,
            brainCombo,
            modelCombo,
            refreshModelsBtn
        );
    }

    private VBox buildSeatBox(CouncilSeatControls seat) {
        VBox box = new VBox(6);
        box.getStyleClass().add("m3-card");
        box.setMinWidth(0);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox header = new HBox(6, seat.activeCheck, spacer, seat.readinessPill);
        header.setAlignment(Pos.CENTER_LEFT);

        HBox modelRow = new HBox(4, seat.modelCombo, seat.refreshModelsBtn);
        modelRow.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(seat.modelCombo, Priority.ALWAYS);

        box.getChildren().addAll(header, seat.personaCombo, seat.brainCombo, modelRow);
        return box;
    }

    private void populateSeatModels(ComboBox<String> modelCombo, ProviderProfile profile) {
        if (profile == null) {
            modelCombo.setItems(FXCollections.observableArrayList());
            modelCombo.getEditor().setText("");
            return;
        }
        Set<String> models = new LinkedHashSet<>();
        if (profile.getDefaultModel() != null && !profile.getDefaultModel().isBlank()) {
            models.add(profile.getDefaultModel());
        }
        models.addAll(profile.getCachedModels());
        if (profile.getPreset() != null) {
            models.addAll(profile.getPreset().getSuggestedModels());
        }
        modelCombo.setItems(FXCollections.observableArrayList(models));
        if (!models.isEmpty()) {
            String first = profile.getDefaultModel() != null && !profile.getDefaultModel().isBlank()
                ? profile.getDefaultModel()
                : models.iterator().next();
            modelCombo.getSelectionModel().select(first);
            modelCombo.getEditor().setText(first);
        }
    }

    private void configureBrainComboCells(ComboBox<ProviderProfile> combo) {
        combo.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(ProviderProfile item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }
                boolean ready = isProfileReady(item);
                Circle dot = new Circle(4.0);
                dot.getStyleClass().setAll("m3-status-dot", ready ? "m3-status-ready" : "m3-status-error");
                if (!ready) {
                    dot.setOpacity(0.55);
                }
                String tag = ready ? (item.isLocalEndpoint() ? " [Yerel]" : " [Hazır]") : " [Anahtar Yok]";
                Label lbl = new Label(item.getDisplayName() + tag);
                lbl.setStyle(ready
                    ? "-fx-font-weight: 700; -fx-text-fill: -m3-text-primary;"
                    : "-fx-text-fill: -m3-text-muted; -fx-opacity: 0.78;");
                HBox row = new HBox(6, dot, lbl);
                row.setAlignment(Pos.CENTER_LEFT);
                setGraphic(row);
                setText(null);
            }
        });
        combo.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(ProviderProfile item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }
                boolean ready = isProfileReady(item);
                Circle dot = new Circle(4.0);
                dot.getStyleClass().setAll("m3-status-dot", ready ? "m3-status-ready" : "m3-status-error");
                if (!ready) {
                    dot.setOpacity(0.55);
                }
                Label lbl = new Label(item.getDisplayName());
                lbl.setStyle(ready
                    ? "-fx-font-weight: 700; -fx-text-fill: -m3-text-primary;"
                    : "-fx-text-fill: -m3-text-muted;");
                HBox row = new HBox(6, dot, lbl);
                row.setAlignment(Pos.CENTER_LEFT);
                setGraphic(row);
                setText(null);
            }
        });
    }
}
