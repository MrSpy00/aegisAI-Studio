package com.aegissoft.aegisai.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Immutable request payload passed to any LLMProvider.
 * Built via the Builder Design Pattern (ChatRequest.builder()).
 * Notice that ChatRequest contains no Persona dependency—the Persona state has already
 * been compiled into a model-agnostic SYSTEM context by PersonaPromptBuilder.
 */
public final class ChatRequest {
    private final String model;
    private final double temperature;
    private final int maxTokens;
    private final String systemContext;
    private final List<ChatMessage> messages;
    private final boolean stream;

    private ChatRequest(Builder builder) {
        this.model = builder.model;
        this.temperature = builder.temperature;
        this.maxTokens = builder.maxTokens;
        this.systemContext = builder.systemContext;
        this.messages = Collections.unmodifiableList(new ArrayList<>(builder.messages));
        this.stream = builder.stream;
    }

    public static Builder builder() {
        return new Builder();
    }

    public String getModel() {
        return model;
    }

    public double getTemperature() {
        return temperature;
    }

    public int getMaxTokens() {
        return maxTokens;
    }

    public String getSystemContext() {
        return systemContext;
    }

    public List<ChatMessage> getMessages() {
        return messages;
    }

    public boolean isStream() {
        return stream;
    }

    public static final class Builder {
        private String model = "default-model";
        private double temperature = 0.7;
        private int maxTokens = 4096;
        private String systemContext = "";
        private List<ChatMessage> messages = new ArrayList<>();
        private boolean stream = true;

        private Builder() {
        }

        public Builder model(String model) {
            if (model != null && !model.isBlank()) {
                this.model = model.trim();
            }
            return this;
        }

        public Builder temperature(double temperature) {
            this.temperature = Math.max(0.0, Math.min(2.0, temperature));
            return this;
        }

        public Builder maxTokens(int maxTokens) {
            this.maxTokens = Math.max(64, Math.min(131072, maxTokens));
            return this;
        }

        public Builder systemContext(String systemContext) {
            this.systemContext = systemContext != null ? systemContext : "";
            return this;
        }

        public Builder messages(List<ChatMessage> messages) {
            Objects.requireNonNull(messages, "Mesaj listesi null olamaz.");
            this.messages = new ArrayList<>(messages);
            return this;
        }

        public Builder addMessage(ChatMessage message) {
            Objects.requireNonNull(message, "Mesaj null olamaz.");
            this.messages.add(message);
            return this;
        }

        public Builder stream(boolean stream) {
            this.stream = stream;
            return this;
        }

        public ChatRequest build() {
            return new ChatRequest(this);
        }
    }
}
