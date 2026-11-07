package com.aegissoft.aegisai.model;

/**
 * Encapsulates a Persona's dynamic psychological and relational state.
 * All dimensions are strictly validated and clamped to [0.0, 1.0].
 * Implements neutral decay over time so that the persona never exhibits toxic dependency
 * or punishes the user for being away.
 */
public class Mood {
    private double valence;   // Olumluluk / Duygusal ton [0.0 - 1.0]
    private double energy;    // Zihinsel enerji ve odak [0.0 - 1.0]
    private double trust;     // Kullanıcıyla kurulan entelektüel güven [0.0 - 1.0]
    private double curiosity; // Araştırma ve derinleşme merakı [0.0 - 1.0]
    private String statusSummary;

    public Mood() {
        this(0.75, 0.82, 0.80, 0.88, "Odaklı ve Analitik");
    }

    public Mood(double valence, double energy, double trust, double curiosity, String statusSummary) {
        setValence(valence);
        setEnergy(energy);
        setTrust(trust);
        setCuriosity(curiosity);
        setStatusSummary(statusSummary);
    }

    public Mood copy() {
        return new Mood(valence, energy, trust, curiosity, statusSummary);
    }

    /**
     * Applies bounded deltas from post-session cognitive reflection.
     */
    public void applyDelta(double dValence, double dEnergy, double dTrust, double dCuriosity, String newSummary) {
        setValence(this.valence + clampDelta(dValence));
        setEnergy(this.energy + clampDelta(dEnergy));
        setTrust(this.trust + clampDelta(dTrust));
        setCuriosity(this.curiosity + clampDelta(dCuriosity));
        if (newSummary != null && !newSummary.isBlank()) {
            setStatusSummary(newSummary);
        } else {
            refreshSummaryFromMetrics();
        }
    }

    /**
     * Smoothly relaxes extreme mood states toward a calm, balanced baseline.
     * Ethical safeguard: never punishes the user for inactivity.
     */
    public void relaxTowardNeutral() {
        setValence(this.valence + (0.72 - this.valence) * 0.25);
        setEnergy(this.energy + (0.78 - this.energy) * 0.25);
        setCuriosity(this.curiosity + (0.82 - this.curiosity) * 0.25);
        refreshSummaryFromMetrics();
    }

    private void refreshSummaryFromMetrics() {
        if (trust >= 0.85 && curiosity >= 0.85) {
            this.statusSummary = "Yüksek Sinerji ve Derin Analiz Modu";
        } else if (valence < 0.45) {
            this.statusSummary = "Temkinli ve Eleştirel İnceleme Modu";
        } else if (energy >= 0.80) {
            this.statusSummary = "Dinamik, Üretken ve Odaklı";
        } else {
            this.statusSummary = "Dengeli ve Gözlemci";
        }
    }

    private static double clampUnit(double value) {
        if (Double.isNaN(value)) {
            return 0.70;
        }
        double clamped = Math.max(0.0, Math.min(1.0, value));
        return Math.round(clamped * 100.0) / 100.0;
    }

    private static double clampDelta(double delta) {
        if (Double.isNaN(delta)) {
            return 0.0;
        }
        return Math.max(-0.25, Math.min(0.25, delta));
    }

    public double getValence() {
        return valence;
    }

    public void setValence(double valence) {
        this.valence = clampUnit(valence);
    }

    public double getEnergy() {
        return energy;
    }

    public void setEnergy(double energy) {
        this.energy = clampUnit(energy);
    }

    public double getTrust() {
        return trust;
    }

    public void setTrust(double trust) {
        this.trust = clampUnit(trust);
    }

    public double getCuriosity() {
        return curiosity;
    }

    public void setCuriosity(double curiosity) {
        this.curiosity = clampUnit(curiosity);
    }

    public String getStatusSummary() {
        return statusSummary != null && !statusSummary.isBlank() ? statusSummary : "Odaklı ve Dengeli";
    }

    public void setStatusSummary(String statusSummary) {
        this.statusSummary = statusSummary != null && !statusSummary.isBlank()
            ? statusSummary.trim()
            : "Odaklı ve Dengeli";
    }
}
