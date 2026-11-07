package com.aegissoft.aegisai.ui;

import com.aegissoft.aegisai.exception.ProviderException;
import com.aegissoft.aegisai.exception.StorageException;
import com.aegissoft.aegisai.memory.HybridMemoryRetriever;
import com.aegissoft.aegisai.memory.JsonMemoryStore;
import com.aegissoft.aegisai.memory.MemoryRetriever;
import com.aegissoft.aegisai.memory.MemoryStore;
import com.aegissoft.aegisai.model.ChatMessage;
import com.aegissoft.aegisai.model.Conversation;
import com.aegissoft.aegisai.model.Persona;
import com.aegissoft.aegisai.model.ProviderProfile;
import com.aegissoft.aegisai.model.Role;
import com.aegissoft.aegisai.persona.PersonaPackService;
import com.aegissoft.aegisai.persona.PersonaPromptBuilder;
import com.aegissoft.aegisai.persona.PersonaRoomService;
import com.aegissoft.aegisai.persona.ReflectionService;
import com.aegissoft.aegisai.provider.LLMProvider;
import com.aegissoft.aegisai.provider.StreamListener;
import com.aegissoft.aegisai.provider.StreamSession;
import com.aegissoft.aegisai.service.ChatService;
import com.aegissoft.aegisai.service.ExportService;
import com.aegissoft.aegisai.service.KeyVaultService;
import com.aegissoft.aegisai.service.ProviderRegistry;
import com.aegissoft.aegisai.service.StatsService;
import com.aegissoft.aegisai.storage.AppPaths;
import com.aegissoft.aegisai.storage.JsonConversationRepository;
import com.aegissoft.aegisai.storage.JsonPersonaRepository;
import com.aegissoft.aegisai.storage.JsonProfileRepository;
import javafx.application.Platform;
import javafx.scene.control.Alert;
import javafx.scene.control.TextInputDialog;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Primary UI Controller bridging the JavaFX Material You views with the domain services.
 * Ensures all asynchronous streaming callbacks update the UI exclusively via Platform.runLater().
 */
public class ChatController {
    private final Stage primaryStage;
    private final AppPaths appPaths;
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
        this.keyVaultService = new KeyVaultService(appPaths);
        this.conversationRepository = new JsonConversationRepository(appPaths);
        this.profileRepository = new JsonProfileRepository(appPaths);
        this.personaRepository = new JsonPersonaRepository(appPaths);
        this.memoryStore = new JsonMemoryStore(appPaths);
        this.memoryRetriever = new HybridMemoryRetriever(memoryStore);
        this.promptBuilder = new PersonaPromptBuilder();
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
        this.exportService = new ExportService();
        this.statsService = new StatsService(conversationRepository);

        this.sidebarPane = new SidebarPane(
            this::createNewConversation,
            this::selectConversation,
            this::renameSelectedConversation,
            this::deleteSelectedConversation,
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

        this.innerVoicePane = new InnerVoicePane(
            personaRepository,
            memoryStore,
            promptBuilder,
            statsService,
            this::triggerReflectionNow
        );

        this.mainView = new MainView(
            sidebarPane,
            chatPane,
            innerVoicePane,
            this::handleBrainChanged,
            this::handleModelChanged,
            this::handlePersonaChanged,
            this::handleRefreshModelsFromServer,
            this::handleTestConnection,
            this::openCouncilRoom,
            this::handleThemeChanged
        );

        initializeInitialState();
    }

    public MainView getMainView() {
        return mainView;
    }

    public void onApplicationStopping() {
        if (activeStreamSession != null) {
            activeStreamSession.cancel();
        }
    }

    private void initializeInitialState() {
        List<Conversation> existing = conversationRepository.findAll();
        if (existing.isEmpty()) {
            Conversation seedConv = new Conversation(
                "Mimari & Beyin Nakli Gösterimi",
                "persona-aegis-prime",
                "profile-mock",
                "aegis-neural-sim-v1"
            );
            ChatMessage welcome = ChatMessage.assistantMessage(
                "**Aegis Prime** *(Principal Systems & Security Architect)* olarak aktifim.\n\n"
                + "Bu çalışma istasyonunda **Kişi Kalır, Model Değişir** mimarisi çalışmaktadır:\n"
                + "- Üst çubuktan **Beyin (Sağlayıcı)** seçimini `Offline Mock`, `LM Studio`, `Ollama`, `DeepSeek`, `Anthropic Claude` veya `OpenRouter` arasında değiştirdiğinde kimliğim, değerlerim ve sağdaki **İç Ses** panelinde gördüğün anılarım sıfırlanmaz.\n"
                + "- Hemen bir mesaj gönderebilir, `.java` / `.py` kod dosyası ekleyebilir veya **Konsey Odası**'nda iki farklı personayı farklı beyinlerle tartıştırabilirsin.",
                "persona-aegis-prime",
                "Aegis Prime",
                "profile-mock",
                "aegis-neural-sim-v1",
                12L
            );
            seedConv.addMessage(welcome);
            conversationRepository.save(seedConv);
            existing = List.of(seedConv);
        }

        selectConversation(existing.get(0));
        sidebarPane.setConversations(existing, activeConversation);
    }

    private void createNewConversation() {
        if (activeConversation != null && activeConversation.getMessages().size() >= 2) {
            chatService.triggerReflection(activeConversation)
                .thenAccept(rec -> Platform.runLater(this::refreshActivePersonaInspector));
        }

        String personaId = activeConversation != null ? activeConversation.getPersonaId() : "persona-aegis-prime";
        String profileId = activeConversation != null ? activeConversation.getActiveProfileId() : "profile-mock";
        ProviderProfile prof = providerRegistry.getProvider(profileId).getProfile();

        Conversation created = new Conversation("Yeni Sohbet", personaId, profileId, prof.getDefaultModel());
        conversationRepository.save(created);
        sidebarPane.setConversations(conversationRepository.findAll(), created);
        selectConversation(created);
    }

    private void selectConversation(Conversation conversation) {
        if (conversation == null) {
            return;
        }
        this.activeConversation = conversation;

        List<ProviderProfile> profiles = providerRegistry.getAllProfiles();
        mainView.populateBrainProfiles(profiles, conversation.getActiveProfileId());

        ProviderProfile activeProf = providerRegistry.getProvider(conversation.getActiveProfileId()).getProfile();
        String model = conversation.getActiveModel().isBlank() ? activeProf.getDefaultModel() : conversation.getActiveModel();
        mainView.populateModels(List.of(model, activeProf.getDefaultModel()), model);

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

    private void handleSendUserMessage(String rawText) {
        if (rawText.startsWith("/")) {
            if (handleSlashCommand(rawText)) {
                return;
            }
        }

        if (activeConversation == null) {
            createNewConversation();
        }

        StringBuilder fullPrompt = new StringBuilder(rawText);
        List<String> attachmentNames = new ArrayList<>();
        for (ExportService.CodeAttachment att : pendingAttachments) {
            attachmentNames.add(att.fileName());
            fullPrompt.append(att.formattedBlock());
        }
        clearPendingAttachments();

        MessageViewModel userVm = new MessageViewModel(
            Role.USER,
            rawText,
            "",
            "Sen",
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

        activeStreamSession = chatService.sendMessage(
            activeConversation,
            rawText,
            fullPrompt.toString(),
            attachmentNames,
            new StreamListener() {
                @Override
                public void onToken(String token) {
                    Platform.runLater(() -> {
                        assistantVm.appendToken(token);
                        chatPane.scrollToBottom();
                    });
                }

                @Override
                public void onReasoningToken(String thinkingToken) {
                    Platform.runLater(() -> assistantVm.appendReasoningToken(thinkingToken));
                }

                @Override
                public void onComplete(String fullText, long elapsedMs) {
                    Platform.runLater(() -> {
                        assistantVm.streamingProperty().set(false);
                        assistantVm.elapsedMsProperty().set(elapsedMs);
                        chatPane.setStreamingState(false);
                        mainView.setConnectionStatus(true, false, "Tamamlandı · " + elapsedMs + " ms");
                        sidebarPane.setConversations(conversationRepository.findAll(), activeConversation);
                        innerVoicePane.refreshTelemetry();
                    });
                }

                @Override
                public void onError(ProviderException exception) {
                    Platform.runLater(() -> {
                        assistantVm.streamingProperty().set(false);
                        chatPane.setStreamingState(false);
                        mainView.setConnectionStatus(false, false, "Hata: " + exception.getErrorCode());
                        showProviderErrorAlert(exception);
                    });
                }
            }
        );
    }

    private boolean handleSlashCommand(String cmd) {
        String normalized = cmd.trim().toLowerCase();
        if (normalized.equals("/reflect") || normalized.equals("/yansit")) {
            triggerReflectionNow();
            return true;
        }
        if (normalized.equals("/council") || normalized.equals("/konsey")) {
            openCouncilRoom();
            return true;
        }
        if (normalized.equals("/clear") || normalized.equals("/yeni")) {
            createNewConversation();
            return true;
        }
        if (normalized.equals("/profiles") || normalized.equals("/brain")) {
            openProfilesDialog();
            return true;
        }
        if (normalized.equals("/persona")) {
            openPersonasDialog();
            return true;
        }
        return false;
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
        for (int i = msgs.size() - 1; i >= 0; i--) {
            if (msgs.get(i).getRole() == Role.USER) {
                lastUserPrompt = msgs.get(i).getContent();
                break;
            }
        }
        if (lastUserPrompt == null) {
            return;
        }
        activeConversation.removeLastAssistantMessage();
        conversationRepository.save(activeConversation);
        selectConversation(activeConversation);

        // Remove the last user message too before re-sending so it doesn't duplicate
        List<ChatMessage> updated = new ArrayList<>(activeConversation.getMessages());
        if (!updated.isEmpty() && updated.get(updated.size() - 1).getRole() == Role.USER) {
            updated.remove(updated.size() - 1);
            activeConversation.setMessages(updated);
            chatPane.getMessageItems().remove(chatPane.getMessageItems().size() - 1);
        }
        handleSendUserMessage(lastUserPrompt);
    }

    private void handleBrainChanged(ProviderProfile newBrainProfile) {
        if (activeConversation == null || newBrainProfile == null) {
            return;
        }
        // BRAIN TRANSPLANT: The active Persona stays untouched; only the Brain (Provider + Model) changes!
        activeConversation.setActiveProfileId(newBrainProfile.getId());
        activeConversation.setActiveModel(newBrainProfile.getDefaultModel());
        conversationRepository.save(activeConversation);

        mainView.populateModels(List.of(newBrainProfile.getDefaultModel()), newBrainProfile.getDefaultModel());
        updateBanner();
        mainView.setConnectionStatus(true, false, "Beyin Nakli: " + newBrainProfile.getDisplayName());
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

    private void handleRefreshModelsFromServer() {
        if (activeConversation == null) {
            return;
        }
        LLMProvider provider = providerRegistry.getProvider(activeConversation.getActiveProfileId());
        mainView.setConnectionStatus(true, true, "Modeller sorgulanıyor...");
        CompletableFuture.supplyAsync(() -> {
            try {
                return provider.listModels();
            } catch (ProviderException e) {
                throw new RuntimeException(e);
            }
        }).whenComplete((models, err) -> Platform.runLater(() -> {
            if (err != null) {
                mainView.setConnectionStatus(false, false, "Model listesi alınamadı");
                Throwable cause = err.getCause() != null ? err.getCause() : err;
                if (cause instanceof ProviderException pe) {
                    showProviderErrorAlert(pe);
                } else {
                    new Alert(Alert.AlertType.WARNING, cause.getMessage()).showAndWait();
                }
            } else if (models != null && !models.isEmpty()) {
                activeConversation.setActiveModel(models.get(0));
                conversationRepository.save(activeConversation);
                mainView.populateModels(models, models.get(0));
                mainView.setConnectionStatus(true, false, models.size() + " model yüklendi");
                updateBanner();
            }
        }));
    }

    private void handleTestConnection() {
        if (activeConversation == null) {
            return;
        }
        LLMProvider provider = providerRegistry.getProvider(activeConversation.getActiveProfileId());
        mainView.setConnectionStatus(true, true, "Bağlantı test ediliyor...");
        CompletableFuture.supplyAsync(provider::testConnection)
            .thenAccept(ok -> Platform.runLater(() -> {
                if (ok) {
                    mainView.setConnectionStatus(true, false, "Bağlantı Başarılı (" + provider.getProfile().getDisplayName() + ")");
                } else {
                    mainView.setConnectionStatus(false, false, "Sunucuya ulaşılamadı veya anahtar eksik");
                    new Alert(
                        Alert.AlertType.WARNING,
                        provider.getProfile().getDisplayName() + " bağlantı testi başarısız oldu.\n"
                        + "Yerel sunucunun (LM Studio / Ollama) açık olduğundan veya API anahtarının tanımlı olduğundan emin olun.\n"
                        + "Çevrimdışı demo için üst çubuktan 'Offline Mock Brain' seçebilirsiniz."
                    ).showAndWait();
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
                new Alert(Alert.AlertType.WARNING, ex.getMessage()).showAndWait();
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
        TextInputDialog dlg = new TextInputDialog(sel.getTitle());
        dlg.setTitle("Sohbeti Yeniden Adlandır");
        dlg.setHeaderText("Yeni sohbet başlığını girin:");
        dlg.showAndWait().ifPresent(newTitle -> {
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

    private void openProfilesDialog() {
        new ProfileDialog(providerRegistry, keyVaultService, () -> {
            providerRegistry.reloadProviders();
            if (activeConversation != null) {
                mainView.populateBrainProfiles(providerRegistry.getAllProfiles(), activeConversation.getActiveProfileId());
                updateBanner();
            }
        }).show(primaryStage, activeTheme);
    }

    private void openPersonasDialog() {
        new PersonaDialog(personaRepository, memoryStore, () -> {
            if (activeConversation != null) {
                mainView.populatePersonas(personaRepository.findAll(), activeConversation.getPersonaId());
                refreshActivePersonaInspector();
                updateBanner();
            }
        }).show(primaryStage, activeTheme);
    }

    private void openCouncilRoom() {
        new PersonaRoomPane(personaRoomService, personaRepository, providerRegistry)
            .show(primaryStage, activeTheme);
    }

    private void openCommandPalette() {
        List<CommandPaletteDialog.CommandEntry> commands = List.of(
            new CommandPaletteDialog.CommandEntry("/reflect", "Aktif oturum için Persona Yansıma Döngüsünü başlat", this::triggerReflectionNow),
            new CommandPaletteDialog.CommandEntry("/council", "Çoklu Persona Konsey Odasını (Tartışma Arenası) aç", this::openCouncilRoom),
            new CommandPaletteDialog.CommandEntry("/brain", "Beyin (Sağlayıcı) Profilleri ve AES-256-GCM Anahtar Kasasını yönet", this::openProfilesDialog),
            new CommandPaletteDialog.CommandEntry("/persona", "Yaşayan Persona Varlıklarını oluştur veya düzenle", this::openPersonasDialog),
            new CommandPaletteDialog.CommandEntry("/attach", "Mesaja kaynak kod dosyası (.java, .py, .ts vb.) ekle", this::handleChooseAttachmentDialog),
            new CommandPaletteDialog.CommandEntry("/export-md", "Aktif sohbeti Markdown (.md) olarak dışa aktar", this::exportConversationMarkdown),
            new CommandPaletteDialog.CommandEntry("/export-aegis", "Aktif Personayı taşınabilir .aegis kapsülü olarak dışa aktar", this::exportActivePersonaCapsule),
            new CommandPaletteDialog.CommandEntry("/new", "Yeni sohbet oturumu başlat", this::createNewConversation)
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
                new Alert(Alert.AlertType.ERROR, e.getMessage()).showAndWait();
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
                new Alert(Alert.AlertType.ERROR, e.getMessage()).showAndWait();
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
                new Alert(Alert.AlertType.ERROR, e.getMessage()).showAndWait();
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
                new Alert(Alert.AlertType.ERROR, e.getMessage()).showAndWait();
            }
        }
    }

    private void handleThemeChanged(ThemeManager.MaterialTheme newTheme) {
        this.activeTheme = newTheme;
        ThemeManager.applyTheme(mainView, newTheme);
    }

    private Persona getActivePersona() {
        if (activeConversation != null) {
            return personaRepository.findById(activeConversation.getPersonaId())
                .orElseGet(() -> personaRepository.findAll().get(0));
        }
        return personaRepository.findAll().get(0);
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
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Sağlayıcı (Beyin) İletişim Uyarısı");
        alert.setHeaderText(ex.getMessage());
        alert.setContentText(ex.getUserHint());
        alert.showAndWait();
    }
}
