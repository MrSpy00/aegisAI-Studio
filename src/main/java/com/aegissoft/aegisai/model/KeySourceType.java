package com.aegissoft.aegisai.model;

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
