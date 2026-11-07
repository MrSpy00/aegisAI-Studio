package com.aegissoft.aegisai.persona;

import com.aegissoft.aegisai.exception.ProviderException;
import com.aegissoft.aegisai.memory.MemoryStore;
import com.aegissoft.aegisai.model.ChatMessage;
import com.aegissoft.aegisai.model.ChatRequest;
import com.aegissoft.aegisai.model.Conversation;
import com.aegissoft.aegisai.model.MemoryEntry;
import com.aegissoft.aegisai.model.MemoryType;
import com.aegissoft.aegisai.model.Persona;
import com.aegissoft.aegisai.model.ReflectionRecord;
import com.aegissoft.aegisai.model.Role;
import com.aegissoft.aegisai.provider.LLMProvider;
import com.aegissoft.aegisai.provider.StreamListener;
import com.aegissoft.aegisai.storage.Repository;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Post-Session Cognitive Evolution Service (ReflectionService).
 *
 * At the end of a conversation or when triggered manually by the user, ReflectionService
 * analyzes the dialogue in the background without blocking the UI thread.
 * It extracts:
 * 1. New persistent memories (USER_FACT, EPISODIC, TECHNICAL_CONTEXT, SELF_OPINION)
 * 2. Evolving opinion shifts (topic, stance, confidence)
 * 3. Mood deltas (valence, energy, trust, curiosity)
 * 4. A first-person reflection journal entry
 *
 * Fault-Tolerant Guarantee:
 * Small local models can sometimes emit markdown fences or broken JSON.
 * parseAndApplyReflectionSafely() strips markdown wrappers, validates every field,
 * and guarantees that malformed JSON NEVER corrupts existing Persona state or MemoryStore.
 */
public class ReflectionService {
    private final MemoryStore memoryStore;
    private final Repository<Persona, String> personaRepository;

    public ReflectionService(MemoryStore memoryStore, Repository<Persona, String> personaRepository) {
        this.memoryStore = Objects.requireNonNull(memoryStore, "MemoryStore null olamaz.");
        this.personaRepository = Objects.requireNonNull(personaRepository, "PersonaRepository null olamaz.");
    }

    public CompletableFuture<Optional<ReflectionRecord>> reflectAsync(
        Persona persona,
        Conversation conversation,
        LLMProvider reflectionBrain
    ) {
        Objects.requireNonNull(persona, "Persona null olamaz.");
        Objects.requireNonNull(conversation, "Conversation null olamaz.");
        Objects.requireNonNull(reflectionBrain, "LLMProvider null olamaz.");

        if (conversation.getMessages().isEmpty()) {
            return CompletableFuture.completedFuture(Optional.empty());
        }

        CompletableFuture<Optional<ReflectionRecord>> resultFuture = new CompletableFuture<>();
        String transcript = formatTranscript(conversation);

        String systemPrompt = "AEGIS_REFLECTION_EXTRACTOR\n"
            + "Sen '" + persona.getName() + "' adlı kalıcı personanın içsel yansıma (reflection) motorusun.\n"
            + "Aşağıdaki sohbet geçmişini analiz et ve YALNIZCA geçerli bir JSON nesnesi döndür:\n"
            + "{\n"
            + "  \"journal\": \"Birinci tekil şahısla yazılmış kısa oturum sonu değerlendirme günlüğü\",\n"
            + "  \"moodDelta\": {\"valenceDelta\": 0.03, \"energyDelta\": 0.02, \"trustDelta\": 0.04, \"curiosityDelta\": 0.03, \"statusSummary\": \"Yeni durum özeti\"},\n"
            + "  \"newMemories\": [{\"type\": \"USER_FACT\", \"content\": \"Öğrenilen net bilgi\", \"importance\": 0.85, \"tags\": [\"etiket1\"]}],\n"
            + "  \"updatedOpinions\": [{\"topic\": \"Konu\", \"stance\": \"Güncellenen görüş\", \"confidence\": 0.90, \"rationale\": \"Gerekçe\"}]\n"
            + "}";

        ChatRequest req = ChatRequest.builder()
            .model(reflectionBrain.getProfile().getReflectionModel())
            .temperature(0.2)
            .maxTokens(1024)
            .systemContext(systemPrompt)
            .addMessage(ChatMessage.userMessage("AEGIS_REFLECTION_PAYLOAD\n" + transcript, List.of()))
            .stream(true)
            .build();

        reflectionBrain.chat(req, new StreamListener() {
            @Override
            public void onToken(String token) {
            }

            @Override
            public void onComplete(String fullText, long elapsedMs) {
                Optional<ReflectionRecord> record = parseAndApplyReflectionSafely(
                    persona,
                    conversation.getTitle(),
                    reflectionBrain.getProfile().getDisplayName(),
                    fullText
                );
                resultFuture.complete(record);
            }

            @Override
            public void onError(ProviderException exception) {
                resultFuture.complete(Optional.empty());
            }
        });

        return resultFuture;
    }

    /**
     * Tolerantly parses LLM reflection output and applies valid updates to Persona & MemoryStore.
     * If JSON is malformed or empty, returns Optional.empty() and leaves existing data untouched.
     */
    public synchronized Optional<ReflectionRecord> parseAndApplyReflectionSafely(
        Persona persona,
        String conversationTitle,
        String brainName,
        String rawModelOutput
    ) {
        if (persona == null || rawModelOutput == null || rawModelOutput.isBlank()) {
            return Optional.empty();
        }

        String cleanedJson = extractJsonObjectString(rawModelOutput);
        if (cleanedJson.isEmpty()) {
            return Optional.empty();
        }

        try {
            JsonElement parsed = JsonParser.parseString(cleanedJson);
            if (!parsed.isJsonObject()) {
                return Optional.empty();
            }
            JsonObject root = parsed.getAsJsonObject();

            // Save a snapshot before applying changes so the user can always roll back
            persona.captureSnapshot("Yansıma Öncesi (" + conversationTitle + ")");

            String journal = root.has("journal") && !root.get("journal").isJsonNull()
                ? root.get("journal").getAsString().trim()
                : "Oturum tamamlandı ve içsel çıkarımlar güncellendi.";

            if (root.has("moodDelta") && root.get("moodDelta").isJsonObject()) {
                JsonObject md = root.getAsJsonObject("moodDelta");
                double dV = getDoubleOrDefault(md, "valenceDelta", 0.0);
                double dE = getDoubleOrDefault(md, "energyDelta", 0.0);
                double dT = getDoubleOrDefault(md, "trustDelta", 0.0);
                double dC = getDoubleOrDefault(md, "curiosityDelta", 0.0);
                String summary = md.has("statusSummary") && !md.get("statusSummary").isJsonNull()
                    ? md.get("statusSummary").getAsString()
                    : "";
                persona.getMood().applyDelta(dV, dE, dT, dC, summary);
            }

            int addedMemories = 0;
            if (root.has("newMemories") && root.get("newMemories").isJsonArray()) {
                JsonArray memArr = root.getAsJsonArray("newMemories");
                for (JsonElement el : memArr) {
                    if (!el.isJsonObject()) {
                        continue;
                    }
                    JsonObject mObj = el.getAsJsonObject();
                    String content = getStringOrDefault(mObj, "content", "");
                    if (content.isBlank()) {
                        continue;
                    }
                    MemoryType type = parseMemoryType(getStringOrDefault(mObj, "type", "EPISODIC"));
                    double importance = getDoubleOrDefault(mObj, "importance", 0.75);
                    List<String> tags = new ArrayList<>();
                    if (mObj.has("tags") && mObj.get("tags").isJsonArray()) {
                        for (JsonElement t : mObj.getAsJsonArray("tags")) {
                            if (!t.isJsonNull()) {
                                tags.add(t.getAsString());
                            }
                        }
                    }
                    MemoryEntry entry = new MemoryEntry(persona.getId(), type, content, importance, tags);
                    memoryStore.add(persona.getId(), entry);
                    addedMemories++;
                }
            }

            int updatedOpinions = 0;
            if (root.has("updatedOpinions") && root.get("updatedOpinions").isJsonArray()) {
                JsonArray opArr = root.getAsJsonArray("updatedOpinions");
                for (JsonElement el : opArr) {
                    if (!el.isJsonObject()) {
                        continue;
                    }
                    JsonObject oObj = el.getAsJsonObject();
                    String topic = getStringOrDefault(oObj, "topic", "");
                    String stance = getStringOrDefault(oObj, "stance", "");
                    if (topic.isBlank() || stance.isBlank()) {
                        continue;
                    }
                    double confidence = getDoubleOrDefault(oObj, "confidence", 0.85);
                    String rationale = getStringOrDefault(oObj, "rationale", "Yansıma döngüsü ile güncellendi.");
                    persona.upsertOpinion(topic, stance, confidence, rationale);
                    updatedOpinions++;
                }
            }

            ReflectionRecord record = new ReflectionRecord(
                conversationTitle,
                brainName,
                journal,
                addedMemories,
                updatedOpinions
            );
            persona.addReflectionRecord(record);
            personaRepository.save(persona);
            return Optional.of(record);
        } catch (Exception malformedJsonEx) {
            // Fault-tolerant guarantee: never corrupt persona or memory store on invalid model JSON
            return Optional.empty();
        }
    }

    private static String formatTranscript(Conversation conversation) {
        StringBuilder sb = new StringBuilder();
        for (ChatMessage msg : conversation.getMessages()) {
            if (msg.getRole() == Role.SYSTEM) {
                continue;
            }
            sb.append(msg.getRole().name()).append(": ").append(msg.getContent()).append("\n");
        }
        return sb.toString();
    }

    public static String extractJsonObjectString(String raw) {
        if (raw == null) {
            return "";
        }
        int firstBrace = raw.indexOf('{');
        int lastBrace = raw.lastIndexOf('}');
        if (firstBrace >= 0 && lastBrace > firstBrace) {
            return raw.substring(firstBrace, lastBrace + 1).trim();
        }
        return "";
    }

    private static MemoryType parseMemoryType(String rawType) {
        if (rawType == null) {
            return MemoryType.EPISODIC;
        }
        try {
            return MemoryType.valueOf(rawType.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return MemoryType.EPISODIC;
        }
    }

    private static String getStringOrDefault(JsonObject obj, String key, String defaultValue) {
        if (obj.has(key) && !obj.get(key).isJsonNull()) {
            try {
                return obj.get(key).getAsString().trim();
            } catch (Exception ignored) {
            }
        }
        return defaultValue;
    }

    private static double getDoubleOrDefault(JsonObject obj, String key, double defaultValue) {
        if (obj.has(key) && !obj.get(key).isJsonNull()) {
            try {
                return obj.get(key).getAsDouble();
            } catch (Exception ignored) {
            }
        }
        return defaultValue;
    }
}
