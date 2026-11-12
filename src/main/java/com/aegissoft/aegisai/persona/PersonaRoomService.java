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
        return executeParticipantTurn(participant, List.of(participant), 1, uiListener);
    }

    public StreamSession executeParticipantTurn(
        CouncilParticipant participant,
        List<CouncilParticipant> allParticipants,
        int roundNumber,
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

        String rosterBlock = buildRosterBlock(participant, allParticipants);
        String councilDirective = baseSystem + "\n\n[MULTI_PERSONA_COUNCIL_MODE]\n"
            + "Tur Numarası: #" + Math.max(1, roundNumber) + "\n"
            + rosterBlock + "\n"
            + "[KONSEY İŞBİRLİĞİ VE KARŞILIKLI FARKINDALIK KURALLARI]\n"
            + "1. Şu anda Çoklu Model & Persona Konsey Odasındasın; yukarıdaki diğer üyelerin her biri gerçek ve aktif ayrı modeller/personalar olarak aynı odada tartışmaktadır.\n"
            + "2. Konuşma geçmişindeki '[Katılımcı: ... | Model: ...]' satırlarını dikkatle oku. Önceki üyelerin fikirlerine veya eleştirilerine doğrudan isim ve gerekçe vererek yanıt ver, eksiklerini tamamla ya da yapıcı biçimde tartış.\n"
            + "3. Moderatör (Kullanıcı) araya girip yeni bir soru veya yönlendirme eklediyse öncelikle ona cevap ver ve diğer üyelerin önceki tespitleriyle bağdaştır.\n"
            + "4. Kendi uzmanlık rolün (" + speaker.getRoleTitle() + "), model perspektifin (" + participant.modelName() + ") ve anıların doğrultusunda net, yüksek sinyalli katkı sun.\n";

        List<ChatMessage> formattedHistory = buildFormattedTranscriptForSpeaker(participant);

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

    public StreamSession executeModeratorSynthesis(
        CouncilParticipant synthesizer,
        List<CouncilParticipant> allParticipants,
        StreamListener uiListener
    ) {
        Objects.requireNonNull(synthesizer, "Sentez katılımcısı null olamaz.");
        Objects.requireNonNull(uiListener, "StreamListener null olamaz.");

        Persona speaker = synthesizer.persona();
        LLMProvider brain = synthesizer.brain();
        String rosterBlock = buildRosterBlock(synthesizer, allParticipants);

        String synthesisDirective = promptBuilder.buildSystemContext(
            speaker,
            List.of(),
            "Konsey tartışması ortak sentez ve karar özeti",
            brain.getProfile().isLocalEndpoint()
        ) + "\n\n[COUNCIL_SYNTHESIS_DIRECTIVE]\n"
            + rosterBlock + "\n"
            + "Konseydeki tüm üyelerin şu ana kadar ürettiği argümanları, uzlaşı noktalarını, fikir ayrılıklarını ve kritik riskleri analiz et.\n"
            + "Çıktını şu başlıklarla yapılandır:\n"
            + "## Konsey Ortak Kararı & Sentez\n"
            + "- Uzlaşılan Noktalar\n"
            + "- Ayrışan Görüşler & Tradeoff'lar\n"
            + "- Uygulanabilir Eylem Planı\n";

        List<ChatMessage> formattedHistory = buildFormattedTranscriptForSpeaker(synthesizer);
        ChatMessage askSynthesis = new ChatMessage(
            Role.USER,
            "[Moderatör Talimatı]: Yukarıdaki tüm konsey konuşmalarını değerlendirerek ortak sentez ve nihai eylem kararını yaz."
        );
        if (!formattedHistory.isEmpty() && formattedHistory.get(formattedHistory.size() - 1).getRole() == Role.USER) {
            ChatMessage prev = formattedHistory.get(formattedHistory.size() - 1);
            prev.setContent(prev.getContent() + "\n\n" + askSynthesis.getContent());
        } else {
            formattedHistory.add(askSynthesis);
        }

        ChatRequest request = ChatRequest.builder()
            .model(synthesizer.modelName())
            .temperature(Math.min(0.55, brain.getProfile().getTemperature()))
            .maxTokens(brain.getProfile().getMaxTokens())
            .systemContext(synthesisDirective)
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
                ChatMessage synthesisMsg = ChatMessage.assistantMessage(
                    fullText,
                    speaker.getId(),
                    speaker.getName() + " [Sentez]",
                    brain.getId(),
                    synthesizer.modelName(),
                    elapsedMs
                );
                synthesisMsg.setRole(Role.COUNCIL_MEMBER);
                roomTranscript.add(synthesisMsg);
                uiListener.onComplete(fullText, elapsedMs);
            }

            @Override
            public void onError(ProviderException exception) {
                uiListener.onError(exception);
            }
        });
    }

    private List<ChatMessage> buildFormattedTranscriptForSpeaker(CouncilParticipant participant) {
        Persona speaker = participant.persona();
        String speakerModel = participant.modelName();
        String speakerProviderId = participant.brain().getId();

        List<ChatMessage> formattedHistory = new ArrayList<>();
        for (ChatMessage msg : roomTranscript) {
            boolean samePersona = msg.getRole() != Role.USER && speaker.getId().equals(msg.getPersonaId());
            boolean sameBrain = msg.getProviderId() == null || msg.getProviderId().isBlank() || speakerProviderId.equals(msg.getProviderId());
            boolean sameModel = msg.getModelName() == null || msg.getModelName().isBlank() || speakerModel.equals(msg.getModelName());
            boolean isSelfTurn = samePersona && sameBrain && sameModel;

            Role targetRole = isSelfTurn ? Role.ASSISTANT : Role.USER;
            String line;
            if (isSelfTurn) {
                line = msg.getContent();
            } else if (msg.getRole() == Role.USER) {
                String who = msg.getPersonaName() != null && !msg.getPersonaName().isBlank()
                    ? msg.getPersonaName()
                    : "Moderatör";
                line = "[" + who + "]: " + msg.getContent();
            } else {
                String who = msg.getPersonaName() != null && !msg.getPersonaName().isBlank()
                    ? msg.getPersonaName()
                    : "Konsey Üyesi";
                String modelInfo = msg.getModelName() != null && !msg.getModelName().isBlank()
                    ? " | Model: " + msg.getModelName()
                    : "";
                line = "[Katılımcı: " + who + modelInfo + "]: " + msg.getContent();
            }

            if (!formattedHistory.isEmpty() && formattedHistory.get(formattedHistory.size() - 1).getRole() == targetRole) {
                ChatMessage prev = formattedHistory.get(formattedHistory.size() - 1);
                prev.setContent(prev.getContent() + "\n\n" + line);
            } else {
                formattedHistory.add(new ChatMessage(targetRole, line));
            }
        }
        return formattedHistory;
    }

    private String buildRosterBlock(CouncilParticipant currentSpeaker, List<CouncilParticipant> allParticipants) {
        StringBuilder sb = new StringBuilder("[KONSEY ÜYE KADROSU]\n");
        if (allParticipants == null || allParticipants.isEmpty()) {
            sb.append("- ").append(currentSpeaker.persona().getName())
                .append(" (").append(currentSpeaker.brain().getProfile().getDisplayName())
                .append(" / ").append(currentSpeaker.modelName()).append(") <- SEN\n");
            return sb.toString();
        }
        int seat = 1;
        for (CouncilParticipant p : allParticipants) {
            boolean isCurrent = p.persona().getId().equals(currentSpeaker.persona().getId())
                && p.brain().getId().equals(currentSpeaker.brain().getId())
                && p.modelName().equals(currentSpeaker.modelName());
            sb.append(seat++).append(". ")
                .append(p.persona().getName())
                .append(" [").append(p.persona().getRoleTitle()).append("] — Sağlayıcı: ")
                .append(p.brain().getProfile().getDisplayName())
                .append(" · Model: ").append(p.modelName());
            if (isCurrent) {
                sb.append("  <-- (ŞU AN KONUŞAN SEN)");
            }
            sb.append("\n");
        }
        return sb.toString();
    }
}
