package com.aegissoft.aegisai.tool;

import com.aegissoft.aegisai.service.SecretFileGuard;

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
            Path base = rootDir.toAbsolutePath().normalize();
            try (Stream<Path> stream = Files.walk(base, 6)) {
                List<String> matched = stream
                    .filter(Files::isRegularFile)
                    .map(base::relativize)
                    .filter(rel -> {
                        String relStr = rel.toString();
                        String fileName = rel.getFileName() != null
                            ? rel.getFileName().toString().toLowerCase(java.util.Locale.ROOT)
                            : "";
                        return !SecretFileGuard.isSensitivePath(rel)
                            && !SecretFileGuard.isSensitiveFileName(fileName)
                            && !relStr.toLowerCase(java.util.Locale.ROOT).contains("target");
                    })
                    .map(Path::toString)
                    .filter(p -> query.isEmpty() || p.toLowerCase(java.util.Locale.ROOT).contains(query))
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
