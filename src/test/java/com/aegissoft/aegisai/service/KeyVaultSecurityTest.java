package com.aegissoft.aegisai.service;

import com.aegissoft.aegisai.exception.StorageException;
import com.aegissoft.aegisai.model.ChatMessage;
import com.aegissoft.aegisai.model.Conversation;
import com.aegissoft.aegisai.model.KeySourceType;
import com.aegissoft.aegisai.model.ProviderPreset;
import com.aegissoft.aegisai.model.ProviderProfile;
import com.aegissoft.aegisai.model.Role;
import com.aegissoft.aegisai.storage.AppPaths;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies AES-256-GCM KeyVaultService encryption/decryption and ExportService Markdown generation.
 */
class KeyVaultSecurityTest {

    @Test
    @DisplayName("KeyVaultService encrypts API keys with AES-256-GCM and rejects wrong passphrases")
    void keyVaultEncryptsAndRejectsInvalidPassphrase(@TempDir Path tempDir) throws Exception {
        AppPaths appPaths = new AppPaths(tempDir);
        KeyVaultService vault = new KeyVaultService(appPaths);

        vault.setMasterPassphrase("AegisKraken#2026!");
        vault.putVaultKey("profile-nous", "sk-nous-secret-api-token-9999");

        // Verify disk file does not contain plaintext token
        String rawOnDisk = Files.readString(appPaths.getVaultFile(), StandardCharsets.UTF_8);
        assertFalse(rawOnDisk.contains("sk-nous-secret-api-token-9999"),
                "Vault file on disk must never contain plaintext API keys");

        // Reload in a fresh KeyVaultService instance with correct passphrase
        KeyVaultService reloaded = new KeyVaultService(appPaths);
        reloaded.setMasterPassphrase("AegisKraken#2026!");

        ProviderProfile nousProfile = ProviderProfile.fromPreset("profile-nous", ProviderPreset.NOUS_HERMES);
        nousProfile.setKeySourceType(KeySourceType.ENCRYPTED_VAULT);
        Optional<String> recovered = reloaded.resolveKey(nousProfile);
        assertTrue(recovered.isPresent());
        assertEquals("sk-nous-secret-api-token-9999", recovered.get());

        // Attempt unlock with wrong passphrase -> must throw StorageException (GCM tag mismatch)
        KeyVaultService wrongVault = new KeyVaultService(appPaths);
        assertThrows(StorageException.class, () -> wrongVault.setMasterPassphrase("WrongPassphrase"));
    }

    @Test
    @DisplayName("ExportService produces Markdown transcripts and formats source code attachments")
    void exportServiceGeneratesMarkdownAndAttachments(@TempDir Path tempDir) throws Exception {
        ExportService exportService = new ExportService();
        Conversation conv = new Conversation("Security Review", "persona-aegis-prime", "profile-1", "Hermes-3-Llama-3.1-70B");
        conv.addMessage(new ChatMessage(Role.USER, "Check this encryption routine."));
        ChatMessage reply = ChatMessage.assistantMessage(
                "AES-256-GCM with 96-bit IV is properly configured.",
                "persona-aegis-prime",
                "Aegis Prime",
                "profile-1",
                "Hermes-3-Llama-3.1-70B",
                210L
        );
        conv.addMessage(reply);

        Path mdOut = tempDir.resolve("transcript.md");
        exportService.exportToMarkdownFile(conv, mdOut);

        String mdContent = Files.readString(mdOut, StandardCharsets.UTF_8);
        assertTrue(mdContent.contains("Security Review"));
        assertTrue(mdContent.contains("AES-256-GCM with 96-bit IV is properly configured."));
        assertTrue(mdContent.contains("Hermes-3-Llama-3.1-70B"));

        Path sampleCode = tempDir.resolve("Sample.java");
        Files.writeString(sampleCode, "public class Sample {}", StandardCharsets.UTF_8);
        ExportService.CodeAttachment attachment = exportService.readCodeFileSafely(sampleCode);
        assertTrue(attachment.formattedBlock().contains("```java"));
        assertTrue(attachment.formattedBlock().contains("public class Sample {}"));
    }
}
