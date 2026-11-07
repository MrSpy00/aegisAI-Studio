package com.aegissoft.aegisai.provider;

import com.aegissoft.aegisai.model.ProviderProfile;
import com.aegissoft.aegisai.model.ProviderProtocol;
import com.aegissoft.aegisai.service.KeyVaultService;

import java.util.Objects;

/**
 * Factory Design Pattern implementation instantiating the concrete LLMProvider
 * matching a ProviderProfile's wire protocol.
 */
public final class ProviderFactory {
    private ProviderFactory() {
    }

    public static LLMProvider create(ProviderProfile profile, KeyVaultService keyVaultService) {
        Objects.requireNonNull(profile, "ProviderProfile null olamaz.");
        Objects.requireNonNull(keyVaultService, "KeyVaultService null olamaz.");

        ProviderProtocol protocol = profile.getProtocol();
        return switch (protocol) {
            case OPENAI_COMPATIBLE -> new OpenAiCompatibleProvider(profile, keyVaultService);
            case OLLAMA_NATIVE -> new OllamaProvider(profile, keyVaultService);
            case ANTHROPIC_NATIVE -> new AnthropicProvider(profile, keyVaultService);
            case MOCK_OFFLINE -> new MockProvider(profile);
        };
    }
}
