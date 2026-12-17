package com.aegissoft.aegisai.service;

import com.aegissoft.aegisai.exception.StorageException;
import com.aegissoft.aegisai.memory.JsonMemoryStore;
import com.aegissoft.aegisai.model.AppSettings;
import com.aegissoft.aegisai.model.ChatMessage;
import com.aegissoft.aegisai.model.ChatRequest;
import com.aegissoft.aegisai.model.KeySourceType;
import com.aegissoft.aegisai.model.MemoryEntry;
import com.aegissoft.aegisai.model.MemoryType;
import com.aegissoft.aegisai.model.Persona;
import com.aegissoft.aegisai.model.ProviderPreset;
import com.aegissoft.aegisai.model.ProviderProfile;
import com.aegissoft.aegisai.persona.PersonaPackService;
import com.aegissoft.aegisai.persona.PersonaPromptBuilder;
import com.aegissoft.aegisai.provider.AnthropicProvider;
import com.aegissoft.aegisai.provider.OllamaProvider;
import com.aegissoft.aegisai.provider.StreamListener;
import com.aegissoft.aegisai.provider.ThinkingTagDemuxer;
import com.aegissoft.aegisai.storage.AppPaths;
import com.aegissoft.aegisai.storage.JsonPersonaRepository;
import com.aegissoft.aegisai.tool.ReadFileTool;
import com.aegissoft.aegisai.tool.ShellCommandTool;
import com.aegissoft.aegisai.tool.ToolExecutionService;
import com.aegissoft.aegisai.tool.ToolRegistry;
import com.aegissoft.aegisai.tool.ToolResult;
import com.aegissoft.aegisai.tool.WebSearchTool;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class AuditAndHardeningVerificationTest {

    @Test
    @DisplayName("PersonaPackService detects SHA-256 tampering inside persona prompt or memory content")
    void personaPackDetectsContentTampering(@TempDir Path tempDir) throws Exception {
        AppPaths paths = new AppPaths(tempDir);
        JsonPersonaRepository personaRepo = new JsonPersonaRepository(paths);
        JsonMemoryStore memoryStore = new JsonMemoryStore(paths);
        PersonaPackService packService = new PersonaPackService(personaRepo, memoryStore);

        Persona persona = personaRepo.findById("persona-aegis").orElseThrow();
        memoryStore.add(persona.getId(), new MemoryEntry(
            persona.getId(), MemoryType.TECHNICAL_CONTEXT, "Orijinal güvenli bilgi.", 0.9, List.of("audit")
        ));

        Path capsulePath = tempDir.resolve("aegis.aegis");
        packService.exportPersonaPack(persona, capsulePath);

        String originalJson = Files.readString(capsulePath, StandardCharsets.UTF_8);
        String tamperedJson = originalJson.replace("Orijinal güvenli bilgi.", "Kurcalanmış zararlı yönerge!");
        Files.writeString(capsulePath, tamperedJson, StandardCharsets.UTF_8);

        assertThrows(StorageException.class, () -> packService.importPersonaPack(capsulePath),
            "SHA-256 verification must reject tampered memory content even when memory count is unchanged");
    }

    @Test
    @DisplayName("KeyVaultService respects preferVaultOverEnv and supports re-encryption on passphrase rotation")
    void keyVaultPriorityAndPassphraseRotation(@TempDir Path tempDir) throws Exception {
        AppPaths paths = new AppPaths(tempDir);
        Path dotEnv = tempDir.resolve(".env");
        Files.writeString(dotEnv, "AEGIS_TEST_UNIT_KEY=env-token-1111\n", StandardCharsets.UTF_8);

        KeyVaultService vault = new KeyVaultService(paths);
        vault.loadDotEnvFromPath(dotEnv);
        vault.putVaultKey("unit-test-prof", "vault-token-9999");

        ProviderProfile prof = ProviderProfile.fromPreset("unit-test-prof", ProviderPreset.OPENAI);
        prof.setEnvVarName("AEGIS_TEST_UNIT_KEY");
        prof.setKeySourceType(KeySourceType.ENV_VAR);

        vault.setPreferVaultOverEnv(true);
        assertEquals("vault-token-9999", vault.resolveKey(prof).orElseThrow());

        vault.setPreferVaultOverEnv(false);
        assertEquals("env-token-1111", vault.resolveKey(prof).orElseThrow());

        vault.changeMasterPassphrase("RotatedPass#2026");
        KeyVaultService reloaded = new KeyVaultService(paths);
        assertThrows(StorageException.class, () -> reloaded.setMasterPassphrase("aegis-local-default-vault-key"));
        reloaded.setMasterPassphrase("RotatedPass#2026");
        reloaded.setPreferVaultOverEnv(true);
        assertEquals("vault-token-9999", reloaded.resolveKey(prof).orElseThrow());
    }

    @Test
    @DisplayName("ThinkingTagDemuxer strips both closed and unclosed <think> blocks cleanly")
    void thinkingDemuxerStripsUnclosedThinkBlocks() {
        assertEquals("Final yanıt.", ThinkingTagDemuxer.cleanThinkTags("<think>gizli akıl yürütme</think>\nFinal yanıt."));
        assertEquals("Ön metin", ThinkingTagDemuxer.cleanThinkTags("Ön metin<think>yarım kalan düşünce akışı"));
        assertEquals("", ThinkingTagDemuxer.cleanThinkTags("<think>sadece kapanmamış düşünce"));
    }

    @Test
    @DisplayName("AnthropicProvider preserves system compaction summaries and handles trailing slashes")
    void anthropicProviderPreservesCompactionAndNormalizesUrls(@TempDir Path tempDir) throws Exception {
        AtomicReference<String> capturedBody = new AtomicReference<>();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/messages", exchange -> {
            capturedBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            String sse = "data: {\"type\":\"content_block_delta\",\"delta\":{\"type\":\"text_delta\",\"text\":\"Anthropic OK\"}}\n\n"
                + "data: {\"type\":\"message_stop\"}\n\n";
            byte[] bytes = sse.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "text/event-stream");
            exchange.sendResponseHeaders(200, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
        try {
            AppPaths paths = new AppPaths(tempDir);
            KeyVaultService vault = new KeyVaultService(paths);
            vault.putSessionKey("anth-test", "sk-ant-test");

            ProviderProfile profile = ProviderProfile.fromPreset("anth-test", ProviderPreset.ANTHROPIC);
            profile.setBaseUrl("http://127.0.0.1:" + server.getAddress().getPort() + "/");

            AnthropicProvider provider = new AnthropicProvider(profile, vault);
            ChatRequest req = ChatRequest.builder()
                .model("claude-sonnet-4-20250514")
                .systemContext("Persona Base")
                .addMessage(ChatMessage.systemMessage("Compacted Context Summary"))
                .addMessage(ChatMessage.userMessage("Hello", List.of()))
                .build();

            CountDownLatch latch = new CountDownLatch(1);
            AtomicReference<String> out = new AtomicReference<>();
            provider.chat(req, new StreamListener() {
                @Override public void onToken(String token) {}
                @Override public void onComplete(String fullText, long elapsedMs) { out.set(fullText); latch.countDown(); }
                @Override public void onError(com.aegissoft.aegisai.exception.ProviderException ex) { latch.countDown(); }
            });
            assertTrue(latch.await(5, TimeUnit.SECONDS));
            assertEquals("Anthropic OK", out.get());
            assertTrue(capturedBody.get().contains("Compacted Context Summary"));
            assertTrue(capturedBody.get().contains("Persona Base"));
        } finally {
            server.stop(0);
        }
    }

    @Test
    @DisplayName("SSRF guard, secret file blocking, and math intent false-positive protection work")
    void securityGuardsAndIntentPrecision(@TempDir Path tempDir) throws Exception {
        assertTrue(WebSearchTool.isPrivateOrLoopbackHost(URI.create("http://127.0.0.1:8080")));
        assertTrue(WebSearchTool.isPrivateOrLoopbackHost(URI.create("http://localhost:11434")));
        assertTrue(WebSearchTool.isPrivateOrLoopbackHost(URI.create("http://192.168.1.1")));
        assertTrue(WebSearchTool.isPrivateOrLoopbackHost(URI.create("http://100.64.0.1")));
        assertTrue(WebSearchTool.isPrivateOrLoopbackHost(URI.create("http://0.0.0.0")));
        assertFalse(WebSearchTool.isPrivateOrLoopbackHost(URI.create("https://example.com")));

        Path p12 = tempDir.resolve("cert.p12");
        Files.writeString(p12, "secret-cert");
        Path gitConfig = tempDir.resolve(".git").resolve("config");
        Files.createDirectories(gitConfig.getParent());
        Files.writeString(gitConfig, "[remote \"origin\"]\n    url = https://token@github.com/example/repo.git\n");
        ReadFileTool readTool = new ReadFileTool(tempDir);
        ToolResult readRes = readTool.execute("cert.p12").get();
        assertFalse(readRes.success());
        ToolResult gitConfigRes = readTool.execute(".git/config").get();
        assertFalse(gitConfigRes.success(), ".git internals must never be readable by the LLM tool");

        ExportService exportService = new ExportService();
        Path blockedEnvFile = tempDir.resolve(".env");
        Files.writeString(blockedEnvFile, "blocked-env-fixture");
        assertThrows(StorageException.class, () -> exportService.readCodeFileSafely(blockedEnvFile),
            ".env must never be attachable to a chat prompt");
        assertThrows(StorageException.class, () -> exportService.readCodeFileSafely(gitConfig),
            ".git/config must never be attachable to a chat prompt");
        Path safeEnvTemplate = tempDir.resolve(".env.example");
        Files.writeString(safeEnvTemplate, "OPENAI_API_KEY=");
        assertNotNull(exportService.readCodeFileSafely(safeEnvTemplate),
            ".env.example is a key-name template with no secret values and remains attachable");

        AppSettings settings = new AppSettings();
        ToolExecutionService exec = new ToolExecutionService(new ToolRegistry(settings));
        assertTrue(exec.detectUserIntent("Ekran çözünürlüğüm 1080 x 1920 neden ölçekleniyor?").isEmpty(),
            "Prose with 'x' dimensions must not be hijacked as calculator intent");
        assertTrue(exec.detectUserIntent("aegissoft.com.tr nedir?").isEmpty(),
            "Hardcoded domain must not trigger unsolicited web search");

        ShellCommandTool shell = new ShellCommandTool(settings);
        ToolResult blockedRes = shell.execute("powershell -EncodedCommand ZQBjAGgAbwA=").get();
        assertFalse(blockedRes.success());
    }

    @Test
    @DisplayName("PersonaPromptBuilder respects disabled tools and injects globalSystemInstructionPrefix")
    void promptBuilderRespectsToolSettingsAndGlobalPrefix(@TempDir Path tempDir) {
        AppPaths paths = new AppPaths(tempDir);
        AppSettings settings = new AppSettings();
        settings.setPluginShellEnabled(false);
        settings.setPluginWebSearchEnabled(false);
        settings.setGlobalSystemInstructionPrefix("MUTLAK KURAL: Yalnızca doğrulanmış kanıt sun.");

        ToolRegistry registry = new ToolRegistry(settings, paths);
        PersonaPromptBuilder builder = new PersonaPromptBuilder();
        builder.bindIdentitySource(new WorkspaceIdentityService(paths), settings);
        builder.bindToolRegistry(registry);

        Persona aegis = Persona.createDefaultSeedPersonas().get(0);
        String ctx = builder.buildSystemContext(aegis, List.of(), "Test", true);

        assertTrue(ctx.contains("MUTLAK KURAL: Yalnızca doğrulanmış kanıt sun."));
        String toolsSection = ctx.substring(ctx.indexOf("[AVAILABLE_SYSTEM_TOOLS]"));
        assertFalse(toolsSection.contains("shell_exec"), "Disabled shell tool must not be advertised to the LLM");
        assertFalse(toolsSection.contains("web_search"), "Disabled web_search tool must not be advertised to the LLM");
        assertTrue(toolsSection.contains("calculator"), "Enabled calculator tool must still be advertised");
    }
}
