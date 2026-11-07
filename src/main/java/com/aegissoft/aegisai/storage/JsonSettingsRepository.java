package com.aegissoft.aegisai.storage;

import com.aegissoft.aegisai.model.AppSettings;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Objects;

public final class JsonSettingsRepository {
    private final Path filePath;
    private final Gson gson;

    public JsonSettingsRepository(AppPaths appPaths) {
        this(Objects.requireNonNull(appPaths, "AppPaths null olamaz.").getSettingsFile());
    }

    public JsonSettingsRepository(Path filePath) {
        this.filePath = Objects.requireNonNull(filePath, "Settings dosya yolu null olamaz.");
        this.gson = new GsonBuilder().setPrettyPrinting().create();
    }

    public synchronized AppSettings load() {
        if (!Files.exists(filePath)) {
            AppSettings defaults = new AppSettings();
            save(defaults);
            return defaults;
        }
        try {
            String raw = Files.readString(filePath, StandardCharsets.UTF_8);
            AppSettings parsed = gson.fromJson(raw, AppSettings.class);
            if (parsed == null) {
                parsed = new AppSettings();
                save(parsed);
            }
            return parsed;
        } catch (Exception e) {
            AppSettings defaults = new AppSettings();
            save(defaults);
            return defaults;
        }
    }

    public synchronized void save(AppSettings settings) {
        AppSettings safe = settings != null ? settings : new AppSettings();
        Path tempFile = filePath.resolveSibling(filePath.getFileName().toString() + ".tmp");
        try {
            String json = gson.toJson(safe);
            Files.writeString(tempFile, json, StandardCharsets.UTF_8);
            Files.move(tempFile, filePath, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            try {
                Files.writeString(filePath, gson.toJson(safe), StandardCharsets.UTF_8);
            } catch (IOException ex) {
                throw new IllegalStateException("Uygulama ayarları kaydedilemedi: " + filePath, ex);
            }
        }
    }
}
