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
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public class JsonProfileRepository implements Repository<ProviderProfile, String> {
    private static final Type LIST_TYPE = new TypeToken<List<ProviderProfile>>() {}.getType();

    private final AppPaths appPaths;
    private final Gson gson;
    private final Map<String, ProviderProfile> cache = new LinkedHashMap<>();

    public JsonProfileRepository(AppPaths appPaths) {
        this.appPaths = Objects.requireNonNull(appPaths, "AppPaths null olamaz.");
        this.gson = new GsonBuilder().setPrettyPrinting().create();
        loadOrSeedDefaults();
    }

    private synchronized void loadOrSeedDefaults() {
        Path file = appPaths.getProfilesFile();
        boolean needsRewrite = false;
        if (Files.exists(file)) {
            try {
                String json = Files.readString(file, StandardCharsets.UTF_8);
                if (json.contains("profile-mock") || json.contains("neural-sim")) {
                    needsRewrite = true;
                }
                List<ProviderProfile> loaded = gson.fromJson(json, LIST_TYPE);
                if (loaded != null) {
                    cache.clear();
                    for (ProviderProfile p : loaded) {
                        if (p == null || p.getId() == null || "profile-mock".equalsIgnoreCase(p.getId())) {
                            needsRewrite = true;
                            continue;
                        }
                        if (p.getDisplayName() != null && p.getDisplayName().toLowerCase().contains("simülasyon")) {
                            needsRewrite = true;
                            continue;
                        }
                        cache.put(p.getId(), p);
                    }
                }
            } catch (Exception ignored) {
                needsRewrite = true;
            }
        }

        if (ensureAllBuiltinPresetsPresent() || needsRewrite || cache.isEmpty()) {
            flushToDisk();
        }
    }

    private boolean ensureAllBuiltinPresetsPresent() {
        boolean changed = false;
        for (ProviderPreset preset : ProviderPreset.values()) {
            if (preset == ProviderPreset.CUSTOM_ENDPOINT) {
                continue;
            }
            String id = preset.getProfileId();
            if (!cache.containsKey(id)) {
                cache.put(id, preset.toDefaultProfile(id));
                changed = true;
            }
        }
        return changed;
    }

    private synchronized void flushToDisk() {
        Path target = appPaths.getProfilesFile();
        Path temp = target.resolveSibling(target.getFileName().toString() + ".tmp");
        List<ProviderProfile> all = new ArrayList<>(cache.values());
        try {
            String json = gson.toJson(all, LIST_TYPE);
            Files.writeString(temp, json, StandardCharsets.UTF_8);
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            try {
                Files.writeString(target, gson.toJson(all, LIST_TYPE), StandardCharsets.UTF_8);
            } catch (IOException ex) {
                throw new IllegalStateException("Sağlayıcı profilleri kaydedilemedi.", ex);
            }
        }
    }

    @Override
    public synchronized void save(ProviderProfile entity) {
        Objects.requireNonNull(entity, "Kaydedilecek profil null olamaz.");
        cache.put(entity.getId(), entity);
        flushToDisk();
    }

    @Override
    public synchronized Optional<ProviderProfile> findById(String id) {
        return Optional.ofNullable(cache.get(id));
    }

    @Override
    public synchronized List<ProviderProfile> findAll() {
        return new ArrayList<>(cache.values());
    }

    @Override
    public synchronized boolean deleteById(String id) {
        if (id == null || cache.size() <= 1) {
            return false;
        }
        ProviderProfile removed = cache.remove(id);
        if (removed != null) {
            flushToDisk();
            return true;
        }
        return false;
    }
}
