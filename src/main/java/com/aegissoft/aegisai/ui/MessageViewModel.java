package com.aegissoft.aegisai.ui;

import com.aegissoft.aegisai.model.ChatMessage;
import com.aegissoft.aegisai.model.Role;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.LongProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleLongProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

import java.util.List;

public class MessageViewModel {
    private final Role role;
    private final StringProperty content = new SimpleStringProperty("");
    private final StringProperty reasoning = new SimpleStringProperty("");
    private final StringProperty authorLabel = new SimpleStringProperty("");
    private final StringProperty brainBadge = new SimpleStringProperty("");
    private final LongProperty elapsedMs = new SimpleLongProperty(0L);
    private final BooleanProperty streaming = new SimpleBooleanProperty(false);
    private final BooleanProperty reasoningExpanded = new SimpleBooleanProperty(false);
    private final List<String> attachedFiles;
    private final long timestampEpochMs;

    public MessageViewModel(
        Role role,
        String initialContent,
        String initialReasoning,
        String authorLabel,
        String brainBadge,
        long elapsedMs,
        List<String> attachedFiles
    ) {
        this(role, initialContent, initialReasoning, authorLabel, brainBadge, elapsedMs, attachedFiles, System.currentTimeMillis());
    }

    public MessageViewModel(
        Role role,
        String initialContent,
        String initialReasoning,
        String authorLabel,
        String brainBadge,
        long elapsedMs,
        List<String> attachedFiles,
        long timestampEpochMs
    ) {
        this.role = role != null ? role : Role.USER;
        this.content.set(initialContent != null ? initialContent : "");
        this.reasoning.set(initialReasoning != null ? initialReasoning : "");
        this.authorLabel.set(authorLabel != null ? authorLabel : "");
        this.brainBadge.set(brainBadge != null ? brainBadge : "");
        this.elapsedMs.set(elapsedMs);
        this.attachedFiles = attachedFiles != null ? List.copyOf(attachedFiles) : List.of();
        this.timestampEpochMs = timestampEpochMs > 0 ? timestampEpochMs : System.currentTimeMillis();
    }

    public String getFormattedTime() {
        return java.time.Instant.ofEpochMilli(timestampEpochMs)
            .atZone(java.time.ZoneId.systemDefault())
            .format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"));
    }

    public static MessageViewModel fromDomain(ChatMessage message) {
        String author = switch (message.getRole()) {
            case USER -> "Sen";
            case ASSISTANT, COUNCIL_MEMBER -> message.getPersonaName().isBlank() ? "Persona" : message.getPersonaName();
            case SYSTEM -> "Sistem";
        };
        String badge = message.getModelName().isBlank()
            ? ""
            : "Beyin: " + message.getModelName();
        String displayContent = message.getContent();
        if (displayContent != null && (displayContent.contains("<dots_function_call") || displayContent.contains("<invoke") || displayContent.contains("<tool_call") || displayContent.contains("[TOOL_CALL:"))) {
            displayContent = com.aegissoft.aegisai.tool.ToolExecutionService.stripToolCalls(displayContent);
            if (displayContent.isBlank()) {
                displayContent = "*[aegisAI Otonom Ajan Aracı Yürütüldü]*";
            }
        }
        return new MessageViewModel(
            message.getRole(),
            displayContent,
            message.getReasoningContent(),
            author,
            badge,
            message.getElapsedMs(),
            message.getAttachedFileNames(),
            message.getTimestampEpochMs()
        );
    }

    public void appendToken(String token) {
        this.content.set(this.content.get() + token);
    }

    public void appendReasoningToken(String token) {
        this.reasoning.set(this.reasoning.get() + token);
    }

    public Role getRole() {
        return role;
    }

    public String getContent() {
        return content.get();
    }

    public StringProperty contentProperty() {
        return content;
    }

    public String getReasoning() {
        return reasoning.get();
    }

    public StringProperty reasoningProperty() {
        return reasoning;
    }

    public String getAuthorLabel() {
        return authorLabel.get();
    }

    public StringProperty authorLabelProperty() {
        return authorLabel;
    }

    public String getBrainBadge() {
        return brainBadge.get();
    }

    public StringProperty brainBadgeProperty() {
        return brainBadge;
    }

    public long getElapsedMs() {
        return elapsedMs.get();
    }

    public LongProperty elapsedMsProperty() {
        return elapsedMs;
    }

    public boolean isStreaming() {
        return streaming.get();
    }

    public BooleanProperty streamingProperty() {
        return streaming;
    }

    public boolean isReasoningExpanded() {
        return reasoningExpanded.get();
    }

    public void setReasoningExpanded(boolean expanded) {
        this.reasoningExpanded.set(expanded);
    }

    public BooleanProperty reasoningExpandedProperty() {
        return reasoningExpanded;
    }

    public List<String> getAttachedFiles() {
        return attachedFiles;
    }
}
