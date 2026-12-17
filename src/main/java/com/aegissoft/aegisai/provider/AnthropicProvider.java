package com.aegissoft.aegisai.provider;

import com.aegissoft.aegisai.exception.AuthException;
import com.aegissoft.aegisai.exception.ConnectionException;
import com.aegissoft.aegisai.exception.ProviderException;
import com.aegissoft.aegisai.model.ChatMessage;
import com.aegissoft.aegisai.model.ChatRequest;
import com.aegissoft.aegisai.model.ProviderProbeResult;
import com.aegissoft.aegisai.model.ProviderProfile;
import com.aegissoft.aegisai.model.Role;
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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class AnthropicProvider extends AbstractHttpProvider {
    private static final String ANTHROPIC_VERSION = "2023-06-01";
    private final Gson gson = new Gson();

    public AnthropicProvider(ProviderProfile profile, KeyVaultService keyVaultService) {
        super(profile, keyVaultService);
    }

    @Override
    protected URI buildChatEndpointUri() {
        String raw = profile.getBaseUrl().trim();
        String base = raw.endsWith("/") ? raw.substring(0, raw.length() - 1) : raw;
        if (base.endsWith("/v1/messages") || base.endsWith("/messages")) {
            return URI.create(base);
        }
        if (base.endsWith("/v1")) {
            return URI.create(base + "/messages");
        }
        return URI.create(base + "/v1/messages");
    }

    @Override
    protected Map<String, String> buildHeaders(Optional<String> apiKey) {
        Map<String, String> headers = new LinkedHashMap<>();
        apiKey.ifPresent(k -> {
            if (!k.isBlank()) {
                headers.put("x-api-key", k.trim());
            }
        });
        headers.put("anthropic-version", ANTHROPIC_VERSION);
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
        root.addProperty("max_tokens", request.getMaxTokens());
        root.addProperty("temperature", request.getTemperature());
        root.addProperty("stream", request.isStream());

        StringBuilder systemBuilder = new StringBuilder();
        if (request.getSystemContext() != null && !request.getSystemContext().isBlank()) {
            systemBuilder.append(request.getSystemContext().trim());
        }

        List<String[]> normalizedTurns = new ArrayList<>();
        for (ChatMessage msg : request.getMessages()) {
            if (msg.getRole() == Role.SYSTEM) {
                if (msg.getContent() != null && !msg.getContent().isBlank()) {
                    if (!systemBuilder.isEmpty()) {
                        systemBuilder.append("\n\n");
                    }
                    systemBuilder.append(msg.getContent().trim());
                }
                continue;
            }
            String wireRole = msg.getRole() == Role.USER ? "user" : "assistant";
            String content = msg.getContent() != null ? msg.getContent() : "";
            if (!normalizedTurns.isEmpty() && normalizedTurns.get(normalizedTurns.size() - 1)[0].equals(wireRole)) {
                normalizedTurns.get(normalizedTurns.size() - 1)[1] += "\n\n" + content;
            } else {
                normalizedTurns.add(new String[]{ wireRole, content });
            }
        }

        if (!systemBuilder.isEmpty()) {
            root.addProperty("system", systemBuilder.toString());
        }

        JsonArray messagesArr = new JsonArray();
        for (String[] turn : normalizedTurns) {
            JsonObject m = new JsonObject();
            m.addProperty("role", turn[0]);
            m.addProperty("content", turn[1]);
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
        String payload = trimmed;
        if (trimmed.startsWith("data:")) {
            payload = trimmed.substring(5).trim();
        }
        if (!payload.startsWith("{")) {
            return false;
        }
        try {
            JsonObject obj = JsonParser.parseString(payload).getAsJsonObject();
            String type = obj.has("type") ? obj.get("type").getAsString() : "";
            if ("error".equals(type) && obj.has("error") && obj.get("error").isJsonObject()) {
                JsonObject errObj = obj.getAsJsonObject("error");
                String msg = errObj.has("message") ? errObj.get("message").getAsString() : errObj.toString();
                listener.onError(new ConnectionException(profile.getId(), profile.getDisplayName() + " akış hatası: " + msg, null));
                return true;
            }
            if ("message_stop".equals(type)) {
                return true;
            }
            if ("content_block_delta".equals(type) && obj.has("delta") && obj.get("delta").isJsonObject()) {
                JsonObject delta = obj.getAsJsonObject("delta");
                String deltaType = delta.has("type") ? delta.get("type").getAsString() : "";
                if ("thinking_delta".equals(deltaType) && delta.has("thinking") && !delta.get("thinking").isJsonNull()) {
                    String thinking = delta.get("thinking").getAsString();
                    if (!thinking.isEmpty()) {
                        listener.onReasoningToken(thinking);
                    }
                } else if (delta.has("text") && !delta.get("text").isJsonNull()) {
                    String text = delta.get("text").getAsString();
                    if (!text.isEmpty()) {
                        accumulated.append(text);
                        listener.onToken(text);
                    }
                }
            } else if ("message".equals(type) && obj.has("content") && obj.get("content").isJsonArray()) {
                for (JsonElement el : obj.getAsJsonArray("content")) {
                    if (el.isJsonObject()) {
                        JsonObject block = el.getAsJsonObject();
                        String bType = block.has("type") ? block.get("type").getAsString() : "";
                        if ("thinking".equals(bType) && block.has("thinking")) {
                            listener.onReasoningToken(block.get("thinking").getAsString());
                        } else if ("text".equals(bType) && block.has("text")) {
                            String txt = block.get("text").getAsString();
                            accumulated.append(txt);
                            listener.onToken(txt);
                        }
                    }
                }
                return true;
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    @Override
    public List<String> listModels() throws ProviderException {
        Optional<String> apiKey = keyVaultService.resolveKey(profile);
        if (apiKey.isEmpty() || apiKey.get().isBlank()) {
            throw new AuthException(profile.getId(), 401, "Anthropic API anahtarı tanımlı değil (ANTHROPIC_API_KEY veya Kasa)");
        }
        long startNs = System.nanoTime();
        try {
            String raw = profile.getBaseUrl().trim();
            String base = raw.endsWith("/") ? raw.substring(0, raw.length() - 1) : raw;
            String endpoint = base.endsWith("/v1") ? base + "/models" : (base.endsWith("/models") ? base : base + "/v1/models");
            HttpRequest.Builder reqBuilder = HttpRequest.newBuilder()
                .uri(URI.create(endpoint))
                .timeout(Duration.ofSeconds(12))
                .header("Accept", "application/json")
                .GET();
            for (Map.Entry<String, String> h : buildHeaders(apiKey).entrySet()) {
                reqBuilder.header(h.getKey(), h.getValue());
            }

            HttpResponse<String> response = activeHttpClient().send(
                reqBuilder.build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
            );
            long latencyMs = Math.max(1L, (System.nanoTime() - startNs) / 1_000_000L);
            profile.setLastLatencyMs(latencyMs);

            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw mapHttpStatusToException(response.statusCode(), response.body());
            }

            Set<String> models = new LinkedHashSet<>();
            JsonObject root = JsonParser.parseString(response.body()).getAsJsonObject();
            if (root.has("data") && root.get("data").isJsonArray()) {
                for (JsonElement el : root.getAsJsonArray("data")) {
                    if (el.isJsonObject() && el.getAsJsonObject().has("id")) {
                        models.add(el.getAsJsonObject().get("id").getAsString());
                    }
                }
            }
            List<String> modelList = models.isEmpty()
                ? new ArrayList<>(profile.getPreset().getSuggestedModels())
                : new ArrayList<>(models);
            profile.setCachedModels(modelList);
            return modelList;
        } catch (ProviderException pe) {
            throw pe;
        } catch (Exception e) {
            throw new ConnectionException(profile.getId(), "Anthropic model listesi alınamadı: " + e.getMessage(), e);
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
                "Anthropic API aktif (" + models.size() + " model, " + elapsedMs + " ms)"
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
                e.getMessage() != null ? e.getMessage() : "Bağlantı kurulamadı"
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
