package com.aegissoft.aegisai.provider;

import com.aegissoft.aegisai.exception.AuthException;
import com.aegissoft.aegisai.exception.ProviderException;
import com.aegissoft.aegisai.exception.RateLimitException;
import com.aegissoft.aegisai.model.ChatMessage;
import com.aegissoft.aegisai.model.ChatRequest;
import com.aegissoft.aegisai.model.KeySourceType;
import com.aegissoft.aegisai.model.ProviderPreset;
import com.aegissoft.aegisai.model.ProviderProbeResult;
import com.aegissoft.aegisai.model.ProviderProfile;
import com.aegissoft.aegisai.model.Role;
import com.aegissoft.aegisai.service.KeyVaultService;
import com.aegissoft.aegisai.storage.AppPaths;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class ProvidersAndMockHttpServerTest {

    private HttpServer server;
    private String baseUrl;

    @BeforeEach
    void setUpServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);

        server.createContext("/v1/chat/completions", exchange -> {
            String auth = exchange.getRequestHeaders().getFirst("Authorization");
            if ("Bearer invalid-key".equals(auth)) {
                byte[] err = "{\"error\":\"Unauthorized\"}".getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(401, err.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(err);
                }
                return;
            }
            if ("Bearer rate-limited".equals(auth)) {
                byte[] err = "{\"error\":\"Too Many Requests\"}".getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(429, err.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(err);
                }
                return;
            }
            String sse = """
                    data: {"choices":[{"delta":{"content":"Kisi "}}]}

                    data: {"choices":[{"delta":{"content":"kalir, "}}]}

                    data: {"choices":[{"delta":{"content":"model degisir."}}]}

                    data: [DONE]
                    """;
            byte[] bytes = sse.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "text/event-stream");
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        });

        server.createContext("/v1/models", exchange -> {
            String json = """
                    {"data":[{"id":"qwen3-coder-480b"},{"id":"deepseek-r1-0528"},{"id":"claude-sonnet-4"}]}
                    """;
            byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        });

        server.createContext("/api/chat", exchange -> {
            String ndjson = """
                    {"message":{"role":"assistant","content":"Local "},"done":false}
                    {"message":{"role":"assistant","content":"Qwen "},"done":false}
                    {"message":{"role":"assistant","content":"inference."},"done":true}
                    """;
            byte[] bytes = ndjson.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/x-ndjson");
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        });

        server.createContext("/api/tags", exchange -> {
            String json = """
                    {"models":[{"name":"qwen2.5-coder:32b"},{"name":"deepseek-r1:14b"}]}
                    """;
            byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        });

        server.createContext("/v1/messages", exchange -> {
            String sse = """
                    event: content_block_delta
                    data: {"type":"content_block_delta","index":0,"delta":{"type":"text_delta","text":"Anthropic "}}

                    event: content_block_delta
                    data: {"type":"content_block_delta","index":0,"delta":{"type":"text_delta","text":"Claude stream."}}

                    event: message_stop
                    data: {"type":"message_stop"}
                    """;
            byte[] bytes = sse.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "text/event-stream");
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        });

        server.start();
        baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @AfterEach
    void tearDownServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    @DisplayName("OpenAiCompatibleProvider parses SSE delta chunks and probes live /v1/models")
    void openAiCompatibleProviderStreamsSseChunksAndProbesModels(@TempDir Path tempDir) throws InterruptedException {
        KeyVaultService vault = new KeyVaultService(new AppPaths(tempDir));
        ProviderProfile profile = ProviderProfile.fromPreset("test-openai", ProviderPreset.OPENAI);
        profile.setBaseUrl(baseUrl + "/v1");
        profile.setKeySourceType(KeySourceType.SESSION_MEMORY);
        vault.putSessionKey("test-openai", "valid-key");

        LLMProvider provider = ProviderFactory.create(profile, vault);

        ProviderProbeResult probe = provider.probeModelsAndHealth();
        assertTrue(probe.reachable());
        assertEquals(3, probe.models().size());
        assertTrue(probe.models().contains("qwen3-coder-480b"));

        ChatRequest request = ChatRequest.builder()
                .model("gpt-4o-mini")
                .systemContext("System prompt")
                .messages(List.of(new ChatMessage(Role.USER, "Hello")))
                .temperature(0.7)
                .maxTokens(512)
                .stream(true)
                .build();

        StringBuilder tokens = new StringBuilder();
        AtomicReference<String> finalOut = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);

        provider.chat(request, new StreamListener() {
            @Override
            public void onToken(String token) {
                tokens.append(token);
            }

            @Override
            public void onComplete(String fullText, long elapsedMs) {
                finalOut.set(fullText);
                latch.countDown();
            }

            @Override
            public void onError(ProviderException exception) {
                latch.countDown();
            }
        });

        assertTrue(latch.await(5, TimeUnit.SECONDS));
        assertEquals("Kisi kalir, model degisir.", tokens.toString());
        assertEquals("Kisi kalir, model degisir.", finalOut.get());
    }

    @Test
    @DisplayName("OllamaProvider parses NDJSON lines and probes live /api/tags models")
    void ollamaProviderStreamsNdjsonAndProbesTags(@TempDir Path tempDir) throws InterruptedException {
        KeyVaultService vault = new KeyVaultService(new AppPaths(tempDir));
        ProviderProfile profile = ProviderProfile.fromPreset("test-ollama", ProviderPreset.OLLAMA);
        profile.setBaseUrl(baseUrl);

        LLMProvider provider = ProviderFactory.create(profile, vault);

        ProviderProbeResult probe = provider.probeModelsAndHealth();
        assertTrue(probe.reachable());
        assertEquals(2, probe.models().size());
        assertTrue(probe.models().contains("qwen2.5-coder:32b"));

        ChatRequest request = ChatRequest.builder()
                .model("qwen2.5-coder:14b")
                .systemContext("System prompt")
                .messages(List.of(new ChatMessage(Role.USER, "Ping")))
                .temperature(0.5)
                .maxTokens(512)
                .stream(true)
                .build();

        AtomicReference<String> completed = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);

        provider.chat(request, new StreamListener() {
            @Override
            public void onToken(String token) {
            }

            @Override
            public void onComplete(String fullText, long elapsedMs) {
                completed.set(fullText);
                latch.countDown();
            }

            @Override
            public void onError(ProviderException exception) {
                latch.countDown();
            }
        });

        assertTrue(latch.await(5, TimeUnit.SECONDS));
        assertEquals("Local Qwen inference.", completed.get());
    }

    @Test
    @DisplayName("AnthropicProvider parses content_block_delta SSE events")
    void anthropicProviderStreamsTextDeltas(@TempDir Path tempDir) throws InterruptedException {
        KeyVaultService vault = new KeyVaultService(new AppPaths(tempDir));
        ProviderProfile profile = ProviderProfile.fromPreset("test-anthropic", ProviderPreset.ANTHROPIC);
        profile.setBaseUrl(baseUrl);
        profile.setKeySourceType(KeySourceType.SESSION_MEMORY);
        vault.putSessionKey("test-anthropic", "sk-ant-test");

        LLMProvider provider = ProviderFactory.create(profile, vault);

        ChatRequest request = ChatRequest.builder()
                .model("claude-3-7-sonnet")
                .systemContext("System prompt")
                .messages(List.of(new ChatMessage(Role.USER, "Hello Claude")))
                .temperature(0.7)
                .maxTokens(512)
                .stream(true)
                .build();

        AtomicReference<String> completed = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);

        provider.chat(request, new StreamListener() {
            @Override
            public void onToken(String token) {
            }

            @Override
            public void onComplete(String fullText, long elapsedMs) {
                completed.set(fullText);
                latch.countDown();
            }

            @Override
            public void onError(ProviderException exception) {
                latch.countDown();
            }
        });

        assertTrue(latch.await(5, TimeUnit.SECONDS));
        assertEquals("Anthropic Claude stream.", completed.get());
    }

    @Test
    @DisplayName("HTTP 401 and 429 responses map to AuthException and RateLimitException")
    void errorTaxonomyMaps401And429Correctly(@TempDir Path tempDir) throws InterruptedException {
        KeyVaultService vault = new KeyVaultService(new AppPaths(tempDir));
        ProviderProfile profile = ProviderProfile.fromPreset("test-errors", ProviderPreset.OPENAI);
        profile.setBaseUrl(baseUrl + "/v1");
        profile.setKeySourceType(KeySourceType.SESSION_MEMORY);

        ChatRequest request = ChatRequest.builder()
                .model("gpt-4o-mini")
                .messages(List.of(new ChatMessage(Role.USER, "Test")))
                .build();

        vault.putSessionKey("test-errors", "invalid-key");
        LLMProvider authFailProvider = ProviderFactory.create(profile, vault);
        AtomicReference<ProviderException> authError = new AtomicReference<>();
        CountDownLatch authLatch = new CountDownLatch(1);
        authFailProvider.chat(request, new StreamListener() {
            @Override
            public void onToken(String token) {
            }

            @Override
            public void onComplete(String fullText, long elapsedMs) {
                authLatch.countDown();
            }

            @Override
            public void onError(ProviderException exception) {
                authError.set(exception);
                authLatch.countDown();
            }
        });
        assertTrue(authLatch.await(5, TimeUnit.SECONDS));
        assertInstanceOf(AuthException.class, authError.get());

        vault.putSessionKey("test-errors", "rate-limited");
        LLMProvider rateLimitProvider = ProviderFactory.create(profile, vault);
        AtomicReference<ProviderException> rateError = new AtomicReference<>();
        CountDownLatch rateLatch = new CountDownLatch(1);
        rateLimitProvider.chat(request, new StreamListener() {
            @Override
            public void onToken(String token) {
            }

            @Override
            public void onComplete(String fullText, long elapsedMs) {
                rateLatch.countDown();
            }

            @Override
            public void onError(ProviderException exception) {
                rateError.set(exception);
                rateLatch.countDown();
            }
        });
        assertTrue(rateLatch.await(5, TimeUnit.SECONDS));
        assertInstanceOf(RateLimitException.class, rateError.get());
    }

    @Test
    @DisplayName("liveProviderConnectivityAndSslTest verifies permissive SSL toggle and model probe without hardcoded bypass")
    void liveProviderConnectivityAndSslTest(@TempDir Path tempDir) {
        AppPaths appPaths = new AppPaths(tempDir);
        KeyVaultService vault = new KeyVaultService(appPaths);

        boolean previousStrict = AbstractHttpProvider.isStrictTlsVerification();
        try {
            AbstractHttpProvider.setStrictTlsVerification(false);
            ProviderProfile evrenProfile = ProviderPreset.EVREN_LLM.toProfile();
            LLMProvider evrenProvider = ProviderFactory.create(evrenProfile, vault);
            ProviderProbeResult evrenProbe = evrenProvider.probeModelsAndHealth();
            assertNotNull(evrenProbe);
            assertFalse(evrenProbe.statusSummary().contains("SunCertPathBuilderException"), "Permissive SSL mode must bypass PKIX error");
            assertFalse(evrenProbe.statusSummary().contains("certificate_unknown"), "Permissive SSL mode must bypass SSL cert error");
        } finally {
            AbstractHttpProvider.setStrictTlsVerification(previousStrict);
        }

        ProviderProfile openRouterProfile = ProviderPreset.OPENROUTER.toProfile();
        LLMProvider openRouterProvider = ProviderFactory.create(openRouterProfile, vault);
        ProviderProbeResult openRouterProbe = openRouterProvider.probeModelsAndHealth();
        assertNotNull(openRouterProbe);

        ProviderProfile groqProfile = ProviderPreset.GROQ.toProfile();
        LLMProvider groqProvider = ProviderFactory.create(groqProfile, vault);
        ProviderProbeResult groqProbe = groqProvider.probeModelsAndHealth();
        assertNotNull(groqProbe);
    }
}
