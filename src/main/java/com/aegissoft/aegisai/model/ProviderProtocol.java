package com.aegissoft.aegisai.model;

/**
 * Defines the underlying wire protocol used by an LLMProvider implementation.
 * Separating providers by protocol (rather than artificial Local vs Cloud inheritance)
 * guarantees genuine polymorphism in request construction and stream parsing.
 */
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
