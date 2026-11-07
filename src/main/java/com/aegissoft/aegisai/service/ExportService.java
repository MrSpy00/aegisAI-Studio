package com.aegissoft.aegisai.service;

import com.aegissoft.aegisai.exception.StorageException;
import com.aegissoft.aegisai.model.ChatMessage;
import com.aegissoft.aegisai.model.Conversation;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * Handles reading source code attachments with security guardrails (extension whitelist & max size)
 * and exporting Conversations to Markdown (.md) or JSON (.json).
 */
public class ExportService {
    private static final long MAX_ATTACHMENT_BYTES = 512 * 1024L; // 512 KB limit per source file
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
        ".java", ".py", ".ts", ".tsx", ".js", ".jsx", ".rs", ".go", ".c", ".cpp", ".h",
        ".cs", ".kt", ".swift", ".sql", ".xml", ".json", ".yaml", ".yml", ".toml",
        ".md", ".txt", ".css", ".html", ".sh", ".ps1", ".gradle"
    );
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
        .withZone(ZoneId.systemDefault());

    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    public record CodeAttachment(String fileName, String language, int lineCount, String formattedBlock) {}

    public CodeAttachment readCodeFileSafely(Path file) throws StorageException {
        Objects.requireNonNull(file, "Dosya yolu null olamaz.");
        if (!Files.exists(file) || !Files.isRegularFile(file)) {
            throw new StorageException("Seçilen dosya bulunamadı veya geçerli bir dosya değil: " + file);
        }

        String fileName = file.getFileName().toString();
        String lower = fileName.toLowerCase(Locale.ROOT);
        boolean allowed = ALLOWED_EXTENSIONS.stream().anyMatch(lower::endsWith);
        if (!allowed) {
            throw new StorageException("Desteklenmeyen dosya uzantısı: " + fileName + ". Yalnızca kaynak kod ve metin dosyaları eklenebilir.");
        }

        try {
            long size = Files.size(file);
            if (size > MAX_ATTACHMENT_BYTES) {
                throw new StorageException("Dosya boyutu çok büyük (" + (size / 1024) + " KB). Maksimum sınır: 512 KB.");
            }
            String content = Files.readString(file, StandardCharsets.UTF_8);
            int lines = content.isEmpty() ? 0 : content.split("\r?\n", -1).length;
            String ext = fileName.contains(".") ? fileName.substring(fileName.lastIndexOf('.') + 1) : "text";
            String block = "\n\n### Eklenen Dosya: `" + fileName + "` (" + lines + " satır)\n```" + ext + "\n" + content + "\n```\n";
            return new CodeAttachment(fileName, ext, lines, block);
        } catch (IOException e) {
            throw new StorageException("Kaynak kod dosyası okunamadı: " + fileName, e);
        }
    }

    public String toMarkdown(Conversation conversation) {
        Objects.requireNonNull(conversation, "Sohbet null olamaz.");
        StringBuilder md = new StringBuilder();
        md.append("# ").append(conversation.getTitle()).append("\n\n");
        md.append("- **Aktif Persona ID:** `").append(conversation.getPersonaId()).append("`\n");
        md.append("- **Aktif Beyin (Profil):** `").append(conversation.getActiveProfileId()).append("`\n");
        md.append("- **Model:** `").append(conversation.getActiveModel()).append("`\n");
        md.append("- **Dışa Aktarım Zamanı:** ").append(TIME_FMT.format(Instant.now())).append("\n\n---\n\n");

        for (ChatMessage msg : conversation.getMessages()) {
            String header = switch (msg.getRole()) {
                case USER -> "### Kullanıcı";
                case ASSISTANT, COUNCIL_MEMBER -> "### " + (msg.getPersonaName().isBlank() ? "Persona" : msg.getPersonaName())
                    + (msg.getModelName().isBlank() ? "" : " *(Beyin: `" + msg.getModelName() + "` · " + msg.getElapsedMs() + " ms)*");
                case SYSTEM -> "### Sistem";
            };
            md.append(header).append("\n\n");
            if (!msg.getReasoningContent().isBlank()) {
                md.append("> **Bilişsel Düşünme İzi:** ").append(msg.getReasoningContent().replace("\n", "\n> ")).append("\n\n");
            }
            md.append(msg.getContent()).append("\n\n---\n\n");
        }
        return md.toString();
    }

    public void exportToMarkdownFile(Conversation conversation, Path targetFile) throws StorageException {
        try {
            Files.writeString(targetFile, toMarkdown(conversation), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new StorageException("Markdown dışa aktarma başarısız oldu: " + targetFile, e);
        }
    }

    public void exportToJsonFile(Conversation conversation, Path targetFile) throws StorageException {
        try {
            Files.writeString(targetFile, gson.toJson(conversation), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new StorageException("JSON dışa aktarma başarısız oldu: " + targetFile, e);
        }
    }
}
