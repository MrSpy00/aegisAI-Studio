package com.aegissoft.aegisai.storage;

import com.aegissoft.aegisai.model.Persona;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

public class JsonPersonaRepository implements Repository<Persona, String> {
    private final AppPaths appPaths;
    private final Gson gson;

    public JsonPersonaRepository(AppPaths appPaths) {
        this.appPaths = Objects.requireNonNull(appPaths, "AppPaths null olamaz.");
        this.gson = new GsonBuilder().setPrettyPrinting().create();
        ensureSeedPersonas();
    }

    private synchronized void ensureSeedPersonas() {
        List<Persona> existing = findAllInternal();
        if (existing.isEmpty()) {
            for (Persona seed : Persona.createDefaultSeedPersonas()) {
                save(seed);
            }
            return;
        }

        boolean hasCanonicalAegis = existing.stream().anyMatch(p -> "persona-aegis".equals(p.getId()));
        for (Persona p : existing) {
            if ("persona-aegis-prime".equals(p.getId()) || "persona-aegis-ai".equals(p.getId())) {
                String oldId = p.getId();
                if (!hasCanonicalAegis) {
                    p.setId("persona-aegis");
                    p.setName("aegis");
                    p.setRoleTitle("Baş Sistem & Yapay Zeka Mimarı");
                    save(p);
                    hasCanonicalAegis = true;
                }
                deleteById(oldId);
            } else if ("persona-aegis".equals(p.getId()) && !"aegis".equals(p.getName())) {
                p.setName("aegis");
                save(p);
            }
        }
    }

    @Override
    public synchronized void save(Persona persona) {
        Objects.requireNonNull(persona, "Persona null olamaz.");
        Path file = appPaths.getPersonasDir().resolve(sanitize(persona.getId()) + ".json");
        Path temp = file.resolveSibling(file.getFileName().toString() + ".tmp");
        try {
            String json = gson.toJson(persona);
            Files.writeString(temp, json, StandardCharsets.UTF_8);
            Files.move(temp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            try {
                Files.writeString(file, gson.toJson(persona), StandardCharsets.UTF_8);
            } catch (IOException ex) {
                throw new IllegalStateException("Persona diske kaydedilemedi: " + persona.getId(), ex);
            }
        }
    }

    @Override
    public synchronized Optional<Persona> findById(String id) {
        if (id == null || id.isBlank()) {
            return Optional.empty();
        }
        Path file = appPaths.getPersonasDir().resolve(sanitize(id) + ".json");
        if (!Files.exists(file)) {
            if ("persona-aegis-prime".equals(id) || "persona-aegis-ai".equals(id)) {
                return findById("persona-aegis");
            }
            return Optional.empty();
        }
        return readSafely(file);
    }

    @Override
    public synchronized List<Persona> findAll() {
        List<Persona> list = findAllInternal();
        if (list.isEmpty()) {
            for (Persona seed : Persona.createDefaultSeedPersonas()) {
                save(seed);
                list.add(seed);
            }
        }
        list.sort(Comparator.comparing(Persona::getName));
        return list;
    }

    @Override
    public synchronized boolean deleteById(String id) {
        if (id == null || id.isBlank()) {
            return false;
        }
        Path file = appPaths.getPersonasDir().resolve(sanitize(id) + ".json");
        try {
            return Files.deleteIfExists(file);
        } catch (IOException e) {
            return false;
        }
    }

    public synchronized Persona resetToFactoryIfSeed(String personaId) {
        for (Persona seed : Persona.createDefaultSeedPersonas()) {
            if (seed.getId().equals(personaId)) {
                save(seed);
                return seed;
            }
        }
        return findById(personaId).orElseGet(() -> {
            Persona fallback = Persona.createDefaultSeedPersonas().get(0);
            save(fallback);
            return fallback;
        });
    }

    private List<Persona> findAllInternal() {
        List<Persona> list = new ArrayList<>();
        try (Stream<Path> files = Files.list(appPaths.getPersonasDir())) {
            files.filter(p -> p.getFileName().toString().endsWith(".json"))
                .forEach(p -> readSafely(p).ifPresent(list::add));
        } catch (IOException ignored) {
        }
        return list;
    }

    private Optional<Persona> readSafely(Path file) {
        try {
            String raw = Files.readString(file, StandardCharsets.UTF_8);
            if (raw == null || raw.isBlank()) {
                return Optional.empty();
            }
            Persona persona = gson.fromJson(raw, Persona.class);
            if (persona == null || persona.getId() == null || persona.getName() == null) {
                return Optional.empty();
            }
            return Optional.of(persona);
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    private static String sanitize(String id) {
        return id.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
