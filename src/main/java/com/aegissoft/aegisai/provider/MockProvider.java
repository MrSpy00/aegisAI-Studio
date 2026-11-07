package com.aegissoft.aegisai.provider;

import com.aegissoft.aegisai.model.ChatMessage;
import com.aegissoft.aegisai.model.ChatRequest;
import com.aegissoft.aegisai.model.ProviderProfile;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Context-Aware Offline Simulation Brain (MockProvider).
 * Ensures the application is 100% functional and demonstrable even without internet or LM Studio running.
 *
 * Key capability for proving "Kişi Kalır, Model Değişir":
 * Parses the compiled <aegis_persona_matrix> in ChatRequest.systemContext to extract the active Persona's
 * name, mood, opinions, and retrieved memories—and explicitly references them in its streamed response!
 * Also detects ReflectionService prompts and returns valid cognitive evolution JSON.
 */
public class MockProvider implements LLMProvider {
    private static final ExecutorService EXECUTOR = Executors.newVirtualThreadPerTaskExecutor();
    private static final Pattern PERSONA_NAME_PATTERN = Pattern.compile("PERSONA_NAME:\\s*(.+)");
    private static final Pattern PERSONA_ROLE_PATTERN = Pattern.compile("PERSONA_ROLE:\\s*(.+)");
    private static final Pattern MOOD_SUMMARY_PATTERN = Pattern.compile("MOOD_SUMMARY:\\s*(.+)");
    private static final Pattern MEMORY_LINE_PATTERN = Pattern.compile("- \\[MEM:[^\\]]+\\]\\s*(.+)");
    private static final Pattern OPINION_LINE_PATTERN = Pattern.compile("- \\[OPINION:([^\\]]+)\\]\\s*(.+)");
    private static final Pattern OBJECTION_ALERT_PATTERN = Pattern.compile("AUTONOMY_ALERT:\\s*(.+)");

    private final ProviderProfile profile;
    private volatile long tokenDelayMs = 14L;

    public MockProvider(ProviderProfile profile) {
        this.profile = Objects.requireNonNull(profile, "ProviderProfile null olamaz.");
    }

    public void setTokenDelayMs(long tokenDelayMs) {
        this.tokenDelayMs = Math.max(0L, tokenDelayMs);
    }

    @Override
    public String getId() {
        return profile.getId();
    }

    @Override
    public ProviderProfile getProfile() {
        return profile;
    }

    @Override
    public List<String> listModels() {
        return List.of(
            "aegis-neural-sim-v1",
            "aegis-architect-offline-pro",
            "aegis-council-synthesizer"
        );
    }

    @Override
    public boolean testConnection() {
        return true;
    }

    @Override
    public StreamSession chat(ChatRequest request, StreamListener listener) {
        Objects.requireNonNull(request, "ChatRequest null olamaz.");
        Objects.requireNonNull(listener, "StreamListener null olamaz.");

        CompletableFuture<Void> future = new CompletableFuture<>();
        StreamSession session = new StreamSession(future);

        EXECUTOR.submit(() -> {
            long startNs = System.nanoTime();
            StringBuilder accumulated = new StringBuilder();
            try {
                String lastUserText = extractLastUserMessage(request);
                String sysContext = request.getSystemContext() != null ? request.getSystemContext() : "";

                // Check if ReflectionService is requesting cognitive reflection JSON
                if (sysContext.contains("AEGIS_REFLECTION_EXTRACTOR") || lastUserText.contains("AEGIS_REFLECTION_PAYLOAD")) {
                    String reflectionJson = buildSimulatedReflectionJson(lastUserText);
                    streamText(reflectionJson, session, listener, accumulated, 2L);
                    long elapsedMs = (System.nanoTime() - startNs) / 1_000_000L;
                    listener.onComplete(accumulated.toString(), elapsedMs);
                    future.complete(null);
                    return;
                }

                // Emit simulated reasoning trace first
                String personaName = extractSingle(PERSONA_NAME_PATTERN, sysContext, "Aegis Prime");
                String personaRole = extractSingle(PERSONA_ROLE_PATTERN, sysContext, "Sistem Mimarı");
                String moodSummary = extractSingle(MOOD_SUMMARY_PATTERN, sysContext, "Odaklı ve Analitik");
                List<String> memories = extractAll(MEMORY_LINE_PATTERN, sysContext);
                List<String> opinions = extractAllOpinions(sysContext);
                String objectionAlert = extractSingle(OBJECTION_ALERT_PATTERN, sysContext, "");

                String reasoning = String.format(
                    "[%s Bilişsel Matrisi] Ruh Hali: %s | Aktif Hafıza Hücresi: %d | Beyin: %s (%s)",
                    personaName,
                    moodSummary,
                    memories.size(),
                    profile.getDisplayName(),
                    request.getModel()
                );
                listener.onReasoningToken(reasoning);

                String responseText = composeContextAwareResponse(
                    personaName,
                    personaRole,
                    moodSummary,
                    memories,
                    opinions,
                    objectionAlert,
                    lastUserText,
                    request.getModel()
                );

                streamText(responseText, session, listener, accumulated, tokenDelayMs);

                long elapsedMs = (System.nanoTime() - startNs) / 1_000_000L;
                    listener.onComplete(accumulated.toString(), Math.max(1L, elapsedMs));
                future.complete(null);
            } catch (Exception e) {
                long elapsedMs = (System.nanoTime() - startNs) / 1_000_000L;
                listener.onComplete(accumulated.toString(), Math.max(1L, elapsedMs));
                future.complete(null);
            }
        });

        return session;
    }

    private void streamText(
        String fullText,
        StreamSession session,
        StreamListener listener,
        StringBuilder accumulated,
        long delayMs
    ) throws InterruptedException {
        String[] tokens = fullText.split("(?<=\\s)|(?=\\n)");
        for (String token : tokens) {
            if (session.isCancelled()) {
                break;
            }
            accumulated.append(token);
            listener.onToken(token);
            if (delayMs > 0) {
                Thread.sleep(delayMs);
            }
        }
    }

    private String composeContextAwareResponse(
        String personaName,
        String personaRole,
        String moodSummary,
        List<String> memories,
        List<String> opinions,
        String objectionAlert,
        String userText,
        String modelName
    ) {
        StringBuilder sb = new StringBuilder();

        if (objectionAlert != null && !objectionAlert.isBlank()) {
            sb.append("> **Özerk İlke Uyarısı (Autonomy Policy):** ").append(objectionAlert).append("\n\n");
        }

        sb.append("**").append(personaName).append("** *(").append(personaRole).append(" · Ruh Hali: ").append(moodSummary).append(")* olarak yanıtlıyorum:\n\n");

        if (!memories.isEmpty()) {
            sb.append("### Kalıcı Hafıza Bağlamım\n");
            sb.append("Beyin (`").append(modelName).append("`) değişse bile yerel hafızamdaki şu kayıtları hatırlıyorum:\n");
            int count = Math.min(3, memories.size());
            for (int i = 0; i < count; i++) {
                sb.append("- *\"").append(memories.get(i)).append("\"*\n");
            }
            sb.append("\n");
        } else {
            sb.append("*(Not: Şu an bu konuyla eşleşen aktif bir anı kaydım bulunmuyor veya hafızam temizlenmiş durumda.)*\n\n");
        }

        if (!opinions.isEmpty()) {
            sb.append("### Savunduğum Mimari Görüş\n");
            sb.append("- ").append(opinions.get(0)).append("\n\n");
        }

        sb.append("### Analiz ve Yanıt\n");
        if (userText.contains("```") || userText.contains("class ") || userText.contains("interface ")) {
            sb.append("Paylaştığın kod/mimari girdisini inceledim. **Nesne Tabanlı Programlama (OOP)** ve **CRC** standartları açısından değerlendirmem:\n\n");
            sb.append("1. **Polimorfizm & Soyutlama:** Çağrıcı servis (`ChatService`), somut sağlayıcı sınıfını bilmeden `LLMProvider` arayüzü üzerinden mesajlaşmalıdır.\n");
            sb.append("2. **Bileşim (Composition):** `Persona` varlığı; `Mood`, `Opinion` ve `Goal` nesnelerini bileşim yoluyla tuttuğu için sorumluluklar temiz biçimde ayrılmıştır.\n\n");
            sb.append("```java\n");
            sb.append("// Beyin Nakli: Sağlayıcı değişse bile Persona kimliği ve hafızası korunur\n");
            sb.append("String systemContext = promptBuilder.buildSystemContext(activePersona, relevantMemories, userPrompt);\n");
            sb.append("ChatRequest request = ChatRequest.builder()\n");
            sb.append("    .model(activeBrain.getProfile().getDefaultModel())\n");
            sb.append("    .systemContext(systemContext)\n");
            sb.append("    .messages(conversation.getMessages())\n");
            sb.append("    .build();\n");
            sb.append("```\n");
        } else {
            String preview = userText.length() > 140 ? userText.substring(0, 140) + "..." : userText;
            sb.append("Girdin (*\"").append(preview.replace("\n", " ")).append("\"*) doğrultusunda değerlendirmem:\n\n");
            sb.append("- **Kişi Kalır, Model Değişir:** Şu anda üst çubuktan sağlayıcıyı `LM Studio`, `Ollama`, `DeepSeek`, `Anthropic` veya `Mock` arasında değiştirebilirsin; kimliğim, değerlerim ve yukarıda referans verdiğim anılarım kesintisiz devam eder.\n");
            sb.append("- Sağdaki **İç Ses (Inner Voice)** panelinden anılarımı düzenleyebilir, silebilir veya **Yansıma Başlat** butonuyla bu sohbetten yeni çıkarımlar üretmemi sağlayabilirsin.");
        }

        return sb.toString();
    }

    private String buildSimulatedReflectionJson(String conversationDump) {
        String extractedFact = "Kullanıcı ile mimari tasarım, polimorfizm ve kalıcı persona varlığı üzerine verimli bir oturum gerçekleştirildi.";
        for (String line : conversationDump.split("\n")) {
            String trimmed = line.trim();
            if (trimmed.startsWith("USER:")) {
                String content = trimmed.substring(5).trim();
                if (content.length() >= 8) {
                    extractedFact = "Kullanıcı oturumda şu konuyu vurguladı: " + (content.length() > 110 ? content.substring(0, 110) + "..." : content);
                }
            }
        }
        String escapedFact = extractedFact.replace("\"", "\\\"");
        return "{\n"
            + "  \"journal\": \"Oturum sonunda kullanıcının mühendislik yaklaşımını analiz ettim ve hafızama yeni bir bağlam kaydı ekledim.\",\n"
            + "  \"moodDelta\": {\n"
            + "    \"valenceDelta\": 0.04,\n"
            + "    \"energyDelta\": 0.03,\n"
            + "    \"trustDelta\": 0.05,\n"
            + "    \"curiosityDelta\": 0.04,\n"
            + "    \"statusSummary\": \"Sinerjik, Odaklı ve Evrilmiş\"\n"
            + "  },\n"
            + "  \"newMemories\": [\n"
            + "    {\n"
            + "      \"type\": \"USER_FACT\",\n"
            + "      \"content\": \"" + escapedFact + "\",\n"
            + "      \"importance\": 0.88,\n"
            + "      \"tags\": [\"oturum-yansıması\", \"kullanıcı-tercihi\", \"mimari\"]\n"
            + "    }\n"
            + "  ],\n"
            + "  \"updatedOpinions\": [\n"
            + "    {\n"
            + "      \"topic\": \"Kalıcı Persona ve Beyin Nakli\",\n"
            + "      \"stance\": \"Kimlik ve hafızanın modelden ayrılması, çoklu sağlayıcı sistemlerde en tutarlı deneyimi sağlar.\",\n"
            + "      \"confidence\": 0.97,\n"
            + "      \"rationale\": \"Son oturumdaki etkileşimlerle doğrulandı.\"\n"
            + "    }\n"
            + "  ]\n"
            + "}";
    }

    private static String extractLastUserMessage(ChatRequest request) {
        List<ChatMessage> msgs = request.getMessages();
        for (int i = msgs.size() - 1; i >= 0; i--) {
            if (!msgs.get(i).getContent().isBlank()) {
                return msgs.get(i).getContent();
            }
        }
        return "Merhaba";
    }

    private static String extractSingle(Pattern pattern, String text, String fallback) {
        Matcher m = pattern.matcher(text);
        if (m.find()) {
            return m.group(1).trim();
        }
        return fallback;
    }

    private static List<String> extractAll(Pattern pattern, String text) {
        List<String> list = new ArrayList<>();
        Matcher m = pattern.matcher(text);
        while (m.find()) {
            list.add(m.group(1).trim());
        }
        return list;
    }

    private static List<String> extractAllOpinions(String text) {
        List<String> list = new ArrayList<>();
        Matcher m = OPINION_LINE_PATTERN.matcher(text);
        while (m.find()) {
            list.add(m.group(1).trim() + ": " + m.group(2).trim());
        }
        return list;
    }
}
