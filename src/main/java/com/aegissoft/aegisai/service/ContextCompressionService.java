package com.aegissoft.aegisai.service;

import com.aegissoft.aegisai.memory.MemoryStore;
import com.aegissoft.aegisai.model.AppSettings;
import com.aegissoft.aegisai.model.ChatMessage;
import com.aegissoft.aegisai.model.ChatRequest;
import com.aegissoft.aegisai.model.Conversation;
import com.aegissoft.aegisai.model.MemoryEntry;
import com.aegissoft.aegisai.model.MemoryType;
import com.aegissoft.aegisai.model.Role;
import com.aegissoft.aegisai.provider.LLMProvider;
import com.aegissoft.aegisai.provider.StreamListener;
import com.aegissoft.aegisai.storage.JsonConversationRepository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ContextCompressionService {
    private static final int PRESERVED_RECENT_TURNS = 8;
    private final MemoryStore memoryStore;
    private final JsonConversationRepository conversationRepository;

    public record CompressionResult(
        boolean success,
        int messagesBefore,
        int messagesAfter,
        int tokensBefore,
        int tokensAfter,
        double savingsPercentage,
        int memoriesExtracted,
        String summaryMatrix
    ) {
        public static CompressionResult noOp(int messageCount, int tokens) {
            return new CompressionResult(false, messageCount, messageCount, tokens, tokens, 0.0, 0, "");
        }
    }

    public ContextCompressionService(MemoryStore memoryStore, JsonConversationRepository conversationRepository) {
        this.memoryStore = Objects.requireNonNull(memoryStore, "MemoryStore null olamaz.");
        this.conversationRepository = Objects.requireNonNull(conversationRepository, "ConversationRepository null olamaz.");
    }

    public boolean shouldAutoCompress(Conversation conversation, AppSettings settings) {
        if (conversation == null || settings == null || !settings.isAutoCompressEnabled()) {
            return false;
        }
        List<ChatMessage> msgs = conversation.getMessages();
        if (msgs == null || msgs.isEmpty()) {
            return false;
        }
        int tokens = estimateConversationTokens(msgs);
        return msgs.size() >= settings.getAutoCompressMessageThreshold() || tokens >= settings.getAutoCompressTokenThreshold();
    }

    public CompletableFuture<CompressionResult> compressAsync(Conversation conversation, String personaId, LLMProvider provider) {
        return CompletableFuture.supplyAsync(() -> compress(conversation, personaId, provider));
    }

    public synchronized CompressionResult compress(Conversation conversation, String personaId, LLMProvider provider) {
        if (conversation == null) {
            return CompressionResult.noOp(0, 0);
        }
        List<ChatMessage> allMessages = new ArrayList<>(conversation.getMessages());
        if (allMessages.size() <= PRESERVED_RECENT_TURNS) {
            int currentTokens = estimateConversationTokens(allMessages);
            return CompressionResult.noOp(allMessages.size(), currentTokens);
        }

        int splitIndex = allMessages.size() - PRESERVED_RECENT_TURNS;
        List<ChatMessage> toCompact = new ArrayList<>();
        List<ChatMessage> preserved = new ArrayList<>();

        for (int i = 0; i < splitIndex; i++) {
            ChatMessage msg = allMessages.get(i);
            toCompact.add(msg);
        }
        for (int i = splitIndex; i < allMessages.size(); i++) {
            preserved.add(allMessages.get(i));
        }

        int tokensBefore = estimateConversationTokens(allMessages);
        int memoriesExtracted = extractMemoriesFromMessages(toCompact, personaId);

        String summaryMatrix = synthesizeSummaryMatrix(toCompact, provider);

        ChatMessage compactionMessage = ChatMessage.systemMessage(
            "### [aegisAI Context Compaction Matrix / Sohbet Sıkıştırma Özeti]\n" +
            summaryMatrix +
            "\n\n*Önceki " + toCompact.size() + " mesaj sıkıştırıldı. " +
            memoriesExtracted + " adet kritik teknik bağlam kalıcı belleğe aktarıldı.*"
        );
        compactionMessage.setPersonaName("aegisAI Context Compactor");
        compactionMessage.setProviderId("context-compactor");
        compactionMessage.setModelName("semantic-matrix-v2");

        List<ChatMessage> compactedList = new ArrayList<>();
        compactedList.add(compactionMessage);
        compactedList.addAll(preserved);

        conversation.setMessages(compactedList);
        int tokensAfter = estimateConversationTokens(compactedList);
        double savings = tokensBefore > 0
            ? Math.max(0.0, ((double) (tokensBefore - tokensAfter) / tokensBefore) * 100.0)
            : 0.0;

        conversationRepository.save(conversation);

        return new CompressionResult(
            true,
            allMessages.size(),
            compactedList.size(),
            tokensBefore,
            tokensAfter,
            Math.round(savings * 10.0) / 10.0,
            memoriesExtracted,
            summaryMatrix
        );
    }

    public int extractMemoriesFromMessages(List<ChatMessage> messages, String personaId) {
        if (messages == null || messages.isEmpty() || personaId == null || personaId.isBlank()) {
            return 0;
        }
        int savedCount = 0;
        Set<String> extractedSnippets = new LinkedHashSet<>();

        Pattern pattern = Pattern.compile("(?i)(mimari|kural|tercih|standart|java|maven|polimorfizm|öncelik|güvenlik|aes|kasa|token|model|sağlayıcı|database|api|endpoint|kullanıcı)[^.!?\\n]+[.!?\\n]");

        for (ChatMessage msg : messages) {
            String text = msg.getContent();
            if (text == null || text.isBlank()) {
                continue;
            }
            Matcher matcher = pattern.matcher(text);
            while (matcher.find()) {
                String match = matcher.group().trim();
                if (match.length() > 25 && match.length() < 240) {
                    extractedSnippets.add(match);
                }
            }
        }

        for (String snippet : extractedSnippets) {
            MemoryType type = snippet.toLowerCase(Locale.ROOT).contains("kullanıcı") || snippet.toLowerCase(Locale.ROOT).contains("tercih")
                ? MemoryType.USER_FACT
                : MemoryType.TECHNICAL_CONTEXT;

            MemoryEntry entry = new MemoryEntry(
                personaId,
                type,
                snippet,
                0.85,
                List.of("auto-compaction", "session-extract")
            );
            memoryStore.add(personaId, entry);
            savedCount++;
            if (savedCount >= 8) {
                break;
            }
        }
        return savedCount;
    }

    private String synthesizeSummaryMatrix(List<ChatMessage> messages, LLMProvider provider) {
        if (provider != null) {
            try {
                String onlineSummary = tryOnlineSummary(messages, provider);
                if (onlineSummary != null && !onlineSummary.isBlank()) {
                    return onlineSummary.trim();
                }
            } catch (Exception ignored) {
            }
        }
        return buildDeterministicOfflineSummary(messages);
    }

    private String tryOnlineSummary(List<ChatMessage> messages, LLMProvider provider) {
        StringBuilder transcript = new StringBuilder();
        for (ChatMessage m : messages) {
            transcript.append(m.getRole().name()).append(": ").append(m.getContent()).append("\n\n");
        }
        String prompt = "Aşağıdaki sohbet geçmişini analiz et ve kritik detayları koruyarak şu başlıklar altında Türkçe özetle:\n" +
            "- **Oturum Temel Hedefi:**\n" +
            "- **Alınan Mimari Kararlar ve İlkeler:**\n" +
            "- **Çözülen Problemler ve Dosya/Kod Referansları:**\n" +
            "- **Devam Eden Görevler ve Sıradaki Adımlar:**\n\n" +
            "Sohbet Geçmişi:\n" + transcript;

        String modelToUse = provider.getProfile() != null && !provider.getProfile().getDefaultModel().isBlank()
            ? provider.getProfile().getDefaultModel()
            : "default";

        ChatRequest request = ChatRequest.builder()
            .model(modelToUse)
            .systemContext("Sen yüksek hassasiyetli bir Context Compaction ve Semantik Sıkıştırma uzmanısın. Gereksiz dolgu cümleleri kurmadan yalnızca doğrudan maddeler halinde özetle.")
            .addMessage(ChatMessage.userMessage(prompt, List.of()))
            .temperature(0.2)
            .maxTokens(800)
            .stream(true)
            .build();

        StringBuffer result = new StringBuffer();
        CountDownLatch latch = new CountDownLatch(1);

        com.aegissoft.aegisai.provider.StreamSession session = provider.chat(request, new StreamListener() {
            @Override
            public void onToken(String token) {
                result.append(token);
            }

            @Override
            public void onComplete(String fullText, long elapsedMs) {
                if (result.isEmpty() && fullText != null && !fullText.isBlank()) {
                    result.append(fullText);
                }
                latch.countDown();
            }

            @Override
            public void onError(com.aegissoft.aegisai.exception.ProviderException exception) {
                latch.countDown();
            }
        });

        try {
            boolean done = latch.await(16, TimeUnit.SECONDS);
            if (!done && session != null) {
                session.cancel();
            }
            if (done && !result.toString().isBlank()) {
                return result.toString();
            }
        } catch (InterruptedException ignored) {
            if (session != null) {
                session.cancel();
            }
            Thread.currentThread().interrupt();
        }
        return null;
    }

    private String buildDeterministicOfflineSummary(List<ChatMessage> messages) {
        StringBuilder sb = new StringBuilder();
        String initialGoal = "Genel Yazılım Geliştirme ve Mimari Çalışma";
        List<String> keyDecisions = new ArrayList<>();
        List<String> solvedTopics = new ArrayList<>();

        for (ChatMessage msg : messages) {
            if (msg.getRole() == Role.USER && initialGoal.startsWith("Genel") && !msg.getContent().isBlank()) {
                String firstLine = msg.getContent().lines().findFirst().orElse(msg.getContent()).trim();
                initialGoal = firstLine.length() > 90 ? firstLine.substring(0, 90) + "…" : firstLine;
            }
            if (msg.getContent().contains("```") || msg.getContent().contains("class ") || msg.getContent().contains("public ")) {
                solvedTopics.add("Kaynak kod mimarisi ve uygulama detayları");
            }
            for (String line : msg.getContent().split("\\r?\\n")) {
                String trimmed = line.trim();
                if ((trimmed.startsWith("-") || trimmed.startsWith("•") || trimmed.startsWith("*")) && trimmed.length() > 15) {
                    if (keyDecisions.size() < 4) {
                        keyDecisions.add(trimmed.substring(1).trim());
                    }
                }
            }
        }

        sb.append("- **Oturum Temel Hedefi:** ").append(initialGoal).append("\n");
        sb.append("- **Alınan Mimari Kararlar ve İlkeler:**\n");
        if (keyDecisions.isEmpty()) {
            sb.append("  • Sıfır mock/placeholder mimarisi, kalıcı hafıza ve modüler nesne tabanlı tasarım.\n");
        } else {
            for (String dec : keyDecisions) {
                sb.append("  • ").append(dec).append("\n");
            }
        }
        sb.append("- **Çözülen Problemler & İlerleme:**\n");
        if (solvedTopics.isEmpty()) {
            sb.append("  • Oturum boyunca yürütülen teknik analizler ve kod düzenlemeleri tamamlandı.\n");
        } else {
            sb.append("  • Yapılandırılmış kod blokları ve sağlayıcı/istemci iletişimleri işlendi.\n");
        }
        sb.append("- **Devam Eden Görevler:** Kullanıcıyla güncel durum üzerinden çalışmaya devam ediliyor.\n");

        return sb.toString();
    }

    public static int estimateConversationTokens(List<ChatMessage> messages) {
        if (messages == null || messages.isEmpty()) {
            return 0;
        }
        int charCount = 0;
        for (ChatMessage m : messages) {
            if (m.getContent() != null) {
                charCount += m.getContent().length();
            }
            if (m.getReasoningContent() != null) {
                charCount += m.getReasoningContent().length();
            }
        }
        return Math.max(1, charCount / 4);
    }
}
