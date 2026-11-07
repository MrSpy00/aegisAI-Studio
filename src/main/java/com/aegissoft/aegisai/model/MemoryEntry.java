package com.aegissoft.aegisai.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Represents a single persistent memory unit inside a Persona's MemoryStore.
 * Encapsulates content, category, importance weight [0.0 - 1.0], tags, and pin status.
 */
public class MemoryEntry {
    private String id;
    private String personaId;
    private MemoryType type;
    private String content;
    private double importance;
    private boolean pinned;
    private List<String> tags;
    private long createdAtEpochMs;
    private long updatedAtEpochMs;

    public MemoryEntry() {
        this.id = UUID.randomUUID().toString();
        this.personaId = "";
        this.type = MemoryType.EPISODIC;
        this.content = "";
        this.importance = 0.7;
        this.pinned = false;
        this.tags = new ArrayList<>();
        long now = Instant.now().toEpochMilli();
        this.createdAtEpochMs = now;
        this.updatedAtEpochMs = now;
    }

    public MemoryEntry(String personaId, MemoryType type, String content, double importance, List<String> tags) {
        this();
        setPersonaId(personaId);
        setType(type);
        setContent(content);
        setImportance(importance);
        setTags(tags);
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Anı ID boş olamaz.");
        }
        this.id = id.trim();
    }

    public String getPersonaId() {
        return personaId != null ? personaId : "";
    }

    public void setPersonaId(String personaId) {
        this.personaId = personaId != null ? personaId.trim() : "";
    }

    public MemoryType getType() {
        return type != null ? type : MemoryType.EPISODIC;
    }

    public void setType(MemoryType type) {
        this.type = Objects.requireNonNull(type, "Anı türü boş olamaz.");
    }

    public String getContent() {
        return content != null ? content : "";
    }

    public void setContent(String content) {
        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("Anı içeriği boş olamaz.");
        }
        this.content = content.trim();
        this.updatedAtEpochMs = Instant.now().toEpochMilli();
    }

    public double getImportance() {
        return importance;
    }

    public void setImportance(double importance) {
        if (Double.isNaN(importance)) {
            this.importance = 0.5;
            return;
        }
        this.importance = Math.max(0.0, Math.min(1.0, Math.round(importance * 100.0) / 100.0));
    }

    public boolean isPinned() {
        return pinned;
    }

    public void setPinned(boolean pinned) {
        this.pinned = pinned;
        this.updatedAtEpochMs = Instant.now().toEpochMilli();
    }

    public List<String> getTags() {
        return tags == null ? List.of() : Collections.unmodifiableList(tags);
    }

    public void setTags(List<String> tags) {
        this.tags = tags == null ? new ArrayList<>() : new ArrayList<>(tags);
    }

    public long getCreatedAtEpochMs() {
        return createdAtEpochMs;
    }

    public void setCreatedAtEpochMs(long createdAtEpochMs) {
        this.createdAtEpochMs = createdAtEpochMs;
    }

    public long getUpdatedAtEpochMs() {
        return updatedAtEpochMs;
    }

    public void setUpdatedAtEpochMs(long updatedAtEpochMs) {
        this.updatedAtEpochMs = updatedAtEpochMs;
    }

    @Override
    public String toString() {
        return "[" + getType().getTitle() + "] " + getContent();
    }
}
