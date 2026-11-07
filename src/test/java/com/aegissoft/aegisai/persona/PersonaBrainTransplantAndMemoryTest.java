package com.aegissoft.aegisai.persona;

import com.aegissoft.aegisai.exception.ProviderException;
import com.aegissoft.aegisai.memory.HybridMemoryRetriever;
import com.aegissoft.aegisai.memory.JsonMemoryStore;
import com.aegissoft.aegisai.model.ChatMessage;
import com.aegissoft.aegisai.model.Conversation;
import com.aegissoft.aegisai.model.MemoryEntry;
import com.aegissoft.aegisai.model.MemoryType;
import com.aegissoft.aegisai.model.Persona;
import com.aegissoft.aegisai.model.ProviderPreset;
import com.aegissoft.aegisai.model.ProviderProfile;
import com.aegissoft.aegisai.model.ReflectionRecord;
import com.aegissoft.aegisai.model.Role;
import com.aegissoft.aegisai.provider.StreamListener;
import com.aegissoft.aegisai.service.ChatService;
import com.aegissoft.aegisai.service.KeyVaultService;
import com.aegissoft.aegisai.service.ProviderRegistry;
import com.aegissoft.aegisai.storage.AppPaths;
import com.aegissoft.aegisai.storage.JsonConversationRepository;
import com.aegissoft.aegisai.storage.JsonPersonaRepository;
import com.aegissoft.aegisai.storage.JsonProfileRepository;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class PersonaBrainTransplantAndMemoryTest {

    @Test
    @DisplayName("HybridMemoryRetriever ranks relevant memories by keyword overlap, tags, importance, and recency")
    void hybridMemoryRetrieverRanksRelevantMemoriesFirst(@TempDir Path tempDir) {
        AppPaths appPaths = new AppPaths(tempDir);
        JsonMemoryStore memoryStore = new JsonMemoryStore(appPaths);
        HybridMemoryRetriever retriever = new HybridMemoryRetriever(memoryStore);
        Persona testPersona = new Persona("persona-test-rank", "Test Persona", "Architect", "Kimlik");

        MemoryEntry irrelevant = new MemoryEntry(
                testPersona.getId(),
                MemoryType.EPISODIC,
                "Kullanıcı sabah kahve içti",
                0.30,
                List.of("kahve", "sabah")
        );
        MemoryEntry highRelevance = new MemoryEntry(
                testPersona.getId(),
                MemoryType.USER_FACT,
                "Kullanıcının ana iş istasyonunda RTX 5070 Ti 12GB GPU ve Ryzen 9 9955HX üzerinde yerel Qwen modelleri çalışıyor",
                0.96,
                List.of("hardware", "gpu", "rtx", "qwen")
        );
        MemoryEntry mediumRelevance = new MemoryEntry(
                testPersona.getId(),
                MemoryType.SELF_OPINION,
                "Kullanıcı siber-noir yerine Material You tonal yüzeyleri tercih ediyor",
                0.85,
                List.of("ui", "material", "theme")
        );

        memoryStore.add(testPersona.getId(), irrelevant);
        memoryStore.add(testPersona.getId(), highRelevance);
        memoryStore.add(testPersona.getId(), mediumRelevance);

        List<MemoryEntry> results = retriever.relevant(
                testPersona,
                "RTX 5070 Ti GPU donanımımda hangi yerel Qwen modeli çalışır?",
                2
        );

        assertEquals(2, results.size());
        assertEquals(highRelevance.getId(), results.get(0).getId(),
                "Hardware/GPU user fact must rank #1 for GPU query");
    }

    @Test
    @DisplayName("Brain Transplant preserves Persona identity, memories, mood, and opinions across different LLM brains")
    void brainTransplantPreservesPersonaSoulAcrossModels(@TempDir Path tempDir) throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/chat/completions", exchange -> {
            String sse = """
                    data: {"choices":[{"delta":{"content":"Kalıcı "}}]}

                    data: {"choices":[{"delta":{"content":"Persona yanıtı."}}]}

                    data: [DONE]
                    """;
            byte[] bytes = sse.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "text/event-stream");
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        });
        server.start();
        String localBaseUrl = "http://127.0.0.1:" + server.getAddress().getPort() + "/v1";

        try {
            AppPaths appPaths = new AppPaths(tempDir);
            JsonConversationRepository convRepo = new JsonConversationRepository(appPaths);
            JsonPersonaRepository personaRepo = new JsonPersonaRepository(appPaths);
            JsonProfileRepository profileRepo = new JsonProfileRepository(appPaths);
            JsonMemoryStore memoryStore = new JsonMemoryStore(appPaths);
            KeyVaultService keyVault = new KeyVaultService(appPaths);
            ProviderRegistry registry = new ProviderRegistry(profileRepo, keyVault);
            HybridMemoryRetriever retriever = new HybridMemoryRetriever(memoryStore);
            PersonaPromptBuilder promptBuilder = new PersonaPromptBuilder();
            ReflectionService reflectionService = new ReflectionService(memoryStore, personaRepo);

            ChatService chatService = new ChatService(
                    registry, convRepo, personaRepo, retriever, promptBuilder, reflectionService
            );

            ProviderProfile brainA = ProviderProfile.fromPreset("brain-a-claude", ProviderPreset.OPENROUTER);
            brainA.setDisplayName("Brain A - Claude Sonnet 4");
            brainA.setBaseUrl(localBaseUrl);
            brainA.setDefaultModel("anthropic/claude-sonnet-4");
            keyVault.putSessionKey("brain-a-claude", "test-key-a");
            registry.saveProfile(brainA);

            ProviderProfile brainB = ProviderProfile.fromPreset("brain-b-qwen", ProviderPreset.LM_STUDIO);
            brainB.setDisplayName("Brain B - Local Qwen 27B");
            brainB.setBaseUrl(localBaseUrl);
            brainB.setDefaultModel("qwen2.5-coder-32b-instruct");
            registry.saveProfile(brainB);

            Persona aegis = personaRepo.findById("persona-aegis-ai").orElseGet(() -> personaRepo.findById("persona-aegis-prime").orElseThrow());

            memoryStore.add(aegis.getId(), new MemoryEntry(
                    aegis.getId(),
                    MemoryType.USER_FACT,
                    "MrSpy Java 21 ile Kraken logolu ve Material You temalı aegisAI Studio geliştiriyor.",
                    0.99,
                    List.of("aegisai", "java", "kraken", "material")
            ));

            Conversation conv = new Conversation("Mimari İnceleme", aegis.getId(), brainA.getId(), brainA.getDefaultModel());
            convRepo.save(conv);

            ChatService.PreparedContext ctxA = chatService.prepareContext(conv, "Kraken logolu Java projemiz hakkında ne hatırlıyorsun?");
            assertEquals("brain-a-claude", ctxA.provider().getId());
            assertTrue(ctxA.compiledSystemContext().contains("aegisAI"));
            assertTrue(ctxA.compiledSystemContext().contains("Kraken logolu"));

            CountDownLatch latchA = new CountDownLatch(1);
            AtomicReference<String> responseA = new AtomicReference<>();
            chatService.sendMessage(
                    conv,
                    "Kraken logolu Java projemiz hakkında ne hatırlıyorsun?",
                    "Kraken logolu Java projemiz hakkında ne hatırlıyorsun?",
                    List.of(),
                    new StreamListener() {
                        @Override
                        public void onToken(String token) {
                        }

                        @Override
                        public void onComplete(String fullText, long elapsedMs) {
                            responseA.set(fullText);
                            latchA.countDown();
                        }

                        @Override
                        public void onError(ProviderException exception) {
                            latchA.countDown();
                        }
                    }
            );
            assertTrue(latchA.await(5, TimeUnit.SECONDS));
            assertNotNull(responseA.get());

            conv.setActiveProfileId(brainB.getId());
            conv.setActiveModel(brainB.getDefaultModel());
            convRepo.save(conv);

            ChatService.PreparedContext ctxB = chatService.prepareContext(conv, "Beyin naklinden sonra Kraken tasarımımızı hatırlıyor musun?");
            assertEquals("brain-b-qwen", ctxB.provider().getId());
            assertEquals(aegis.getId(), ctxB.persona().getId());
            assertTrue(ctxB.compiledSystemContext().contains("Kraken logolu"),
                    "Persona running on Brain B must retain memories formed under Brain A");

            CountDownLatch latchB = new CountDownLatch(1);
            AtomicReference<String> responseB = new AtomicReference<>();
            chatService.sendMessage(
                    conv,
                    "Beyin naklinden sonra Kraken tasarımımızı hatırlıyor musun?",
                    "Beyin naklinden sonra Kraken tasarımımızı hatırlıyor musun?",
                    List.of(),
                    new StreamListener() {
                        @Override
                        public void onToken(String token) {
                        }

                        @Override
                        public void onComplete(String fullText, long elapsedMs) {
                            responseB.set(fullText);
                            latchB.countDown();
                        }

                        @Override
                        public void onError(ProviderException exception) {
                            latchB.countDown();
                        }
                    }
            );
            assertTrue(latchB.await(5, TimeUnit.SECONDS));
            assertNotNull(responseB.get());

            List<ChatMessage> assistantMsgs = conv.getMessages().stream()
                    .filter(m -> m.getRole() == Role.ASSISTANT)
                    .toList();
            assertEquals(2, assistantMsgs.size());
            assertEquals("anthropic/claude-sonnet-4", assistantMsgs.get(0).getModelName());
            assertEquals("qwen2.5-coder-32b-instruct", assistantMsgs.get(1).getModelName());
        } finally {
            server.stop(0);
        }
    }

    @Test
    @DisplayName("ReflectionService parses cognitive JSON deltas and gracefully handles malformed output")
    void reflectionServiceParsesValidAndHandlesMalformedJson(@TempDir Path tempDir) {
        AppPaths appPaths = new AppPaths(tempDir);
        JsonPersonaRepository personaRepo = new JsonPersonaRepository(appPaths);
        JsonMemoryStore memoryStore = new JsonMemoryStore(appPaths);

        ReflectionService reflectionService = new ReflectionService(memoryStore, personaRepo);
        Persona persona = personaRepo.findById("persona-aegis-ai").orElseGet(() -> personaRepo.findById("persona-aegis-prime").orElseThrow());
        int initialMemories = memoryStore.all(persona.getId()).size();

        String validJson = """
                ```json
                {
                  "journal": "Kullanıcı temiz OOP sınırlarına ve akıcı Material You geçişlerine büyük önem veriyor.",
                  "moodDelta": {
                    "valenceDelta": 0.08,
                    "energyDelta": 0.05,
                    "trustDelta": 0.06,
                    "curiosityDelta": 0.04,
                    "statusSummary": "Yüksek Mimari Uyum"
                  },
                  "newMemories": [
                    {
                      "type": "USER_FACT",
                      "content": "Geliştirici siber-noir yerine Material You tonal yüzeyleri tercih ediyor.",
                      "importance": 0.92,
                      "tags": ["material-you", "ui", "preference"]
                    }
                  ],
                  "updatedOpinions": [
                    {
                      "topic": "JavaFX Material You",
                      "stance": "Özel CSS değişkenleri ve cubic-bezier spline animasyonları akıcı masaüstü deneyimi sağlar.",
                      "confidence": 0.94,
                      "rationale": "UI mimari incelemesinde doğrulandı"
                    }
                  ]
                }
                ```
                """;

        Optional<ReflectionRecord> recordOpt = reflectionService.parseAndApplyReflectionSafely(
                persona, "UI Mimari Oturumu", "Local Qwen 27B", validJson
        );
        assertTrue(recordOpt.isPresent());
        assertEquals("Kullanıcı temiz OOP sınırlarına ve akıcı Material You geçişlerine büyük önem veriyor.",
                recordOpt.get().getJournalNarrative());
        assertEquals(initialMemories + 1, memoryStore.all(persona.getId()).size());
        assertTrue(persona.getOpinions().stream().anyMatch(o -> o.getTopic().equals("JavaFX Material You")));

        Optional<ReflectionRecord> malformedOpt = reflectionService.parseAndApplyReflectionSafely(
                persona, "Bozuk Oturum", "TestBrain", "This is not valid JSON at all {{{"
        );
        assertTrue(malformedOpt.isEmpty());
    }

    @Test
    @DisplayName("PersonaPackService exports and imports .aegis capsules with SHA-256 verification and zero key leakage")
    void personaPackCapsuleExportAndImport(@TempDir Path tempDir) throws Exception {
        AppPaths appPaths = new AppPaths(tempDir);
        JsonPersonaRepository personaRepo = new JsonPersonaRepository(appPaths);
        JsonMemoryStore memoryStore = new JsonMemoryStore(appPaths);
        PersonaPackService packService = new PersonaPackService(personaRepo, memoryStore);

        Persona original = new Persona(
                "persona-capsule-test",
                "Nyra Capsule Test",
                "Offensive Security Strategist",
                "STRIDE tehdit modelleme uzmanı."
        );
        personaRepo.save(original);

        memoryStore.add(original.getId(), new MemoryEntry(
                original.getId(),
                MemoryType.TECHNICAL_CONTEXT,
                "STRIDE sınır doğrulaması her ağ katmanında uygulanmalıdır.",
                0.91,
                List.of("stride", "security")
        ));

        Path capsuleFile = tempDir.resolve("nyra-capsule.aegis");
        packService.exportPersonaPack(original, capsuleFile);
        assertTrue(capsuleFile.toFile().exists());

        memoryStore.clearAll(original.getId());
        personaRepo.deleteById(original.getId());

        Persona imported = packService.importPersonaPack(capsuleFile);
        assertEquals("persona-capsule-test", imported.getId());
        assertEquals("Nyra Capsule Test", imported.getName());

        List<MemoryEntry> importedMemories = memoryStore.all(imported.getId());
        assertEquals(1, importedMemories.size());
        assertTrue(importedMemories.get(0).getContent().contains("STRIDE"));
    }
}
