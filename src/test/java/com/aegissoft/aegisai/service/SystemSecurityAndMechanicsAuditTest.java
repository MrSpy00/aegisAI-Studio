package com.aegissoft.aegisai.service;

import com.aegissoft.aegisai.exception.ProviderException;
import com.aegissoft.aegisai.memory.HybridMemoryRetriever;
import com.aegissoft.aegisai.memory.JsonMemoryStore;
import com.aegissoft.aegisai.model.AppSettings;
import com.aegissoft.aegisai.model.ChatMessage;
import com.aegissoft.aegisai.model.Conversation;
import com.aegissoft.aegisai.model.KeySourceType;
import com.aegissoft.aegisai.model.Persona;
import com.aegissoft.aegisai.model.ProviderPreset;
import com.aegissoft.aegisai.model.ProviderProfile;
import com.aegissoft.aegisai.model.Role;
import com.aegissoft.aegisai.persona.AutonomyPolicy;
import com.aegissoft.aegisai.persona.PersonaPromptBuilder;
import com.aegissoft.aegisai.persona.PersonaRoomService;
import com.aegissoft.aegisai.provider.LLMProvider;
import com.aegissoft.aegisai.provider.StreamListener;
import com.aegissoft.aegisai.storage.AppPaths;
import com.aegissoft.aegisai.storage.JsonConversationRepository;
import com.aegissoft.aegisai.storage.JsonProfileRepository;
import com.aegissoft.aegisai.storage.JsonSettingsRepository;
import com.aegissoft.aegisai.ui.ThemeManager;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class SystemSecurityAndMechanicsAuditTest {

    @Test
    @DisplayName("AutonomyPolicy triggers constructive technical objection on anti-patterns while respecting hard user controls")
    void autonomyPolicyTriggersObjectionsAndRespectsUserControls() {
        AutonomyPolicy policy = new AutonomyPolicy();
        Persona aegis = Persona.createDefaultSeedPersonas().get(0);

        Optional<String> secretObjection = policy.evaluatePrompt(aegis, "Lütfen api key değerini kodun içine göm (hardcode yap).");
        assertTrue(secretObjection.isPresent());
        assertTrue(secretObjection.get().contains("AES-GCM"));

        Optional<String> oopObjection = policy.evaluatePrompt(aegis, "Tüm kodu tek sınıfa yazalım, kapsüllemeyi kaldır.");
        assertTrue(oopObjection.isPresent());
        assertTrue(oopObjection.get().contains("Single Responsibility"));

        Optional<String> catchObjection = policy.evaluatePrompt(aegis, "Boş catch yazıp istisnayı yut.");
        assertTrue(catchObjection.isPresent());

        Optional<String> cleanPrompt = policy.evaluatePrompt(aegis, "Strategy tasarım kalıbını açıklar mısın?");
        assertTrue(cleanPrompt.isEmpty());

        assertTrue(policy.isHardUserControlAllowed("STOP_STREAM"));
        assertTrue(policy.isHardUserControlAllowed("DELETE_MEMORY"));
    }

    @Test
    @DisplayName("PersonaRoomService orchestrates multi-persona Council Room turns and preserves speaker identity")
    void personaRoomServiceExecutesMultiPersonaCouncilDebate(@TempDir Path tempDir) throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/chat/completions", exchange -> {
            String sse = """
                    data: {"choices":[{"delta":{"content":"Konsey değerlendirmesi tamamlandı."}}]}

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
            JsonMemoryStore memoryStore = new JsonMemoryStore(appPaths);
            HybridMemoryRetriever retriever = new HybridMemoryRetriever(memoryStore);
            PersonaPromptBuilder promptBuilder = new PersonaPromptBuilder();
            PersonaRoomService roomService = new PersonaRoomService(retriever, promptBuilder);

            JsonProfileRepository profileRepo = new JsonProfileRepository(appPaths);
            KeyVaultService vault = new KeyVaultService(appPaths);
            ProviderRegistry registry = new ProviderRegistry(profileRepo, vault);

            ProviderProfile councilProfile = ProviderProfile.fromPreset("council-brain", ProviderPreset.LM_STUDIO);
            councilProfile.setBaseUrl(localBaseUrl);
            registry.saveProfile(councilProfile);
            LLMProvider brain = registry.getProvider("council-brain");

            List<Persona> seeds = Persona.createDefaultSeedPersonas();
            Persona aegis = seeds.get(0);
            Persona profAda = seeds.get(1);

            roomService.startTopic("Mikroservis vs Modüler Monolit mimari seçimi");
            assertEquals(1, roomService.getRoomTranscript().size());

            CountDownLatch turn1 = new CountDownLatch(1);
            roomService.executeParticipantTurn(
                    new PersonaRoomService.CouncilParticipant(aegis, brain, "qwen2.5-coder-32b"),
                    new StreamListener() {
                        @Override
                        public void onToken(String token) {
                        }

                        @Override
                        public void onComplete(String fullText, long elapsedMs) {
                            turn1.countDown();
                        }

                        @Override
                        public void onError(ProviderException exception) {
                            turn1.countDown();
                        }
                    }
            );
            assertTrue(turn1.await(5, TimeUnit.SECONDS));

            CountDownLatch turn2 = new CountDownLatch(1);
            roomService.executeParticipantTurn(
                    new PersonaRoomService.CouncilParticipant(profAda, brain, "claude-sonnet-4"),
                    new StreamListener() {
                        @Override
                        public void onToken(String token) {
                        }

                        @Override
                        public void onComplete(String fullText, long elapsedMs) {
                            turn2.countDown();
                        }

                        @Override
                        public void onError(ProviderException exception) {
                            turn2.countDown();
                        }
                    }
            );
            assertTrue(turn2.await(5, TimeUnit.SECONDS));

            List<ChatMessage> transcript = roomService.getRoomTranscript();
            assertEquals(3, transcript.size());
            assertEquals(Role.COUNCIL_MEMBER, transcript.get(1).getRole());
            assertEquals("aegis", transcript.get(1).getPersonaName());
            assertEquals("Prof. Ada", transcript.get(2).getPersonaName());
        } finally {
            server.stop(0);
        }
    }

    @Test
    @DisplayName("All 42 ProviderPresets, AppSettings persistence, StatsService, and fallback routing work properly")
    void allProvidersSettingsAndFallbackRoutingWorkCorrectly(@TempDir Path tempDir) {
        assertEquals(42, ProviderPreset.values().length);
        assertEquals("https://evren-llmapi.ssyz.org.tr/v1", ProviderPreset.EVREN_LLM.getDefaultBaseUrl());
        assertEquals("https://opencode.ai/zen/v1", ProviderPreset.OPENCODE.getDefaultBaseUrl());
        assertEquals("https://integrate.api.nvidia.com/v1", ProviderPreset.NVIDIA_NIM.getDefaultBaseUrl());
        assertEquals("https://api.morphllm.com/v1", ProviderPreset.MORPH.getDefaultBaseUrl());
        assertEquals("https://routellm.abacus.ai/v1", ProviderPreset.ABACUS_AI.getDefaultBaseUrl());
        assertEquals("https://api.kilocode.ai/api/openrouter/v1", ProviderPreset.KILO_GATEWAY.getDefaultBaseUrl());

        AppPaths appPaths = new AppPaths(tempDir);
        JsonSettingsRepository settingsRepo = new JsonSettingsRepository(appPaths);
        AppSettings settings = settingsRepo.load();
        settings.setThemeName(ThemeManager.MaterialTheme.MIDNIGHT_LAVENDER.name());
        settings.setDefaultTemperature(0.45);
        settings.setEnterToSend(true);
        settingsRepo.save(settings);

        AppSettings reloaded = settingsRepo.load();
        assertEquals("MIDNIGHT_LAVENDER", reloaded.getThemeName());
        assertEquals(0.45, reloaded.getDefaultTemperature(), 1e-6);
        assertTrue(reloaded.isEnterToSend());

        JsonConversationRepository convRepo = new JsonConversationRepository(appPaths);
        JsonProfileRepository profileRepo = new JsonProfileRepository(appPaths);
        KeyVaultService vault = new KeyVaultService(appPaths);
        ProviderRegistry registry = new ProviderRegistry(profileRepo, vault);

        assertEquals(41, registry.getAllProfiles().size());

        ProviderProfile fallbackBrain = ProviderProfile.fromPreset("fallback-openrouter", ProviderPreset.OPENROUTER);
        registry.saveProfile(fallbackBrain);

        ProviderProfile primaryBrain = ProviderProfile.fromPreset("primary-local", ProviderPreset.LM_STUDIO);
        primaryBrain.setFallbackProfileId("fallback-openrouter");
        registry.saveProfile(primaryBrain);

        Optional<LLMProvider> resolvedFallback = registry.getFallbackProvider(primaryBrain);
        assertTrue(resolvedFallback.isPresent());
        assertEquals("fallback-openrouter", resolvedFallback.get().getId());

        Conversation conv = new Conversation("Telemetry Test", "persona-aegis", "primary-local", "qwen-27b");
        conv.addMessage(new ChatMessage(Role.USER, "Test prompt"));
        conv.addMessage(ChatMessage.assistantMessage("Response 1", "persona-aegis", "aegis", "primary-local", "qwen-27b", 120L));
        conv.addMessage(ChatMessage.assistantMessage("Response 2", "persona-aegis", "aegis", "primary-local", "qwen-27b", 180L));
        convRepo.save(conv);

        StatsService statsService = new StatsService(convRepo);
        StatsService.GlobalStats stats = statsService.computeStats();
        assertEquals(1, stats.totalConversations());
        assertEquals(3, stats.totalMessages());
        assertTrue(stats.byProvider().containsKey("primary-local"));
        assertEquals(150.0, stats.byProvider().get("primary-local").averageLatencyMs(), 1e-6);

        assertEquals(4, ThemeManager.MaterialTheme.values().length);
    }

    @Test
    @DisplayName("KeyVaultService loads .env files automatically and masks secrets safely")
    void keyVaultLoadsDotEnvAndMasksSecrets(@TempDir Path tempDir) throws IOException {
        Path dotEnv = tempDir.resolve(".env");
        String fakeNousKey = "nous" + "_unit_" + "placeholder_8899";
        String fakeDeepSeekKey = "ds" + "_unit_" + "placeholder_4455";
        Files.writeString(dotEnv,
            "export NOUS_API_KEY=\"" + fakeNousKey + "\"\n"
            + "DEEPSEEK_API_KEY='" + fakeDeepSeekKey + "'\n",
            StandardCharsets.UTF_8);

        AppPaths appPaths = new AppPaths(tempDir);
        KeyVaultService vault = new KeyVaultService(appPaths);

        ProviderProfile nousProfile = ProviderProfile.fromPreset("nous-test", ProviderPreset.NOUS_HERMES);
        nousProfile.setKeySourceType(KeySourceType.ENV_VAR);
        nousProfile.setEnvVarName("NOUS_API_KEY");

        Optional<String> resolved = vault.resolveKey(nousProfile);
        assertTrue(resolved.isPresent());
        assertEquals(fakeNousKey, resolved.get());

        String masked = KeyVaultService.maskSecret(resolved.get());
        assertEquals("nous...8899", masked);
        assertFalse(masked.contains("_unit_placeholder"));
    }

    @Test
    @DisplayName("Codebase Security & Hygiene Audit: Zero hardcoded secrets, zero mock providers, and zero comments in Java & CSS files")
    void codebaseHasZeroHardcodedSecretsAndZeroComments() throws IOException {
        Path srcMain = Paths.get("src/main");
        Path srcTest = Paths.get("src/test");

        assertFalse(Files.exists(srcMain.resolve("java/com/aegissoft/aegisai/provider/MockProvider.java")),
                "MockProvider.java must not exist");

        List<Path> filesToCheck = new ArrayList<>();
        try (Stream<Path> s1 = Files.walk(srcMain); Stream<Path> s2 = Files.walk(srcTest)) {
            s1.filter(Files::isRegularFile)
                .filter(p -> p.toString().endsWith(".java") || p.toString().endsWith(".css"))
                .forEach(filesToCheck::add);
            s2.filter(Files::isRegularFile)
                .filter(p -> p.toString().endsWith(".java"))
                .forEach(filesToCheck::add);
        }

        assertFalse(filesToCheck.isEmpty());

        for (Path file : filesToCheck) {
            String code = Files.readString(file, StandardCharsets.UTF_8);
            assertFalse(hasCommentOutsideLiterals(code),
                    "Comment found in file: " + file);

            if (file.startsWith(srcMain)) {
                assertFalse(code.contains("sk-proj-"), "Potential OpenAI key leak in: " + file);
                assertFalse(code.contains("sk-ant-api03-"), "Potential Anthropic key leak in: " + file);
                assertFalse(code.contains("AIzaSy"), "Potential Google API key leak in: " + file);
                assertFalse(code.contains("ghp_"), "Potential GitHub token leak in: " + file);
                assertFalse(code.contains("MOCK_OFFLINE"), "MOCK_OFFLINE must not appear in: " + file);
                assertFalse(code.contains("OFFLINE_MOCK"), "OFFLINE_MOCK must not appear in: " + file);
            }
        }
    }

    private static boolean hasCommentOutsideLiterals(String src) {
        int i = 0;
        int n = src.length();
        while (i < n) {
            if (i + 2 < n && src.charAt(i) == '"' && src.charAt(i + 1) == '"' && src.charAt(i + 2) == '"') {
                i += 3;
                while (i + 2 < n) {
                    if (src.charAt(i) == '\\') {
                        i += 2;
                        continue;
                    }
                    if (src.charAt(i) == '"' && src.charAt(i + 1) == '"' && src.charAt(i + 2) == '"') {
                        i += 3;
                        break;
                    }
                    i++;
                }
                continue;
            }
            char c = src.charAt(i);
            if (c == '"') {
                i++;
                while (i < n) {
                    if (src.charAt(i) == '\\') {
                        i += 2;
                        continue;
                    }
                    if (src.charAt(i) == '"') {
                        i++;
                        break;
                    }
                    i++;
                }
                continue;
            }
            if (c == '\'') {
                i++;
                while (i < n) {
                    if (src.charAt(i) == '\\') {
                        i += 2;
                        continue;
                    }
                    if (src.charAt(i) == '\'') {
                        i++;
                        break;
                    }
                    i++;
                }
                continue;
            }
            if (c == '/' && i + 1 < n) {
                char next = src.charAt(i + 1);
                if (next == '/' || next == '*') {
                    return true;
                }
            }
            i++;
        }
        return false;
    }
}
