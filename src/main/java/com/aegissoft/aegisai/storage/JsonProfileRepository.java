package com.aegissoft.aegisai.storage;

import com.aegissoft.aegisai.model.ProviderPreset;
import com.aegissoft.aegisai.model.ProviderProfile;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Persists ProviderProfile ("Brain") configurations in ~/.aegisai/profiles.json.
 * Never persists raw API keys in plaintext. Seeds local and cloud brain presets on initial boot.
 */
public class JsonProfileRepository implements Repository<ProviderProfile, String> {
    private static final Type PROFILE_LIST_TYPE = new TypeToken<List<ProviderProfile>>() {}.getType();

    private final AppPaths appPaths;
    private final Gson gson;
    private final Map<String, ProviderProfile> cache = new LinkedHashMap<>();

    public JsonProfileRepository(AppPaths appPaths) {
        this.appPaths = Objects.requireNonNull(appPaths, "AppPaths null olamaz.");
        this.gson = new GsonBuilder().setPrettyPrinting().create();
        loadOrInitializeDefaults();
    }

    private synchronized void loadOrInitializeDefaults() {
        Path file = appPaths.getProfilesFile();
        if (Files.exists(file)) {
            try {
                String raw = Files.readString(file, StandardCharsets.UTF_8);
                List<ProviderProfile> loaded = gson.fromJson(raw, PROFILE_LIST_TYPE);
                if (loaded != null && !loaded.isEmpty()) {
                    cache.clear();
                    for (ProviderProfile p : loaded) {
                        if (p != null && p.getId() != null) {
                            cache.put(p.getId(), p);
                        }
                    }
                    if (!cache.isEmpty()) {
                        return;
                    }
                }
            } catch (Exception ignored) {
                // Fall through and restore default seed profiles if file is corrupted
            }
        }

        seedDefaultProfiles();
        flushToDisk();
    }

    private void seedDefaultProfiles() {
        cache.clear();
        ProviderProfile mock = ProviderProfile.fromPreset("profile-mock", ProviderPreset.OFFLINE_MOCK);
        ProviderProfile lmStudio = ProviderProfile.fromPreset("profile-lm-studio", ProviderPreset.LM_STUDIO);
        lmStudio.setFallbackProfileId("profile-mock");

        ProviderProfile ollama = ProviderProfile.fromPreset("profile-ollama", ProviderPreset.OLLAMA);
        ollama.setFallbackProfileId("profile-mock");

        ProviderProfile deepseek = ProviderProfile.fromPreset("profile-deepseek", ProviderPreset.DEEPSEEK);
        ProviderProfile anthropic = ProviderProfile.fromPreset("profile-anthropic", ProviderPreset.ANTHROPIC);
        ProviderProfile openrouter = ProviderProfile.fromPreset("profile-openrouter", ProviderPreset.OPENROUTER);
        ProviderProfile nous = ProviderProfile.fromPreset("profile-nous-hermes", ProviderPreset.NOUS_HERMES);
        ProviderProfile groq = ProviderProfile.fromPreset("profile-groq", ProviderPreset.GROQ);
        ProviderProfile openai = ProviderProfile.fromPreset("profile-openai", ProviderPreset.OPENAI);

        for (ProviderProfile p : List.of(mock, lmStudio, ollama, deepseek, anthropic, openrouter, nous, groq, openai)) {
            cache.put(p.getId(), p);
        }
    }

    @Override
    public synchronized void save(ProviderProfile profile) {
        Objects.requireNonNull(profile, "Kaydedilecek profil null olamaz.");
        cache.put(profile.getId(), profile);
        flushToDisk();
    }

    @Override
    public synchronized Optional<ProviderProfile> findById(String id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(cache.get(id));
    }

    @Override
    public synchronized List<ProviderProfile> findAll() {
        return new ArrayList<>(cache.values());
    }

    @Override
    public synchronized boolean deleteById(String id) {
        if (id == null || cache.size() <= 1 || "profile-mock".equals(id)) {
            return false;
        }
        ProviderProfile removed = cache.remove(id);
        if (removed != null) {
            flushToDisk();
            return true;
        }
        return false;
    }

    private void flushToDisk() {
        try {
            String json = gson.toJson(new ArrayList<>(cache.values()));
            Files.writeString(appPaths.getProfilesFile(), json, StandardCharsets.UTF_8);
        } catch (IOException ignored) {
        }
    }
}
