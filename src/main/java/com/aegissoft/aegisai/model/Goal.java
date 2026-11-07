package com.aegissoft.aegisai.model;

import java.util.UUID;

/**
 * Represents an active cognitive or pedagogical goal pursued by a Persona across sessions.
 */
public class Goal {
    private String id;
    private String description;
    private int priority;    // 1 (Highest) to 5
    private double progress; // [0.0 - 1.0]
    private boolean completed;

    public Goal() {
        this.id = UUID.randomUUID().toString();
        this.description = "";
        this.priority = 1;
        this.progress = 0.0;
        this.completed = false;
    }

    public Goal(String description, int priority, double progress) {
        this();
        setDescription(description);
        setPriority(priority);
        setProgress(progress);
    }

    public Goal copy() {
        Goal g = new Goal(description, priority, progress);
        g.setId(this.id);
        g.setCompleted(this.completed);
        return g;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Hedef ID boş olamaz.");
        }
        this.id = id.trim();
    }

    public String getDescription() {
        return description != null ? description : "";
    }

    public void setDescription(String description) {
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("Hedef açıklaması boş olamaz.");
        }
        this.description = description.trim();
    }

    public int getPriority() {
        return priority;
    }

    public void setPriority(int priority) {
        this.priority = Math.max(1, Math.min(5, priority));
    }

    public double getProgress() {
        return progress;
    }

    public void setProgress(double progress) {
        if (Double.isNaN(progress)) {
            this.progress = 0.0;
            return;
        }
        this.progress = Math.max(0.0, Math.min(1.0, Math.round(progress * 100.0) / 100.0));
        if (this.progress >= 1.0) {
            this.completed = true;
        }
    }

    public boolean isCompleted() {
        return completed;
    }

    public void setCompleted(boolean completed) {
        this.completed = completed;
    }

    @Override
    public String toString() {
        return "[P" + priority + "] " + getDescription() + " (%" + (int) Math.round(progress * 100) + ")";
    }
}
