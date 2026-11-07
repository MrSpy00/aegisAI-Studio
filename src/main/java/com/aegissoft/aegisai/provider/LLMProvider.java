package com.aegissoft.aegisai.provider;

import com.aegissoft.aegisai.exception.ProviderException;
import com.aegissoft.aegisai.model.ChatRequest;
import com.aegissoft.aegisai.model.ProviderProfile;

import java.util.List;

public interface LLMProvider {
    String getId();

    ProviderProfile getProfile();

    List<String> listModels() throws ProviderException;

    StreamSession chat(ChatRequest request, StreamListener listener);

    boolean testConnection();
}
