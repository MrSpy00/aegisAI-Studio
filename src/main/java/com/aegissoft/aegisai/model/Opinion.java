package com.aegissoft.aegisai.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Represents a structured opinion or architectural stance held by a Persona.
 * Opinions can evolve over time via ReflectionService as the persona encounters new arguments or evidence.
 */
public class Opinion {
    private String id;
    private String topic;
    private String stance;
    private double confidence; // [0.0 - 1.0]
    private String rationale;
    private long updatedAtEpochMs;

    public Opinion() {
        this.id = UUID.randomUUID().toString();
        this.topic = "";
        this.stance = "";
        this.confidence = 0.80;
        this.rationale = "";
        this.updatedAtEpochMs = Instant.now().toEpochMilli();
    }

    public Opinion(String topic, String stance, double confidence, String rationale) {
        this();
        setTopic(topic);
        setStance(stance);
        setConfidence(confidence);
        setRationale(rationale);
    }

    public Opinion copy() {
        Opinion copy = new Opinion(topic, stance, confidence, rationale);
        copy.setId(this.id);
        copy.setUpdatedAtEpochMs(this.updatedAtEpochMs);
        return copy;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Görüş ID boş olamaz.");
        }
        this.id = id.trim();
    }

    public String getTopic() {
        return topic != null ? topic : "";
    }

    public void setTopic(String topic) {
        if (topic == null || topic.isBlank()) {
            throw new IllegalArgumentException("Görüş konusu boş olamaz.");
        }
        this.topic = topic.trim();
        this.updatedAtEpochMs = Instant.now().toEpochMilli();
    }

    public String getStance() {
        return stance != null ? stance : "";
    }

    public void setStance(String stance) {
        if (stance == null || stance.isBlank()) {
            throw new IllegalArgumentException("Görüş duruşu (stance) boş olamaz.");
        }
        this.stance = stance.trim();
        this.updatedAtEpochMs = Instant.now().toEpochMilli();
    }

    public double getConfidence() {
        return confidence;
    }

    public void setConfidence(double confidence) {
        if (Double.isNaN(confidence)) {
            this.confidence = 0.5;
            return;
        }
        this.confidence = Math.max(0.0, Math.min(1.0, Math.round(confidence * 100.0) / 100.0));
    }

    public String getRationale() {
        return rationale != null ? rationale : "";
    }

    public void setRationale(String rationale) {
        this.rationale = rationale != null ? rationale.trim() : "";
    }

    public long getUpdatedAtEpochMs() {
        return updatedAtEpochMs;
    }

    public void setUpdatedAtEpochMs(long updatedAtEpochMs) {
        this.updatedAtEpochMs = updatedAtEpochMs;
    }

    @Override
    public String toString() {
        return getTopic() + " → " + getStance() + " (%" + (int) Math.round(confidence * 100) + ")";
    }
}
