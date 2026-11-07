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
}
