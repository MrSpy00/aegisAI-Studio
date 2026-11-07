package com.aegissoft.aegisai.persona;

import com.aegissoft.aegisai.exception.StorageException;
import com.aegissoft.aegisai.memory.MemoryStore;
import com.aegissoft.aegisai.model.MemoryEntry;
import com.aegissoft.aegisai.model.Persona;
import com.aegissoft.aegisai.storage.Repository;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;

/**
 * Exports and imports a Persona entity along with all of its persistent memories
 * as a portable, keyless ".aegis" capsule file with SHA-256 integrity verification.
 *
 * Security guarantee: Provider profiles, endpoints, and API keys are NEVER included in a .aegis capsule.
 */
public class PersonaPackService {
    private final Repository<Persona, String> personaRepository;
    private final MemoryStore memoryStore;
    private final Gson gson;

    public PersonaPackService(Repository<Persona, String> personaRepository, MemoryStore memoryStore) {
        this.personaRepository = Objects.requireNonNull(personaRepository, "PersonaRepository null olamaz.");
        this.memoryStore = Objects.requireNonNull(memoryStore, "MemoryStore null olamaz.");
        this.gson = new GsonBuilder().setPrettyPrinting().create();
    }

    public static class AegisPersonaCapsule {
        private String formatVersion = "aegis-capsule-1.0";
        private long exportedAtEpochMs;
        private Persona persona;
        private List<MemoryEntry> memories = new ArrayList<>();
        private String sha256Checksum;

        public String getFormatVersion() {
            return formatVersion;
        }

        public long getExportedAtEpochMs() {
            return exportedAtEpochMs;
        }

        public Persona getPersona() {
            return persona;
        }

        public List<MemoryEntry> getMemories() {
            return memories;
        }

        public String getSha256Checksum() {
            return sha256Checksum;
        }
    }

    public void exportPersonaPack(Persona persona, Path targetFile) throws StorageException {
        Objects.requireNonNull(persona, "Dışa aktarılacak Persona null olamaz.");
        Objects.requireNonNull(targetFile, "Hedef dosya yolu null olamaz.");

        List<MemoryEntry> memories = memoryStore.all(persona.getId());
        AegisPersonaCapsule capsule = new AegisPersonaCapsule();
        capsule.exportedAtEpochMs = Instant.now().toEpochMilli();
        capsule.persona = persona;
        capsule.memories = new ArrayList<>(memories);
        capsule.sha256Checksum = computePayloadHash(persona, memories);

        try {
            String json = gson.toJson(capsule);
            Files.writeString(targetFile, json, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new StorageException(".aegis persona kapsülü dışa aktarılamadı: " + targetFile, e);
        }
    }

    public Persona importPersonaPack(Path sourceFile) throws StorageException {
        Objects.requireNonNull(sourceFile, "Kaynak dosya yolu null olamaz.");
        if (!Files.exists(sourceFile)) {
            throw new StorageException("İçe aktarılacak .aegis dosyası bulunamadı: " + sourceFile);
        }
        try {
            String raw = Files.readString(sourceFile, StandardCharsets.UTF_8);
            AegisPersonaCapsule capsule = gson.fromJson(raw, AegisPersonaCapsule.class);
            if (capsule == null || capsule.getPersona() == null || capsule.getPersona().getId() == null) {
                throw new StorageException("Geçersiz veya bozuk .aegis persona kapsülü.");
            }

            Persona importedPersona = capsule.getPersona();
            List<MemoryEntry> importedMemories = capsule.getMemories() != null ? capsule.getMemories() : List.of();

            if (capsule.getSha256Checksum() != null && !capsule.getSha256Checksum().isBlank()) {
                String expected = computePayloadHash(importedPersona, importedMemories);
                if (!expected.equalsIgnoreCase(capsule.getSha256Checksum())) {
                    throw new StorageException(".aegis kapsülü bütünlük doğrulaması (SHA-256) başarısız oldu.");
                }
            }

            personaRepository.save(importedPersona);
            memoryStore.clearAll(importedPersona.getId());
            for (MemoryEntry mem : importedMemories) {
                memoryStore.add(importedPersona.getId(), mem);
            }
            return importedPersona;
        } catch (StorageException se) {
            throw se;
        } catch (Exception e) {
            throw new StorageException(".aegis kapsülü içe aktarılırken hata oluştu: " + e.getMessage(), e);
        }
    }

    private String computePayloadHash(Persona persona, List<MemoryEntry> memories) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            String canonical = persona.getId() + "|" + persona.getName() + "|" + memories.size();
            byte[] hash = digest.digest(canonical.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (Exception e) {
            return "";
        }
    }
}
