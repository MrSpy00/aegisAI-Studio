package com.aegissoft.aegisai.tool;

import java.lang.management.ManagementFactory;
import java.lang.management.OperatingSystemMXBean;
import java.util.concurrent.CompletableFuture;

public final class SystemInfoTool implements Tool {
    private static final ToolDefinition DEFINITION = new ToolDefinition(
        "system_info",
        "İşletim sistemi, CPU çekirdek sayısı, bellek durumu ve JVM bilgilerini raporlar.",
        "System",
        "system_info"
    );

    @Override
    public ToolDefinition getDefinition() {
        return DEFINITION;
    }

    @Override
    public CompletableFuture<ToolResult> execute(String argument) {
        long start = System.currentTimeMillis();
        return CompletableFuture.supplyAsync(() -> {
            OperatingSystemMXBean osBean = ManagementFactory.getOperatingSystemMXBean();
            Runtime rt = Runtime.getRuntime();
            long maxMemMb = rt.maxMemory() / (1024 * 1024);
            long totalMemMb = rt.totalMemory() / (1024 * 1024);
            long freeMemMb = rt.freeMemory() / (1024 * 1024);
            long usedMemMb = totalMemMb - freeMemMb;

            StringBuilder sb = new StringBuilder();
            sb.append("İşletim Sistemi: ").append(System.getProperty("os.name")).append(" (").append(System.getProperty("os.arch")).append(")\n");
            sb.append("OS Versiyonu: ").append(System.getProperty("os.version")).append("\n");
            sb.append("Kullanıcı Adı: ").append(System.getProperty("user.name")).append("\n");
            sb.append("CPU Çekirdek Sayısı: ").append(osBean.getAvailableProcessors()).append("\n");
            sb.append("JVM Sürümü: ").append(System.getProperty("java.version")).append(" (").append(System.getProperty("java.vendor")).append(")\n");
            sb.append("JVM Bellek Kullanımı: ").append(usedMemMb).append(" MB / ").append(maxMemMb).append(" MB (Toplam tahsis: ").append(totalMemMb).append(" MB)");

            return ToolResult.ok("system_info", sb.toString(), System.currentTimeMillis() - start);
        });
    }
}
