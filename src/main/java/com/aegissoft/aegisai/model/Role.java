package com.aegissoft.aegisai.model;

/**
 * Represents the speaker role in a conversation or multi-persona council session.
 */
public enum Role {
    SYSTEM("system", "Sistem"),
    USER("user", "Kullanıcı"),
    ASSISTANT("assistant", "Persona"),
    COUNCIL_MEMBER("assistant", "Konsey Üyesi");

    private final String wireValue;
    private final String displayLabel;

    Role(String wireValue, String displayLabel) {
        this.wireValue = wireValue;
        this.displayLabel = displayLabel;
    }

    public String getWireValue() {
        return wireValue;
    }

    public String getDisplayLabel() {
        return displayLabel;
    }
}
