package com.aegissoft.aegisai.model;

public enum ProviderProtocol {
    OPENAI_COMPATIBLE("OpenAI-Compatible SSE (/chat/completions)"),
    OLLAMA_NATIVE("Ollama Native NDJSON (/api/chat)"),
    ANTHROPIC_NATIVE("Anthropic Messages SSE (/v1/messages)"),
    MOCK_OFFLINE("Context-Aware Offline Simulation Engine");

    private final String description;

    ProviderProtocol(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
