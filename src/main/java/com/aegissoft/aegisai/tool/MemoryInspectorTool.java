package com.aegissoft.aegisai.tool;

import com.aegissoft.aegisai.memory.HybridMemoryRetriever;
import com.aegissoft.aegisai.memory.JsonMemoryStore;
import com.aegissoft.aegisai.memory.MemoryStore;
import com.aegissoft.aegisai.model.MemoryEntry;
import com.aegissoft.aegisai.storage.AppPaths;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

public final class MemoryInspectorTool implements Tool {
    private static final ToolDefinition DEFINITION = new ToolDefinition(
        "memory_inspector",
        "Persona kalıcı hafıza bankasını (epizodik, semantik, prosedürel anılar) sorgular, filtrelenmiş anıları listeler ve özetler.",
        "Memory",
        "memory_inspector mimari kararlar"
    );

    private final AppPaths appPaths;
    private final MemoryStore memoryStore;

    public MemoryInspectorTool(AppPaths appPaths) {
        this(appPaths, new JsonMemoryStore(appPaths));
    }

    public MemoryInspectorTool(AppPaths appPaths, MemoryStore memoryStore) {
        this.appPaths = Objects.requireNonNull(appPaths, "AppPaths null olamaz.");
        this.memoryStore = Objects.requireNonNull(memoryStore, "MemoryStore null olamaz.");
    }

    @Override
    public ToolDefinition getDefinition() {
        return DEFINITION;
    }

    @Override
    public CompletableFuture<ToolResult> execute(String query) {
        return CompletableFuture.supplyAsync(() -> {
            long start = System.currentTimeMillis();
            List<String> personaIds = discoverPersonaIds();

            List<MemoryEntry> allEntries = new ArrayList<>();
            for (String pid : personaIds) {
                allEntries.addAll(memoryStore.all(pid));
            }

            if (allEntries.isEmpty()) {
                long elapsed = System.currentTimeMillis() - start;
                return ToolResult.ok("memory_inspector", "Kalıcı hafıza bankasında henüz kayıtlı anı bulunmuyor.", elapsed);
            }

            String trimmedQuery = query != null ? query.trim() : "";
            List<MemoryEntry> matchedEntries;

            if (trimmedQuery.isEmpty() || trimmedQuery.equalsIgnoreCase("all") || trimmedQuery.equalsIgnoreCase("list")) {
                matchedEntries = allEntries.stream()
                    .sorted(Comparator.comparing(MemoryEntry::isPinned).reversed()
                        .thenComparing(Comparator.comparingDouble(MemoryEntry::getImportance).reversed())
                        .thenComparing(Comparator.comparingLong(MemoryEntry::getUpdatedAtEpochMs).reversed()))
                    .limit(10)
                    .toList();
            } else {
                Set<String> queryTokens = HybridMemoryRetriever.tokenize(trimmedQuery);
                matchedEntries = allEntries.stream()
                    .filter(e -> matchesQuery(e, queryTokens, trimmedQuery.toLowerCase()))
                    .sorted(Comparator.comparing(MemoryEntry::isPinned).reversed()
                        .thenComparing(Comparator.comparingDouble(MemoryEntry::getImportance).reversed())
                        .thenComparing(Comparator.comparingLong(MemoryEntry::getUpdatedAtEpochMs).reversed()))
                    .limit(8)
                    .toList();
            }

            long elapsed = System.currentTimeMillis() - start;
            if (matchedEntries.isEmpty()) {
                return ToolResult.ok("memory_inspector", "Kalıcı hafızada eşleşen anı kaydı bulunamadı: " + trimmedQuery, elapsed);
            }

            StringBuilder sb = new StringBuilder();
            sb.append("### Kalıcı Hafıza Denetim Raporu\n\n");
            if (!trimmedQuery.isEmpty() && !trimmedQuery.equalsIgnoreCase("all") && !trimmedQuery.equalsIgnoreCase("list")) {
                sb.append("**Sorgu:** `").append(trimmedQuery).append("` | **Bulunan:** ").append(matchedEntries.size()).append(" anı\n\n");
            } else {
                sb.append("**Kapsam:** En son ve öne çıkan anılar | **Listelenen:** ").append(matchedEntries.size()).append(" anı\n\n");
            }

            for (int i = 0; i < matchedEntries.size(); i++) {
                MemoryEntry entry = matchedEntries.get(i);
                sb.append(i + 1).append(". ");
                if (entry.isPinned()) {
                    sb.append("[SABİT] ");
                }
                sb.append("**[").append(entry.getType() != null ? entry.getType().name() : "ANLAMSAL").append("]** ");
                sb.append("(Önem: ").append(String.format("%.1f", entry.getImportance())).append(")");
                if (entry.getPersonaId() != null && !entry.getPersonaId().isBlank()) {
                    sb.append(" · *").append(entry.getPersonaId()).append("*");
                }
                sb.append("\n   > ").append(entry.getContent().replace("\n", " ")).append("\n");
                if (entry.getTags() != null && !entry.getTags().isEmpty()) {
                    sb.append("   *Etiketler:* `").append(String.join("`, `", entry.getTags())).append("`\n");
                }
                sb.append("\n");
            }

            return ToolResult.ok("memory_inspector", sb.toString().trim(), elapsed);
        });
    }

    private boolean matchesQuery(MemoryEntry entry, Set<String> queryTokens, String rawLower) {
        if (entry.getContent() != null && entry.getContent().toLowerCase().contains(rawLower)) {
            return true;
        }
        Set<String> contentTokens = HybridMemoryRetriever.tokenize(entry.getContent());
        for (String qt : queryTokens) {
            if (contentTokens.contains(qt)) {
                return true;
            }
            for (String tag : entry.getTags()) {
                if (tag.toLowerCase().contains(qt)) {
                    return true;
                }
            }
        }
        return false;
    }

    private List<String> discoverPersonaIds() {
        List<String> list = new ArrayList<>(List.of("persona-aegis", "persona-oop-mentor", "persona-sentinel-auditor", "persona-hermes-polymath"));
        Path memDir = appPaths.getMemoriesDir();
        if (Files.exists(memDir) && Files.isDirectory(memDir)) {
            try (Stream<Path> s = Files.list(memDir)) {
                s.filter(Files::isRegularFile)
                 .map(p -> p.getFileName().toString())
                 .filter(fn -> fn.endsWith(".json"))
                 .map(fn -> fn.substring(0, fn.length() - 5))
                 .forEach(pid -> {
                     if (!list.contains(pid)) {
                         list.add(pid);
                     }
                 });
            } catch (IOException ignored) {
            }
        }
        return list;
    }
}
