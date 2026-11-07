package com.aegissoft.aegisai.model;

/**
 * Defines how an API key is resolved at runtime without ever writing plaintext keys into chat or persona files.
 */
public enum KeySourceType {
    NONE("Anahtar Gerekmez (Yerel)"),
    ENV_VAR("Ortam Değişkeni (ENV)"),
    SESSION_MEMORY("Yalnızca Oturum Belleği (RAM)"),
    ENCRYPTED_VAULT("AES-256-GCM Şifreli Kasa");

    private final String label;

    KeySourceType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
