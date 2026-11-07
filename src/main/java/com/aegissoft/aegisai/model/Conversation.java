package com.aegissoft.aegisai.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Represents a persistent chat session.
 * Demonstrates Composition (owns List<ChatMessage>) and Association (references Persona by personaId
 * so that the Persona lives independently across conversations and brain swaps).
 */
public class Conversation {
    private String id;
    private String title;
    private String personaId;
    private String activeProfileId;
    private String activeModel;
    private boolean pinned;
    private long createdAtEpochMs;
    private long updatedAtEpochMs;
    private List<ChatMessage> messages;

    public Conversation() {
        this.id = UUID.randomUUID().toString();
        this.title = "Yeni Sohbet";
        this.personaId = "persona-aegis-prime";
        this.activeProfileId = "profile-mock";
        this.activeModel = ProviderPreset.OFFLINE_MOCK.getDefaultModel();
        this.pinned = false;
        long now = Instant.now().toEpochMilli();
        this.createdAtEpochMs = now;
        this.updatedAtEpochMs = now;
        this.messages = new ArrayList<>();
    }

    public Conversation(String title, String personaId, String activeProfileId, String activeModel) {
        this();
        setTitle(title);
        setPersonaId(personaId);
        setActiveProfileId(activeProfileId);
        setActiveModel(activeModel);
    }

    public void addMessage(ChatMessage message) {
        Objects.requireNonNull(message, "Eklenecek mesaj null olamaz.");
        if (this.messages == null) {
            this.messages = new ArrayList<>();
        }
        this.messages.add(message);
        this.updatedAtEpochMs = Instant.now().toEpochMilli();
        if ("Yeni Sohbet".equals(this.title) && message.getRole() == Role.USER && !message.getContent().isBlank()) {
            String clean = message.getContent().replaceAll("\\s+", " ").trim();
            this.title = clean.length() > 38 ? clean.substring(0, 38) + "…" : clean;
        }
    }

    public boolean removeLastAssistantMessage() {
        if (messages == null || messages.isEmpty()) {
            return false;
        }
        for (int i = messages.size() - 1; i >= 0; i--) {
            if (messages.get(i).getRole() == Role.ASSISTANT) {
                messages.remove(i);
                this.updatedAtEpochMs = Instant.now().toEpochMilli();
                return true;
            }
        }
        return false;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Sohbet ID boş olamaz.");
        }
        this.id = id;
    }

    public String getTitle() {
        return title != null ? title : "Sohbet";
    }

    public void setTitle(String title) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Sohbet başlığı boş olamaz.");
        }
        this.title = title.trim();
        this.updatedAtEpochMs = Instant.now().toEpochMilli();
    }

    public String getPersonaId() {
        return personaId;
    }

    public void setPersonaId(String personaId) {
        if (personaId == null || personaId.isBlank()) {
            throw new IllegalArgumentException("Persona ID boş olamaz.");
        }
        this.personaId = personaId;
    }

    public String getActiveProfileId() {
        return activeProfileId;
    }

    public void setActiveProfileId(String activeProfileId) {
        if (activeProfileId == null || activeProfileId.isBlank()) {
            throw new IllegalArgumentException("Profil ID boş olamaz.");
        }
        this.activeProfileId = activeProfileId;
    }

    public String getActiveModel() {
        return activeModel != null ? activeModel : "";
    }

    public void setActiveModel(String activeModel) {
        this.activeModel = activeModel != null ? activeModel.trim() : "";
    }

    public boolean isPinned() {
        return pinned;
    }

    public void setPinned(boolean pinned) {
        this.pinned = pinned;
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

    public List<ChatMessage> getMessages() {
        if (messages == null) {
            return List.of();
        }
        return Collections.unmodifiableList(messages);
    }

    public void setMessages(List<ChatMessage> messages) {
        this.messages = messages == null ? new ArrayList<>() : new ArrayList<>(messages);
    }

    @Override
    public String toString() {
        return getTitle();
    }
}
