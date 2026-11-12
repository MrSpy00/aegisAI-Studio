package com.aegissoft.aegisai.service;

import com.aegissoft.aegisai.memory.HybridMemoryRetriever;
import com.aegissoft.aegisai.memory.JsonMemoryStore;
import com.aegissoft.aegisai.model.AppSettings;
import com.aegissoft.aegisai.model.ChatRequest;
import com.aegissoft.aegisai.model.Persona;
import com.aegissoft.aegisai.model.ProviderPreset;
import com.aegissoft.aegisai.model.ProviderProfile;
import com.aegissoft.aegisai.persona.PersonaPromptBuilder;
import com.aegissoft.aegisai.persona.PersonaRoomService;
import com.aegissoft.aegisai.provider.LLMProvider;
import com.aegissoft.aegisai.provider.StreamListener;
import com.aegissoft.aegisai.provider.StreamSession;
import com.aegissoft.aegisai.storage.AppPaths;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;

class WorkspaceIdentityAndCouncilTest {

    @Test
    @DisplayName("WorkspaceIdentityService seeds, persists, and deduplicates USER.md and SOUL.md")
    void workspaceIdentityLifecycleAndPromptInjection(@TempDir Path tempDir) {
        AppPaths paths = new AppPaths(tempDir);
        WorkspaceIdentityService service = new WorkspaceIdentityService(paths);

        assertTrue(Files.exists(paths.getUserMdFile()));
        assertTrue(Files.exists(paths.getSoulMdFile()));

        service.appendLearnedFactIfAbsent("Kullanıcı sistem mimarisinde Rust ve Java tercih ediyor.");
        service.appendLearnedFactIfAbsent("Kullanıcı sistem mimarisinde Rust ve Java tercih ediyor.");
        String userMd = service.loadUserMd();
        assertTrue(userMd.contains("Rust ve Java tercih ediyor"));
        assertEquals(userMd.indexOf("Rust ve Java tercih ediyor"), userMd.lastIndexOf("Rust ve Java tercih ediyor"));

        service.saveSoulMd("# SOUL.md\n- Sadece doğrulanmış bulguları raporla.");
        assertTrue(service.loadSoulMd().contains("doğrulanmış bulguları raporla"));

        AppSettings settings = new AppSettings();
        settings.setUserNickname("MrSpy");
        settings.setUserRoleOrBio("Offensive Security Engineer");

        PersonaPromptBuilder builder = new PersonaPromptBuilder();
        builder.bindIdentitySource(service, settings);

        Persona persona = Persona.createDefaultSeedPersonas().get(0);
        String localPrompt = builder.buildSystemContext(persona, List.of(), "Mimari analiz", true);
        assertTrue(localPrompt.contains("[AGENT_SOUL_MD]"));
        assertTrue(localPrompt.contains("[USER_PROFILE_MD]"));
        assertTrue(localPrompt.contains("MrSpy"));

        builder.setMaskPersonalFactsForCloud(true);
        String maskedCloudPrompt = builder.buildSystemContext(persona, List.of(), "Mimari analiz", false);
        assertTrue(maskedCloudPrompt.contains("[AGENT_SOUL_MD]"));
        assertFalse(maskedCloudPrompt.contains("[USER_PROFILE_MD]"));
    }

    @Test
    @DisplayName("AppSettings clamps retry limit and defaults smart automations to enabled")
    void appSettingsSmartAutomationDefaults() {
        AppSettings settings = new AppSettings();
        assertTrue(settings.isAutoFallbackEnabled());
        assertTrue(settings.isAutoRetryOnRateLimitEnabled());
        assertTrue(settings.isAutoGenerateChatTitle());
        assertTrue(settings.isAutoScrollDuringStream());
        assertTrue(settings.isInjectHermesMdFiles());
        assertTrue(settings.isAutoEnrichUserMd());
        assertEquals(2, settings.getMaxRateLimitRetries());

        settings.setMaxRateLimitRetries(99);
        assertEquals(4, settings.getMaxRateLimitRetries());
        settings.setMaxRateLimitRetries(-5);
        assertEquals(0, settings.getMaxRateLimitRetries());
    }

    @Test
    @DisplayName("PersonaRoomService injects full council roster and peer model attribution")
    void councilRoomCrossAwarenessRoster(@TempDir Path tempDir) {
        AppPaths paths = new AppPaths(tempDir);
        JsonMemoryStore memoryStore = new JsonMemoryStore(paths);
        PersonaRoomService roomService = new PersonaRoomService(
            new HybridMemoryRetriever(memoryStore),
            new PersonaPromptBuilder()
        );
        List<Persona> seeds = Persona.createDefaultSeedPersonas();
        Persona p1 = seeds.get(0);
        Persona p2 = seeds.get(1);

        List<ChatRequest> captured = new ArrayList<>();
        ProviderProfile profA = ProviderProfile.fromPreset("prof-a", ProviderPreset.OPENAI);
        ProviderProfile profB = ProviderProfile.fromPreset("prof-b", ProviderPreset.ANTHROPIC);

        LLMProvider brainA = new StubProvider(profA, captured);
        LLMProvider brainB = new StubProvider(profB, captured);

        PersonaRoomService.CouncilParticipant seatA = new PersonaRoomService.CouncilParticipant(p1, brainA, "gpt-4o");
        PersonaRoomService.CouncilParticipant seatB = new PersonaRoomService.CouncilParticipant(p2, brainB, "claude-sonnet-4");

        roomService.startTopic("Sıfır güven mimarisi tasarımı");
        roomService.executeParticipantTurn(seatA, List.of(seatA, seatB), 1, new NoOpStreamListener());
        roomService.executeParticipantTurn(seatB, List.of(seatA, seatB), 1, new NoOpStreamListener());

        assertEquals(2, captured.size());
        ChatRequest secondReq = captured.get(1);
        assertTrue(secondReq.getSystemContext().contains("[KONSEY ÜYE KADROSU]"));
        assertTrue(secondReq.getSystemContext().contains("gpt-4o"));
        assertTrue(secondReq.getSystemContext().contains("claude-sonnet-4"));
        assertTrue(secondReq.getMessages().stream().anyMatch(m -> m.getContent().contains("Model: gpt-4o")));
    }

    private static final class StubProvider implements LLMProvider {
        private final ProviderProfile profile;
        private final List<ChatRequest> sink;

        StubProvider(ProviderProfile profile, List<ChatRequest> sink) {
            this.profile = profile;
            this.sink = sink;
        }

        @Override
        public String getId() {
            return profile.getId();
        }

        @Override
        public ProviderProfile getProfile() {
            return profile;
        }

        @Override
        public List<String> listModels() {
            return List.of(profile.getDefaultModel());
        }

        @Override
        public StreamSession chat(ChatRequest request, StreamListener listener) {
            sink.add(request);
            listener.onComplete("Test katkısı (" + request.getModel() + ")", 12L);
            return new StreamSession(CompletableFuture.completedFuture(null));
        }

        @Override
        public boolean testConnection() {
            return true;
        }
    }

    private static final class NoOpStreamListener implements StreamListener {
        @Override
        public void onToken(String token) {
        }

        @Override
        public void onReasoningToken(String thinkingToken) {
        }

        @Override
        public void onComplete(String fullText, long elapsedMs) {
        }

        @Override
        public void onError(com.aegissoft.aegisai.exception.ProviderException exception) {
            fail(exception.getMessage());
        }
    }
}
