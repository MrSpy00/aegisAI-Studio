package com.aegissoft.aegisai.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Represents a single immutable-style or streaming-updated message in a Conversation.
 * Captures reasoning traces (<think>), persona identity, and brain (provider/model) metadata.
 */
public class ChatMessage {
    private String id;
    private Role role;
    private String content;
    private String reasoningContent;
    private String personaId;
    private String personaName;
    private String providerId;
    private String modelName;
    private long timestampEpochMs;
    private long elapsedMs;
    private List<String> attachedFileNames;

    public ChatMessage() {
        this.id = UUID.randomUUID().toString();
        this.role = Role.USER;
        this.content = "";
        this.reasoningContent = "";
        this.personaId = "";
        this.personaName = "";
        this.providerId = "";
        this.modelName = "";
        this.timestampEpochMs = Instant.now().toEpochMilli();
        this.elapsedMs = 0L;
        this.attachedFileNames = new ArrayList<>();
    }

    public ChatMessage(Role role, String content) {
        this();
        setRole(role);
        setContent(content);
    }

    public static ChatMessage userMessage(String content, List<String> attachments) {
        ChatMessage msg = new ChatMessage(Role.USER, content);
        if (attachments != null) {
            msg.setAttachedFileNames(attachments);
        }
        return msg;
    }

    public static ChatMessage assistantMessage(
        String content,
        String personaId,
        String personaName,
        String providerId,
        String modelName,
        long elapsedMs
    ) {
        ChatMessage msg = new ChatMessage(Role.ASSISTANT, content);
        msg.setPersonaId(personaId);
        msg.setPersonaName(personaName);
        msg.setProviderId(providerId);
        msg.setModelName(modelName);
        msg.setElapsedMs(elapsedMs);
        return msg;
    }

    public static ChatMessage systemMessage(String content) {
        return new ChatMessage(Role.SYSTEM, content);
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Mesaj ID boş olamaz.");
        }
        this.id = id;
    }

    public Role getRole() {
        return role != null ? role : Role.USER;
    }

    public void setRole(Role role) {
        this.role = Objects.requireNonNull(role, "Mesaj rolü boş olamaz.");
    }

    public String getContent() {
        return content != null ? content : "";
    }

    public void setContent(String content) {
        this.content = content != null ? content : "";
    }

    public String getReasoningContent() {
        return reasoningContent != null ? reasoningContent : "";
    }

    public void setReasoningContent(String reasoningContent) {
        this.reasoningContent = reasoningContent != null ? reasoningContent : "";
    }

    public String getPersonaId() {
        return personaId != null ? personaId : "";
    }

    public void setPersonaId(String personaId) {
        this.personaId = personaId != null ? personaId : "";
    }

    public String getPersonaName() {
        return personaName != null ? personaName : "";
    }

    public void setPersonaName(String personaName) {
        this.personaName = personaName != null ? personaName : "";
    }

    public String getProviderId() {
        return providerId != null ? providerId : "";
    }

    public void setProviderId(String providerId) {
        this.providerId = providerId != null ? providerId : "";
    }

    public String getModelName() {
        return modelName != null ? modelName : "";
    }

    public void setModelName(String modelName) {
        this.modelName = modelName != null ? modelName : "";
    }

    public long getTimestampEpochMs() {
        return timestampEpochMs;
    }

    public void setTimestampEpochMs(long timestampEpochMs) {
        this.timestampEpochMs = Math.max(0L, timestampEpochMs);
    }

    public long getElapsedMs() {
        return elapsedMs;
    }

    public void setElapsedMs(long elapsedMs) {
        this.elapsedMs = Math.max(0L, elapsedMs);
    }

    public List<String> getAttachedFileNames() {
        return attachedFileNames == null ? List.of() : Collections.unmodifiableList(attachedFileNames);
    }

    public void setAttachedFileNames(List<String> attachedFileNames) {
        this.attachedFileNames = attachedFileNames == null ? new ArrayList<>() : new ArrayList<>(attachedFileNames);
    }

    public int getEstimatedTokens() {
        int chars = getContent().length() + getReasoningContent().length();
        return Math.max(1, (chars + 3) / 4);
    }
}
