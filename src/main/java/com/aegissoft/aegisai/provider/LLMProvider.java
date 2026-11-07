package com.aegissoft.aegisai.provider;

import com.aegissoft.aegisai.exception.ProviderException;
import com.aegissoft.aegisai.model.ChatRequest;
import com.aegissoft.aegisai.model.ProviderProbeResult;
import com.aegissoft.aegisai.model.ProviderProfile;

import java.util.List;

public interface LLMProvider {
    String getId();

    ProviderProfile getProfile();

    List<String> listModels() throws ProviderException;

    StreamSession chat(ChatRequest request, StreamListener listener);

    boolean testConnection();

    default ProviderProbeResult probeModelsAndHealth() {
        long start = System.nanoTime();
        try {
            List<String> models = listModels();
            long elapsedMs = Math.max(1L, (System.nanoTime() - start) / 1_000_000L);
            getProfile().setLastLatencyMs(elapsedMs);
            if (models != null && !models.isEmpty()) {
                getProfile().setCachedModels(models);
            }
            return new ProviderProbeResult(
                true,
                200,
                elapsedMs,
                models,
                "Aktif bağlantı doğrulandı (" + (models != null ? models.size() : 0) + " model, " + elapsedMs + " ms)"
            );
        } catch (Exception e) {
            long elapsedMs = Math.max(1L, (System.nanoTime() - start) / 1_000_000L);
            return new ProviderProbeResult(
                false,
                0,
                elapsedMs,
                List.of(),
                e.getMessage() != null ? e.getMessage() : "Bağlantı kurulamadı"
            );
        }
    }
}
