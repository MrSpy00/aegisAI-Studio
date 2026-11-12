package com.aegissoft.aegisai.persona;

import com.aegissoft.aegisai.exception.ProviderException;
import com.aegissoft.aegisai.memory.MemoryRetriever;
import com.aegissoft.aegisai.model.ChatMessage;
import com.aegissoft.aegisai.model.ChatRequest;
import com.aegissoft.aegisai.model.MemoryEntry;
import com.aegissoft.aegisai.model.Persona;
import com.aegissoft.aegisai.model.Role;
import com.aegissoft.aegisai.provider.LLMProvider;
import com.aegissoft.aegisai.provider.StreamListener;
import com.aegissoft.aegisai.provider.StreamSession;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class PersonaRoomService {
    private final MemoryRetriever memoryRetriever;
    private final PersonaPromptBuilder promptBuilder;
    private final List<ChatMessage> roomTranscript = new ArrayList<>();

    public record CouncilParticipant(Persona persona, LLMProvider brain, String modelName) {
        public CouncilParticipant {
            Objects.requireNonNull(persona, "Persona null olamaz.");
            Objects.requireNonNull(brain, "Brain null olamaz.");
            if (modelName == null || modelName.isBlank()) {
                modelName = brain.getProfile().getDefaultModel();
            }
        }
    }

    public PersonaRoomService(MemoryRetriever memoryRetriever, PersonaPromptBuilder promptBuilder) {
        this.memoryRetriever = Objects.requireNonNull(memoryRetriever, "MemoryRetriever null olamaz.");
        this.promptBuilder = Objects.requireNonNull(promptBuilder, "PersonaPromptBuilder null olamaz.");
    }

    public void startTopic(String topicOrPrompt) {
        roomTranscript.clear();
        ChatMessage seed = new ChatMessage(Role.USER, topicOrPrompt);
        seed.setPersonaName("Moderatör (Kullanıcı)");
        roomTranscript.add(seed);
    }

    public void addUserInterjection(String message) {
        if (message == null || message.isBlank()) {
            return;
        }
        ChatMessage userMsg = new ChatMessage(Role.USER, message.trim());
        userMsg.setPersonaName("Moderatör (Kullanıcı)");
        roomTranscript.add(userMsg);
    }

    public List<ChatMessage> getRoomTranscript() {
        return List.copyOf(roomTranscript);
    }

    public StreamSession executeParticipantTurn(
        CouncilParticipant participant,
        StreamListener uiListener
    ) {
        Objects.requireNonNull(participant, "Katılımcı null olamaz.");
        Objects.requireNonNull(uiListener, "StreamListener null olamaz.");

        Persona speaker = participant.persona();
        LLMProvider brain = participant.brain();

        String latestContext = roomTranscript.isEmpty()
            ? "Tartışma konusu"
            : roomTranscript.get(roomTranscript.size() - 1).getContent();

        List<MemoryEntry> memories = memoryRetriever.relevant(speaker, latestContext, 4);
        String baseSystem = promptBuilder.buildSystemContext(
            speaker,
            memories,
            latestContext,
            brain.getProfile().isLocalEndpoint()
        );

        String councilDirective = baseSystem + "\n\n[MULTI_PERSONA_COUNCIL_MODE]\n"
            + "Şu anda Çoklu Persona Konsey Odasındasın. Diğer uzman personaların görüşlerini dikkate al, "
            + "kendi değerlerin (" + speaker.getName() + ") ve anıların doğrultusunda özgün katkını veya yapıcı eleştirini sun.";

        List<ChatMessage> formattedHistory = new ArrayList<>();
        for (ChatMessage msg : roomTranscript) {
            boolean isSelfTurn = msg.getRole() != Role.USER && speaker.getId().equals(msg.getPersonaId());
            Role targetRole = isSelfTurn ? Role.ASSISTANT : Role.USER;
            String prefix = !isSelfTurn && !msg.getPersonaName().isBlank() ? "[" + msg.getPersonaName() + "]: " : "";
            String line = prefix + msg.getContent();
            if (!formattedHistory.isEmpty() && formattedHistory.get(formattedHistory.size() - 1).getRole() == targetRole) {
                ChatMessage prev = formattedHistory.get(formattedHistory.size() - 1);
                prev.setContent(prev.getContent() + "\n\n" + line);
            } else {
                formattedHistory.add(new ChatMessage(targetRole, line));
            }
        }

        ChatRequest request = ChatRequest.builder()
            .model(participant.modelName())
            .temperature(brain.getProfile().getTemperature())
            .maxTokens(brain.getProfile().getMaxTokens())
            .systemContext(councilDirective)
            .messages(formattedHistory)
            .stream(true)
            .build();

        return brain.chat(request, new StreamListener() {
            @Override
            public void onToken(String token) {
                uiListener.onToken(token);
            }

            @Override
            public void onReasoningToken(String thinkingToken) {
                uiListener.onReasoningToken(thinkingToken);
            }

            @Override
            public void onComplete(String fullText, long elapsedMs) {
                ChatMessage councilMsg = ChatMessage.assistantMessage(
                    fullText,
                    speaker.getId(),
                    speaker.getName(),
                    brain.getId(),
                    participant.modelName(),
                    elapsedMs
                );
                councilMsg.setRole(Role.COUNCIL_MEMBER);
                roomTranscript.add(councilMsg);
                uiListener.onComplete(fullText, elapsedMs);
            }

            @Override
            public void onError(ProviderException exception) {
                uiListener.onError(exception);
            }
        });
    }
}
