package com.aegissoft.aegisai.service;

import com.aegissoft.aegisai.exception.ProviderException;
import com.aegissoft.aegisai.memory.MemoryRetriever;
import com.aegissoft.aegisai.model.AppSettings;
import com.aegissoft.aegisai.model.ChatMessage;
import com.aegissoft.aegisai.model.ChatRequest;
import com.aegissoft.aegisai.model.Conversation;
import com.aegissoft.aegisai.model.MemoryEntry;
import com.aegissoft.aegisai.model.Persona;
import com.aegissoft.aegisai.model.ReflectionRecord;
import com.aegissoft.aegisai.persona.PersonaPromptBuilder;
import com.aegissoft.aegisai.persona.ReflectionService;
import com.aegissoft.aegisai.provider.LLMProvider;
import com.aegissoft.aegisai.provider.StreamListener;
import com.aegissoft.aegisai.provider.StreamSession;
import com.aegissoft.aegisai.storage.Repository;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public class ChatService {
    private final ProviderRegistry providerRegistry;
    private final Repository<Conversation, String> conversationRepository;
    private final Repository<Persona, String> personaRepository;
    private final MemoryRetriever memoryRetriever;
    private final PersonaPromptBuilder promptBuilder;
    private final ReflectionService reflectionService;
    private ContextCompressionService compressionService;
    private AppSettings appSettings;
    private volatile int maxInjectedMemories = 8;

    public ChatService(
        ProviderRegistry providerRegistry,
        Repository<Conversation, String> conversationRepository,
        Repository<Persona, String> personaRepository,
        MemoryRetriever memoryRetriever,
        PersonaPromptBuilder promptBuilder,
        ReflectionService reflectionService
    ) {
        this.providerRegistry = Objects.requireNonNull(providerRegistry);
        this.conversationRepository = Objects.requireNonNull(conversationRepository);
        this.personaRepository = Objects.requireNonNull(personaRepository);
        this.memoryRetriever = Objects.requireNonNull(memoryRetriever);
        this.promptBuilder = Objects.requireNonNull(promptBuilder);
        this.reflectionService = Objects.requireNonNull(reflectionService);
    }

    public void setAppSettings(AppSettings appSettings) {
        this.appSettings = appSettings;
    }

    public void setCompressionService(ContextCompressionService compressionService) {
        this.compressionService = compressionService;
    }

    public ContextCompressionService getCompressionService() {
        return compressionService;
    }

    public void setMaxInjectedMemories(int maxInjectedMemories) {
        this.maxInjectedMemories = Math.max(1, Math.min(30, maxInjectedMemories));
    }

    public int getMaxInjectedMemories() {
        return maxInjectedMemories;
    }

    public record PreparedContext(
        Persona persona,
        LLMProvider provider,
        List<MemoryEntry> retrievedMemories,
        String compiledSystemContext
    ) {}

    public PreparedContext prepareContext(Conversation conversation, String userPrompt) {
        Persona persona = personaRepository.findById(conversation.getPersonaId())
            .orElseGet(() -> personaRepository.findAll().stream().findFirst().orElseGet(Persona::new));
        LLMProvider provider = providerRegistry.getProvider(conversation.getActiveProfileId());
        List<MemoryEntry> memories = memoryRetriever.relevant(persona, userPrompt, maxInjectedMemories);
        String systemContext = promptBuilder.buildSystemContext(
            persona,
            memories,
            userPrompt,
            provider.getProfile().isLocalEndpoint()
        );
        return new PreparedContext(persona, provider, memories, systemContext);
    }

    public StreamSession sendMessage(
        Conversation conversation,
        String displayUserMessage,
        String fullPromptWithAttachments,
        List<String> attachedFileNames,
        StreamListener uiListener
    ) {
        Objects.requireNonNull(conversation, "Conversation null olamaz.");
        Objects.requireNonNull(uiListener, "StreamListener null olamaz.");

        boolean hasNewDisplayMessage = displayUserMessage != null && !displayUserMessage.isBlank();
        if (hasNewDisplayMessage) {
            ChatMessage userMsg = ChatMessage.userMessage(displayUserMessage, attachedFileNames);
            conversation.addMessage(userMsg);
            conversationRepository.save(conversation);
        }

        PreparedContext ctx = prepareContext(conversation, fullPromptWithAttachments);
        LLMProvider primaryBrain = ctx.provider();
        Persona activePersona = ctx.persona();

        String activeModel = conversation.getActiveModel();
        if (activeModel == null || activeModel.isBlank()) {
            activeModel = primaryBrain.getProfile().getDefaultModel();
        }
        final String modelToUse = activeModel;

        List<ChatMessage> requestMessages = buildRequestMessagesWithAttachmentContext(
            conversation.getMessages(),
            fullPromptWithAttachments,
            hasNewDisplayMessage
        );

        boolean useStream = appSettings == null || appSettings.isStreamResponses();
        ChatRequest request = ChatRequest.builder()
            .model(modelToUse)
            .temperature(primaryBrain.getProfile().getTemperature())
            .maxTokens(primaryBrain.getProfile().getMaxTokens())
            .systemContext(ctx.compiledSystemContext())
            .messages(requestMessages)
            .stream(useStream)
            .build();

        final StringBuilder reasoningBuffer = new StringBuilder();

        return primaryBrain.chat(request, new StreamListener() {
            @Override
            public void onToken(String token) {
                uiListener.onToken(token);
            }

            @Override
            public void onReasoningToken(String thinkingToken) {
                reasoningBuffer.append(thinkingToken);
                uiListener.onReasoningToken(thinkingToken);
            }

            @Override
            public void onComplete(String fullText, long elapsedMs) {
                ChatMessage assistantMsg = ChatMessage.assistantMessage(
                    fullText,
                    activePersona.getId(),
                    activePersona.getName(),
                    primaryBrain.getId(),
                    modelToUse,
                    elapsedMs
                );
                if (!reasoningBuffer.isEmpty()) {
                    assistantMsg.setReasoningContent(reasoningBuffer.toString());
                }
                conversation.addMessage(assistantMsg);
                conversationRepository.save(conversation);
                uiListener.onComplete(fullText, elapsedMs);
            }

            @Override
            public void onError(ProviderException exception) {
                uiListener.onError(exception);
            }
        });
    }

    public CompletableFuture<Optional<ReflectionRecord>> triggerReflection(Conversation conversation) {
        if (conversation == null || conversation.getMessages().isEmpty()) {
            return CompletableFuture.completedFuture(Optional.empty());
        }
        Optional<Persona> personaOpt = personaRepository.findById(conversation.getPersonaId());
        if (personaOpt.isEmpty()) {
            return CompletableFuture.completedFuture(Optional.empty());
        }
        LLMProvider brain = providerRegistry.getProvider(conversation.getActiveProfileId());
        return reflectionService.reflectAsync(personaOpt.get(), conversation, brain);
    }

    static List<ChatMessage> buildRequestMessagesWithAttachmentContext(
        List<ChatMessage> history,
        String fullLastUserPrompt,
        boolean replaceLastUserMessage
    ) {
        if (history.isEmpty()) {
            return List.of(ChatMessage.userMessage(fullLastUserPrompt, List.of()));
        }
        List<ChatMessage> copy = new java.util.ArrayList<>(history);
        if (replaceLastUserMessage) {
            ChatMessage last = copy.get(copy.size() - 1);
            ChatMessage enrichedLast = new ChatMessage(last.getRole(), fullLastUserPrompt);
            enrichedLast.setAttachedFileNames(last.getAttachedFileNames());
            copy.set(copy.size() - 1, enrichedLast);
        } else if (fullLastUserPrompt != null && !fullLastUserPrompt.isBlank()) {
            copy.add(ChatMessage.userMessage(fullLastUserPrompt, List.of()));
        }
        return copy;
    }
}
