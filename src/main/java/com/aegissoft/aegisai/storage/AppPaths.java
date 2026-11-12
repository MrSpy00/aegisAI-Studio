package com.aegissoft.aegisai.storage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Objects;

public final class AppPaths {
    private final Path baseDir;
    private final Path conversationsDir;
    private final Path profilesFile;
    private final Path personasDir;
    private final Path memoriesDir;
    private final Path vaultFile;
    private final Path settingsFile;
    private final Path userMdFile;
    private final Path soulMdFile;
    private final Path avatarsDir;

    public AppPaths() {
        this(Paths.get(System.getProperty("user.home"), ".aegisai"));
    }

    public AppPaths(Path customBaseDir) {
        this.baseDir = Objects.requireNonNull(customBaseDir, "Base dizin null olamaz.");
        this.conversationsDir = baseDir.resolve("conversations");
        this.profilesFile = baseDir.resolve("profiles.json");
        this.personasDir = baseDir.resolve("personas");
        this.memoriesDir = baseDir.resolve("memories");
        this.vaultFile = baseDir.resolve("vault.enc");
        this.settingsFile = baseDir.resolve("settings.json");
        this.userMdFile = baseDir.resolve("USER.md");
        this.soulMdFile = baseDir.resolve("SOUL.md");
        this.avatarsDir = baseDir.resolve("avatars");
        ensureDirectories();
    }

    private void ensureDirectories() {
        try {
            Files.createDirectories(baseDir);
            Files.createDirectories(conversationsDir);
            Files.createDirectories(personasDir);
            Files.createDirectories(memoriesDir);
            Files.createDirectories(avatarsDir);
        } catch (IOException e) {
            throw new IllegalStateException("Yerel veri dizinleri oluşturulamadı: " + baseDir, e);
        }
    }

    public Path getBaseDir() {
        return baseDir;
    }

    public Path getConversationsDir() {
        return conversationsDir;
    }

    public Path getProfilesFile() {
        return profilesFile;
    }

    public Path getPersonasDir() {
        return personasDir;
    }

    public Path getMemoriesDir() {
        return memoriesDir;
    }

    public Path getVaultFile() {
        return vaultFile;
    }

    public Path getSettingsFile() {
        return settingsFile;
    }

    public Path getUserMdFile() {
        return userMdFile;
    }

    public Path getSoulMdFile() {
        return soulMdFile;
    }

    public Path getAvatarsDir() {
        return avatarsDir;
    }
}
