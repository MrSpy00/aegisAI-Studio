package com.aegissoft.aegisai.provider;

import com.aegissoft.aegisai.exception.ProviderException;
import com.aegissoft.aegisai.model.ChatMessage;
import com.aegissoft.aegisai.model.ChatRequest;
import com.aegissoft.aegisai.model.ProviderProfile;
import com.aegissoft.aegisai.model.Role;
import com.aegissoft.aegisai.service.KeyVaultService;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Concrete LLMProvider speaking Anthropic's native Messages API (/v1/messages).
 * Uses x-api-key, anthropic-version headers, top-level "system" field, and content_block_delta SSE events.
 */
public class AnthropicProvider extends AbstractHttpProvider {
    private final Gson gson = new Gson();

    public AnthropicProvider(ProviderProfile profile, KeyVaultService keyVaultService) {
        super(profile, keyVaultService);
    }

    @Override
    protected URI buildChatEndpointUri() {
        String base = profile.getBaseUrl();
        if (base.endsWith("/v1/messages")) {
            return URI.create(base);
        }
        return URI.create(base + "/v1/messages");
    }

    @Override
    protected Map<String, String> buildHeaders(Optional<String> apiKey) {
        Map<String, String> headers = new LinkedHashMap<>();
        apiKey.ifPresent(k -> headers.put("x-api-key", k));
        headers.put("anthropic-version", "2023-06-01");
        return headers;
    }

    @Override
    protected String buildRequestBody(ChatRequest request) {
        JsonObject root = new JsonObject();
        root.addProperty("model", request.getModel());
        root.addProperty("max_tokens", request.getMaxTokens());
        root.addProperty("temperature", request.getTemperature());
        root.addProperty("stream", request.isStream());

        if (request.getSystemContext() != null && !request.getSystemContext().isBlank()) {
            root.addProperty("system", request.getSystemContext());
        }

        JsonArray messagesArr = new JsonArray();
        for (ChatMessage msg : request.getMessages()) {
            if (msg.getRole() == Role.SYSTEM) {
                continue;
            }
            JsonObject m = new JsonObject();
            m.addProperty("role", msg.getRole() == Role.USER ? "user" : "assistant");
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
        if (!trimmed.startsWith("data:")) {
            return false;
        }
        String payload = trimmed.substring(5).trim();
        if (!payload.startsWith("{")) {
            return false;
        }
        try {
            JsonObject obj = JsonParser.parseString(payload).getAsJsonObject();
            String type = obj.has("type") ? obj.get("type").getAsString() : "";
            if ("message_stop".equals(type)) {
                return true;
            }
            if ("content_block_delta".equals(type) && obj.has("delta") && obj.get("delta").isJsonObject()) {
                JsonObject delta = obj.getAsJsonObject("delta");
                if (delta.has("text") && !delta.get("text").isJsonNull()) {
                    String text = delta.get("text").getAsString();
                    if (!text.isEmpty()) {
                        accumulated.append(text);
                        listener.onToken(text);
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    @Override
    public List<String> listModels() throws ProviderException {
        return List.of(
            "claude-3-7-sonnet-latest",
            "claude-3-5-sonnet-latest",
            "claude-3-5-haiku-latest",
            "claude-3-opus-latest"
        );
    }

    @Override
    public boolean testConnection() {
        return keyVaultService.resolveKey(profile).isPresent();
    }
}
