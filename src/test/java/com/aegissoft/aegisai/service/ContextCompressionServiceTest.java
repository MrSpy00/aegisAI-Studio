package com.aegissoft.aegisai.service;

import com.aegissoft.aegisai.memory.JsonMemoryStore;
import com.aegissoft.aegisai.model.AppSettings;
import com.aegissoft.aegisai.model.ChatMessage;
import com.aegissoft.aegisai.model.Conversation;
import com.aegissoft.aegisai.model.Role;
import com.aegissoft.aegisai.storage.AppPaths;
import com.aegissoft.aegisai.storage.JsonConversationRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ContextCompressionServiceTest {

    @Test
    @DisplayName("shouldAutoCompress triggers when message count or token threshold is exceeded")
    void shouldAutoCompressEvaluatesThresholdsProperly(@TempDir Path tempDir) {
        AppPaths appPaths = new AppPaths(tempDir);
        JsonMemoryStore memoryStore = new JsonMemoryStore(appPaths);
        JsonConversationRepository convRepo = new JsonConversationRepository(appPaths);
        ContextCompressionService service = new ContextCompressionService(memoryStore, convRepo);

        AppSettings settings = new AppSettings();
        settings.setAutoCompressEnabled(true);
        settings.setAutoCompressMessageThreshold(6);
        settings.setAutoCompressTokenThreshold(5000);

        Conversation conv = new Conversation("Test Oturumu", "persona-aegis-ai", "test-brain", "test-model");
        assertFalse(service.shouldAutoCompress(conv, settings));

        for (int i = 0; i < 5; i++) {
            conv.addMessage(ChatMessage.userMessage("Kısa mesaj " + i, List.of()));
        }
        assertFalse(service.shouldAutoCompress(conv, settings));

        conv.addMessage(ChatMessage.userMessage("Eşik aşımı mesajı", List.of()));
        assertTrue(service.shouldAutoCompress(conv, settings));
    }

    @Test
    @DisplayName("extractMemoriesFromMessages extracts technical and user facts into memory store")
    void extractMemoriesExtractsFactualSnippets(@TempDir Path tempDir) {
        AppPaths appPaths = new AppPaths(tempDir);
        JsonMemoryStore memoryStore = new JsonMemoryStore(appPaths);
        JsonConversationRepository convRepo = new JsonConversationRepository(appPaths);
        ContextCompressionService service = new ContextCompressionService(memoryStore, convRepo);

        List<ChatMessage> messages = List.of(
            ChatMessage.userMessage("Kullanıcı mimari olarak Java 21 ve Maven kullanımını tercih ediyor.", List.of()),
            new ChatMessage(Role.ASSISTANT, "Anlaşıldı, projemizde polimorfizm ve nesne yönelimli temiz tasarım kural olarak benimsenmiştir."),
            ChatMessage.userMessage("Geliştirici ana makinesinde RTX 5070 Ti ekran kartı üzerinde yerel modeller çalıştırıyor.", List.of())
        );

        int count = service.extractMemoriesFromMessages(messages, "persona-aegis-ai");
        assertTrue(count >= 1);
        var memories = memoryStore.all("persona-aegis-ai");
        assertFalse(memories.isEmpty());
        assertTrue(memories.stream().anyMatch(m -> m.getTags().contains("auto-compaction")));
    }

    @Test
    @DisplayName("compress reduces message count, preserves recent turns, and records summary matrix")
    void compressPreservesRecentMessagesAndSynthesizesSummary(@TempDir Path tempDir) {
        AppPaths appPaths = new AppPaths(tempDir);
        JsonMemoryStore memoryStore = new JsonMemoryStore(appPaths);
        JsonConversationRepository convRepo = new JsonConversationRepository(appPaths);
        ContextCompressionService service = new ContextCompressionService(memoryStore, convRepo);

        Conversation conv = new Conversation("Kompaksiyon Testi", "persona-aegis-ai", "test-brain", "test-model");
        for (int i = 0; i < 15; i++) {
            conv.addMessage(ChatMessage.userMessage("Kullanıcı Mesajı #" + i + " - aegisAI Studio mimarisinde kalıcı persona hafızası, sıfır mock ilkesi, 42 sağlayıcı protokolü ve çok katmanlı token tasarrufu analizi yürütülmektedir.", List.of()));
            conv.addMessage(new ChatMessage(Role.ASSISTANT, "Asistan Yanıtı #" + i + " - Sistem kuralları başarıyla doğrulanmıştır. Her bir sağlayıcı OpenAI SSE, Anthropic SSE ve yerel modeller üzerinden çalışacak şekilde yapılandırılmıştır."));
        }
        convRepo.save(conv);

        int initialSize = conv.getMessages().size();
        assertEquals(30, initialSize);

        ContextCompressionService.CompressionResult result = service.compress(conv, "persona-aegis-ai", null);

        assertTrue(result.success());
        assertEquals(30, result.messagesBefore());
        assertEquals(9, result.messagesAfter());
        assertTrue(result.tokensBefore() > result.tokensAfter());
        assertTrue(result.savingsPercentage() > 0.0);

        Conversation saved = convRepo.findById(conv.getId()).orElseThrow();
        assertEquals(9, saved.getMessages().size());
        assertEquals(Role.SYSTEM, saved.getMessages().get(0).getRole());
        assertTrue(saved.getMessages().get(0).getContent().contains("aegisAI Context Compaction Matrix"));
    }
}
