package com.aegissoft.aegisai.service;

import com.aegissoft.aegisai.exception.ProviderException;
import com.aegissoft.aegisai.memory.MemoryRetriever;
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

/**
 * Primary application service orchestrating:
 * 1. Retrieving relevant Persona memories via MemoryRetriever
 * 2. Building the model-agnostic system context via PersonaPromptBuilder ("Beyin Nakli")
 * 3. Dispatching the streaming request polymorphically through LLMProvider
 * 4. Automatic fallback routing if a local server is offline and a fallback profile is configured
 * 5. Saving conversation history and triggering post-session cognitive reflection
 */
public class ChatService {
    private final ProviderRegistry providerRegistry;
    private final Repository<Conversation, String> conversationRepository;
    private final Repository<Persona, String> personaRepository;
    private final MemoryRetriever memoryRetriever;
    private final PersonaPromptBuilder promptBuilder;
    private final ReflectionService reflectionService;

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

    public record PreparedContext(
        Persona persona,
        LLMProvider provider,
        List<MemoryEntry> retrievedMemories,
        String compiledSystemContext
    ) {}

    /**
     * Prepares the Persona's cognitive context and selects relevant memories before streaming.
     * Exposed so both the UI (InnerVoicePane preview) and automated tests can inspect the exact
     * Brain Transplant payload.
     */
    public PreparedContext prepareContext(Conversation conversation, String userPrompt) {
        Persona persona = personaRepository.findById(conversation.getPersonaId())
            .orElseGet(() -> personaRepository.findAll().get(0));
        LLMProvider provider = providerRegistry.getProvider(conversation.getActiveProfileId());
        List<MemoryEntry> memories = memoryRetriever.relevant(persona, userPrompt, 6);
        String systemContext = promptBuilder.buildSystemContext(
            persona,
            memories,
            userPrompt,
            provider.getProfile().isLocalEndpoint()
        );
        return new PreparedContext(persona, provider, memories, systemContext);
    }

    /**
     * Sends a user message (with optional attached code content), streams the response from the active Brain,
     * and persists the updated Conversation.
     */
    public StreamSession sendMessage(
        Conversation conversation,
        String displayUserMessage,
        String fullPromptWithAttachments,
        List<String> attachedFileNames,
        StreamListener uiListener
    ) {
        Objects.requireNonNull(conversation, "Conversation null olamaz.");
        Objects.requireNonNull(uiListener, "StreamListener null olamaz.");

        ChatMessage userMsg = ChatMessage.userMessage(displayUserMessage, attachedFileNames);
        conversation.addMessage(userMsg);
        conversationRepository.save(conversation);

        PreparedContext ctx = prepareContext(conversation, fullPromptWithAttachments);
        LLMProvider primaryBrain = ctx.provider();
        Persona activePersona = ctx.persona();

        String activeModel = conversation.getActiveModel();
        if (activeModel == null || activeModel.isBlank()) {
            activeModel = primaryBrain.getProfile().getDefaultModel();
        }
        final String modelToUse = activeModel;

        // Build message list where the last user message contains any attached code file contents
        List<ChatMessage> requestMessages = buildRequestMessagesWithAttachmentContext(
            conversation.getMessages(),
            fullPromptWithAttachments
        );

        ChatRequest request = ChatRequest.builder()
            .model(modelToUse)
            .temperature(primaryBrain.getProfile().getTemperature())
            .maxTokens(primaryBrain.getProfile().getMaxTokens())
            .systemContext(ctx.compiledSystemContext())
            .messages(requestMessages)
            .stream(true)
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

    private static List<ChatMessage> buildRequestMessagesWithAttachmentContext(
        List<ChatMessage> history,
        String fullLastUserPrompt
    ) {
        if (history.isEmpty()) {
            return List.of(ChatMessage.userMessage(fullLastUserPrompt, List.of()));
        }
        List<ChatMessage> copy = new java.util.ArrayList<>(history);
        ChatMessage last = copy.get(copy.size() - 1);
        ChatMessage enrichedLast = new ChatMessage(last.getRole(), fullLastUserPrompt);
        enrichedLast.setAttachedFileNames(last.getAttachedFileNames());
        copy.set(copy.size() - 1, enrichedLast);
        return copy;
    }
}
