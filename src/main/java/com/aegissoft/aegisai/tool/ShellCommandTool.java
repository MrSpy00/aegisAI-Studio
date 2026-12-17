package com.aegissoft.aegisai.tool;

import com.aegissoft.aegisai.model.AppSettings;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

public final class ShellCommandTool implements Tool {
    private static final ToolDefinition DEFINITION = new ToolDefinition(
        "shell_exec",
        "Sistem terminalinde (PowerShell / cmd / sh) güvenli komut çalıştırır ve çıktıyı getirir.",
        "System",
        "shell_exec dir"
    );

    private static final int MAX_OUTPUT_CHARS = 4000;
    private static final long TIMEOUT_SECONDS = 10;
    private static final Set<String> BLOCKED_COMMANDS = Set.of(
        "rm -rf /", "rm -rf ~", "rm -rf *", "rmdir /s /q c:\\", "del /f /s /q c:\\",
        "remove-item -recurse -force c:\\", "format ", "mkfs", "drop database", "shutdown",
        "restart-computer", "stop-computer", "bcdedit", "diskpart", "cipher /w",
        "-encodedcommand", " -enc ", "invoke-expression", "iex(", "iex "
    );

    private static volatile Path currentDirectory = Path.of(System.getProperty("user.dir", "."));
    private final AppSettings settings;

    public ShellCommandTool() {
        this(new AppSettings());
    }

    public ShellCommandTool(AppSettings settings) {
        this.settings = settings;
    }

    @Override
    public ToolDefinition getDefinition() {
        return DEFINITION;
    }

    @Override
    public CompletableFuture<ToolResult> execute(String command) {
        return CompletableFuture.supplyAsync(() -> {
            long start = System.currentTimeMillis();
            if (command == null || command.isBlank()) {
                return ToolResult.error("shell_exec", "Komut boş olamaz.", System.currentTimeMillis() - start);
            }

            String cmd = command.trim();
            String lower = cmd.toLowerCase(Locale.ROOT);

            if (settings != null && settings.isPluginAutoAuthReviewEnabled()) {
                for (String blocked : BLOCKED_COMMANDS) {
                    if (lower.contains(blocked)) {
                        return ToolResult.error("shell_exec", "[GÜVENLİK İNCELEMESİ (Auto Auth Review): Yüksek riskli yıkıcı komut engellendi]: " + cmd, System.currentTimeMillis() - start);
                    }
                }
            }

            if (settings != null && settings.isPluginPersistentTerminalsEnabled()) {
                if (lower.startsWith("cd ") || lower.equals("cd")) {
                    String target = cmd.length() > 3 ? cmd.substring(3).trim() : "";
                    if (target.isBlank() || target.equals("~")) {
                        currentDirectory = Path.of(System.getProperty("user.home"));
                    } else {
                        Path resolved = currentDirectory.resolve(target).normalize();
                        if (Files.exists(resolved) && Files.isDirectory(resolved)) {
                            currentDirectory = resolved;
                        } else {
                            return ToolResult.error("shell_exec", "Dizin bulunamadı: " + target, System.currentTimeMillis() - start);
                        }
                    }
                    return ToolResult.ok("shell_exec", "Aktif terminal dizini güncellendi: " + currentDirectory.toAbsolutePath(), System.currentTimeMillis() - start);
                }
            }

            ProcessBuilder pb;
            boolean isWindows = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
            if (isWindows) {
                pb = new ProcessBuilder("powershell.exe", "-NoProfile", "-ExecutionPolicy", "Bypass", "-Command", cmd);
            } else {
                pb = new ProcessBuilder("sh", "-c", cmd);
            }

            if (settings != null && settings.isPluginPersistentTerminalsEnabled() && Files.isDirectory(currentDirectory)) {
                pb.directory(currentDirectory.toFile());
            }

            pb.redirectErrorStream(true);

            try {
                Process process = pb.start();
                StringBuilder output = new StringBuilder();
                CompletableFuture<Void> readerFuture = CompletableFuture.runAsync(() -> {
                    try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                        String line;
                        while ((line = reader.readLine()) != null) {
                            if (output.length() < MAX_OUTPUT_CHARS) {
                                output.append(line).append('\n');
                            }
                        }
                    } catch (Exception ignored) {
                    }
                });

                boolean finished = process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS);
                long elapsed = System.currentTimeMillis() - start;
                if (!finished) {
                    process.destroyForcibly();
                    readerFuture.cancel(true);
                    return ToolResult.error("shell_exec", "Komut zaman aşımına uğradı (" + TIMEOUT_SECONDS + " sn).", elapsed);
                }

                try {
                    readerFuture.get(1, TimeUnit.SECONDS);
                } catch (Exception ignored) {
                }

                int exitCode = process.exitValue();
                String text = output.toString().trim();
                if (text.length() >= MAX_OUTPUT_CHARS) {
                    text = text + "\n...(çıktı " + MAX_OUTPUT_CHARS + " karakter sınırından dolayı kırpıldı)";
                }
                if (text.isEmpty()) {
                    text = "[Komut tamamlandı (Çıkış kodu: " + exitCode + ")]";
                }
                if (exitCode != 0) {
                    return ToolResult.error("shell_exec", "Çıkış Kodu: " + exitCode + "\n\n" + text, elapsed);
                }
                return ToolResult.ok("shell_exec", "Çıkış Kodu: " + exitCode + "\n\n" + text, elapsed);
            } catch (Exception e) {
                return ToolResult.error("shell_exec", "Komut çalıştırma hatası: " + e.getMessage(), System.currentTimeMillis() - start);
            }
        });
    }
}
