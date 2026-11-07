package com.aegissoft.aegisai.storage;

import com.aegissoft.aegisai.model.Conversation;
import com.aegissoft.aegisai.model.ProviderPreset;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

public class JsonConversationRepository implements Repository<Conversation, String> {
    private final AppPaths appPaths;
    private final Gson gson;

    public JsonConversationRepository(AppPaths appPaths) {
        this.appPaths = Objects.requireNonNull(appPaths, "AppPaths null olamaz.");
        this.gson = new GsonBuilder().setPrettyPrinting().create();
    }

    @Override
    public synchronized void save(Conversation conversation) {
        Objects.requireNonNull(conversation, "Kaydedilecek sohbet null olamaz.");
        String safeFileName = sanitizeFileName(conversation.getId()) + ".json";
        Path target = appPaths.getConversationsDir().resolve(safeFileName);
        Path temp = appPaths.getConversationsDir().resolve(safeFileName + ".tmp");
        try {
            String json = gson.toJson(conversation);
            Files.writeString(temp, json, StandardCharsets.UTF_8);
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            try {
                Files.writeString(target, gson.toJson(conversation), StandardCharsets.UTF_8);
            } catch (IOException ex) {
                throw new IllegalStateException("Sohbet kaydedilemedi: " + conversation.getId(), ex);
            }
        }
    }

    @Override
    public synchronized Optional<Conversation> findById(String id) {
        if (id == null || id.isBlank()) {
            return Optional.empty();
        }
        Path file = appPaths.getConversationsDir().resolve(sanitizeFileName(id) + ".json");
        if (!Files.exists(file)) {
            return Optional.empty();
        }
        return readConversationSafely(file);
    }

    @Override
    public synchronized List<Conversation> findAll() {
        List<Conversation> result = new ArrayList<>();
        try (Stream<Path> paths = Files.list(appPaths.getConversationsDir())) {
            paths.filter(p -> p.getFileName().toString().endsWith(".json"))
                .forEach(p -> readConversationSafely(p).ifPresent(result::add));
        } catch (IOException ignored) {
        }
        result.sort(Comparator.comparing(Conversation::isPinned).reversed()
            .thenComparing(Comparator.comparingLong(Conversation::getUpdatedAtEpochMs).reversed()));
        return result;
    }

    @Override
    public synchronized boolean deleteById(String id) {
        if (id == null || id.isBlank()) {
            return false;
        }
        Path file = appPaths.getConversationsDir().resolve(sanitizeFileName(id) + ".json");
        try {
            return Files.deleteIfExists(file);
        } catch (IOException e) {
            return false;
        }
    }

    private Optional<Conversation> readConversationSafely(Path path) {
        try {
            String raw = Files.readString(path, StandardCharsets.UTF_8);
            if (raw == null || raw.isBlank()) {
                return Optional.empty();
            }
            Conversation conv = gson.fromJson(raw, Conversation.class);
            if (conv == null || conv.getId() == null || conv.getId().isBlank()) {
                return Optional.empty();
            }
            if ("Mimari & Beyin Nakli Gösterimi".equals(conv.getTitle())
                || raw.contains("aegis-neural-sim")
                || (conv.getActiveModel() != null && conv.getActiveModel().contains("aegis-neural-sim"))) {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException ignored) {
                }
                return Optional.empty();
            }
            if ("profile-mock".equals(conv.getActiveProfileId())) {
                conv.setActiveProfileId(ProviderPreset.OPENROUTER.getProfileId());
                conv.setActiveModel(ProviderPreset.OPENROUTER.getDefaultModel());
                save(conv);
            }
            return Optional.of(conv);
        } catch (IOException | RuntimeException e) {
            return Optional.empty();
        }
    }

    private static String sanitizeFileName(String input) {
        return input.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
