package com.aegissoft.aegisai.service;

import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;

public final class SecretFileGuard {
    private static final Set<String> SENSITIVE_DIRECTORIES = Set.of(
        ".git", ".ssh", ".aws", ".azure", ".kube", ".gnupg", ".docker", ".aegisai", ".aegisai-test"
    );

    private SecretFileGuard() {
    }

    public static boolean isSensitiveFileName(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return false;
        }
        String lower = fileName.trim().toLowerCase(Locale.ROOT);
        if (lower.equals(".env.example")) {
            return false;
        }
        return lower.equals(".env")
            || lower.startsWith(".env.")
            || lower.endsWith(".env")
            || lower.equals(".envrc")
            || lower.equals("vault.enc")
            || lower.endsWith(".enc")
            || lower.endsWith(".key")
            || lower.endsWith(".pem")
            || lower.endsWith(".p12")
            || lower.endsWith(".pfx")
            || lower.endsWith(".jks")
            || lower.endsWith(".keystore")
            || lower.endsWith(".ppk")
            || lower.endsWith(".kdbx")
            || lower.endsWith(".ovpn")
            || lower.equals("id_rsa")
            || lower.startsWith("id_rsa.")
            || lower.equals("id_ed25519")
            || lower.startsWith("id_ed25519.")
            || lower.equals("id_ecdsa")
            || lower.startsWith("id_ecdsa.")
            || lower.equals("id_dsa")
            || lower.startsWith("id_dsa.")
            || lower.equals(".npmrc")
            || lower.equals(".pypirc")
            || lower.equals(".netrc")
            || lower.equals(".git-credentials")
            || lower.equals(".htpasswd")
            || lower.equals("credentials")
            || lower.equals("credentials.json")
            || lower.equals("service-account.json");
    }

    public static boolean isSensitivePath(Path path) {
        if (path == null) {
            return true;
        }
        for (Path segment : path) {
            String name = segment.toString().trim().toLowerCase(Locale.ROOT);
            if (SENSITIVE_DIRECTORIES.contains(name)) {
                return true;
            }
        }
        return false;
    }
}
