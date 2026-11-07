package com.aegissoft.aegisai.tool;

import com.aegissoft.aegisai.storage.AppPaths;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

public final class SessionSearchTool implements Tool {
    private static final ToolDefinition DEFINITION = new ToolDefinition(
        "session_search",
        "Geçmiş sohbet oturumları, hafıza katmanları ve yerel kayıtlar arasında anlamsal ve anahtar kelime araması yapar.",
        "Memory",
        "session_search mimari kararlar"
    );

    private final AppPaths appPaths;

    public SessionSearchTool(AppPaths appPaths) {
        this.appPaths = Objects.requireNonNull(appPaths, "AppPaths null olamaz.");
    }

    @Override
    public ToolDefinition getDefinition() {
        return DEFINITION;
    }

    @Override
    public CompletableFuture<ToolResult> execute(String query) {
        return CompletableFuture.supplyAsync(() -> {
            long start = System.currentTimeMillis();
            if (query == null || query.isBlank()) {
                return ToolResult.error("session_search", "Arama terimi boş olamaz.", System.currentTimeMillis() - start);
            }

            String needle = query.trim().toLowerCase();
            List<String> matches = new ArrayList<>();

            searchDirectory(appPaths.getConversationsDir(), needle, "Sohbet Oturumu", matches, 4);
            searchDirectory(appPaths.getMemoriesDir(), needle, "Kalıcı Hafıza", matches, 4);

            long elapsed = System.currentTimeMillis() - start;
            if (matches.isEmpty()) {
                return ToolResult.ok("session_search", "Geçmiş oturum ve hafızalarda eşleşme bulunamadı: " + query.trim(), elapsed);
            }

            StringBuilder sb = new StringBuilder();
            sb.append("Oturum ve Hafıza Arama Sonuçları (Sorgu: ").append(query.trim()).append("):\n\n");
            for (int i = 0; i < matches.size(); i++) {
                sb.append(i + 1).append(". ").append(matches.get(i)).append("\n\n");
            }
            return ToolResult.ok("session_search", sb.toString().trim(), elapsed);
        });
    }

    private void searchDirectory(Path dir, String needle, String label, List<String> matches, int limit) {
        if (!Files.exists(dir) || !Files.isDirectory(dir)) {
            return;
        }
        try (Stream<Path> stream = Files.list(dir)) {
            stream.filter(Files::isRegularFile).forEach(file -> {
                if (matches.size() >= limit) {
                    return;
                }
                try {
                    String content = Files.readString(file, StandardCharsets.UTF_8);
                    if (content.toLowerCase().contains(needle)) {
                        String snippet = extractSnippet(content, needle);
                        matches.add("[" + label + " · " + file.getFileName() + "]\n" + snippet);
                    }
                } catch (IOException ignored) {
                }
            });
        } catch (IOException ignored) {
        }
    }

    private String extractSnippet(String content, String needle) {
        int idx = content.toLowerCase().indexOf(needle);
        if (idx == -1) {
            return content.substring(0, Math.min(content.length(), 180));
        }
        int start = Math.max(0, idx - 60);
        int end = Math.min(content.length(), idx + needle.length() + 100);
        return "..." + content.substring(start, end).replace('\n', ' ') + "...";
    }
}
