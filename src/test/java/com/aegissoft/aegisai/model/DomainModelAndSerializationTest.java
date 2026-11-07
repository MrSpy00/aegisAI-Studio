package com.aegissoft.aegisai.model;

import com.aegissoft.aegisai.storage.AppPaths;
import com.aegissoft.aegisai.storage.JsonConversationRepository;
import com.aegissoft.aegisai.storage.JsonPersonaRepository;
import com.aegissoft.aegisai.storage.JsonProfileRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Verifies domain model encapsulation, invariants, snapshot time-travel, and JSON repository persistence.
 */
class DomainModelAndSerializationTest {

    @Test
    @DisplayName("Mood enforces clamping of valence, energy, trust, and curiosity and computes bounded deltas")
    void moodClampsAndAppliesDeltasCorrectly() {
        Mood mood = new Mood(0.85, 0.90, 0.88, 0.92, "Derin Mimari Odak");
        assertEquals(0.85, mood.getValence(), 1e-6);
        assertEquals(0.90, mood.getEnergy(), 1e-6);
        assertEquals(0.88, mood.getTrust(), 1e-6);
        assertEquals(0.92, mood.getCuriosity(), 1e-6);
        assertEquals("Derin Mimari Odak", mood.getStatusSummary());

        Mood clamped = new Mood(4.5, -2.0, 2.0, -0.5, "Sınır Testi");
        assertEquals(1.0, clamped.getValence(), 1e-6);
        assertEquals(0.0, clamped.getEnergy(), 1e-6);
        assertEquals(1.0, clamped.getTrust(), 1e-6);
        assertEquals(0.0, clamped.getCuriosity(), 1e-6);

        // applyDelta clamps individual deltas to [-0.25, +0.25]
        clamped.applyDelta(-0.50, 0.50, -0.10, 0.20, "Güncellenmiş Durum");
        assertEquals(0.75, clamped.getValence(), 1e-6);
        assertEquals(0.25, clamped.getEnergy(), 1e-6);
        assertEquals(0.90, clamped.getTrust(), 1e-6);
        assertEquals(0.20, clamped.getCuriosity(), 1e-6);
        assertEquals("Güncellenmiş Durum", clamped.getStatusSummary());
    }

    @Test
    @DisplayName("ProviderProfile validates temperature, maxTokens, and URL invariants")
    void providerProfileEnforcesEncapsulationValidation() {
        ProviderProfile profile = ProviderProfile.fromPreset("profile-nous", ProviderPreset.NOUS_HERMES);
        assertThrows(IllegalArgumentException.class, () -> profile.setTemperature(2.5));
        assertThrows(IllegalArgumentException.class, () -> profile.setTemperature(-0.1));
        assertThrows(IllegalArgumentException.class, () -> profile.setMaxTokens(10));
        assertThrows(IllegalArgumentException.class, () -> profile.setBaseUrl(""));

        profile.setTemperature(0.35);
        profile.setMaxTokens(8192);
        profile.setBaseUrl("https://inference-api.nousresearch.com/v1/");

        assertEquals(0.35, profile.getTemperature(), 1e-6);
        assertEquals(8192, profile.getMaxTokens());
        assertEquals("https://inference-api.nousresearch.com/v1", profile.getBaseUrl());
    }

    @Test
    @DisplayName("Persona snapshot capture and time-travel restore preserve mood and opinions")
    void personaSnapshotAndRollbackWorkDeterministically() {
        Persona persona = Persona.createDefaultSeedPersonas().get(0); // Aegis Prime
        persona.setMood(new Mood(0.80, 0.85, 0.90, 0.90, "Başlangıç Dengesi"));
        persona.upsertOpinion("JavaFX", "Masaüstü için temiz mimari sunar", 0.82, "İlk değerlendirme");

        persona.captureSnapshot("Tartışma Öncesi");
        PersonaSnapshot snap = persona.getSnapshots().get(0);

        // Mutate persona state significantly
        persona.setMood(new Mood(0.35, 0.50, 0.60, 0.70, "Yoğun Tartışma"));
        persona.upsertOpinion("JavaFX", "CSS değişkenleri dikkatli yönetilmeli", 0.55, "Güncellenen görüş");
        persona.setGoals(List.of(new Goal("CSS Refactoring", 1, 0.5)));

        assertEquals("Yoğun Tartışma", persona.getMood().getStatusSummary());
        assertEquals(0.55, persona.getOpinions().stream()
                .filter(o -> o.getTopic().equals("JavaFX"))
                .findFirst().orElseThrow().getConfidence(), 1e-6);

        // Time-travel restore
        persona.restoreSnapshot(snap);
        assertEquals("Başlangıç Dengesi", persona.getMood().getStatusSummary());
        assertEquals(0.82, persona.getOpinions().stream()
                .filter(o -> o.getTopic().equals("JavaFX"))
                .findFirst().orElseThrow().getConfidence(), 1e-6);
    }

    @Test
    @DisplayName("JSON Repositories persist and reload Conversations, Profiles, and Personas without loss")
    void jsonRepositoriesRoundTrip(@TempDir Path tempDir) {
        AppPaths appPaths = new AppPaths(tempDir);
        JsonConversationRepository convRepo = new JsonConversationRepository(appPaths);
        JsonProfileRepository profileRepo = new JsonProfileRepository(appPaths);
        JsonPersonaRepository personaRepo = new JsonPersonaRepository(appPaths);

        // 1. Profile persistence
        ProviderProfile profile = ProviderProfile.fromPreset("profile-ollama-qwen", ProviderPreset.OLLAMA);
        profile.setDefaultModel("qwen2.5-coder:32b");
        profileRepo.save(profile);

        Optional<ProviderProfile> loadedProfile = profileRepo.findById(profile.getId());
        assertTrue(loadedProfile.isPresent());
        assertEquals("qwen2.5-coder:32b", loadedProfile.get().getDefaultModel());

        // 2. Persona persistence
        Persona persona = new Persona(
                "persona-nyra",
                "Nyra — Offensive Red-Team Strategist",
                "Red-Team Researcher",
                "Sen saldırgan güvenlik ve tehdit modelleme uzmanısın."
        );
        personaRepo.save(persona);

        Optional<Persona> loadedPersona = personaRepo.findById("persona-nyra");
        assertTrue(loadedPersona.isPresent());
        assertEquals("Nyra — Offensive Red-Team Strategist", loadedPersona.get().getName());

        // 3. Conversation persistence
        Conversation conv = new Conversation("Threat Modeling Session", persona.getId(), profile.getId(), "qwen2.5-coder:32b");
        conv.addMessage(new ChatMessage(Role.USER, "Analyze our JWT verification boundary."));
        ChatMessage reply = ChatMessage.assistantMessage(
                "Inspecting signature algorithm enforcement and clock skew.",
                persona.getId(),
                persona.getName(),
                profile.getId(),
                "qwen2.5-coder:32b",
                142L
        );
        conv.addMessage(reply);
        convRepo.save(conv);

        Optional<Conversation> loadedConvOpt = convRepo.findById(conv.getId());
        assertTrue(loadedConvOpt.isPresent());
        Conversation loadedConv = loadedConvOpt.get();
        assertEquals(2, loadedConv.getMessages().size());
        assertEquals("qwen2.5-coder:32b", loadedConv.getMessages().get(1).getModelName());
        assertEquals(142L, loadedConv.getMessages().get(1).getElapsedMs());
    }
}
