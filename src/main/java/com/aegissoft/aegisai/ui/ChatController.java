package com.aegissoft.aegisai.ui;

import com.aegissoft.aegisai.exception.ProviderException;
import com.aegissoft.aegisai.exception.StorageException;
import com.aegissoft.aegisai.memory.HybridMemoryRetriever;
import com.aegissoft.aegisai.memory.JsonMemoryStore;
import com.aegissoft.aegisai.memory.MemoryRetriever;
import com.aegissoft.aegisai.memory.MemoryStore;
import com.aegissoft.aegisai.model.AppSettings;
import com.aegissoft.aegisai.model.ChatMessage;
import com.aegissoft.aegisai.model.Conversation;
import com.aegissoft.aegisai.model.Persona;
import com.aegissoft.aegisai.model.ProviderPreset;
import com.aegissoft.aegisai.model.ProviderProfile;
import com.aegissoft.aegisai.exception.ConnectionException;
import com.aegissoft.aegisai.exception.ProviderException;
import com.aegissoft.aegisai.exception.StorageException;
import com.aegissoft.aegisai.model.MemoryEntry;
import com.aegissoft.aegisai.model.MemoryType;
import com.aegissoft.aegisai.model.Role;
import com.aegissoft.aegisai.persona.PersonaPackService;
import com.aegissoft.aegisai.persona.PersonaPromptBuilder;
import com.aegissoft.aegisai.persona.PersonaRoomService;
import com.aegissoft.aegisai.persona.ReflectionService;
import com.aegissoft.aegisai.provider.AbstractHttpProvider;
import com.aegissoft.aegisai.provider.LLMProvider;
import com.aegissoft.aegisai.provider.StreamListener;
import com.aegissoft.aegisai.provider.StreamSession;
import com.aegissoft.aegisai.service.ChatService;
import com.aegissoft.aegisai.service.ContextCompressionService;
import com.aegissoft.aegisai.service.ExportService;
import com.aegissoft.aegisai.service.KeyVaultService;
import com.aegissoft.aegisai.service.ProviderRegistry;
import com.aegissoft.aegisai.service.StatsService;
import com.aegissoft.aegisai.service.WorkspaceIdentityService;
import com.aegissoft.aegisai.storage.AppPaths;
import com.aegissoft.aegisai.storage.JsonConversationRepository;
import com.aegissoft.aegisai.storage.JsonPersonaRepository;
import com.aegissoft.aegisai.storage.JsonProfileRepository;
import com.aegissoft.aegisai.storage.JsonSettingsRepository;
import com.aegissoft.aegisai.tool.*;
import javafx.application.Platform;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public class ChatController {
    private final Stage primaryStage;
    private final AppPaths appPaths;
    private final JsonSettingsRepository settingsRepository;
    private final AppSettings appSettings;
    private final KeyVaultService keyVaultService;
    private final JsonConversationRepository conversationRepository;
    private final JsonProfileRepository profileRepository;
    private final JsonPersonaRepository personaRepository;
    private final MemoryStore memoryStore;
    private final MemoryRetriever memoryRetriever;
    private final PersonaPromptBuilder promptBuilder;
    private final ReflectionService reflectionService;
    private final PersonaPackService personaPackService;
    private final PersonaRoomService personaRoomService;
    private final ProviderRegistry providerRegistry;
    private final ChatService chatService;
    private final ExportService exportService;
    private final StatsService statsService;
    private final WorkspaceIdentityService workspaceIdentityService;
    private final ContextCompressionService compressionService;
    private final ToolRegistry toolRegistry;
    private final ToolExecutionService toolExecutionService;

    private final SidebarPane sidebarPane;
    private final ChatPane chatPane;
    private final InnerVoicePane innerVoicePane;
    private final MainView mainView;

    private Conversation activeConversation;
    private StreamSession activeStreamSession;
    private ThemeManager.MaterialTheme activeTheme = ThemeManager.MaterialTheme.CRIMSON_KRAKEN;
    private final List<ExportService.CodeAttachment> pendingAttachments = new ArrayList<>();

    public ChatController(Stage primaryStage) {
        this.primaryStage = primaryStage;
        this.appPaths = new AppPaths();
        this.settingsRepository = new JsonSettingsRepository(appPaths);
        this.appSettings = settingsRepository.load();
        this.keyVaultService = new KeyVaultService(appPaths);
        this.conversationRepository = new JsonConversationRepository(appPaths);
        this.profileRepository = new JsonProfileRepository(appPaths);
        this.personaRepository = new JsonPersonaRepository(appPaths);
        this.memoryStore = new JsonMemoryStore(appPaths);
        this.memoryRetriever = new HybridMemoryRetriever(memoryStore);
        this.workspaceIdentityService = new WorkspaceIdentityService(appPaths);
        this.promptBuilder = new PersonaPromptBuilder();
        this.promptBuilder.setMaskPersonalFactsForCloud(appSettings.isMaskPersonalFactsInCloud());
        this.promptBuilder.bindIdentitySource(workspaceIdentityService, appSettings);
        this.reflectionService = new ReflectionService(memoryStore, personaRepository);
        this.personaPackService = new PersonaPackService(personaRepository, memoryStore);
        this.personaRoomService = new PersonaRoomService(memoryRetriever, promptBuilder);
        this.providerRegistry = new ProviderRegistry(profileRepository, keyVaultService);
        this.chatService = new ChatService(
            providerRegistry,
            conversationRepository,
            personaRepository,
            memoryRetriever,
            promptBuilder,
            reflectionService
        );
        this.compressionService = new ContextCompressionService(memoryStore, conversationRepository);
        this.chatService.setCompressionService(compressionService);
        this.chatService.setAppSettings(appSettings);
        this.exportService = new ExportService();
        this.statsService = new StatsService(conversationRepository);
        this.toolRegistry = new ToolRegistry(
            appSettings,
            appPaths,
            memoryStore,
            this::resolveActiveReadyBrain,
            personaRepository,
            memoryRetriever,
            promptBuilder
        );
        this.promptBuilder.bindToolRegistry(toolRegistry);
        this.toolExecutionService = new ToolExecutionService(toolRegistry);

        try {
            this.activeTheme = ThemeManager.MaterialTheme.valueOf(appSettings.getThemeName());
        } catch (Exception ignored) {
            this.activeTheme = ThemeManager.MaterialTheme.CRIMSON_KRAKEN;
        }

        this.sidebarPane = new SidebarPane(
            this::createNewConversation,
            this::selectConversation,
            this::renameSelectedConversation,
            this::deleteSelectedConversation,
            this::openSettingsDialog,
            this::openProfilesDialog,
            this::openPersonasDialog,
            this::exportActivePersonaCapsule,
            this::importPersonaCapsule
        );

        this.chatPane = new ChatPane(
            this::handleSendUserMessage,
            this::handleStopStreaming,
            this::handleRegenerateLastResponse,
            this::handleChooseAttachmentDialog,
            this::handleDroppedFiles,
            this::clearPendingAttachments,
            this::exportConversationMarkdown,
            this::exportConversationJson,
            this::openCommandPalette
        );
        this.chatPane.setOnRemoveAttachmentIndex(idx -> {
            if (idx >= 0 && idx < pendingAttachments.size()) {
                pendingAttachments.remove((int) idx);
                chatPane.updateAttachmentChips(
                    pendingAttachments.stream()
                        .map(a -> a.fileName() + " (" + a.lineCount() + " satır)")
                        .toList()
                );
            }
        });

        this.innerVoicePane = new InnerVoicePane(
            personaRepository,
            memoryStore,
            promptBuilder,
            statsService,
            this::triggerReflectionNow
        );
        this.innerVoicePane.setOnCloudPrivacyChanged(mask -> {
            appSettings.setMaskPersonalFactsInCloud(mask);
            settingsRepository.save(appSettings);
            promptBuilder.setMaskPersonalFactsForCloud(mask);
        });

        this.mainView = new MainView(
            primaryStage,
            sidebarPane,
            chatPane,
            innerVoicePane,
            this::handleBrainChanged,
            this::handleModelChanged,
            this::handlePersonaChanged,
            this::handleProbeModelsAndHealth,
            this::openCouncilRoom,
            this::openSettingsDialog,
            this::openCommandPalette,
            this::onApplicationStopping,
            this::handleThemeChanged
        );

        initializeInitialState();
        applyAppSettings();
        registerAllSlashCommands();
    }

    public MainView getMainView() {
        return mainView;
    }

    public void focusChatInput() {
        chatPane.focusInput();
    }

    public ThemeManager.MaterialTheme getActiveTheme() {
        return activeTheme;
    }

    public void onApplicationStopping() {
        if (activeStreamSession != null) {
            activeStreamSession.cancel();
        }
    }

    private void initializeInitialState() {
        List<Conversation> existing = conversationRepository.findAll();
        if (existing.isEmpty()) {
            String defaultProfId = appSettings.getDefaultProfileId() != null && !appSettings.getDefaultProfileId().isBlank()
                ? appSettings.getDefaultProfileId()
                : ProviderPreset.OPENROUTER.getProfileId();
            ProviderProfile prof = providerRegistry.getProvider(defaultProfId).getProfile();
            String defaultPersonaId = appSettings.getDefaultPersonaId() != null && !appSettings.getDefaultPersonaId().isBlank()
                ? appSettings.getDefaultPersonaId()
                : "persona-aegis";

            Conversation initialConv = new Conversation(
                "Yeni Sohbet",
                defaultPersonaId,
                prof.getId(),
                prof.getDefaultModel()
            );
            conversationRepository.save(initialConv);
            existing = List.of(initialConv);
        }

        selectConversation(existing.get(0));
        sidebarPane.setConversations(existing, activeConversation);

        if (appSettings.isAutoFetchModelsOnStartup()) {
            Platform.runLater(this::handleProbeModelsAndHealthSilently);
        }
    }

    public void applyAppSettings() {
        this.activeTheme = ThemeManager.fromName(appSettings.getThemeName());
        ThemeManager.applyThemeQuiet(mainView, activeTheme);
        mainView.setStyle("-fx-font-size: " + appSettings.getUiFontSizePx() + "px;");
        mainView.getStyleClass().remove("m3-compact");
        if (appSettings.isCompactMode()) {
            mainView.getStyleClass().add("m3-compact");
        }
        mainView.setSidebarVisible(appSettings.isShowSidebarPanel());
        mainView.setInnerVoiceVisible(appSettings.isShowInnerVoicePanel());
        chatPane.setEnterToSend(appSettings.isEnterToSend());
        chatPane.setAutoScrollEnabled(appSettings.isAutoScrollDuringStream());
        chatPane.setUserIdentity(appSettings.getUserNickname(), appSettings.getUserAvatarPath());
        chatPane.setMarkdownAndTelemetrySuppliers(appSettings::isEnableMarkdownRendering, appSettings::isShowMessageTelemetry);
        promptBuilder.setMaskPersonalFactsForCloud(appSettings.isMaskPersonalFactsInCloud());
        promptBuilder.bindIdentitySource(workspaceIdentityService, appSettings);
        promptBuilder.bindToolRegistry(toolRegistry);
        innerVoicePane.setCloudPrivacySelected(appSettings.isMaskPersonalFactsInCloud());
        keyVaultService.setPreferVaultOverEnv(appSettings.isPreferVaultOverEnv());
        AbstractHttpProvider.setStrictTlsVerification(appSettings.isStrictTlsVerification());
        AbstractHttpProvider.setRedactSecretsInLogs(appSettings.isRedactSecretsInLogs());
        AbstractHttpProvider.setRetryPolicy(appSettings.isAutoRetryOnRateLimitEnabled(), appSettings.getMaxRateLimitRetries());
        chatService.setMaxInjectedMemories(appSettings.getMaxInjectedMemories());
        chatService.setAppSettings(appSettings);
    }

    public void createNewConversation() {
        if (activeConversation != null && activeConversation.getMessages().size() >= 2 && appSettings.isAutoReflectionEnabled()) {
            chatService.triggerReflection(activeConversation)
                .thenAccept(rec -> Platform.runLater(this::refreshActivePersonaInspector));
        }

        String personaId = activeConversation != null
            ? activeConversation.getPersonaId()
            : appSettings.getDefaultPersonaId();
        String profileId = activeConversation != null
            ? activeConversation.getActiveProfileId()
            : appSettings.getDefaultProfileId();
        ProviderProfile prof = providerRegistry.getProvider(profileId).getProfile();

        Conversation created = new Conversation("Yeni Sohbet", personaId, prof.getId(), prof.getDefaultModel());
        conversationRepository.save(created);
        sidebarPane.setConversations(conversationRepository.findAll(), created);
        selectConversation(created);
        chatPane.focusInput();
    }

    private List<ProviderProfile> getSortedProfilesWithReadyIds(Set<String> readyProfileIds) {
        List<ProviderProfile> all = new ArrayList<>(providerRegistry.getAllProfiles());
        for (ProviderProfile p : all) {
            if (p.isLocalEndpoint() || keyVaultService.hasConfiguredKey(p)) {
                readyProfileIds.add(p.getId());
            }
        }
        all.sort((a, b) -> {
            boolean aReady = readyProfileIds.contains(a.getId());
            boolean bReady = readyProfileIds.contains(b.getId());
            if (aReady != bReady) {
                return aReady ? -1 : 1;
            }
            return a.getDisplayName().compareToIgnoreCase(b.getDisplayName());
        });
        return all;
    }

    private void selectConversation(Conversation conversation) {
        if (conversation == null) {
            return;
        }
        this.activeConversation = conversation;

        Set<String> readyProfileIds = new HashSet<>();
        List<ProviderProfile> profiles = getSortedProfilesWithReadyIds(readyProfileIds);
        mainView.populateBrainProfiles(profiles, conversation.getActiveProfileId(), readyProfileIds);

        ProviderProfile activeProf = providerRegistry.getProvider(conversation.getActiveProfileId()).getProfile();
        String model = conversation.getActiveModel().isBlank() ? activeProf.getDefaultModel() : conversation.getActiveModel();
        Set<String> availableModels = new LinkedHashSet<>();
        availableModels.add(model);
        if (activeProf.getDefaultModel() != null && !activeProf.getDefaultModel().isBlank()) {
            availableModels.add(activeProf.getDefaultModel());
        }
        availableModels.addAll(activeProf.getCachedModels());
        mainView.populateModels(new ArrayList<>(availableModels), model);

        List<Persona> personas = personaRepository.findAll();
        mainView.populatePersonas(personas, conversation.getPersonaId());

        chatPane.getMessageItems().clear();
        for (ChatMessage msg : conversation.getMessages()) {
            chatPane.getMessageItems().add(MessageViewModel.fromDomain(msg));
        }
        chatPane.scrollToBottom();

        refreshActivePersonaInspector();
        updateBanner();
    }

    private static final int MAX_TOOL_HOPS = 2;

    private void handleSendUserMessage(String rawText) {
        if (rawText.startsWith("/")) {
            if (handleSlashCommand(rawText)) {
                return;
            }
        }
        dispatchUserTurn(rawText, List.of());
    }

    private void dispatchUserTurn(String rawText, List<String> preservedAttachmentNames) {
        if (activeConversation == null) {
            createNewConversation();
        }

        StringBuilder fullPrompt = new StringBuilder(rawText);
        List<String> attachmentNames = new ArrayList<>();
        if (preservedAttachmentNames != null && !preservedAttachmentNames.isEmpty()) {
            attachmentNames.addAll(preservedAttachmentNames);
        }
        for (ExportService.CodeAttachment att : pendingAttachments) {
            attachmentNames.add(att.fileName());
            fullPrompt.append(att.formattedBlock());
        }
        clearPendingAttachments();

        if (appSettings.isAutoGenerateChatTitle() && isDefaultConversationTitle(activeConversation.getTitle())) {
            String derived = deriveConversationTitle(rawText);
            if (!derived.isBlank()) {
                activeConversation.setTitle(derived);
                conversationRepository.save(activeConversation);
                sidebarPane.setConversations(conversationRepository.findAll(), activeConversation);
            }
        }

        String displayUserAuthor = appSettings.getUserNickname() != null && !appSettings.getUserNickname().isBlank()
            && !"Kullanıcı".equalsIgnoreCase(appSettings.getUserNickname())
            ? appSettings.getUserNickname()
            : "Sen";

        MessageViewModel userVm = new MessageViewModel(
            Role.USER,
            rawText,
            "",
            displayUserAuthor,
            "",
            0L,
            attachmentNames
        );
        chatPane.getMessageItems().add(userVm);

        Persona activePersona = getActivePersona();
        ProviderProfile activeBrainProfile = providerRegistry.getProvider(activeConversation.getActiveProfileId()).getProfile();
        String modelName = activeConversation.getActiveModel().isBlank()
            ? activeBrainProfile.getDefaultModel()
            : activeConversation.getActiveModel();

        MessageViewModel assistantVm = new MessageViewModel(
            Role.ASSISTANT,
            "",
            "",
            activePersona.getName(),
            "Beyin: " + activeBrainProfile.getDisplayName() + " · " + modelName,
            0L,
            List.of()
        );
        assistantVm.streamingProperty().set(true);
        chatPane.getMessageItems().add(assistantVm);
        chatPane.scrollToBottom();

        chatPane.setStreamingState(true);
        mainView.setConnectionStatus(true, true, "Akış aktif (" + activeBrainProfile.getDisplayName() + ")");

        if (appSettings.isPluginAgentLoopEnabled()) {
            Optional<ToolExecutionService.ParsedToolCall> intentOpt = toolExecutionService.detectUserIntent(rawText);
            if (intentOpt.isPresent()) {
                ToolExecutionService.ParsedToolCall ptc = intentOpt.get();
                assistantVm.contentProperty().set("*[aegisAI Otonom Ajan Devrede: `" + ptc.toolName() + " — " + ptc.argument() + "`]*\n*Gerekli sistem/web aracı çalıştırılıyor...*");
                toolExecutionService.executeParsedCall(ptc).thenAccept(resOpt -> Platform.runLater(() -> {
                    if (resOpt.isPresent() && resOpt.get().success()) {
                        ToolResult tr = resOpt.get();
                        fullPrompt.append("\n\n[SİSTEM ARACI DOĞRULANMIŞ ÇIKTISI (").append(tr.toolName()).append(")]:\n")
                            .append(tr.output())
                            .append("\n\n(Lütfen kullanıcının sorusunu yukarıdaki doğrulanmış gerçek araç çıktısını doğrudan kullanarak akıcı ve eksiksiz bir şekilde yanıtla.)");
                    }
                    assistantVm.contentProperty().set("");
                    dispatchModelStream(rawText, fullPrompt.toString(), attachmentNames, assistantVm, activeBrainProfile, modelName, "", 0);
                }));
                return;
            }
        }

        dispatchModelStream(rawText, fullPrompt.toString(), attachmentNames, assistantVm, activeBrainProfile, modelName, "", 0);
    }

    private void dispatchModelStream(
        String rawUserText,
        String fullPromptText,
        List<String> attachmentNames,
        MessageViewModel assistantVm,
        ProviderProfile activeBrainProfile,
        String modelName,
        String accumulatedPrefix,
        int toolHop
    ) {
        Set<String> attempted = new HashSet<>();
        attempted.add(activeBrainProfile.getId());
        dispatchModelStream(
            rawUserText,
            fullPromptText,
            attachmentNames,
            assistantVm,
            activeBrainProfile,
            modelName,
            accumulatedPrefix,
            toolHop,
            attempted
        );
    }

    private void dispatchModelStream(
        String rawUserText,
        String fullPromptText,
        List<String> attachmentNames,
        MessageViewModel assistantVm,
        ProviderProfile activeBrainProfile,
        String modelName,
        String accumulatedPrefix,
        int toolHop,
        Set<String> attemptedProfileIds
    ) {
        final StringBuilder streamAccumulator = new StringBuilder();
        final AtomicBoolean toolCallDetectedInStream = new AtomicBoolean(false);
        final String displayMessage = toolHop == 0 ? rawUserText : "";
        final List<String> msgAttachments = toolHop == 0 ? attachmentNames : List.of();

        activeStreamSession = chatService.sendMessage(
            activeConversation,
            displayMessage,
            fullPromptText,
            msgAttachments,
            new StreamListener() {
                @Override
                public void onToken(String token) {
                    streamAccumulator.append(token);
                    String acc = streamAccumulator.toString();
                    if (!toolCallDetectedInStream.get() && toolHop < MAX_TOOL_HOPS && (
                        acc.contains("<dots_function_call")
                        || acc.contains("[TOOL_CALL:")
                        || acc.contains("<invoke")
                        || acc.contains("<tool_call")
                        || acc.contains("<function_call")
                        || acc.contains("```tool:")
                    )) {
                        toolCallDetectedInStream.set(true);
                        Platform.runLater(() -> assistantVm.contentProperty().set(
                            accumulatedPrefix + "*[aegisAI Otonom Ajan: Canlı araç çağrısı hazırlanıyor...]*"
                        ));
                        return;
                    }

                    if (toolCallDetectedInStream.get()) {
                        return;
                    }

                    Platform.runLater(() -> {
                        assistantVm.appendToken(token);
                        chatPane.scrollToBottom();
                    });
                }

                @Override
                public void onReasoningToken(String thinkingToken) {
                    if (appSettings.isShowReasoningBlocks()) {
                        Platform.runLater(() -> assistantVm.appendReasoningToken(thinkingToken));
                    }
                }

                @Override
                public void onComplete(String fullText, long elapsedMs) {
                    if (toolHop < MAX_TOOL_HOPS && appSettings.isPluginAgentLoopEnabled() && toolExecutionService.hasToolCall(fullText)) {
                        Optional<ToolExecutionService.ParsedToolCall> optPtc = toolExecutionService.parseFirstToolCall(fullText);
                        if (optPtc.isPresent()) {
                            ToolExecutionService.ParsedToolCall ptc = optPtc.get();
                            List<ChatMessage> rawMsgs = activeConversation.getMessages();
                            if (!rawMsgs.isEmpty() && rawMsgs.get(rawMsgs.size() - 1).getRole() == Role.ASSISTANT) {
                                rawMsgs.remove(rawMsgs.size() - 1);
                                conversationRepository.save(activeConversation);
                            }
                            Platform.runLater(() -> {
                                String statusBadge = accumulatedPrefix + "*[aegisAI Otonom Ajan Aracı Devrede: `" + ptc.toolName() + " — " + ptc.argument() + "`]*\n*Canlı araç sonuçları sorgulanıyor ve yanıt hazırlanıyor...*";
                                assistantVm.contentProperty().set(statusBadge);
                            });

                            toolExecutionService.executeParsedCall(ptc).thenAccept(optResult -> Platform.runLater(() -> {
                                if (optResult.isPresent()) {
                                    ToolResult tr = optResult.get();
                                    String nextPrefix = accumulatedPrefix + "*[Otonom Araç Yürütüldü: `" + ptc.toolName() + "` (" + tr.elapsedMs() + " ms)]*\n\n";
                                    assistantVm.contentProperty().set(nextPrefix);
                                    assistantVm.streamingProperty().set(true);
                                    chatPane.setStreamingState(true);

                                    String synthesisPrompt = "[SİSTEM ARACI DOĞRULANMIŞ ÇIKTISI (" + tr.toolName() + " | Girdi: " + ptc.argument() + ")]:\n"
                                        + tr.output()
                                        + "\n\n(Lütfen kullanıcının sorusunu yukarıdaki doğrulanmış gerçek araç çıktısını doğrudan kullanarak akıcı ve eksiksiz bir şekilde yanıtla.)";

                                    dispatchModelStream("", synthesisPrompt, List.of(), assistantVm, activeBrainProfile, modelName, nextPrefix, toolHop + 1);
                                } else {
                                    finalizeAssistantTurn(assistantVm, accumulatedPrefix, fullText, elapsedMs);
                                }
                            }));
                            return;
                        }
                    }

                    Platform.runLater(() -> finalizeAssistantTurn(assistantVm, accumulatedPrefix, fullText, elapsedMs));
                }

                @Override
                public void onError(ProviderException exception) {
                    Platform.runLater(() -> {
                        boolean canTryFallback = appSettings.isAutoFallbackEnabled()
                            && activeConversation != null
                            && (exception.getHttpStatus() == 429 || exception.getHttpStatus() >= 500 || exception instanceof ConnectionException);
                        if (canTryFallback) {
                            Optional<ProviderProfile> nextFallback = findNextReadyFallback(activeBrainProfile, attemptedProfileIds);
                            if (nextFallback.isPresent()) {
                                ProviderProfile fb = nextFallback.get();
                                attemptedProfileIds.add(fb.getId());
                                List<ChatMessage> rawMsgs = activeConversation.getMessages();
                                if (!rawMsgs.isEmpty() && rawMsgs.get(rawMsgs.size() - 1).getRole() == Role.USER && !rawUserText.isBlank()) {
                                    rawMsgs.remove(rawMsgs.size() - 1);
                                }
                                activeConversation.setActiveProfileId(fb.getId());
                                String fbModel = fb.getDefaultModel() != null && !fb.getDefaultModel().isBlank()
                                    ? fb.getDefaultModel()
                                    : modelName;
                                activeConversation.setActiveModel(fbModel);
                                conversationRepository.save(activeConversation);
                                updateBanner();
                                mainView.setConnectionStatus(true, true, "Yedek beyin devrede (" + fb.getDisplayName() + ")");
                                String switchNote = accumulatedPrefix
                                    + "*[Otomatik Yedek Beyin Devrede (" + activeBrainProfile.getDisplayName()
                                    + " → " + fb.getDisplayName() + " / " + fbModel + ")]*\n\n";
                                assistantVm.contentProperty().set(switchNote);
                                assistantVm.streamingProperty().set(true);
                                chatPane.setStreamingState(true);
                                dispatchModelStream(
                                    rawUserText,
                                    fullPromptText,
                                    attachmentNames,
                                    assistantVm,
                                    fb,
                                    fbModel,
                                    switchNote,
                                    toolHop,
                                    attemptedProfileIds
                                );
                                return;
                            }
                        }
                        assistantVm.streamingProperty().set(false);
                        chatPane.setStreamingState(false);
                        mainView.setConnectionStatus(false, false, "Hata: " + exception.getErrorCode());
                        showProviderErrorAlert(exception);
                    });
                }
            }
        );
    }

    private void finalizeAssistantTurn(MessageViewModel assistantVm, String accumulatedPrefix, String fullText, long elapsedMs) {
        assistantVm.streamingProperty().set(false);
        assistantVm.elapsedMsProperty().set(assistantVm.getElapsedMs() + elapsedMs);
        chatPane.setStreamingState(false);
        mainView.setConnectionStatus(true, false, "Tamamlandı · " + assistantVm.getElapsedMs() + " ms");

        if (accumulatedPrefix != null && !accumulatedPrefix.isBlank() && activeConversation != null) {
            List<ChatMessage> convMsgs = activeConversation.getMessages();
            if (!convMsgs.isEmpty()) {
                ChatMessage last = convMsgs.get(convMsgs.size() - 1);
                if (last.getRole() == Role.ASSISTANT) {
                    last.setContent(accumulatedPrefix + fullText);
                    conversationRepository.save(activeConversation);
                }
            }
        }
        sidebarPane.setConversations(conversationRepository.findAll(), activeConversation);
        innerVoicePane.refreshTelemetry();
        if (appSettings.isAutoMemoryExtractionEnabled() && activeConversation != null) {
            compressionService.extractMemoriesFromMessages(activeConversation.getMessages(), activeConversation.getPersonaId());
            if (appSettings.isAutoEnrichUserMd()) {
                for (MemoryEntry entry : memoryStore.all(activeConversation.getPersonaId())) {
                    if (entry.getType() == MemoryType.USER_FACT) {
                        workspaceIdentityService.appendLearnedFactIfAbsent(entry.getContent());
                    }
                }
            }
            innerVoicePane.refreshTelemetry();
            refreshActivePersonaInspector();
        }
        if (activeConversation != null && compressionService.shouldAutoCompress(activeConversation, appSettings)) {
            Conversation convSnapshot = activeConversation;
            LLMProvider brain = providerRegistry.getProvider(convSnapshot.getActiveProfileId());
            compressionService.compressAsync(convSnapshot, convSnapshot.getPersonaId(), brain)
                .thenAccept(res -> Platform.runLater(() -> {
                    if (res.success() && activeConversation != null && activeConversation.getId().equals(convSnapshot.getId())) {
                        selectConversation(activeConversation);
                        mainView.setConnectionStatus(true, false,
                            String.format("Otomatik Bağlam Sıkıştırma: %d → %d mesaj (%%%s tasarruf)",
                                res.messagesBefore(), res.messagesAfter(), res.savingsPercentage()));
                    }
                }));
        }
    }

    private Optional<LLMProvider> resolveActiveReadyBrain() {
        if (activeConversation != null) {
            LLMProvider current = providerRegistry.getProvider(activeConversation.getActiveProfileId());
            if (current != null && (current.getProfile().isLocalEndpoint() || keyVaultService.hasConfiguredKey(current.getProfile()))) {
                return Optional.of(current);
            }
        }
        for (ProviderProfile p : providerRegistry.getAllProfiles()) {
            if (p.isLocalEndpoint() || keyVaultService.hasConfiguredKey(p)) {
                return Optional.ofNullable(providerRegistry.getProvider(p.getId()));
            }
        }
        return Optional.empty();
    }

    private Optional<ProviderProfile> findNextReadyFallback(ProviderProfile current, Set<String> excludedIds) {
        if (current != null && current.getFallbackProfileId() != null && !current.getFallbackProfileId().isBlank()) {
            String fbId = current.getFallbackProfileId();
            if (!excludedIds.contains(fbId)) {
                for (ProviderProfile candidate : providerRegistry.getAllProfiles()) {
                    if (candidate.getId().equals(fbId) && (candidate.isLocalEndpoint() || keyVaultService.hasConfiguredKey(candidate))) {
                        return Optional.of(candidate);
                    }
                }
            }
        }
        for (ProviderProfile candidate : providerRegistry.getAllProfiles()) {
            if (!excludedIds.contains(candidate.getId()) && keyVaultService.hasConfiguredKey(candidate)) {
                return Optional.of(candidate);
            }
        }
        return Optional.empty();
    }

    private static boolean isDefaultConversationTitle(String title) {
        return title == null || title.isBlank()
            || "Yeni Sohbet".equalsIgnoreCase(title.trim())
            || "Yeni Konsey".equalsIgnoreCase(title.trim());
    }

    private static String deriveConversationTitle(String promptText) {
        if (promptText == null) {
            return "Yeni Sohbet";
        }
        String clean = promptText.replaceAll("\\s+", " ").trim();
        if (clean.isEmpty()) {
            return "Yeni Sohbet";
        }
        if (clean.length() <= 46) {
            return clean;
        }
        int cut = clean.lastIndexOf(' ', 44);
        if (cut < 18) {
            cut = 44;
        }
        return clean.substring(0, cut).trim() + "...";
    }

    private void registerAllSlashCommands() {
        List<SlashCommand> list = List.of(
            new SlashCommand("/help", "/help", "Tüm slash komutlarını ve sistem kısayollarını listeler", "GENEL", args -> showHelpMessage()),
            new SlashCommand("/new", "/new", "Yeni temiz bir sohbet oturumu başlatır (Ctrl+N)", "SOHBET", args -> createNewConversation()),
            new SlashCommand("/clear", "/clear", "Mevcut sohbet mesajlarını temizler", "SOHBET", args -> clearConversationMessages()),
            new SlashCommand("/compress", "/compress", "Sohbet bağlamını semantik matris ile sıkıştırır ve anıları kaydeder", "HAFIZA", args -> handleExecuteContextCompression()),
            new SlashCommand("/compact", "/compact", "Sohbet mesajlarını sıkıştırıp token tasarrufu sağlar", "HAFIZA", args -> handleExecuteContextCompression()),
            new SlashCommand("/brain", "/brain [profil_id]", "Sağlayıcı beynini seçer veya Beyin Profilleri diyaloğunu açar", "BEYİN", this::handleSlashBrain),
            new SlashCommand("/model", "/model <model_id>", "Aktif dil modelini değiştirir veya canlı modelleri sorgular", "BEYİN", this::handleSlashModel),
            new SlashCommand("/probe", "/probe", "Aktif sağlayıcı bağlantısını test eder ve canlı modelleri çeker", "BEYİN", args -> handleProbeModelsAndHealth()),
            new SlashCommand("/test", "/test", "Sağlayıcıya ping atarak gecikme süresini (latency) ölçer", "BEYİN", args -> handleProbeModelsAndHealth()),
            new SlashCommand("/persona", "/persona [ad]", "Aktif personayı değiştirir veya Persona Yöneticisini açar", "PERSONA", this::handleSlashPersona),
            new SlashCommand("/reflect", "/reflect", "Aktif persona için içsel yansıma ve evrim döngüsünü tetikler", "PERSONA", args -> triggerReflectionNow()),
            new SlashCommand("/council", "/council", "Çoklu Persona Konsey Odasını (Tartışma Arenası) açar", "PERSONA", args -> openCouncilRoom()),
            new SlashCommand("/settings", "/settings", "Kategorili Ayarlar & " + ProviderPreset.values().length + " Sağlayıcı Merkezini açar (Ctrl+,)", "SİSTEM", args -> openSettingsDialog()),
            new SlashCommand("/profiles", "/profiles", "Beyin Profilleri ve AES-256-GCM Anahtar Kasasını yönetir", "SİSTEM", args -> openProfilesDialog()),
            new SlashCommand("/attach", "/attach", "Mesaja kaynak kod dosyası (.java, .py, .ts vb.) ekler", "ARAÇLAR", args -> handleChooseAttachmentDialog()),
            new SlashCommand("/export-md", "/export-md", "Aktif sohbeti Markdown (.md) olarak dışa aktarır", "DIŞA AKTAR", args -> exportConversationMarkdown()),
            new SlashCommand("/export-json", "/export-json", "Aktif sohbeti JSON formatında dışa aktarır", "DIŞA AKTAR", args -> exportConversationJson()),
            new SlashCommand("/export-aegis", "/export-aegis", "Aktif personayı taşınabilir .aegis kapsülü olarak dışa aktarır", "DIŞA AKTAR", args -> exportActivePersonaCapsule()),
            new SlashCommand("/import-aegis", "/import-aegis", "Taşınabilir .aegis persona kapsülünü içe aktarır", "İÇE AKTAR", args -> importPersonaCapsule()),
            new SlashCommand("/theme", "/theme [ad]", "Arayüz temasını değiştirir (Crimson Kraken, Obsidian Slate vb.)", "GÖRÜNÜM", this::handleSlashTheme),
            new SlashCommand("/stats", "/stats", "Token kullanımı, hafıza sayısı ve oturum istatistiklerini gösterir", "BİLGİ", args -> showStatsMessage()),
            new SlashCommand("/memory", "/memory", "Kalıcı hafıza ve iç ses panelini öne çıkarır", "HAFIZA", args -> focusMemoryTab()),
            new SlashCommand("/mcp", "/mcp", "Model Context Protocol (MCP) durumunu gösterir", "ARAÇLAR", args -> showMcpStatusMessage()),
            new SlashCommand("/skill", "/skill", "Yüklü becerileri ve prompt kütüphanesini listeler", "ARAÇLAR", args -> showSkillsMessage()),
            new SlashCommand("/calc", "/calc <ifade>", "Hassas matematiksel hesaplama motoru (örn: /calc 45345 * 9239)", "ARAÇLAR", this::handleSlashCalc),
            new SlashCommand("/sysinfo", "/sysinfo", "Yerel CPU, RAM ve işletim sistemi telemetrisini raporlar", "ARAÇLAR", args -> handleSlashSysInfo()),
            new SlashCommand("/find", "/find <kelime>", "Çalışma alanında dosya ismi araması yapar", "ARAÇLAR", this::handleSlashWorkspaceFind),
            new SlashCommand("/search", "/search <sorgu>", "Canlı DuckDuckGo web araması yapar", "ARAÇLAR", this::handleSlashWebSearch)
        );
        chatPane.registerSlashCommands(list);
    }

    private boolean handleSlashCommand(String rawInput) {
        if (rawInput == null || rawInput.isBlank()) {
            return false;
        }
        String trimmed = rawInput.trim();
        String[] parts = trimmed.split("\\s+", 2);
        String cmd = parts[0].toLowerCase();
        String args = parts.length > 1 ? parts[1].trim() : "";

        switch (cmd) {
            case "/help", "/yardim", "/?" -> {
                showHelpMessage();
                return true;
            }
            case "/new" -> {
                createNewConversation();
                return true;
            }
            case "/clear", "/temizle" -> {
                clearConversationMessages();
                return true;
            }
            case "/compress", "/compact", "/sikistir" -> {
                handleExecuteContextCompression();
                return true;
            }
            case "/brain", "/beyin" -> {
                handleSlashBrain(args);
                return true;
            }
            case "/model" -> {
                handleSlashModel(args);
                return true;
            }
            case "/probe", "/models" -> {
                handleProbeModelsAndHealth();
                return true;
            }
            case "/test", "/ping" -> {
                handleProbeModelsAndHealth();
                return true;
            }
            case "/persona", "/kisi" -> {
                handleSlashPersona(args);
                return true;
            }
            case "/reflect", "/yansit" -> {
                triggerReflectionNow();
                return true;
            }
            case "/council", "/konsey" -> {
                openCouncilRoom();
                return true;
            }
            case "/settings", "/ayarlar" -> {
                openSettingsDialog();
                return true;
            }
            case "/profiles", "/profiller", "/kasa" -> {
                openProfilesDialog();
                return true;
            }
            case "/attach", "/ekle" -> {
                handleChooseAttachmentDialog();
                return true;
            }
            case "/export-md" -> {
                exportConversationMarkdown();
                return true;
            }
            case "/export-json" -> {
                exportConversationJson();
                return true;
            }
            case "/export-aegis" -> {
                exportActivePersonaCapsule();
                return true;
            }
            case "/import-aegis" -> {
                importPersonaCapsule();
                return true;
            }
            case "/theme", "/tema" -> {
                handleSlashTheme(args);
                return true;
            }
            case "/stats", "/istatistik" -> {
                showStatsMessage();
                return true;
            }
            case "/memory", "/hafiza" -> {
                focusMemoryTab();
                return true;
            }
            case "/mcp" -> {
                showMcpStatusMessage();
                return true;
            }
            case "/skill", "/skills", "/beceri" -> {
                showSkillsMessage();
                return true;
            }
            case "/calc", "/hesapla" -> {
                handleSlashCalc(args);
                return true;
            }
            case "/sysinfo", "/sistem" -> {
                handleSlashSysInfo();
                return true;
            }
            case "/find", "/ara" -> {
                handleSlashWorkspaceFind(args);
                return true;
            }
            case "/search", "/web" -> {
                handleSlashWebSearch(args);
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    private void handleSlashCalc(String expr) {
        if (expr.isBlank()) {
            mainView.setConnectionStatus(false, false, "Kullanım: /calc <ifade> (örn: /calc 45345 * 9239)");
            return;
        }
        toolRegistry.getTool("calculator").ifPresent(tool -> {
            tool.execute(expr).thenAccept(res -> Platform.runLater(() -> {
                MessageViewModel vm = new MessageViewModel(
                    Role.ASSISTANT,
                    "### Hesaplama Sonucu\n" + res.output(),
                    "",
                    "Hesap Makinesi",
                    "Yerel Araç",
                    res.executionTimeMs(),
                    List.of()
                );
                chatPane.getMessageItems().add(vm);
                chatPane.scrollToBottom();
            }));
        });
    }

    private void handleSlashSysInfo() {
        toolRegistry.getTool("system_info").ifPresent(tool -> {
            tool.execute("").thenAccept(res -> Platform.runLater(() -> {
                MessageViewModel vm = new MessageViewModel(
                    Role.ASSISTANT,
                    "### Sistem Telemetrisi\n" + res.output(),
                    "",
                    "Sistem Monitörü",
                    "Yerel Araç",
                    res.executionTimeMs(),
                    List.of()
                );
                chatPane.getMessageItems().add(vm);
                chatPane.scrollToBottom();
            }));
        });
    }

    private void handleSlashWorkspaceFind(String query) {
        if (query.isBlank()) {
            mainView.setConnectionStatus(false, false, "Kullanım: /find <dosya_adı>");
            return;
        }
        toolRegistry.getTool("workspace_search").ifPresent(tool -> {
            tool.execute(query).thenAccept(res -> Platform.runLater(() -> {
                MessageViewModel vm = new MessageViewModel(
                    Role.ASSISTANT,
                    "### Çalışma Alanı Arama Sonuçları: `" + query + "`\n" + res.output(),
                    "",
                    "Dosya Gezgini",
                    "Yerel Araç",
                    res.executionTimeMs(),
                    List.of()
                );
                chatPane.getMessageItems().add(vm);
                chatPane.scrollToBottom();
            }));
        });
    }

    private void handleSlashWebSearch(String query) {
        if (query.isBlank()) {
            mainView.setConnectionStatus(false, false, "Kullanım: /search <arama_ifadesi>");
            return;
        }
        mainView.setConnectionStatus(true, false, "Web aranıyor: " + query + "...");
        toolRegistry.getTool("web_search").ifPresent(tool -> {
            tool.execute(query).thenAccept(res -> Platform.runLater(() -> {
                mainView.setConnectionStatus(true, false, "Arama tamamlandı · " + res.executionTimeMs() + " ms");
                MessageViewModel vm = new MessageViewModel(
                    Role.ASSISTANT,
                    "### Web Arama Sonuçları: `" + query + "`\n" + res.output(),
                    "",
                    "Web Arama",
                    "Yerel Araç",
                    res.executionTimeMs(),
                    List.of()
                );
                chatPane.getMessageItems().add(vm);
                chatPane.scrollToBottom();
            }));
        });
    }

    public void handleExecuteContextCompression() {
        if (activeConversation == null) {
            return;
        }
        mainView.setConnectionStatus(true, true, "Bağlam sıkıştırma (Context Compaction) çalışıyor...");
        LLMProvider provider = providerRegistry.getProvider(activeConversation.getActiveProfileId());
        compressionService.compressAsync(activeConversation, activeConversation.getPersonaId(), provider)
            .thenAccept(res -> Platform.runLater(() -> {
                selectConversation(activeConversation);
                if (res.success()) {
                    mainView.setConnectionStatus(
                        true,
                        false,
                        String.format("Bağlam Sıkıştırıldı: %d mesaj → %d mesaj (%%%s tasarruf, %d anı belleğe aktarıldı)",
                            res.messagesBefore(), res.messagesAfter(), res.savingsPercentage(), res.memoriesExtracted())
                    );
                    innerVoicePane.refreshTelemetry();
                    refreshActivePersonaInspector();
                } else {
                    mainView.setConnectionStatus(true, false, "Bağlam zaten kompakt durumda");
                }
            }));
    }

    private void clearConversationMessages() {
        if (activeConversation == null) {
            createNewConversation();
            return;
        }
        activeConversation.getMessages().clear();
        conversationRepository.save(activeConversation);
        chatPane.getMessageItems().clear();
        mainView.setConnectionStatus(true, false, "Sohbet mesajları temizlendi");
    }

    private void handleSlashBrain(String args) {
        if (args.isBlank()) {
            openProfilesDialog();
            return;
        }
        for (ProviderProfile prof : providerRegistry.getAllProfiles()) {
            if (prof.getId().equalsIgnoreCase(args) || prof.getDisplayName().toLowerCase().contains(args.toLowerCase())) {
                handleBrainChanged(prof);
                Set<String> readyProfileIds = new HashSet<>();
                List<ProviderProfile> sorted = getSortedProfilesWithReadyIds(readyProfileIds);
                mainView.populateBrainProfiles(sorted, prof.getId(), readyProfileIds);
                return;
            }
        }
        mainView.setConnectionStatus(false, false, "Beyin bulunamadı: " + args);
    }

    private void handleSlashModel(String args) {
        if (args.isBlank()) {
            handleProbeModelsAndHealth();
            return;
        }
        handleModelChanged(args);
        mainView.setConnectionStatus(true, false, "Model seçildi: " + args);
    }

    private void handleSlashPersona(String args) {
        if (args.isBlank()) {
            openPersonasDialog();
            return;
        }
        for (Persona p : personaRepository.findAll()) {
            if (p.getId().equalsIgnoreCase(args) || p.getName().toLowerCase().contains(args.toLowerCase())) {
                handlePersonaChanged(p);
                mainView.populatePersonas(personaRepository.findAll(), p.getId());
                return;
            }
        }
        mainView.setConnectionStatus(false, false, "Persona bulunamadı: " + args);
    }

    private void handleSlashTheme(String args) {
        for (ThemeManager.MaterialTheme t : ThemeManager.MaterialTheme.values()) {
            if (t.name().equalsIgnoreCase(args) || t.getDisplayName().toLowerCase().contains(args.toLowerCase())) {
                handleThemeChanged(t);
                mainView.setConnectionStatus(true, false, "Tema uygulandı: " + t.getDisplayName());
                return;
            }
        }
        mainView.setConnectionStatus(false, false, "Tema bulunamadı: " + args);
    }

    private void showHelpMessage() {
        MessageViewModel helpVm = new MessageViewModel(
            Role.ASSISTANT,
            "### aegisAI Studio — Kullanılabilir Slash Komutları\n\n" +
            "| Komut | Sözdizimi | Açıklama |\n" +
            "|---|---|---|\n" +
            "| `/help` | `/help` | Komut yardım listesini görüntüler |\n" +
            "| `/new` | `/new` | Yeni sohbet başlatır (Ctrl+N) |\n" +
            "| `/clear` | `/clear` | Mevcut sohbetin mesajlarını temizler |\n" +
            "| `/compress` | `/compress` | Bağlamı sıkıştırır ve anıları belleğe aktarır |\n" +
            "| `/brain` | `/brain [profil]` | Sağlayıcı beynini seçer veya kasa diyaloğunu açar |\n" +
            "| `/model` | `/model <model_id>` | Aktif dil modelini değiştirir |\n" +
            "| `/probe` | `/probe` | Sağlayıcı bağlantısını test eder ve canlı modelleri çeker |\n" +
            "| `/persona` | `/persona [ad]` | Aktif personayı değiştirir veya yöneticiyi açar |\n" +
            "| `/reflect` | `/reflect` | Persona içsel yansıma döngüsünü tetikler |\n" +
            "| `/council` | `/council` | Çoklu Persona Konsey Odasını açar |\n" +
            "| `/settings` | `/settings` | Ayarlar ve Sağlayıcı Merkezini açar (Ctrl+,) |\n" +
            "| `/attach` | `/attach` | Kaynak kod veya metin dosyası ekler |\n" +
            "| `/export-md` | `/export-md` | Sohbeti Markdown olarak dışa aktarır |\n" +
            "| `/export-json` | `/export-json` | Sohbeti JSON formatında dışa aktarır |\n" +
            "| `/export-aegis`| `/export-aegis` | Personayı .aegis kapsülü olarak dışa aktarır |\n" +
            "| `/import-aegis`| `/import-aegis` | .aegis kapsülünü içe aktarır |\n" +
            "| `/theme` | `/theme [tema]` | Arayüz temasını değiştirir |\n" +
            "| `/stats` | `/stats` | Oturum ve token istatistiklerini görüntüler |\n" +
            "| `/memory` | `/memory` | Hafıza ve iç ses panelini gösterir |\n" +
            "| `/mcp` | `/mcp` | Model Context Protocol durumunu gösterir |\n" +
            "| `/skill` | `/skill` | Yüklü becerileri listeler |\n",
            "",
            "aegisAI Sistemi",
            "Yardım Kılavuzu",
            0L,
            List.of()
        );
        chatPane.getMessageItems().add(helpVm);
        chatPane.scrollToBottom();
    }

    private void showStatsMessage() {
        StatsService.GlobalStats stats = statsService.computeStats();
        Persona p = getActivePersona();
        int msgCount = activeConversation != null ? activeConversation.getMessages().size() : 0;
        int estTokens = activeConversation != null ? ContextCompressionService.estimateConversationTokens(activeConversation.getMessages()) : 0;

        MessageViewModel statsVm = new MessageViewModel(
            Role.ASSISTANT,
            "### aegisAI Studio — İstatistikler ve Telemetri\n\n" +
            "- **Aktif Sohbet Mesaj Sayısı:** " + msgCount + "\n" +
            "- **Tahmini Aktif Bağlam:** ~" + estTokens + " token\n" +
            "- **Toplam Kayıtlı Sohbet:** " + stats.totalConversations() + "\n" +
            "- **Toplam Mesaj Adedi:** " + stats.totalMessages() + "\n" +
            "- **Toplam Oturum Token Hacmi:** " + stats.totalEstimatedTokens() + " token\n" +
            "- **Aktif Persona Evrim Nesli:** #" + p.getEvolutionGeneration() + "\n" +
            "- **Persona Görüş Sayısı:** " + p.getOpinions().size() + "\n" +
            "- **Persona Kalıcı Hafıza Kayıtları:** " + memoryStore.all(p.getId()).size() + " adet\n",
            "",
            "aegisAI Telemetri",
            "Sistem Özeti",
            0L,
            List.of()
        );
        chatPane.getMessageItems().add(statsVm);
        chatPane.scrollToBottom();
    }

    private void showMcpStatusMessage() {
        StringBuilder sb = new StringBuilder();
        sb.append("### Model Context Protocol (MCP) & Entegrasyon Matrisi\n\n");
        sb.append("aegisAI Studio, dinamik MCP (Model Context Protocol) JSON-RPC 2.0 ve yerel araç ekosistemiyle tam uyumludur.\n\n");
        sb.append("| Sunucu / Katman | Taşıyıcı | Yetki Alanı | Durum |\n");
        sb.append("|---|---|---|---|\n");
        sb.append("| **Filesystem Bridge** | Yerel I/O | Güvenli Çalışma Alanı Okuma & Arama | [Hazır] Aktif |\n");
        sb.append("| **Memory Vault** | JSON / AES-256 | Kalıcı Persona Epizodik Hafıza & Bellek Denetimi | [Hazır] Aktif |\n");
        sb.append("| **Web Live Bridge** | HTTP / DDG | Canlı Web Arama & Bağlamsal Doğrulama | [Hazır] Aktif |\n");
        sb.append("| **Shell Sandboxed** | Process Exec | Terminal & Komut Yürütme Motoru | [Koşullu] İzne Bağlı |\n");
        sb.append("| **Subagent Mesh** | Sanal İş Parçacığı | Çoklu Ajan ve Takım Delegasyon Protokolü | [Hazır] Aktif |\n");
        sb.append("| **Harici MCP SSE/STDIO** | JSON-RPC 2.0 | `~/.aegisai/mcp-servers.json` Entegrasyonu | [Opsiyonel] Yapılandırılabilir |\n\n");
        sb.append("> [!TIP]\n");
        sb.append("> Harici MCP araç sunucuları eklemek için `~/.aegisai/mcp-servers.json` dosyasını yapılandırabilir veya Ayarlar menüsünden eklenti tercihlerini yönetebilirsiniz.\n");

        MessageViewModel mcpVm = new MessageViewModel(
            Role.ASSISTANT,
            sb.toString(),
            "",
            "aegisAI MCP",
            "Protokol Durumu",
            0L,
            List.of()
        );
        chatPane.getMessageItems().add(mcpVm);
        chatPane.scrollToBottom();
    }

    private void showSkillsMessage() {
        StringBuilder sb = new StringBuilder();
        sb.append("### aegisAI Studio — Aktif Beceriler & Sistem Araçları\n\n");
        sb.append("Aşağıdaki araç ve beceriler hem LLM otonom araç çağrıları (Tool Call) hem de doğrudan komut kullanımı için devrededir:\n\n");
        sb.append("| Araç / Beceri Adı | Kategori | Örnek Kullanım | Açıklama |\n");
        sb.append("|---|---|---|---|\n");
        for (com.aegissoft.aegisai.tool.ToolDefinition def : toolRegistry.getAllDefinitions()) {
            sb.append("| `").append(def.getName()).append("` | ")
              .append(def.getCategory()).append(" | `")
              .append(def.getUsageExample().replace("|", "\\|")).append("` | ")
              .append(def.getDescription().replace("|", "\\|")).append(" |\n");
        }
        sb.append("\n> [!NOTE]\n");
        sb.append("> Personanız bu araçları yanıt üretimi esnasında `[TOOL_CALL: arac_adi | parametre]` sözdizimi ile otonom olarak tetikleyebilir.\n");

        MessageViewModel skillVm = new MessageViewModel(
            Role.ASSISTANT,
            sb.toString(),
            "",
            "aegisAI Beceriler",
            "Yetenek Matrisi",
            0L,
            List.of()
        );
        chatPane.getMessageItems().add(skillVm);
        chatPane.scrollToBottom();
    }

    private void focusMemoryTab() {
        mainView.setInnerVoiceVisible(true);
        appSettings.setShowInnerVoicePanel(true);
        settingsRepository.save(appSettings);
        innerVoicePane.refreshPersona(getActivePersona());
        innerVoicePane.refreshTelemetry();
        mainView.setConnectionStatus(true, false, "Kalıcı Hafıza & İç Ses Paneli aktifleştirildi");
    }

    private void handleStopStreaming() {
        if (activeStreamSession != null) {
            activeStreamSession.cancel();
            chatPane.setStreamingState(false);
            mainView.setConnectionStatus(true, false, "Akış kullanıcı tarafından durduruldu");
        }
    }

    private void handleRegenerateLastResponse() {
        if (activeConversation == null || activeConversation.getMessages().isEmpty()) {
            return;
        }
        List<ChatMessage> msgs = activeConversation.getMessages();
        String lastUserPrompt = null;
        List<String> lastAttachments = List.of();
        for (int i = msgs.size() - 1; i >= 0; i--) {
            if (msgs.get(i).getRole() == Role.USER) {
                lastUserPrompt = msgs.get(i).getContent();
                lastAttachments = new ArrayList<>(msgs.get(i).getAttachedFileNames());
                break;
            }
        }
        if (lastUserPrompt == null) {
            return;
        }
        activeConversation.removeLastAssistantMessage();
        conversationRepository.save(activeConversation);
        selectConversation(activeConversation);

        List<ChatMessage> updated = new ArrayList<>(activeConversation.getMessages());
        if (!updated.isEmpty() && updated.get(updated.size() - 1).getRole() == Role.USER) {
            updated.remove(updated.size() - 1);
            activeConversation.setMessages(updated);
            chatPane.getMessageItems().remove(chatPane.getMessageItems().size() - 1);
        }
        dispatchUserTurn(lastUserPrompt, lastAttachments);
    }

    private void handleBrainChanged(ProviderProfile newBrainProfile) {
        if (activeConversation == null || newBrainProfile == null) {
            return;
        }
        activeConversation.setActiveProfileId(newBrainProfile.getId());
        activeConversation.setActiveModel(newBrainProfile.getDefaultModel());
        conversationRepository.save(activeConversation);

        Set<String> models = new LinkedHashSet<>();
        if (newBrainProfile.getDefaultModel() != null && !newBrainProfile.getDefaultModel().isBlank()) {
            models.add(newBrainProfile.getDefaultModel());
        }
        models.addAll(newBrainProfile.getCachedModels());
        mainView.populateModels(new ArrayList<>(models), newBrainProfile.getDefaultModel());
        updateBanner();
        if (appSettings.isShowBrainTransplantNotification()) {
            mainView.setConnectionStatus(true, false, "Beyin Nakli: " + newBrainProfile.getDisplayName());
        }
        if (appSettings.isAutoDiscoverModelsOnSelect() && (newBrainProfile.getCachedModels().isEmpty() || newBrainProfile.isLocalEndpoint())) {
            handleProbeModelsAndHealthSilently();
        }
    }

    private void handleModelChanged(String newModel) {
        if (activeConversation == null || newModel == null || newModel.isBlank()) {
            return;
        }
        activeConversation.setActiveModel(newModel.trim());
        conversationRepository.save(activeConversation);
        updateBanner();
    }

    private void handlePersonaChanged(Persona newPersona) {
        if (activeConversation == null || newPersona == null) {
            return;
        }
        activeConversation.setPersonaId(newPersona.getId());
        conversationRepository.save(activeConversation);
        refreshActivePersonaInspector();
        updateBanner();
    }

    public void handleProbeModelsAndHealth() {
        if (activeConversation == null) {
            return;
        }
        LLMProvider provider = providerRegistry.getProvider(activeConversation.getActiveProfileId());
        ProviderProfile prof = provider.getProfile();
        mainView.setConnectionStatus(true, true, "Sunucu ve aktif modeller sorgulanıyor (" + prof.getDisplayName() + ")...");
        CompletableFuture.supplyAsync(provider::probeModelsAndHealth)
            .thenAccept(result -> Platform.runLater(() -> {
                if (result.reachable()) {
                    prof.setLastLatencyMs(result.latencyMs());
                    if (!result.models().isEmpty()) {
                        prof.setCachedModels(result.models());
                        String selectedModel = result.models().contains(activeConversation.getActiveModel())
                            ? activeConversation.getActiveModel()
                            : result.models().get(0);
                        activeConversation.setActiveModel(selectedModel);
                        conversationRepository.save(activeConversation);
                        mainView.populateModels(result.models(), selectedModel);
                    }
                    providerRegistry.saveProfile(prof);
                    mainView.setConnectionStatus(true, false, result.statusSummary());
                    updateBanner();
                } else {
                    mainView.setConnectionStatus(false, false, "Bağlantı Hatası (" + result.latencyMs() + " ms)");
                    MaterialDialog.showWarning(
                        primaryStage,
                        "Sağlayıcı Bağlantı & Model Sorgulama Uyarısı",
                        prof.getDisplayName() + " sunucusundan aktif modeller çekilemedi",
                        result.statusSummary()
                        + "\n\n• API anahtarınızı veya yerel sunucu adresinizi (Base URL) yapılandırmak için üst çubuktan 'Ayarlar' ekranını açabilirsiniz."
                    );
                }
            }));
    }

    private void handleProbeModelsAndHealthSilently() {
        if (activeConversation == null) {
            return;
        }
        LLMProvider provider = providerRegistry.getProvider(activeConversation.getActiveProfileId());
        ProviderProfile prof = provider.getProfile();
        CompletableFuture.supplyAsync(provider::probeModelsAndHealth)
            .thenAccept(result -> Platform.runLater(() -> {
                if (result.reachable() && !result.models().isEmpty()) {
                    prof.setLastLatencyMs(result.latencyMs());
                    prof.setCachedModels(result.models());
                    providerRegistry.saveProfile(prof);
                    mainView.populateModels(result.models(), activeConversation.getActiveModel());
                    mainView.setConnectionStatus(true, false, result.statusSummary());
                }
            }));
    }

    private void triggerReflectionNow() {
        if (activeConversation == null) {
            return;
        }
        mainView.setConnectionStatus(true, true, "İçsel yansıma (Reflection) çalışıyor...");
        chatService.triggerReflection(activeConversation)
            .thenAccept(recordOpt -> Platform.runLater(() -> {
                refreshActivePersonaInspector();
                updateBanner();
                if (recordOpt.isPresent()) {
                    mainView.setConnectionStatus(true, false, "Yansıma tamamlandı · Hafıza & Görüşler evrildi");
                } else {
                    mainView.setConnectionStatus(true, false, "Yansıma tamamlandı");
                }
            }));
    }

    private void handleChooseAttachmentDialog() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("İncelenecek Kaynak Kod veya Metin Dosyasını Seçin");
        chooser.getExtensionFilters().addAll(
            new FileChooser.ExtensionFilter("Tüm Dosyalar (*.*)", "*.*"),
            new FileChooser.ExtensionFilter("Kaynak Kod Dosyaları (*.java, *.py, *.ts, *.js, *.rs, *.go, *.cpp, *.c, *.cs, *.kt, *.swift, *.dart, *.zig, *.rb, *.php)", "*.java", "*.py", "*.pyw", "*.pyx", "*.ipynb", "*.ts", "*.tsx", "*.js", "*.jsx", "*.rs", "*.go", "*.cpp", "*.c", "*.h", "*.hpp", "*.cs", "*.kt", "*.kts", "*.swift", "*.dart", "*.zig", "*.rb", "*.php", "*.scala", "*.lua", "*.r", "*.jl", "*.hs", "*.ex", "*.erl", "*.clj", "*.m", "*.asm", "*.s", "*.sol"),
            new FileChooser.ExtensionFilter("Web & Stil Dosyaları (*.html, *.css, *.scss, *.vue, *.svelte, *.astro)", "*.html", "*.htm", "*.css", "*.scss", "*.sass", "*.less", "*.vue", "*.svelte", "*.astro"),
            new FileChooser.ExtensionFilter("Yapılandırma & Veri (*.json, *.yaml, *.xml, *.toml, *.sql, *.graphql, *.ini, *.proto)", "*.json", "*.json5", "*.jsonc", "*.yaml", "*.yml", "*.xml", "*.toml", "*.sql", "*.graphql", "*.gql", "*.properties", "*.ini", "*.conf", "*.proto", "*.gradle", "*.cmake"),
            new FileChooser.ExtensionFilter("Kabuk & Sistem Betikleri (*.sh, *.bash, *.zsh, *.ps1, *.bat, *.cmd)", "*.sh", "*.bash", "*.zsh", "*.fish", "*.ps1", "*.psm1", "*.bat", "*.cmd"),
            new FileChooser.ExtensionFilter("Dokümantasyon & Metin (*.md, *.txt, *.rst, *.adoc, *.tex, *.csv, *.log)", "*.md", "*.markdown", "*.mdx", "*.txt", "*.rst", "*.adoc", "*.tex", "*.csv", "*.tsv", "*.log")
        );
        List<File> files = chooser.showOpenMultipleDialog(primaryStage);
        if (files != null && !files.isEmpty()) {
            handleDroppedFiles(files.stream().map(File::toPath).toList());
        }
    }

    private void handleDroppedFiles(List<Path> paths) {
        for (Path p : paths) {
            try {
                ExportService.CodeAttachment att = exportService.readCodeFileSafely(p);
                pendingAttachments.add(att);
            } catch (StorageException ex) {
                MaterialDialog.showWarning(primaryStage, "Dosya Okuma Uyarısı", "Dosya içeriği aktarılamadı", ex.getMessage());
            }
        }
        chatPane.updateAttachmentChips(
            pendingAttachments.stream()
                .map(a -> a.fileName() + " (" + a.lineCount() + " satır)")
                .toList()
        );
    }

    private void clearPendingAttachments() {
        pendingAttachments.clear();
        chatPane.updateAttachmentChips(List.of());
    }

    private void renameSelectedConversation() {
        Conversation sel = sidebarPane.getSelectedConversation();
        if (sel == null) {
            return;
        }
        MaterialDialog.showTextInput(
            primaryStage,
            "Sohbeti Yeniden Adlandır",
            "Yeni sohbet başlığını belirleyin:",
            "Sohbet başlığı...",
            sel.getTitle()
        ).ifPresent(newTitle -> {
            if (!newTitle.isBlank()) {
                sel.setTitle(newTitle.trim());
                conversationRepository.save(sel);
                sidebarPane.setConversations(conversationRepository.findAll(), sel);
            }
        });
    }

    private void deleteSelectedConversation() {
        Conversation sel = sidebarPane.getSelectedConversation();
        if (sel == null) {
            return;
        }
        conversationRepository.deleteById(sel.getId());
        List<Conversation> remaining = conversationRepository.findAll();
        if (remaining.isEmpty()) {
            createNewConversation();
        } else {
            sidebarPane.setConversations(remaining, remaining.get(0));
            selectConversation(remaining.get(0));
        }
    }

    public void openSettingsDialog() {
        openSettingsDialogWithCategory(0);
    }

    public void openSettingsDialogWithCategory(int categoryIndex) {
        new SettingsDialog(
            primaryStage,
            appSettings,
            providerRegistry,
            keyVaultService,
            appPaths,
            workspaceIdentityService,
            personaRepository,
            personaRepository.findAll(),
            () -> {
                settingsRepository.save(appSettings);
                providerRegistry.reloadProviders();
                applyAppSettings();
                if (activeConversation != null) {
                    Set<String> readyProfileIds = new HashSet<>();
                    List<ProviderProfile> sorted = getSortedProfilesWithReadyIds(readyProfileIds);
                    mainView.populateBrainProfiles(sorted, activeConversation.getActiveProfileId(), readyProfileIds);
                    ProviderProfile activeProf = providerRegistry.getProvider(activeConversation.getActiveProfileId()).getProfile();
                    Set<String> models = new LinkedHashSet<>();
                    if (activeConversation.getActiveModel() != null && !activeConversation.getActiveModel().isBlank()) {
                        models.add(activeConversation.getActiveModel());
                    }
                    models.addAll(activeProf.getCachedModels());
                    mainView.populateModels(new ArrayList<>(models), activeConversation.getActiveModel());
                    mainView.populatePersonas(personaRepository.findAll(), activeConversation.getPersonaId());
                    refreshActivePersonaInspector();
                    updateBanner();
                }
            },
            (selectedProfile, selectedModel) -> {
                if (selectedProfile != null) {
                    handleBrainChanged(selectedProfile);
                    if (selectedModel != null && !selectedModel.isBlank()) {
                        handleModelChanged(selectedModel);
                    }
                    Set<String> readyProfileIds = new HashSet<>();
                    List<ProviderProfile> sorted = getSortedProfilesWithReadyIds(readyProfileIds);
                    mainView.populateBrainProfiles(sorted, selectedProfile.getId(), readyProfileIds);
                }
            }
        ).showAndWait(categoryIndex);
    }

    private void openProfilesDialog() {
        openSettingsDialogWithCategory(0);
    }

    private void openPersonasDialog() {
        openSettingsDialogWithCategory(2);
    }

    private void openCouncilRoom() {
        PersonaRoomPane roomPane = new PersonaRoomPane(personaRoomService, personaRepository, providerRegistry, keyVaultService);
        roomPane.setOnImportTranscriptToChat((topic, transcript) -> {
            String title = (topic != null && !topic.isBlank())
                ? "Konsey: " + deriveConversationTitle(topic)
                : "Konsey Tartışması";
            String personaId = activeConversation != null ? activeConversation.getPersonaId() : appSettings.getDefaultPersonaId();
            String profileId = activeConversation != null ? activeConversation.getActiveProfileId() : appSettings.getDefaultProfileId();
            ProviderProfile prof = providerRegistry.getProvider(profileId).getProfile();
            Conversation imported = new Conversation(title, personaId, prof.getId(), prof.getDefaultModel());
            for (ChatMessage m : transcript) {
                imported.addMessage(m);
            }
            conversationRepository.save(imported);
            sidebarPane.setConversations(conversationRepository.findAll(), imported);
            selectConversation(imported);
        });
        roomPane.show(primaryStage, activeTheme);
    }

    public void openCommandPalette() {
        int presetCount = ProviderPreset.values().length;
        List<CommandPaletteDialog.CommandEntry> commands = List.of(
            new CommandPaletteDialog.CommandEntry("/settings", "Kategorili Ayarlar & " + presetCount + " Sağlayıcı Merkezini aç (Ctrl+,)", this::openSettingsDialog),
            new CommandPaletteDialog.CommandEntry("/probe", "Aktif sağlayıcı bağlantısını test et ve gerçek modelleri sorgula", this::handleProbeModelsAndHealth),
            new CommandPaletteDialog.CommandEntry("/reflect", "Aktif oturum için Persona Yansıma Döngüsünü başlat", this::triggerReflectionNow),
            new CommandPaletteDialog.CommandEntry("/council", "Çoklu Persona Konsey Odasını (Tartışma Arenası) aç", this::openCouncilRoom),
            new CommandPaletteDialog.CommandEntry("/brain", "Beyin (Sağlayıcı) Profilleri ve AES-256-GCM Anahtar Kasasını yönet", this::openProfilesDialog),
            new CommandPaletteDialog.CommandEntry("/persona", "Persona profillerini oluştur veya düzenle", this::openPersonasDialog),
            new CommandPaletteDialog.CommandEntry("/new", "Yeni sohbet oturumu başlat (Ctrl+N)", this::createNewConversation),
            new CommandPaletteDialog.CommandEntry("/clear", "Mevcut sohbet mesajlarını temizle", this::clearConversationMessages),
            new CommandPaletteDialog.CommandEntry("/compress", "Sohbet bağlamını sıkıştır ve anıları kalıcı belleğe aktar", this::handleExecuteContextCompression),
            new CommandPaletteDialog.CommandEntry("/attach", "Mesaja kaynak kod dosyası (.java, .py, .ts vb.) ekle", this::handleChooseAttachmentDialog),
            new CommandPaletteDialog.CommandEntry("/stats", "Token kullanımı, hafıza sayısı ve oturum istatistiklerini göster", this::showStatsMessage),
            new CommandPaletteDialog.CommandEntry("/memory", "Hafıza & İç Ses panelini aç veya öne getir", this::focusMemoryTab),
            new CommandPaletteDialog.CommandEntry("/mcp", "Model Context Protocol (MCP) entegrasyon matrisini göster", this::showMcpStatusMessage),
            new CommandPaletteDialog.CommandEntry("/skill", "Yüklü beceri ve sistem araçlarını listele", this::showSkillsMessage),
            new CommandPaletteDialog.CommandEntry("/sysinfo", "Yerel CPU, RAM ve işletim sistemi telemetrisini raporla", this::handleSlashSysInfo),
            new CommandPaletteDialog.CommandEntry("/export-md", "Aktif sohbeti Markdown (.md) olarak dışa aktar", this::exportConversationMarkdown),
            new CommandPaletteDialog.CommandEntry("/export-aegis", "Aktif Personayı taşınabilir .aegis kapsülü olarak dışa aktar", this::exportActivePersonaCapsule),
            new CommandPaletteDialog.CommandEntry("/sidebar", "Sol kenar çubuğunu aç/kapat (Ctrl+B)", mainView::toggleSidebar),
            new CommandPaletteDialog.CommandEntry("/inspector", "Sağ hafıza & iç ses panelini aç/kapat (F9)", mainView::toggleInnerVoice)
        );
        CommandPaletteDialog.show(primaryStage, activeTheme, commands);
    }

    private void exportConversationMarkdown() {
        if (activeConversation == null) {
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Sohbeti Markdown (.md) Olarak Kaydet");
        chooser.setInitialFileName(activeConversation.getTitle().replaceAll("[^a-zA-Z0-9_-]", "_") + ".md");
        File file = chooser.showSaveDialog(primaryStage);
        if (file != null) {
            try {
                exportService.exportToMarkdownFile(activeConversation, file.toPath());
                mainView.setConnectionStatus(true, false, "Markdown dışa aktarıldı");
            } catch (StorageException e) {
                MaterialDialog.showError(primaryStage, "Markdown Dışa Aktarma Hatası", "Dışa aktarma işlemi başarısız oldu", e.getMessage());
            }
        }
    }

    private void exportConversationJson() {
        if (activeConversation == null) {
            return;
        }
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Sohbeti JSON (.json) Olarak Kaydet");
        chooser.setInitialFileName(activeConversation.getTitle().replaceAll("[^a-zA-Z0-9_-]", "_") + ".json");
        File file = chooser.showSaveDialog(primaryStage);
        if (file != null) {
            try {
                exportService.exportToJsonFile(activeConversation, file.toPath());
                mainView.setConnectionStatus(true, false, "JSON dışa aktarıldı");
            } catch (StorageException e) {
                MaterialDialog.showError(primaryStage, "JSON Dışa Aktarma Hatası", "Dışa aktarma işlemi başarısız oldu", e.getMessage());
            }
        }
    }

    private void exportActivePersonaCapsule() {
        Persona persona = getActivePersona();
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Personayı Taşınabilir .aegis Kapsülü Olarak Dışa Aktar");
        chooser.setInitialFileName(persona.getId() + ".aegis");
        File file = chooser.showSaveDialog(primaryStage);
        if (file != null) {
            try {
                personaPackService.exportPersonaPack(persona, file.toPath());
                mainView.setConnectionStatus(true, false, ".aegis kapsülü dışa aktarıldı (Anahtarsız & SHA-256 doğrulamalı)");
            } catch (StorageException e) {
                MaterialDialog.showError(primaryStage, "Persona Kapsülü Hatası", "Kapsül dışa aktarılamadı", e.getMessage());
            }
        }
    }

    private void importPersonaCapsule() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Taşınabilir .aegis Persona Kapsülü İçe Al");
        File file = chooser.showOpenDialog(primaryStage);
        if (file != null) {
            try {
                Persona imported = personaPackService.importPersonaPack(file.toPath());
                mainView.populatePersonas(personaRepository.findAll(), imported.getId());
                handlePersonaChanged(imported);
                mainView.setConnectionStatus(true, false, "Persona içe aktarıldı: " + imported.getName());
            } catch (StorageException e) {
                MaterialDialog.showError(primaryStage, "Persona Kapsülü Hatası", "Kapsül içe alınamadı", e.getMessage());
            }
        }
    }

    private void handleThemeChanged(ThemeManager.MaterialTheme newTheme) {
        this.activeTheme = newTheme;
        appSettings.setThemeName(newTheme.name());
        settingsRepository.save(appSettings);
        ThemeManager.applyTheme(mainView, newTheme);
    }

    private Persona getActivePersona() {
        if (activeConversation != null) {
            Optional<Persona> found = personaRepository.findById(activeConversation.getPersonaId());
            if (found.isPresent()) {
                return found.get();
            }
        }
        List<Persona> all = personaRepository.findAll();
        if (!all.isEmpty()) {
            return all.get(0);
        }
        Persona fallback = new Persona();
        personaRepository.save(fallback);
        return fallback;
    }

    private void refreshActivePersonaInspector() {
        innerVoicePane.refreshPersona(getActivePersona());
    }

    private void updateBanner() {
        if (activeConversation == null) {
            return;
        }
        Persona p = getActivePersona();
        ProviderProfile brain = providerRegistry.getProvider(activeConversation.getActiveProfileId()).getProfile();
        String model = activeConversation.getActiveModel().isBlank() ? brain.getDefaultModel() : activeConversation.getActiveModel();
        chatPane.updateBrainTransplantBanner(p.getName(), p.getEvolutionGeneration(), brain.getDisplayName(), model, brain.isLocalEndpoint());
    }

    private void showProviderErrorAlert(ProviderException ex) {
        MaterialDialog.showError(
            primaryStage,
            "Sağlayıcı (Beyin) İletişim Uyarısı",
            ex.getMessage(),
            ex.getUserHint()
        );
    }
}
