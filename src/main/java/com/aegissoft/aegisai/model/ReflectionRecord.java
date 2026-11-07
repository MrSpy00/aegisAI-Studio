package com.aegissoft.aegisai.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Stores a chronological entry in the Persona's inner reflection journal.
 */
public class ReflectionRecord {
    private String id;
    private String conversationTitle;
    private String brainUsed;
    private String journalNarrative;
    private int memoriesAdded;
    private int opinionsUpdated;
    private long timestampEpochMs;

    public ReflectionRecord() {
        this.id = UUID.randomUUID().toString();
        this.conversationTitle = "";
        this.brainUsed = "";
        this.journalNarrative = "";
        this.memoriesAdded = 0;
        this.opinionsUpdated = 0;
        this.timestampEpochMs = Instant.now().toEpochMilli();
    }

    public ReflectionRecord(
        String conversationTitle,
        String brainUsed,
        String journalNarrative,
        int memoriesAdded,
        int opinionsUpdated
    ) {
        this();
        this.conversationTitle = conversationTitle != null ? conversationTitle : "";
        this.brainUsed = brainUsed != null ? brainUsed : "";
        this.journalNarrative = journalNarrative != null ? journalNarrative : "";
        this.memoriesAdded = Math.max(0, memoriesAdded);
        this.opinionsUpdated = Math.max(0, opinionsUpdated);
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id != null ? id : UUID.randomUUID().toString();
    }

    public String getConversationTitle() {
        return conversationTitle != null ? conversationTitle : "";
    }

    public void setConversationTitle(String conversationTitle) {
        this.conversationTitle = conversationTitle != null ? conversationTitle : "";
    }

    public String getBrainUsed() {
        return brainUsed != null ? brainUsed : "";
    }

    public void setBrainUsed(String brainUsed) {
        this.brainUsed = brainUsed != null ? brainUsed : "";
    }

    public String getJournalNarrative() {
        return journalNarrative != null ? journalNarrative : "";
    }

    public void setJournalNarrative(String journalNarrative) {
        this.journalNarrative = journalNarrative != null ? journalNarrative : "";
    }

    public int getMemoriesAdded() {
        return memoriesAdded;
    }

    public void setMemoriesAdded(int memoriesAdded) {
        this.memoriesAdded = Math.max(0, memoriesAdded);
    }

    public int getOpinionsUpdated() {
        return opinionsUpdated;
    }

    public void setOpinionsUpdated(int opinionsUpdated) {
        this.opinionsUpdated = Math.max(0, opinionsUpdated);
    }

    public long getTimestampEpochMs() {
        return timestampEpochMs;
    }

    public void setTimestampEpochMs(long timestampEpochMs) {
        this.timestampEpochMs = timestampEpochMs;
    }
}
