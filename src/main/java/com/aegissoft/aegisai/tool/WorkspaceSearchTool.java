package com.aegissoft.aegisai.tool;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

public final class WorkspaceSearchTool implements Tool {
    private static final ToolDefinition DEFINITION = new ToolDefinition(
        "workspace_search",
        "Çalışma alanındaki dosya adlarını ve uzantılarını filtreleyerek arar.",
        "Built-in",
        "workspace_search .java"
    );

    private final Path rootDir;

    public WorkspaceSearchTool() {
        this(Paths.get("."));
    }

    public WorkspaceSearchTool(Path rootDir) {
        this.rootDir = rootDir;
    }

    @Override
    public ToolDefinition getDefinition() {
        return DEFINITION;
    }

    @Override
    public CompletableFuture<ToolResult> execute(String argument) {
        long start = System.currentTimeMillis();
        return CompletableFuture.supplyAsync(() -> {
            String query = (argument != null ? argument.trim().toLowerCase() : "");
            try (Stream<Path> stream = Files.walk(rootDir, 6)) {
                List<String> matched = stream
                    .filter(Files::isRegularFile)
                    .map(rootDir::relativize)
                    .map(Path::toString)
                    .filter(p -> !p.contains(".git") && !p.contains("target"))
                    .filter(p -> query.isEmpty() || p.toLowerCase().contains(query))
                    .limit(30)
                    .toList();

                if (matched.isEmpty()) {
                    return ToolResult.ok("workspace_search", "Eşleşen dosya bulunamadı: " + query, System.currentTimeMillis() - start);
                }

                StringBuilder sb = new StringBuilder();
                sb.append("Bulunan Dosyalar (").append(matched.size()).append(" adet):\n");
                for (String m : matched) {
                    sb.append("- ").append(m).append("\n");
                }
                return ToolResult.ok("workspace_search", sb.toString().trim(), System.currentTimeMillis() - start);
            } catch (IOException e) {
                return ToolResult.error("workspace_search", "Dosya tarama hatası: " + e.getMessage(), System.currentTimeMillis() - start);
            }
        });
    }
}
