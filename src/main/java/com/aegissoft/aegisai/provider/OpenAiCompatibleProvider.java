package com.aegissoft.aegisai.provider;

import com.aegissoft.aegisai.exception.ConnectionException;
import com.aegissoft.aegisai.exception.ProviderException;
import com.aegissoft.aegisai.model.ChatMessage;
import com.aegissoft.aegisai.model.ChatRequest;
import com.aegissoft.aegisai.model.ProviderProfile;
import com.aegissoft.aegisai.service.KeyVaultService;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Concrete LLMProvider speaking the OpenAI-Compatible SSE protocol (/chat/completions and /models).
 * Works seamlessly with:
 * - Local LM Studio (http://localhost:1234/v1)
 * - Local vLLM / llama.cpp Server
 * - DeepSeek API (including reasoning_content streaming!)
 * - OpenRouter, Nous Portal (Hermes), Groq, and OpenAI
 */
public class OpenAiCompatibleProvider extends AbstractHttpProvider {
    private final Gson gson = new Gson();

    public OpenAiCompatibleProvider(ProviderProfile profile, KeyVaultService keyVaultService) {
        super(profile, keyVaultService);
    }

    @Override
    protected URI buildChatEndpointUri() {
        String base = profile.getBaseUrl();
        if (base.endsWith("/chat/completions")) {
            return URI.create(base);
        }
        return URI.create(base + "/chat/completions");
    }

    @Override
    protected Map<String, String> buildHeaders(Optional<String> apiKey) {
        Map<String, String> headers = new LinkedHashMap<>();
        apiKey.ifPresent(key -> headers.put("Authorization", "Bearer " + key));
        headers.put("HTTP-Referer", "https://aegissoft.com.tr");
        headers.put("X-Title", "aegisAI Studio");
        return headers;
    }

    @Override
    protected String buildRequestBody(ChatRequest request) {
        JsonObject root = new JsonObject();
        root.addProperty("model", request.getModel());
        root.addProperty("temperature", request.getTemperature());
        root.addProperty("max_tokens", request.getMaxTokens());
        root.addProperty("stream", request.isStream());

        JsonArray messagesArr = new JsonArray();
        if (request.getSystemContext() != null && !request.getSystemContext().isBlank()) {
            JsonObject sysMsg = new JsonObject();
            sysMsg.addProperty("role", "system");
            sysMsg.addProperty("content", request.getSystemContext());
            messagesArr.add(sysMsg);
        }

        for (ChatMessage msg : request.getMessages()) {
            JsonObject m = new JsonObject();
            m.addProperty("role", msg.getRole().getWireValue());
            m.addProperty("content", msg.getContent());
            messagesArr.add(m);
        }
        root.add("messages", messagesArr);
        return gson.toJson(root);
    }

    @Override
    protected boolean parseStreamLine(String line, StreamListener listener, StringBuilder accumulated) {
        if (line == null) {
            return false;
        }
        String trimmed = line.trim();
        if (trimmed.isEmpty() || trimmed.startsWith(":")) {
            return false;
        }
        String payload = trimmed;
        if (trimmed.startsWith("data:")) {
            payload = trimmed.substring(5).trim();
        }
        if ("[DONE]".equals(payload)) {
            return true;
        }
        if (!payload.startsWith("{")) {
            return false;
        }

        try {
            JsonObject obj = JsonParser.parseString(payload).getAsJsonObject();
            if (obj.has("choices") && obj.get("choices").isJsonArray()) {
                JsonArray choices = obj.getAsJsonArray("choices");
                if (!choices.isEmpty()) {
                    JsonObject choice0 = choices.get(0).getAsJsonObject();
                    if (choice0.has("delta") && choice0.get("delta").isJsonObject()) {
                        JsonObject delta = choice0.getAsJsonObject("delta");
                        if (delta.has("reasoning_content") && !delta.get("reasoning_content").isJsonNull()) {
                            String reasoning = delta.get("reasoning_content").getAsString();
                            if (!reasoning.isEmpty()) {
                                listener.onReasoningToken(reasoning);
                            }
                        }
                        if (delta.has("content") && !delta.get("content").isJsonNull()) {
                            String token = delta.get("content").getAsString();
                            if (!token.isEmpty()) {
                                accumulated.append(token);
                                listener.onToken(token);
                            }
                        }
                    } else if (choice0.has("message") && choice0.get("message").isJsonObject()) {
                        JsonObject message = choice0.getAsJsonObject("message");
                        if (message.has("content") && !message.get("content").isJsonNull()) {
                            String text = message.get("content").getAsString();
                            accumulated.append(text);
                            listener.onToken(text);
                        }
                    }
                }
            }
        } catch (Exception ignored) {
            // Resilient SSE parsing: skip malformed partial frames without crashing stream
        }
        return false;
    }

    @Override
    public List<String> listModels() throws ProviderException {
        try {
            String base = profile.getBaseUrl();
            URI uri = URI.create(base.endsWith("/models") ? base : base + "/models");
            HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(uri)
                .timeout(Duration.ofSeconds(6))
                .GET();
            keyVaultService.resolveKey(profile)
                .ifPresent(k -> builder.header("Authorization", "Bearer " + k));

            HttpResponse<String> response = httpClient.send(
                builder.build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
            );
            if (response.statusCode() != 200) {
                throw mapHttpStatusToException(response.statusCode(), response.body());
            }

            List<String> models = new ArrayList<>();
            JsonObject root = JsonParser.parseString(response.body()).getAsJsonObject();
            if (root.has("data") && root.get("data").isJsonArray()) {
                for (JsonElement el : root.getAsJsonArray("data")) {
                    if (el.isJsonObject() && el.getAsJsonObject().has("id")) {
                        models.add(el.getAsJsonObject().get("id").getAsString());
                    }
                }
            }
            if (models.isEmpty()) {
                models.add(profile.getDefaultModel());
            }
            return models;
        } catch (ProviderException pe) {
            throw pe;
        } catch (Exception e) {
            throw new ConnectionException(profile.getId(), "Model listesi alınamadı: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean testConnection() {
        try {
            List<String> models = listModels();
            return !models.isEmpty();
        } catch (Exception e) {
            return false;
        }
    }
}
