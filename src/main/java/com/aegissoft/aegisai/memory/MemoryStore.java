package com.aegissoft.aegisai.memory;

import com.aegissoft.aegisai.model.MemoryEntry;

import java.util.List;

/**
 * Contract for managing per-persona persistent memories.
 * Decouples memory persistence from PersonaPromptBuilder, ChatService, and ReflectionService.
 */
public interface MemoryStore {
    void add(String personaId, MemoryEntry entry);

    List<MemoryEntry> all(String personaId);

    void update(String personaId, MemoryEntry entry);

    void delete(String personaId, String entryId);

    void clearAll(String personaId);
}
