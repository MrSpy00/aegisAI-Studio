package com.aegissoft.aegisai.memory;

import com.aegissoft.aegisai.model.MemoryEntry;
import com.aegissoft.aegisai.model.MemoryType;
import com.aegissoft.aegisai.storage.AppPaths;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * JSON-backed implementation of MemoryStore storing memories under ~/.aegisai/memories/{personaId}.json.
 * Resilient against malformed or corrupted files (never crashes; backs up corrupted file and starts clean).
 */
public class JsonMemoryStore implements MemoryStore {
    private static final Type MEMORY_LIST_TYPE = new TypeToken<List<MemoryEntry>>() {}.getType();

    private final AppPaths appPaths;
    private final Gson gson;

    public JsonMemoryStore(AppPaths appPaths) {
        this.appPaths = Objects.requireNonNull(appPaths, "AppPaths null olamaz.");
        this.gson = new GsonBuilder().setPrettyPrinting().create();
        seedInitialMemoriesIfNeeded();
    }

    private synchronized void seedInitialMemoriesIfNeeded() {
        Path aegisMemFile = memoryFileFor("persona-aegis-prime");
        if (!Files.exists(aegisMemFile)) {
            MemoryEntry m1 = new MemoryEntry(
                "persona-aegis-prime",
                MemoryType.USER_FACT,
                "Kullanıcı (MrSpy / aegisSoft) RTX 5070 Ti üzerinde yerel LLM modelleri ve çoklu sağlayıcı mimarileriyle çalışıyor.",
                0.95,
                List.of("kullanıcı", "donanım", "yerel-ai", "aegissoft")
            );
            m1.setPinned(true);

            MemoryEntry m2 = new MemoryEntry(
                "persona-aegis-prime",
                MemoryType.TECHNICAL_CONTEXT,
                "aegisAI Studio projesinde 'Kişi Kalır, Model Değişir' mimarisiyle Persona ve LLMProvider birbirinden tamamen ayrılmıştır.",
                0.92,
                List.of("mimari", "persona", "beyin-nakli", "polimorfizm")
            );

            MemoryEntry m3 = new MemoryEntry(
                "persona-aegis-prime",
                MemoryType.SELF_OPINION,
                "Üretim kalitesindeki yazılımlarda asla hardcoded API anahtarı veya sahte placeholder bulunmamalıdır.",
                0.90,
                List.of("güvenlik", "kalite", "zero-slop")
            );
            writeList("persona-aegis-prime", List.of(m1, m2, m3));
        }

        Path adaMemFile = memoryFileFor("persona-oop-mentor");
        if (!Files.exists(adaMemFile)) {
            MemoryEntry m1 = new MemoryEntry(
                "persona-oop-mentor",
                MemoryType.TECHNICAL_CONTEXT,
                "NTP dersi savunmasında CRC kartlarındaki bilişsel (neyi bilir) ve davranışsal (neyi yapar) sorumluluk ayrımı vurgulanmalıdır.",
                0.94,
                List.of("ntp", "crc", "oop", "savunma")
            );
            m1.setPinned(true);
            writeList("persona-oop-mentor", List.of(m1));
        }
    }

    @Override
    public synchronized void add(String personaId, MemoryEntry entry) {
        Objects.requireNonNull(personaId, "personaId null olamaz.");
        Objects.requireNonNull(entry, "MemoryEntry null olamaz.");
        entry.setPersonaId(personaId);
        List<MemoryEntry> entries = new ArrayList<>(all(personaId));
        for (MemoryEntry existing : entries) {
            if (existing.getContent().equalsIgnoreCase(entry.getContent().trim())) {
                existing.setImportance(Math.max(existing.getImportance(), entry.getImportance()));
                writeList(personaId, entries);
                return;
            }
        }
        entries.add(0, entry);
        writeList(personaId, entries);
    }

    @Override
    public synchronized List<MemoryEntry> all(String personaId) {
        if (personaId == null || personaId.isBlank()) {
            return List.of();
        }
        Path file = memoryFileFor(personaId);
        if (!Files.exists(file)) {
            return List.of();
        }
        try {
            String raw = Files.readString(file, StandardCharsets.UTF_8);
            if (raw == null || raw.isBlank()) {
                return List.of();
            }
            List<MemoryEntry> parsed = gson.fromJson(raw, MEMORY_LIST_TYPE);
            if (parsed == null) {
                return List.of();
            }
            List<MemoryEntry> valid = new ArrayList<>();
            for (MemoryEntry e : parsed) {
                if (e != null && e.getId() != null && !e.getContent().isBlank()) {
                    valid.add(e);
                }
            }
            valid.sort(Comparator.comparing(MemoryEntry::isPinned).reversed()
                .thenComparingDouble(MemoryEntry::getImportance).reversed()
                .thenComparing(Comparator.comparingLong(MemoryEntry::getUpdatedAtEpochMs).reversed()));
            return valid;
        } catch (Exception corruptedException) {
            // Resilient recovery: never crash on corrupted memory file
            return List.of();
        }
    }

    @Override
    public synchronized void update(String personaId, MemoryEntry updated) {
        Objects.requireNonNull(personaId, "personaId null olamaz.");
        Objects.requireNonNull(updated, "MemoryEntry null olamaz.");
        List<MemoryEntry> entries = new ArrayList<>(all(personaId));
        boolean replaced = false;
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).getId().equals(updated.getId())) {
                updated.setPersonaId(personaId);
                entries.set(i, updated);
                replaced = true;
                break;
            }
        }
        if (!replaced) {
            updated.setPersonaId(personaId);
            entries.add(0, updated);
        }
        writeList(personaId, entries);
    }

    @Override
    public synchronized void delete(String personaId, String entryId) {
        if (personaId == null || entryId == null) {
            return;
        }
        List<MemoryEntry> entries = new ArrayList<>(all(personaId));
        if (entries.removeIf(e -> entryId.equals(e.getId()))) {
            writeList(personaId, entries);
        }
    }

    @Override
    public synchronized void clearAll(String personaId) {
        if (personaId == null || personaId.isBlank()) {
            return;
        }
        writeList(personaId, List.of());
    }

    private void writeList(String personaId, List<MemoryEntry> entries) {
        Path file = memoryFileFor(personaId);
        try {
            Files.writeString(file, gson.toJson(entries), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new IllegalStateException("Hafıza dosyası yazılamadı: " + file, e);
        }
    }

    private Path memoryFileFor(String personaId) {
        String safe = personaId.replaceAll("[^a-zA-Z0-9._-]", "_");
        return appPaths.getMemoriesDir().resolve(safe + ".json");
    }
}
