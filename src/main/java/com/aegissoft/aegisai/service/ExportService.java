package com.aegissoft.aegisai.service;

import com.aegissoft.aegisai.exception.StorageException;
import com.aegissoft.aegisai.model.ChatMessage;
import com.aegissoft.aegisai.model.Conversation;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

public class ExportService {
    private static final long MAX_ATTACHMENT_BYTES = 2 * 1024 * 1024L;
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
        ".java", ".py", ".pyw", ".ipynb", ".pyx", ".ts", ".tsx", ".mts", ".cts",
        ".js", ".jsx", ".mjs", ".cjs", ".rs", ".go", ".c", ".cpp", ".cc", ".cxx", ".h", ".hpp", ".hxx",
        ".cs", ".fs", ".vb", ".kt", ".kts", ".swift", ".m", ".mm", ".scala", ".groovy", ".gradle",
        ".rb", ".erb", ".php", ".dart", ".lua", ".r", ".jl", ".hs", ".ex", ".exs", ".erl", ".clj", ".cljs",
        ".pl", ".pm", ".zig", ".nim", ".v", ".asm", ".s", ".sql", ".graphql", ".gql",
        ".xml", ".json", ".json5", ".jsonc", ".yaml", ".yml", ".toml", ".ini", ".cfg", ".conf", ".properties",
        ".md", ".markdown", ".mdx", ".txt", ".rst", ".adoc", ".tex", ".csv", ".tsv", ".log",
        ".css", ".scss", ".sass", ".less", ".html", ".htm", ".vue", ".svelte", ".astro",
        ".sh", ".bash", ".zsh", ".fish", ".ps1", ".psm1", ".bat", ".cmd",
        ".dockerfile", ".containerfile", ".cmake", ".proto"
    );

    private static final Set<String> KNOWN_EXACT_NAMES = Set.of(
        "dockerfile", "containerfile", "makefile", "cmakelists.txt", "license", "readme",
        ".gitignore", ".gitattributes", ".editorconfig", ".env.example", "gemini.md"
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
        if (SecretFileGuard.isSensitivePath(file) || SecretFileGuard.isSensitiveFileName(fileName)) {
            throw new StorageException("Güvenlik politikası: .env, anahtar, sertifika ve gizli yapılandırma dosyaları sohbete eklenemez: " + fileName);
        }
        boolean allowed = ALLOWED_EXTENSIONS.stream().anyMatch(lower::endsWith)
            || KNOWN_EXACT_NAMES.contains(lower)
            || isTextFile(file);

        if (!allowed) {
            throw new StorageException("Desteklenmeyen ikili (binary) dosya formatı: " + fileName + ". Yalnızca kaynak kod ve metin tabanlı geliştirme dosyaları eklenebilir.");
        }

        try {
            long size = Files.size(file);
            if (size > MAX_ATTACHMENT_BYTES) {
                throw new StorageException("Dosya boyutu çok büyük (" + (size / 1024) + " KB). Maksimum sınır: 2 MB.");
            }
            String content = Files.readString(file, StandardCharsets.UTF_8);
            int lines = content.isEmpty() ? 0 : content.split("\r?\n", -1).length;
            String ext = detectLanguageExtension(fileName);
            String block = "\n\n### Eklenen Dosya: `" + fileName + "` (" + lines + " satır)\n```" + ext + "\n" + content + "\n```\n";
            return new CodeAttachment(fileName, ext, lines, block);
        } catch (IOException e) {
            throw new StorageException("Kaynak kod dosyası okunamadı: " + fileName, e);
        }
    }

    private boolean isTextFile(Path file) {
        try (InputStream in = Files.newInputStream(file)) {
            byte[] buf = new byte[1024];
            int read = in.read(buf);
            if (read <= 0) {
                return true;
            }
            for (int i = 0; i < read; i++) {
                if (buf[i] == 0) {
                    return false;
                }
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private String detectLanguageExtension(String fileName) {
        String lower = fileName.toLowerCase(Locale.ROOT);
        if (lower.equals("dockerfile") || lower.equals("containerfile")) return "dockerfile";
        if (lower.equals("makefile")) return "makefile";
        if (lower.equals("cmakelists.txt")) return "cmake";
        if (lower.endsWith(".env") || lower.equals(".env")) return "env";
        if (!fileName.contains(".")) return "text";
        String ext = fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        return switch (ext) {
            case "js", "mjs", "cjs", "jsx" -> "javascript";
            case "ts", "mts", "cts", "tsx" -> "typescript";
            case "py", "pyw", "pyx", "ipynb" -> "python";
            case "rs" -> "rust";
            case "go" -> "go";
            case "java" -> "java";
            case "c", "h" -> "c";
            case "cpp", "cc", "cxx", "hpp", "hxx" -> "cpp";
            case "cs" -> "csharp";
            case "kt", "kts" -> "kotlin";
            case "scala" -> "scala";
            case "groovy", "gradle" -> "groovy";
            case "swift" -> "swift";
            case "dart" -> "dart";
            case "zig" -> "zig";
            case "nim" -> "nim";
            case "v" -> "v";
            case "lua" -> "lua";
            case "rb", "erb" -> "ruby";
            case "php" -> "php";
            case "r" -> "r";
            case "jl" -> "julia";
            case "hs" -> "haskell";
            case "ex", "exs" -> "elixir";
            case "erl" -> "erlang";
            case "clj", "cljs" -> "clojure";
            case "pl", "pm" -> "perl";
            case "sql" -> "sql";
            case "graphql", "gql" -> "graphql";
            case "asm", "s" -> "assembly";
            case "proto" -> "protobuf";
            case "sol" -> "solidity";
            case "tex" -> "latex";
            case "html", "htm" -> "html";
            case "css" -> "css";
            case "scss", "sass", "less" -> "scss";
            case "vue" -> "vue";
            case "svelte" -> "svelte";
            case "astro" -> "astro";
            case "json", "json5", "jsonc" -> "json";
            case "yaml", "yml" -> "yaml";
            case "toml" -> "toml";
            case "xml" -> "xml";
            case "sh", "bash", "zsh", "fish" -> "bash";
            case "ps1", "psm1" -> "powershell";
            case "bat", "cmd" -> "batch";
            case "md", "markdown", "mdx" -> "markdown";
            case "txt", "log", "rst", "adoc" -> "text";
            default -> ext;
        };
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
                md.append("> **Düşünme Süreci:** ").append(msg.getReasoningContent().replace("\n", "\n> ")).append("\n\n");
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
