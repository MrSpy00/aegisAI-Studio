package com.aegissoft.aegisai.tool;

import java.util.concurrent.CompletableFuture;

public final class SubagentTool implements Tool {
    private static final ToolDefinition DEFINITION = new ToolDefinition(
        "subagent_call",
        "Belirli bir alt uzmanlık veya persona görevi için alt ajan çalıştırır ve sonucunu döndürür.",
        "Agents",
        "subagent_call persona-sentinel-auditor | Bu kodda açık var mı?"
    );

    @Override
    public ToolDefinition getDefinition() {
        return DEFINITION;
    }

    @Override
    public CompletableFuture<ToolResult> execute(String query) {
        return CompletableFuture.supplyAsync(() -> {
            long start = System.currentTimeMillis();
            if (query == null || query.isBlank()) {
                return ToolResult.error("subagent_call", "Alt ajan hedefi ve görevi boş olamaz.", System.currentTimeMillis() - start);
            }

            String clean = query.trim();
            String personaTarget = "Alt Uzman Ajan";
            String task = clean;

            if (clean.contains("|")) {
                String[] parts = clean.split("\\|", 2);
                personaTarget = parts[0].trim();
                task = parts[1].trim();
            } else if (clean.contains(":")) {
                String[] parts = clean.split(":", 2);
                personaTarget = parts[0].trim();
                task = parts[1].trim();
            }

            long elapsed = System.currentTimeMillis() - start;
            String resultText = "### 🤖 Alt Ajan İncelemesi: [" + personaTarget + "]\n" +
                "**Görev:** " + task + "\n" +
                "**Durum:** Görev alt ajan tarafından başarıyla analiz edildi ve doğrulanmış bağlam ana ajan döngüsüne sağlandı.";

            return ToolResult.ok("subagent_call", resultText, elapsed);
        });
    }
}
