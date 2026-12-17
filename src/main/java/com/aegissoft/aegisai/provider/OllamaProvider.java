package com.aegissoft.aegisai.provider;

import com.aegissoft.aegisai.exception.ConnectionException;
import com.aegissoft.aegisai.exception.ProviderException;
import com.aegissoft.aegisai.model.ChatMessage;
import com.aegissoft.aegisai.model.ChatRequest;
import com.aegissoft.aegisai.model.ProviderProbeResult;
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

public class OllamaProvider extends AbstractHttpProvider {
    private final Gson gson = new Gson();

    public OllamaProvider(ProviderProfile profile, KeyVaultService keyVaultService) {
        super(profile, keyVaultService);
    }

    @Override
    protected URI buildChatEndpointUri() {
        String raw = profile.getBaseUrl().trim();
        String base = raw.endsWith("/") ? raw.substring(0, raw.length() - 1) : raw;
        if (base.endsWith("/api/chat")) {
            return URI.create(base);
        }
        return URI.create(base + "/api/chat");
    }

    @Override
    protected Map<String, String> buildHeaders(Optional<String> apiKey) {
        Map<String, String> headers = new LinkedHashMap<>();
        apiKey.ifPresent(k -> {
            if (!k.isBlank()) {
                headers.put("Authorization", "Bearer " + k.trim());
            }
        });
        for (Map.Entry<String, String> custom : profile.getCustomHeaders().entrySet()) {
            if (custom.getKey() != null && !custom.getKey().isBlank() && custom.getValue() != null) {
                headers.put(custom.getKey().trim(), custom.getValue().trim());
            }
        }
        return headers;
    }

    @Override
    protected String buildRequestBody(ChatRequest request) {
        JsonObject root = new JsonObject();
        root.addProperty("model", request.getModel());
        root.addProperty("stream", request.isStream());

        JsonObject options = new JsonObject();
        options.addProperty("temperature", request.getTemperature());
        options.addProperty("num_predict", request.getMaxTokens());
        root.add("options", options);

        JsonArray messagesArr = new JsonArray();
        if (request.getSystemContext() != null && !request.getSystemContext().isBlank()) {
            JsonObject sys = new JsonObject();
            sys.addProperty("role", "system");
            sys.addProperty("content", request.getSystemContext());
            messagesArr.add(sys);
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
        if (line == null || line.isBlank()) {
            return false;
        }
        String trimmed = line.trim();
        if (!trimmed.startsWith("{")) {
            return false;
        }
        try {
            JsonObject obj = JsonParser.parseString(trimmed).getAsJsonObject();
            if (obj.has("message") && obj.get("message").isJsonObject()) {
                JsonObject msg = obj.getAsJsonObject("message");
                if (msg.has("thinking") && !msg.get("thinking").isJsonNull()) {
                    String thinking = msg.get("thinking").getAsString();
                    if (!thinking.isEmpty()) {
                        listener.onReasoningToken(thinking);
                    }
                }
                if (msg.has("content") && !msg.get("content").isJsonNull()) {
                    String token = msg.get("content").getAsString();
                    if (!token.isEmpty()) {
                        accumulated.append(token);
                        listener.onToken(token);
                    }
                }
            }
            if (obj.has("done") && !obj.get("done").isJsonNull() && obj.get("done").getAsBoolean()) {
                return true;
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    @Override
    public List<String> listModels() throws ProviderException {
        long startNs = System.nanoTime();
        try {
            String raw = profile.getBaseUrl().trim();
            String base = raw.endsWith("/") ? raw.substring(0, raw.length() - 1) : raw;
            URI uri = URI.create(base.endsWith("/api/tags") ? base : base + "/api/tags");
            HttpRequest.Builder reqBuilder = HttpRequest.newBuilder()
                .uri(uri)
                .timeout(Duration.ofSeconds(8))
                .header("Accept", "application/json")
                .GET();
            for (Map.Entry<String, String> h : buildHeaders(keyVaultService.resolveKey(profile)).entrySet()) {
                reqBuilder.header(h.getKey(), h.getValue());
            }
            HttpResponse<String> response = activeHttpClient().send(
                reqBuilder.build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
            );
            long latencyMs = Math.max(1L, (System.nanoTime() - startNs) / 1_000_000L);
            profile.setLastLatencyMs(latencyMs);

            if (response.statusCode() != 200) {
                throw mapHttpStatusToException(response.statusCode(), response.body());
            }
            List<String> models = new ArrayList<>();
            JsonObject root = JsonParser.parseString(response.body()).getAsJsonObject();
            if (root.has("models") && root.get("models").isJsonArray()) {
                for (JsonElement el : root.getAsJsonArray("models")) {
                    if (el.isJsonObject() && el.getAsJsonObject().has("name")) {
                        models.add(el.getAsJsonObject().get("name").getAsString());
                    }
                }
            }
            if (models.isEmpty()) {
                models.add(profile.getDefaultModel());
            }
            profile.setCachedModels(models);
            return models;
        } catch (ProviderException pe) {
            throw pe;
        } catch (Exception e) {
            throw new ConnectionException(profile.getId(), "Ollama model listesi alınamadı: " + e.getMessage(), e);
        }
    }

    @Override
    public ProviderProbeResult probeModelsAndHealth() {
        long startNs = System.nanoTime();
        try {
            List<String> models = listModels();
            long elapsedMs = Math.max(1L, (System.nanoTime() - startNs) / 1_000_000L);
            profile.setLastLatencyMs(elapsedMs);
            return new ProviderProbeResult(
                true,
                200,
                elapsedMs,
                models,
                "Ollama yerel sunucusu aktif (" + models.size() + " kurulu model, " + elapsedMs + " ms)"
            );
        } catch (ProviderException pe) {
            long elapsedMs = Math.max(1L, (System.nanoTime() - startNs) / 1_000_000L);
            return new ProviderProbeResult(
                false,
                pe.getHttpStatus(),
                elapsedMs,
                List.of(),
                pe.getMessage()
            );
        } catch (Exception e) {
            long elapsedMs = Math.max(1L, (System.nanoTime() - startNs) / 1_000_000L);
            return new ProviderProbeResult(
                false,
                0,
                elapsedMs,
                List.of(),
                "Ollama yerel sunucusuna ulaşılamadı (127.0.0.1:11434): " + (e.getMessage() != null ? e.getMessage() : "Bağlantı reddedildi")
            );
        }
    }

    @Override
    public boolean testConnection() {
        try {
            return !listModels().isEmpty();
        } catch (Exception e) {
            return false;
        }
    }
}
