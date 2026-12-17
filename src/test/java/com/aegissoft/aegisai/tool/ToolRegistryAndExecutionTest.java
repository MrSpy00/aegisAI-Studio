package com.aegissoft.aegisai.tool;

import com.aegissoft.aegisai.model.AppSettings;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.concurrent.ExecutionException;

import static org.junit.jupiter.api.Assertions.*;

class ToolRegistryAndExecutionTest {

    @Test
    @DisplayName("CalculatorTool evaluates exact arithmetic without approximation")
    void calculatorToolEvaluatesExactMath() throws ExecutionException, InterruptedException {
        CalculatorTool calc = new CalculatorTool();
        ToolResult r1 = calc.execute("45345 * 9239").get();
        assertTrue(r1.success());
        assertTrue(r1.output().contains("418942455"));

        ToolResult r2 = calc.execute("(10 + 5) * 4 - 20 / 4").get();
        assertTrue(r2.success());
        assertTrue(r2.output().contains("55"));

        ToolResult r3 = calc.execute("2 ^ 10").get();
        assertTrue(r3.success());
        assertTrue(r3.output().contains("1024"));
    }

    @Test
    @DisplayName("ToolExecutionService correctly parses and executes tool calls")
    void toolExecutionServiceDispatchesToolCalls() throws ExecutionException, InterruptedException {
        AppSettings settings = new AppSettings();
        ToolRegistry registry = new ToolRegistry(settings);
        ToolExecutionService service = new ToolExecutionService(registry);

        String text = "Lütfen sonucu hesaplayınız: [TOOL_CALL: calculator | 500 * 25]";
        assertTrue(service.hasToolCall(text));

        Optional<ToolResult> optResult = service.executeFirstToolCall(text).get();
        assertTrue(optResult.isPresent());
        assertEquals("calculator", optResult.get().toolName());
        assertTrue(optResult.get().success());
        assertTrue(optResult.get().output().contains("12500"));
    }

    @Test
    @DisplayName("SystemInfoTool returns non-empty OS and memory telemetry")
    void systemInfoToolReturnsTelemetry() throws ExecutionException, InterruptedException {
        SystemInfoTool tool = new SystemInfoTool();
        ToolResult res = tool.execute("").get();
        assertTrue(res.success());
        assertTrue(res.output().contains("İşletim Sistemi:"));
        assertTrue(res.output().contains("CPU Çekirdek Sayısı:"));
    }

    @Test
    @DisplayName("ToolRegistry respects AppSettings plugin toggle states")
    void toolRegistryRespectsPluginSettings() {
        AppSettings settings = new AppSettings();
        settings.setPluginWebSearchEnabled(false);
        ToolRegistry registry = new ToolRegistry(settings);

        assertTrue(registry.getTool("calculator").isPresent());
        assertTrue(registry.getTool("web_search").isEmpty());

        settings.setPluginWebSearchEnabled(true);
        assertTrue(registry.getTool("web_search").isPresent());
    }

    @Test
    @DisplayName("ToolExecutionService parses dots_function_call tags and strips markup cleanly")
    void toolExecutionServiceParsesDotsFunctionCallAndStripsMarkup() throws ExecutionException, InterruptedException {
        AppSettings settings = new AppSettings();
        ToolRegistry registry = new ToolRegistry(settings);
        ToolExecutionService service = new ToolExecutionService(registry);

        String rawXml = """
            <dots_function_call>
            <dots_function_call>="web_search">
            <dots_function_call>="web_search">
            {"query": "aegissoft.com.tr"}
            </invoke>
            </invoke>
            </dots_function_call>
            """;

        assertTrue(service.hasToolCall(rawXml));
        Optional<ToolExecutionService.ParsedToolCall> ptcOpt = service.parseFirstToolCall(rawXml);
        assertTrue(ptcOpt.isPresent());
        assertEquals("web_search", ptcOpt.get().toolName());
        assertEquals("aegissoft.com.tr", ptcOpt.get().argument());

        String stripped = service.stripToolCalls("Önceki analiz:\n" + rawXml + "\nSonuç devam ediyor.");
        assertFalse(stripped.contains("dots_function_call"));
        assertFalse(stripped.contains("invoke"));
        assertTrue(stripped.contains("Önceki analiz:"));
    }

    @Test
    @DisplayName("ToolExecutionService detects natural Turkish intent for web search and math")
    void toolExecutionServiceDetectsNaturalIntent() {
        AppSettings settings = new AppSettings();
        ToolRegistry registry = new ToolRegistry(settings);
        ToolExecutionService service = new ToolExecutionService(registry);

        Optional<ToolExecutionService.ParsedToolCall> searchIntent = service.detectUserIntent("aegissoft.com.tr yi internette araştırır mısın");
        assertTrue(searchIntent.isPresent());
        assertEquals("web_search", searchIntent.get().toolName());
        assertEquals("aegissoft.com.tr", searchIntent.get().argument());

        Optional<ToolExecutionService.ParsedToolCall> mathIntent = service.detectUserIntent("45345 kere 9239 kaç eder");
        assertTrue(mathIntent.isPresent());
        assertEquals("calculator", mathIntent.get().toolName());
        assertTrue(mathIntent.get().argument().contains("45345 * 9239"));

        Optional<ToolExecutionService.ParsedToolCall> teamsIntent = service.detectUserIntent("agent teams: mimari tasarım değerlendirmesi");
        assertTrue(teamsIntent.isPresent());
        assertEquals("agent_teams", teamsIntent.get().toolName());
    }

    @Test
    @DisplayName("AgentTeamsTool and SubagentTool execute real LLM calls and never return fake canned output")
    void agentTeamsToolExecutesSuccessfully(@org.junit.jupiter.api.io.TempDir java.nio.file.Path tempDir) throws Exception {
        AgentTeamsTool unconfiguredTeams = new AgentTeamsTool();
        ToolResult errRes = unconfiguredTeams.execute("Güvenlik Mimarisi").get();
        assertFalse(errRes.success(), "Sağlayıcı olmadan sahte başarı yanıtı dönmemelidir");

        SubagentTool unconfiguredSub = new SubagentTool();
        ToolResult subErr = unconfiguredSub.execute("Sentinel | Kod denetimi").get();
        assertFalse(subErr.success(), "Sağlayıcı olmadan alt ajan sahte yanıt dönmemelidir");

        com.sun.net.httpserver.HttpServer server = com.sun.net.httpserver.HttpServer.create(new java.net.InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/chat/completions", exchange -> {
            byte[] resp = ("data: {\"choices\":[{\"delta\":{\"content\":\"Gercek uzman analizi tamamlandi.\"}}]}\n\n"
                + "data: [DONE]\n\n").getBytes(java.nio.charset.StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "text/event-stream; charset=utf-8");
            exchange.sendResponseHeaders(200, resp.length);
            try (java.io.OutputStream os = exchange.getResponseBody()) {
                os.write(resp);
            }
        });
        server.start();
        try {
            com.aegissoft.aegisai.storage.AppPaths paths = new com.aegissoft.aegisai.storage.AppPaths(tempDir);
            com.aegissoft.aegisai.service.KeyVaultService vault = new com.aegissoft.aegisai.service.KeyVaultService(paths);
            com.aegissoft.aegisai.model.ProviderProfile profile = com.aegissoft.aegisai.model.ProviderProfile.fromPreset(
                "local-test", com.aegissoft.aegisai.model.ProviderPreset.LM_STUDIO);
            profile.setBaseUrl("http://127.0.0.1:" + server.getAddress().getPort() + "/v1");
            com.aegissoft.aegisai.provider.LLMProvider provider = com.aegissoft.aegisai.provider.ProviderFactory.create(profile, vault);

            com.aegissoft.aegisai.storage.JsonPersonaRepository personaRepo = new com.aegissoft.aegisai.storage.JsonPersonaRepository(paths);
            com.aegissoft.aegisai.memory.JsonMemoryStore memStore = new com.aegissoft.aegisai.memory.JsonMemoryStore(paths);
            com.aegissoft.aegisai.memory.HybridMemoryRetriever retriever = new com.aegissoft.aegisai.memory.HybridMemoryRetriever(memStore);
            com.aegissoft.aegisai.persona.PersonaPromptBuilder builder = new com.aegissoft.aegisai.persona.PersonaPromptBuilder();

            SubagentTool liveSub = new SubagentTool(() -> Optional.of(provider), personaRepo, retriever, builder);
            ToolResult subOk = liveSub.execute("Sentinel | Güvenlik denetimi").get();
            assertTrue(subOk.success());
            assertTrue(subOk.output().contains("Gercek uzman analizi tamamlandi."));

            AgentTeamsTool liveTeams = new AgentTeamsTool(() -> Optional.of(provider), personaRepo, retriever, builder);
            ToolResult teamsOk = liveTeams.execute("Güvenlik ve Mimari | Sentinel, aegis").get();
            assertTrue(teamsOk.success());
            assertTrue(teamsOk.output().contains("Gerçek Çoklu Persona Analizi"));
            assertTrue(teamsOk.output().contains("Gercek uzman analizi tamamlandi."));
        } finally {
            server.stop(0);
        }
    }

    @Test
    @DisplayName("ShellCommandTool blocks dangerous commands under Auto Auth Review")
    void shellCommandToolBlocksDestructiveCommands() throws ExecutionException, InterruptedException {
        AppSettings settings = new AppSettings();
        settings.setPluginAutoAuthReviewEnabled(true);
        ShellCommandTool shell = new ShellCommandTool(settings);

        ToolResult res = shell.execute("rm -rf /").get();
        assertFalse(res.success());
        assertTrue(res.output().contains("GÜVENLİK İNCELEMESİ"));
    }

    @Test
    @DisplayName("MemoryInspectorTool inspects and filters persona memories")
    void memoryInspectorToolExecutesSuccessfully(@org.junit.jupiter.api.io.TempDir java.nio.file.Path tempDir) throws ExecutionException, InterruptedException {
        com.aegissoft.aegisai.storage.AppPaths paths = new com.aegissoft.aegisai.storage.AppPaths(tempDir);
        com.aegissoft.aegisai.memory.JsonMemoryStore store = new com.aegissoft.aegisai.memory.JsonMemoryStore(paths);
        com.aegissoft.aegisai.model.MemoryEntry entry = new com.aegissoft.aegisai.model.MemoryEntry(
            "persona-aegis",
            com.aegissoft.aegisai.model.MemoryType.TECHNICAL_CONTEXT,
            "Güvenlik mimarisi AES-256-GCM ile korunur.",
            0.9,
            java.util.List.of("guvenlik", "kripto")
        );
        entry.setPinned(true);
        store.add("persona-aegis", entry);

        MemoryInspectorTool inspector = new MemoryInspectorTool(paths, store);
        ToolResult r1 = inspector.execute("guvenlik").get();
        assertTrue(r1.success());
        assertTrue(r1.output().contains("AES-256-GCM"));

        ToolResult r2 = inspector.execute("list").get();
        assertTrue(r2.success());
        assertTrue(r2.output().contains("AES-256-GCM"));

        ToolResult r3 = inspector.execute("bulunamayan_terim_xyz").get();
        assertTrue(r3.success());
        assertTrue(r3.output().contains("eşleşen anı kaydı bulunamadı"));
    }
}
