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
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

public class JsonMemoryStore implements MemoryStore {
    private static final Type MEMORY_LIST_TYPE = new TypeToken<List<MemoryEntry>>() {}.getType();

    private final AppPaths appPaths;
    private final Gson gson;
    private final Map<String, List<MemoryEntry>> memoryCache = new ConcurrentHashMap<>();

    public JsonMemoryStore(AppPaths appPaths) {
        this.appPaths = Objects.requireNonNull(appPaths, "AppPaths null olamaz.");
        this.gson = new GsonBuilder().setPrettyPrinting().create();
        seedInitialMemoriesIfNeeded();
    }

    private synchronized void seedInitialMemoriesIfNeeded() {
        migrateLegacyMemoryFile("persona-aegis-prime", "persona-aegis");
        migrateLegacyMemoryFile("persona-aegis-ai", "persona-aegis");
        for (String id : List.of("persona-aegis", "persona-oop-mentor", "persona-sentinel-auditor", "persona-hermes-polymath")) {
            Path memFile = memoryFileFor(id);
            if (!Files.exists(memFile)) {
                writeList(id, List.of());
            }
        }
    }

    private void migrateLegacyMemoryFile(String legacyId, String canonicalId) {
        Path legacyFile = memoryFileFor(legacyId);
        if (!Files.exists(legacyFile)) {
            return;
        }
        List<MemoryEntry> legacyEntries = readFromDisk(legacyId);
        for (MemoryEntry entry : legacyEntries) {
            add(canonicalId, entry);
        }
        try {
            Files.deleteIfExists(legacyFile);
            memoryCache.remove(legacyId);
        } catch (IOException ignored) {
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
        List<MemoryEntry> cached = memoryCache.get(personaId);
        if (cached != null) {
            return List.copyOf(cached);
        }
        List<MemoryEntry> loaded = readFromDisk(personaId);
        memoryCache.put(personaId, loaded);
        return List.copyOf(loaded);
    }

    private List<MemoryEntry> readFromDisk(String personaId) {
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
                .thenComparing(Comparator.comparingDouble(MemoryEntry::getImportance).reversed())
                .thenComparing(Comparator.comparingLong(MemoryEntry::getUpdatedAtEpochMs).reversed()));
            return valid;
        } catch (Exception corruptedException) {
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
        List<MemoryEntry> sorted = new ArrayList<>(entries);
        sorted.sort(Comparator.comparing(MemoryEntry::isPinned).reversed()
            .thenComparing(Comparator.comparingDouble(MemoryEntry::getImportance).reversed())
            .thenComparing(Comparator.comparingLong(MemoryEntry::getUpdatedAtEpochMs).reversed()));
        memoryCache.put(personaId, sorted);

        Path file = memoryFileFor(personaId);
        Path temp = file.resolveSibling(file.getFileName().toString() + ".tmp");
        try {
            String json = gson.toJson(sorted);
            Files.writeString(temp, json, StandardCharsets.UTF_8);
            Files.move(temp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            try {
                Files.writeString(file, gson.toJson(sorted), StandardCharsets.UTF_8);
            } catch (IOException ex) {
                throw new IllegalStateException("Hafıza dosyası yazılamadı: " + file, ex);
            }
        }
    }

    private Path memoryFileFor(String personaId) {
        String safe = personaId.replaceAll("[^a-zA-Z0-9._-]", "_");
        return appPaths.getMemoriesDir().resolve(safe + ".json");
    }
}
