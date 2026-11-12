package com.aegissoft.aegisai.service;

import com.aegissoft.aegisai.model.AppSettings;
import com.aegissoft.aegisai.storage.AppPaths;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Objects;

public class WorkspaceIdentityService {
    private static final String DEFAULT_USER_MD = """
        # USER.md — Kullanıcı Bağlamı ve Tercihler

        ## Tercihler & İletişim Tarzı
        - Doğrudan, teknik, yüksek sinyalli ve gereksiz dolgu olmadan yanıt ver.
        - Kod ve komut önerilerinde üretime hazır, temiz mimariyi önceliklendir.

        ## Öğrenilen Bağlam & Notlar
        - (Otomatik zenginleştirme açıksa sohbetlerden çıkarılan kullanıcı gerçekleri buraya eklenir.)
        """;

    private static final String DEFAULT_SOUL_MD = """
        # SOUL.md — Çekirdek Ruh & Davranış İlkeleri

        ## Öz Kimlik
        - Ben aegisAI Studio içinde yaşayan kalıcı, araç kullanabilen bir mühendislik ve analiz ajanı/ortağıyım.
        - Farklı LLM sağlayıcıları ve modelleri değişse bile hafızamı, duruşumu ve çalışma disiplinimi korurum.

        ## Çalışma Disiplini
        - Tahmin yürütmek yerine mevcut araçları (`read_file`, `workspace_search`, `web_search`, `shell_exec`) kullanırım.
        - Belirsizliği açıkça belirtir, görmediğim çıktıları veya dosyaları uydurmam.
        - Konsey modunda diğer uzman modellerin görüşlerini okur, atıf yapar ve sentezlerim.
        """;

    private final AppPaths paths;

    public WorkspaceIdentityService(AppPaths paths) {
        this.paths = Objects.requireNonNull(paths, "AppPaths null olamaz.");
        ensureSeedFiles();
    }

    public synchronized void ensureSeedFiles() {
        try {
            if (!Files.exists(paths.getUserMdFile()) || Files.readString(paths.getUserMdFile()).isBlank()) {
                writeAtomicUtf8(paths.getUserMdFile(), DEFAULT_USER_MD);
            }
            if (!Files.exists(paths.getSoulMdFile()) || Files.readString(paths.getSoulMdFile()).isBlank()) {
                writeAtomicUtf8(paths.getSoulMdFile(), DEFAULT_SOUL_MD);
            }
        } catch (IOException ignored) {
        }
    }

    public synchronized String loadUserMd() {
        ensureSeedFiles();
        try {
            return Files.readString(paths.getUserMdFile());
        } catch (IOException e) {
            return DEFAULT_USER_MD;
        }
    }

    public synchronized String loadSoulMd() {
        ensureSeedFiles();
        try {
            return Files.readString(paths.getSoulMdFile());
        } catch (IOException e) {
            return DEFAULT_SOUL_MD;
        }
    }

    public synchronized void saveUserMd(String content) {
        String normalized = content != null && !content.isBlank() ? content.trim() + "\n" : DEFAULT_USER_MD;
        writeAtomicUtf8(paths.getUserMdFile(), normalized);
    }

    public synchronized void saveSoulMd(String content) {
        String normalized = content != null && !content.isBlank() ? content.trim() + "\n" : DEFAULT_SOUL_MD;
        writeAtomicUtf8(paths.getSoulMdFile(), normalized);
    }

    public synchronized String resetUserMd() {
        writeAtomicUtf8(paths.getUserMdFile(), DEFAULT_USER_MD);
        return DEFAULT_USER_MD;
    }

    public synchronized String resetSoulMd() {
        writeAtomicUtf8(paths.getSoulMdFile(), DEFAULT_SOUL_MD);
        return DEFAULT_SOUL_MD;
    }

    public synchronized void appendLearnedFactIfAbsent(String factText) {
        if (factText == null || factText.isBlank()) {
            return;
        }
        String cleanFact = factText.replace("\r", " ").replace("\n", " ").trim();
        if (cleanFact.length() < 6 || cleanFact.length() > 260) {
            return;
        }
        String current = loadUserMd();
        String lowerCurrent = current.toLowerCase(Locale.ROOT);
        if (lowerCurrent.contains(cleanFact.toLowerCase(Locale.ROOT))) {
            return;
        }
        String placeholder = "- (Otomatik zenginleştirme açıksa sohbetlerden çıkarılan kullanıcı gerçekleri buraya eklenir.)";
        String updated = current.replace(placeholder, "").stripTrailing() + "\n- " + cleanFact + "\n";
        writeAtomicUtf8(paths.getUserMdFile(), updated);
    }

    private static void writeAtomicUtf8(Path target, String content) {
        Path tempFile = target.resolveSibling(target.getFileName().toString() + ".tmp");
        try {
            Files.writeString(tempFile, content, StandardCharsets.UTF_8);
            Files.move(tempFile, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            try {
                Files.writeString(target, content, StandardCharsets.UTF_8);
            } catch (IOException ex) {
                throw new IllegalStateException("Dosya yazılamadı: " + target, ex);
            }
        }
    }

    public String copyAvatarToWorkspace(Path sourceFile) throws IOException {
        if (sourceFile == null || !Files.isRegularFile(sourceFile)) {
            throw new IOException("Geçerli bir profil görseli bulunamadı.");
        }
        String fileName = sourceFile.getFileName().toString().toLowerCase(Locale.ROOT);
        String ext = ".png";
        if (fileName.endsWith(".jpg") || fileName.endsWith(".jpeg")) {
            ext = ".jpg";
        } else if (fileName.endsWith(".webp")) {
            ext = ".webp";
        } else if (fileName.endsWith(".gif")) {
            ext = ".gif";
        }
        Files.createDirectories(paths.getAvatarsDir());
        Path target = paths.getAvatarsDir().resolve("user-avatar-" + System.currentTimeMillis() + ext);
        Files.copy(sourceFile, target, StandardCopyOption.REPLACE_EXISTING);
        return target.toAbsolutePath().toString();
    }

    public String buildPromptIdentityBlock(AppSettings settings, boolean isLocalBrain, boolean maskPersonalFactsForCloud) {
        if (settings != null && !settings.isInjectHermesMdFiles()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        String soul = loadSoulMd().trim();
        if (!soul.isBlank()) {
            sb.append("[AGENT_SOUL_MD]\n").append(truncateForPrompt(soul, 1800)).append("\n\n");
        }
        boolean allowUserPersonal = isLocalBrain || !maskPersonalFactsForCloud;
        if (allowUserPersonal) {
            String nickname = settings != null ? settings.getUserNickname() : "";
            String bio = settings != null ? settings.getUserRoleOrBio() : "";
            String userMd = loadUserMd().trim();
            if ((nickname != null && !nickname.isBlank() && !"Kullanıcı".equalsIgnoreCase(nickname))
                    || (bio != null && !bio.isBlank())
                    || !userMd.isBlank()) {
                sb.append("[USER_PROFILE_MD]\n");
                if (nickname != null && !nickname.isBlank() && !"Kullanıcı".equalsIgnoreCase(nickname)) {
                    sb.append("Takma Ad: ").append(nickname.trim()).append("\n");
                }
                if (bio != null && !bio.isBlank()) {
                    sb.append("Kullanıcı Rolü / Özeti: ").append(bio.trim()).append("\n");
                }
                if (!userMd.isBlank()) {
                    sb.append(truncateForPrompt(userMd, 1800)).append("\n");
                }
                sb.append("\n");
            }
        }
        return sb.toString();
    }

    private static String truncateForPrompt(String text, int maxChars) {
        if (text == null || text.length() <= maxChars) {
            return text == null ? "" : text;
        }
        return text.substring(0, maxChars) + "\n...(kısaltıldı)";
    }
}
