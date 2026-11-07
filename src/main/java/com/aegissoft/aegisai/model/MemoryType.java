package com.aegissoft.aegisai.model;

/**
 * Categorizes persistent memories belonging to a Persona entity.
 */
public enum MemoryType {
    USER_FACT("Kullanıcı Gerçeği", "Kullanıcı, donanımı, tercihleri veya projeleri hakkında öğrenilen kalıcı bilgi"),
    EPISODIC("Olay / Oturum Anısı", "Birlikte çözülen problemler ve geçmiş oturumlardaki önemli etkileşimler"),
    SELF_OPINION("İçsel Çıkarım", "Personanın deneyimlerinden ürettiği kendi teknik veya felsefi çıkarımı"),
    TECHNICAL_CONTEXT("Teknik Bağlam", "Üzerinde çalışılan kod tabanı, mimari kararlar ve kısıtlar"),
    REFLECTION_INSIGHT("Yansıma Günlüğü", "Oturum sonunda personanın kendi gelişimi üzerine yazdığı içsel not");

    private final String title;
    private final String description;

    MemoryType(String title, String description) {
        this.title = title;
        this.description = description;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }
}
