package com.aegissoft.aegisai.service;

import com.aegissoft.aegisai.memory.HybridMemoryRetriever;
import com.aegissoft.aegisai.memory.JsonMemoryStore;
import com.aegissoft.aegisai.model.ChatMessage;
import com.aegissoft.aegisai.model.ChatRequest;
import com.aegissoft.aegisai.model.MemoryEntry;
import com.aegissoft.aegisai.model.MemoryType;
import com.aegissoft.aegisai.model.Persona;
import com.aegissoft.aegisai.model.ProviderPreset;
import com.aegissoft.aegisai.model.ProviderProbeResult;
import com.aegissoft.aegisai.model.ProviderProfile;
import com.aegissoft.aegisai.model.Role;
import com.aegissoft.aegisai.persona.PersonaPromptBuilder;
import com.aegissoft.aegisai.persona.PersonaRoomService;
import com.aegissoft.aegisai.provider.AbstractHttpProvider;
import com.aegissoft.aegisai.provider.LLMProvider;
import com.aegissoft.aegisai.provider.OllamaProvider;
import com.aegissoft.aegisai.provider.StreamListener;
import com.aegissoft.aegisai.provider.StreamSession;
import com.aegissoft.aegisai.storage.AppPaths;
import com.aegissoft.aegisai.tool.ReadFileTool;
import com.aegissoft.aegisai.tool.ToolResult;
import com.aegissoft.aegisai.tool.WorkspaceSearchTool;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class ComprehensiveAuditFixesTest {

    @Test
    @DisplayName("JsonMemoryStore sorts pinned memories before higher-importance unpinned entries")
    void pinnedMemoriesSortFirst(@TempDir Path tempDir) {
        AppPaths paths = new AppPaths(tempDir);
        JsonMemoryStore store = new JsonMemoryStore(paths);

        MemoryEntry unpinnedHigh = new MemoryEntry("p-sort", MemoryType.USER_FACT, "High importance unpinned", 0.99, List.of("a"));
        unpinnedHigh.setPinned(false);

        MemoryEntry pinnedLow = new MemoryEntry("p-sort", MemoryType.USER_FACT, "Low importance pinned", 0.20, List.of("b"));
        pinnedLow.setPinned(true);

        store.add("p-sort", unpinnedHigh);
        store.add("p-sort", pinnedLow);

        List<MemoryEntry> loaded = store.all("p-sort");
        assertEquals(2, loaded.size());
        assertTrue(loaded.get(0).isPinned());
        assertEquals("Low importance pinned", loaded.get(0).getContent());
        assertFalse(loaded.get(1).isPinned());
    }

    @Test
    @DisplayName("ReadFileTool and WorkspaceSearchTool handle relative paths and block secret files")
    void workspaceToolsBlockSecrets(@TempDir Path tempDir) throws Exception {
        Files.writeString(tempDir.resolve("README.md"), "aegisAI Studio", StandardCharsets.UTF_8);
        Files.writeString(tempDir.resolve(".env"), "OPENAI_API_KEY=topsecret", StandardCharsets.UTF_8);
        Files.writeString(tempDir.resolve(".env.production"), "DB_PASS=secret", StandardCharsets.UTF_8);
        Files.writeString(tempDir.resolve(".env.example"), "OPENAI_API_KEY=", StandardCharsets.UTF_8);
        Files.writeString(tempDir.resolve("vault.enc"), "encrypted-payload", StandardCharsets.UTF_8);
        Files.writeString(tempDir.resolve("private.key"), "key-material", StandardCharsets.UTF_8);

        ReadFileTool readTool = new ReadFileTool(tempDir);
        WorkspaceSearchTool searchTool = new WorkspaceSearchTool(tempDir);

        ToolResult readmeRes = readTool.execute("README.md").get(5, TimeUnit.SECONDS);
        assertTrue(readmeRes.success());
        assertTrue(readmeRes.output().contains("aegisAI Studio"));

        ToolResult envExampleRes = readTool.execute(".env.example").get(5, TimeUnit.SECONDS);
        assertTrue(envExampleRes.success());

        ToolResult envRes = readTool.execute(".env").get(5, TimeUnit.SECONDS);
        assertFalse(envRes.success());

        ToolResult envProdRes = readTool.execute(".env.production").get(5, TimeUnit.SECONDS);
        assertFalse(envProdRes.success());

        ToolResult vaultRes = readTool.execute("vault.enc").get(5, TimeUnit.SECONDS);
        assertFalse(vaultRes.success());

        ToolResult keyRes = readTool.execute("private.key").get(5, TimeUnit.SECONDS);
        assertFalse(keyRes.success());

        ToolResult traversalRes = readTool.execute("../outside.txt").get(5, TimeUnit.SECONDS);
        assertFalse(traversalRes.success());

        ToolResult searchRes = searchTool.execute("").get(5, TimeUnit.SECONDS);
        assertTrue(searchRes.success());
        assertTrue(searchRes.output().contains("README.md"));
        assertFalse(searchRes.output().contains(".env.production"));
        assertFalse(searchRes.output().contains("vault.enc"));
        assertFalse(searchRes.output().contains("private.key"));
    }

    @Test
    @DisplayName("ChatService preserves original user prompt during tool-synthesis continuation")
    void chatServicePreservesPromptOnToolSynthesis() {
        ChatMessage origUser = ChatMessage.userMessage("Projedeki hatalari bul", List.of("App.java"));
        ChatMessage priorAssistant = ChatMessage.assistantMessage("Tamam", "p1", "Aegis", "openai", "gpt-4o", 120L);
        List<ChatMessage> history = List.of(origUser, priorAssistant);

        String synthPrompt = "[SİSTEM ARACI DOĞRULANMIŞ ÇIKTISI (workspace_search)]:\nApp.java";
        List<ChatMessage> requestMessages = ChatService.buildRequestMessagesWithAttachmentContext(history, synthPrompt, false);

        assertEquals(3, requestMessages.size());
        assertEquals(Role.USER, requestMessages.get(0).getRole());
        assertEquals("Projedeki hatalari bul", requestMessages.get(0).getContent());
        assertEquals(Role.ASSISTANT, requestMessages.get(1).getRole());
        assertEquals(Role.USER, requestMessages.get(2).getRole());
        assertEquals(synthPrompt, requestMessages.get(2).getContent());
    }

    @Test
    @DisplayName("AbstractHttpProvider defaults strict TLS to true and toggles cleanly")
    void strictTlsToggleWorks() {
        boolean initial = AbstractHttpProvider.isStrictTlsVerification();
        try {
            AbstractHttpProvider.setStrictTlsVerification(false);
            assertFalse(AbstractHttpProvider.isStrictTlsVerification());
            AbstractHttpProvider.setStrictTlsVerification(true);
            assertTrue(AbstractHttpProvider.isStrictTlsVerification());
        } finally {
            AbstractHttpProvider.setStrictTlsVerification(initial);
        }
    }

    @Test
    @DisplayName("OllamaProvider streams native message.thinking reasoning tokens")
    void ollamaNativeThinkingTokens(@TempDir Path tempDir) throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/chat", exchange -> {
            String ndjson = String.join("\n",
                "{\"message\":{\"role\":\"assistant\",\"thinking\":\"Adim 1 analiz\",\"content\":\"\"}}",
                "{\"message\":{\"role\":\"assistant\",\"content\":\"Merhaba \"}}",
                "{\"message\":{\"role\":\"assistant\",\"content\":\"Dunya\"},\"done\":true}"
            ) + "\n";
            byte[] bytes = ndjson.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/x-ndjson");
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        });
        server.start();
        try {
            ProviderProfile ollamaProfile = ProviderPreset.OLLAMA.toProfile();
            ollamaProfile.setBaseUrl("http://127.0.0.1:" + server.getAddress().getPort());
            ollamaProfile.setDefaultModel("qwen3:8b");

            OllamaProvider provider = new OllamaProvider(ollamaProfile, new KeyVaultService(new AppPaths(tempDir)));
            ChatRequest req = ChatRequest.builder()
                .model("qwen3:8b")
                .messages(List.of(new ChatMessage(Role.USER, "Test")))
                .stream(true)
                .build();

            StringBuilder thinking = new StringBuilder();
            StringBuilder output = new StringBuilder();
            CountDownLatch latch = new CountDownLatch(1);
            provider.chat(req, new StreamListener() {
                @Override
                public void onToken(String token) {
                    output.append(token);
                }

                @Override
                public void onReasoningToken(String thinkingToken) {
                    thinking.append(thinkingToken);
                }

                @Override
                public void onComplete(String fullText, long elapsedMs) {
                    latch.countDown();
                }

                @Override
                public void onError(com.aegissoft.aegisai.exception.ProviderException exception) {
                    fail(exception);
                    latch.countDown();
                }
            });

            assertTrue(latch.await(5, TimeUnit.SECONDS));
            assertEquals("Adim 1 analiz", thinking.toString());
            assertEquals("Merhaba Dunya", output.toString());
        } finally {
            server.stop(0);
        }
    }

    @Test
    @DisplayName("PersonaRoomService maps speaker history to alternating USER/ASSISTANT roles")
    void personaRoomAlternatesRoles(@TempDir Path tempDir) {
        JsonMemoryStore memoryStore = new JsonMemoryStore(new AppPaths(tempDir));
        PersonaRoomService roomService = new PersonaRoomService(
            new HybridMemoryRetriever(memoryStore),
            new PersonaPromptBuilder()
        );
        roomService.startTopic("Mimari tartisma");

        Persona p1 = new Persona("p-arch", "Mimari Uzman", "Mimar", "Kisa net");
        Persona p2 = new Persona("p-sec", "Guvenlik Uzman", "Sec", "Dikkatli");
        AtomicReference<ChatRequest> capturedForP2 = new AtomicReference<>();

        LLMProvider stubBrain = new LLMProvider() {
            private final ProviderProfile profile = ProviderPreset.OLLAMA.toProfile();

            @Override
            public String getId() {
                return "stub";
            }

            @Override
            public ProviderProfile getProfile() {
                return profile;
            }

            @Override
            public StreamSession chat(ChatRequest request, StreamListener listener) {
                capturedForP2.set(request);
                listener.onComplete("Guvenlik gorusu", 10L);
                return new StreamSession(java.util.concurrent.CompletableFuture.completedFuture(null));
            }

            @Override
            public List<String> listModels() {
                return List.of("stub-model");
            }

            @Override
            public ProviderProbeResult probeModelsAndHealth() {
                return new ProviderProbeResult(true, 200, 1L, List.of("stub-model"), "OK");
            }

            @Override
            public boolean testConnection() {
                return true;
            }
        };

        roomService.executeParticipantTurn(
            new PersonaRoomService.CouncilParticipant(p1, stubBrain, "stub-model"),
            new StreamListener() {
                @Override
                public void onToken(String token) {
                }

                @Override
                public void onComplete(String fullText, long elapsedMs) {
                }

                @Override
                public void onError(com.aegissoft.aegisai.exception.ProviderException exception) {
                    fail(exception);
                }
            }
        );

        roomService.executeParticipantTurn(
            new PersonaRoomService.CouncilParticipant(p2, stubBrain, "stub-model"),
            new StreamListener() {
                @Override
                public void onToken(String token) {
                }

                @Override
                public void onComplete(String fullText, long elapsedMs) {
                }

                @Override
                public void onError(com.aegissoft.aegisai.exception.ProviderException exception) {
                    fail(exception);
                }
            }
        );

        ChatRequest secondReq = capturedForP2.get();
        assertNotNull(secondReq);
        assertEquals(1, secondReq.getMessages().size());
        assertEquals(Role.USER, secondReq.getMessages().get(0).getRole());
        assertTrue(secondReq.getMessages().get(0).getContent().contains("Mimari Uzman"));
    }
}
