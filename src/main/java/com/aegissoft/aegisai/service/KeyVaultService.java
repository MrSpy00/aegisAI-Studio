package com.aegissoft.aegisai.service;

import com.aegissoft.aegisai.exception.StorageException;
import com.aegissoft.aegisai.model.KeySourceType;
import com.aegissoft.aegisai.model.ProviderProfile;
import com.aegissoft.aegisai.storage.AppPaths;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.SecureRandom;
import java.security.spec.KeySpec;
import java.util.Arrays;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class KeyVaultService {
    private static final int SALT_LENGTH = 16;
    private static final int IV_LENGTH = 12;
    private static final int GCM_TAG_BITS = 128;
    private static final int PBKDF2_ITERATIONS = 65536;
    private static final int KEY_BITS = 256;
    private static final Type MAP_TYPE = new TypeToken<Map<String, String>>() {}.getType();

    private static final String DEFAULT_VAULT_PASSPHRASE = "aegis-local-default-vault-key";

    private final AppPaths appPaths;
    private final Gson gson = new Gson();
    private final Map<String, String> sessionKeys = new ConcurrentHashMap<>();
    private final Map<String, String> unlockedVaultKeys = new ConcurrentHashMap<>();
    private final Map<String, String> dotEnvCache = new ConcurrentHashMap<>();
    private char[] masterPassphrase = DEFAULT_VAULT_PASSPHRASE.toCharArray();
    private volatile boolean preferVaultOverEnv = true;
    private volatile boolean vaultLocked = false;

    public KeyVaultService(AppPaths appPaths) {
        this.appPaths = Objects.requireNonNull(appPaths, "AppPaths null olamaz.");
        reloadDotEnvFiles();
    }

    public final void reloadDotEnvFiles() {
        dotEnvCache.clear();
        loadDotEnvFromPath(Paths.get(".env"));
        loadDotEnvFromPath(appPaths.getBaseDir().resolve(".env"));
    }

    public void loadDotEnvFromPath(Path dotEnvFile) {
        if (dotEnvFile == null || !Files.exists(dotEnvFile) || !Files.isRegularFile(dotEnvFile)) {
            return;
        }
        try {
            List<String> lines = Files.readAllLines(dotEnvFile, StandardCharsets.UTF_8);
            for (String rawLine : lines) {
                String line = rawLine.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                if (line.startsWith("export ")) {
                    line = line.substring(7).trim();
                }
                int eqIndex = line.indexOf('=');
                if (eqIndex <= 0) {
                    continue;
                }
                String key = line.substring(0, eqIndex).trim();
                String value = line.substring(eqIndex + 1).trim();
                if ((value.startsWith("\"") && value.endsWith("\"") && value.length() >= 2)
                    || (value.startsWith("'") && value.endsWith("'") && value.length() >= 2)) {
                    value = value.substring(1, value.length() - 1).trim();
                }
                if (!key.isEmpty() && !value.isEmpty()) {
                    dotEnvCache.put(key, value);
                }
            }
        } catch (IOException ignored) {
        }
    }

    public synchronized void setMasterPassphrase(String passphrase) throws StorageException {
        if (passphrase == null || passphrase.isBlank()) {
            throw new IllegalArgumentException("Ana parola boş olamaz.");
        }
        char[] previous = this.masterPassphrase;
        this.masterPassphrase = passphrase.toCharArray();
        if (previous != null) {
            Arrays.fill(previous, '\0');
        }
        loadFromEncryptedVault();
    }

    public synchronized void changeMasterPassphrase(String newPassphrase) throws StorageException {
        if (newPassphrase == null || newPassphrase.isBlank()) {
            throw new IllegalArgumentException("Yeni ana parola boş olamaz.");
        }
        if (unlockedVaultKeys.isEmpty() && Files.exists(appPaths.getVaultFile())) {
            loadFromEncryptedVault();
        }
        char[] previous = this.masterPassphrase;
        this.masterPassphrase = newPassphrase.toCharArray();
        if (previous != null) {
            Arrays.fill(previous, '\0');
        }
        flushEncryptedVault();
    }

    public boolean isUsingDefaultPassphrase() {
        return Arrays.equals(masterPassphrase, DEFAULT_VAULT_PASSPHRASE.toCharArray());
    }

    public boolean isVaultLocked() {
        return vaultLocked;
    }

    public int getVaultKeyCount() {
        return unlockedVaultKeys.size();
    }

    public void setPreferVaultOverEnv(boolean preferVaultOverEnv) {
        this.preferVaultOverEnv = preferVaultOverEnv;
    }

    public boolean isPreferVaultOverEnv() {
        return preferVaultOverEnv;
    }

    public void putSessionKey(String profileId, String apiKey) {
        if (profileId == null || profileId.isBlank()) {
            return;
        }
        if (apiKey == null || apiKey.isBlank()) {
            sessionKeys.remove(profileId);
        } else {
            sessionKeys.put(profileId, apiKey.trim());
        }
    }

    public void wipeSessionMemory() {
        sessionKeys.clear();
    }

    public void putVaultKey(String profileId, String apiKey) throws StorageException {
        Objects.requireNonNull(profileId, "Profil ID null olamaz.");
        if (apiKey == null || apiKey.isBlank()) {
            unlockedVaultKeys.remove(profileId);
        } else {
            unlockedVaultKeys.put(profileId, apiKey.trim());
        }
        flushEncryptedVault();
    }

    public boolean hasConfiguredKey(ProviderProfile profile) {
        if (profile == null) {
            return false;
        }
        if (profile.getKeySourceType() == KeySourceType.NONE) {
            return true;
        }
        return resolveKey(profile).isPresent();
    }

    public Optional<String> resolveKey(ProviderProfile profile) {
        if (profile == null) {
            return Optional.empty();
        }
        KeySourceType source = profile.getKeySourceType();
        if (source == KeySourceType.NONE) {
            return Optional.empty();
        }

        Optional<String> primary = switch (source) {
            case NONE -> Optional.empty();
            case ENV_VAR -> preferVaultOverEnv
                ? resolveFromVault(profile.getId()).or(() -> resolveFromEnvOrDotEnv(profile.getEnvVarName()))
                : resolveFromEnvOrDotEnv(profile.getEnvVarName());
            case SESSION_MEMORY -> Optional.ofNullable(sessionKeys.get(profile.getId()))
                .filter(s -> !s.isBlank());
            case ENCRYPTED_VAULT -> preferVaultOverEnv
                ? resolveFromVault(profile.getId())
                : resolveFromEnvOrDotEnv(profile.getEnvVarName()).or(() -> resolveFromVault(profile.getId()));
        };
        if (primary.isPresent()) {
            return primary;
        }

        Optional<String> sessionFallback = Optional.ofNullable(sessionKeys.get(profile.getId()))
            .filter(s -> !s.isBlank());
        if (sessionFallback.isPresent()) {
            return sessionFallback;
        }

        Optional<String> vaultFallback = resolveFromVault(profile.getId());
        if (vaultFallback.isPresent()) {
            return vaultFallback;
        }

        return resolveFromEnvOrDotEnv(profile.getEnvVarName());
    }

    private Optional<String> resolveFromVault(String profileId) {
        if (profileId == null || profileId.isBlank()) {
            return Optional.empty();
        }
        if (unlockedVaultKeys.isEmpty() && Files.exists(appPaths.getVaultFile())) {
            try {
                loadFromEncryptedVault();
            } catch (StorageException ignored) {
            }
        }
        return Optional.ofNullable(unlockedVaultKeys.get(profileId))
            .filter(s -> !s.isBlank());
    }

    private Optional<String> resolveFromEnvOrDotEnv(String envName) {
        if (envName == null || envName.isBlank()) {
            return Optional.empty();
        }
        String sysEnv = System.getenv(envName);
        if (sysEnv != null && !sysEnv.isBlank()) {
            return Optional.of(sysEnv.trim());
        }
        String propVal = System.getProperty(envName);
        if (propVal != null && !propVal.isBlank()) {
            return Optional.of(propVal.trim());
        }
        String dotEnvVal = dotEnvCache.get(envName);
        return (dotEnvVal != null && !dotEnvVal.isBlank()) ? Optional.of(dotEnvVal.trim()) : Optional.empty();
    }

    public static String maskSecret(String secret) {
        if (secret == null || secret.isBlank()) {
            return "<empty>";
        }
        String trimmed = secret.trim();
        if (trimmed.length() <= 8) {
            return "****";
        }
        return trimmed.substring(0, 4) + "..." + trimmed.substring(trimmed.length() - 4);
    }

    public synchronized void flushEncryptedVault() throws StorageException {
        try {
            String plaintextJson = gson.toJson(new LinkedHashMap<>(unlockedVaultKeys));
            byte[] encrypted = encryptBytes(plaintextJson.getBytes(StandardCharsets.UTF_8), masterPassphrase);
            String encoded = Base64.getEncoder().encodeToString(encrypted);
            Files.writeString(appPaths.getVaultFile(), encoded, StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new StorageException("AES-256-GCM anahtar kasası şifrelenemedi.", e);
        }
    }

    public synchronized void loadFromEncryptedVault() throws StorageException {
        Path vaultFile = appPaths.getVaultFile();
        if (!Files.exists(vaultFile)) {
            return;
        }
        try {
            String encoded = Files.readString(vaultFile, StandardCharsets.UTF_8).trim();
            if (encoded.isEmpty()) {
                return;
            }
            byte[] cipherBytes = Base64.getDecoder().decode(encoded);
            byte[] decrypted = decryptBytes(cipherBytes, masterPassphrase);
            String json = new String(decrypted, StandardCharsets.UTF_8);
            Map<String, String> loaded = gson.fromJson(json, MAP_TYPE);
            unlockedVaultKeys.clear();
            if (loaded != null) {
                unlockedVaultKeys.putAll(loaded);
            }
            vaultLocked = false;
        } catch (Exception e) {
            vaultLocked = true;
            throw new StorageException("Şifreli kasa açılamadı (Parola hatalı veya dosya bozuk).", e);
        }
    }

    public static byte[] encryptBytes(byte[] plaintext, char[] passphrase) throws Exception {
        SecureRandom random = new SecureRandom();
        byte[] salt = new byte[SALT_LENGTH];
        byte[] iv = new byte[IV_LENGTH];
        random.nextBytes(salt);
        random.nextBytes(iv);

        SecretKey key = deriveKey(passphrase, salt);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_BITS, iv));
        byte[] cipherText = cipher.doFinal(plaintext);

        ByteBuffer buffer = ByteBuffer.allocate(SALT_LENGTH + IV_LENGTH + cipherText.length);
        buffer.put(salt);
        buffer.put(iv);
        buffer.put(cipherText);
        return buffer.array();
    }

    public static byte[] decryptBytes(byte[] packedCipherData, char[] passphrase) throws Exception {
        if (packedCipherData == null || packedCipherData.length <= SALT_LENGTH + IV_LENGTH) {
            throw new IllegalArgumentException("Şifreli veri paketi geçersiz.");
        }
        ByteBuffer buffer = ByteBuffer.wrap(packedCipherData);
        byte[] salt = new byte[SALT_LENGTH];
        byte[] iv = new byte[IV_LENGTH];
        buffer.get(salt);
        buffer.get(iv);
        byte[] cipherText = new byte[buffer.remaining()];
        buffer.get(cipherText);

        SecretKey key = deriveKey(passphrase, salt);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_BITS, iv));
        return cipher.doFinal(cipherText);
    }

    private static SecretKey deriveKey(char[] passphrase, byte[] salt) throws Exception {
        SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
        KeySpec spec = new PBEKeySpec(passphrase, salt, PBKDF2_ITERATIONS, KEY_BITS);
        byte[] raw = factory.generateSecret(spec).getEncoded();
        return new SecretKeySpec(raw, "AES");
    }
}
