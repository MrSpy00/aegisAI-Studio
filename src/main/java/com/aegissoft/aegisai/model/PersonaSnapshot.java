package com.aegissoft.aegisai.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Captures a point-in-time state snapshot of a Persona's Mood and Opinions
 * so the user can inspect cognitive evolution or roll back to a prior state.
 */
public class PersonaSnapshot {
    private String snapshotId;
    private int generation;
    private String label;
    private Mood moodSnapshot;
    private List<Opinion> opinionsSnapshot;
    private long timestampEpochMs;

    public PersonaSnapshot() {
        this.snapshotId = UUID.randomUUID().toString();
        this.generation = 1;
        this.label = "Başlangıç Durumu";
        this.moodSnapshot = new Mood();
        this.opinionsSnapshot = new ArrayList<>();
        this.timestampEpochMs = Instant.now().toEpochMilli();
    }

    public PersonaSnapshot(int generation, String label, Mood mood, List<Opinion> opinions) {
        this();
        this.generation = generation;
        this.label = label != null ? label : "Evrim #" + generation;
        this.moodSnapshot = mood != null ? mood.copy() : new Mood();
        this.opinionsSnapshot = new ArrayList<>();
        if (opinions != null) {
            for (Opinion op : opinions) {
                this.opinionsSnapshot.add(op.copy());
            }
        }
    }

    public String getSnapshotId() {
        return snapshotId;
    }

    public void setSnapshotId(String snapshotId) {
        this.snapshotId = snapshotId;
    }

    public int getGeneration() {
        return generation;
    }

    public void setGeneration(int generation) {
        this.generation = generation;
    }

    public String getLabel() {
        return label != null ? label : "Snapshot #" + generation;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public Mood getMoodSnapshot() {
        return moodSnapshot;
    }

    public void setMoodSnapshot(Mood moodSnapshot) {
        this.moodSnapshot = moodSnapshot;
    }

    public List<Opinion> getOpinionsSnapshot() {
        return opinionsSnapshot != null ? opinionsSnapshot : List.of();
    }

    public void setOpinionsSnapshot(List<Opinion> opinionsSnapshot) {
        this.opinionsSnapshot = opinionsSnapshot != null ? new ArrayList<>(opinionsSnapshot) : new ArrayList<>();
    }

    public long getTimestampEpochMs() {
        return timestampEpochMs;
    }

    public void setTimestampEpochMs(long timestampEpochMs) {
        this.timestampEpochMs = timestampEpochMs;
    }

    @Override
    public String toString() {
        return "Nesil " + generation + " — " + getLabel();
    }
}
