package com.aegissoft.aegisai.ui;

import java.util.Objects;
import java.util.function.Consumer;

public record SlashCommand(
    String command,
    String syntax,
    String description,
    String category,
    Consumer<String> action
) {
    public SlashCommand {
        Objects.requireNonNull(command, "Komut adı null olamaz.");
        Objects.requireNonNull(description, "Komut açıklaması null olamaz.");
        category = (category != null && !category.isBlank()) ? category : "GENEL";
    }

    public boolean matches(String query) {
        if (query == null || query.isBlank()) {
            return true;
        }
        String q = normalize(query.trim());
        if (q.startsWith("/")) {
            q = q.substring(1);
        }
        String cmdClean = command.startsWith("/") ? command.substring(1) : command;
        return normalize(cmdClean).contains(q)
            || normalize(description).contains(q)
            || normalize(category).contains(q);
    }

    private static String normalize(String s) {
        if (s == null) {
            return "";
        }
        return s.toLowerCase(java.util.Locale.ROOT)
            .replace('ı', 'i')
            .replace('İ', 'i')
            .replace('ğ', 'g')
            .replace('Ğ', 'g')
            .replace('ü', 'u')
            .replace('Ü', 'u')
            .replace('ş', 's')
            .replace('Ş', 's')
            .replace('ö', 'o')
            .replace('Ö', 'o')
            .replace('ç', 'c')
            .replace('Ç', 'c');
    }
}
