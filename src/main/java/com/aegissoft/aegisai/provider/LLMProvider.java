package com.aegissoft.aegisai.provider;

import com.aegissoft.aegisai.exception.ProviderException;
import com.aegissoft.aegisai.model.ChatRequest;
import com.aegissoft.aegisai.model.ProviderProfile;

import java.util.List;

/**
 * Core Strategy interface for all AI Brains (Local LM Studio, Ollama, OpenAI, DeepSeek, Anthropic, Mock).
 * Completely agnostic of Persona—Persona state is compiled into ChatRequest.systemContext prior to invocation.
 */
public interface LLMProvider {
    String getId();

    ProviderProfile getProfile();

    List<String> listModels() throws ProviderException;

    StreamSession chat(ChatRequest request, StreamListener listener);

    boolean testConnection();
}
