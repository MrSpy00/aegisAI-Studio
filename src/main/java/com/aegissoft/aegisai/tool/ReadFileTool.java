package com.aegissoft.aegisai.tool;

import com.aegissoft.aegisai.service.SecretFileGuard;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.CompletableFuture;

public final class ReadFileTool implements Tool {
    private static final ToolDefinition DEFINITION = new ToolDefinition(
        "read_file",
        "Çalışma alanındaki belirtilen metin dosyasının içeriğini güvenli biçimde okur.",
        "Built-in",
        "read_file pom.xml"
    );

    private final Path rootDir;

    public ReadFileTool() {
        this(Paths.get("."));
    }

    public ReadFileTool(Path rootDir) {
        this.rootDir = rootDir;
    }

    @Override
    public ToolDefinition getDefinition() {
        return DEFINITION;
    }

    @Override
    public CompletableFuture<ToolResult> execute(String argument) {
        long start = System.currentTimeMillis();
        return CompletableFuture.supplyAsync(() -> {
            if (argument == null || argument.isBlank()) {
                return ToolResult.error("read_file", "Dosya yolu belirtilmedi.", System.currentTimeMillis() - start);
            }
            try {
                Path base = rootDir.toAbsolutePath().normalize();
                Path target = base.resolve(argument.trim()).normalize();
                if (!target.startsWith(base)) {
                    return ToolResult.error("read_file", "Güvenlik kuralı ihlali: Çalışma alanı dışına erişilemez.", System.currentTimeMillis() - start);
                }
                if (SecretFileGuard.isSensitivePath(base.relativize(target))) {
                    return ToolResult.error("read_file", "Güvenlik politikası: .git, bulut kimlik bilgileri ve gizli yapılandırma dizinleri okunamaz.", System.currentTimeMillis() - start);
                }
                String fileName = target.getFileName() != null ? target.getFileName().toString() : "";
                if (SecretFileGuard.isSensitiveFileName(fileName)) {
                    return ToolResult.error("read_file", "Güvenlik politikası: Anahtar, sertifika ve .env gizli dosyaları okunamaz.", System.currentTimeMillis() - start);
                }
                if (!Files.exists(target) || !Files.isRegularFile(target)) {
                    return ToolResult.error("read_file", "Dosya mevcut değil: " + argument, System.currentTimeMillis() - start);
                }
                Path realBase = base.toRealPath();
                Path realTarget = target.toRealPath();
                if (!realTarget.startsWith(realBase)) {
                    return ToolResult.error("read_file", "Güvenlik kuralı ihlali: Sembolik bağlantı çalışma alanı dışına işaret ediyor.", System.currentTimeMillis() - start);
                }
                long size = Files.size(realTarget);
                if (size > 100 * 1024) {
                    return ToolResult.error("read_file", "Dosya boyutu çok büyük (>100KB).", System.currentTimeMillis() - start);
                }
                String content = Files.readString(realTarget, StandardCharsets.UTF_8);
                return ToolResult.ok("read_file", "=== " + argument.trim() + " ===\n" + content, System.currentTimeMillis() - start);
            } catch (IOException e) {
                return ToolResult.error("read_file", "Okuma hatası: " + e.getMessage(), System.currentTimeMillis() - start);
            }
        });
    }
}
