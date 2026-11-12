package com.aegissoft.aegisai.provider;

import com.aegissoft.aegisai.exception.ConnectionException;
import com.aegissoft.aegisai.exception.ProviderException;
import com.aegissoft.aegisai.model.ChatMessage;
import com.aegissoft.aegisai.model.ChatRequest;
import com.aegissoft.aegisai.model.ProviderPreset;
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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class OpenAiCompatibleProvider extends AbstractHttpProvider {
    private final Gson gson = new Gson();

    public OpenAiCompatibleProvider(ProviderProfile profile, KeyVaultService keyVaultService) {
        super(profile, keyVaultService);
    }

    @Override
    protected URI buildChatEndpointUri() {
        String base = profile.getBaseUrl().trim();
        String clean = base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
        if (clean.endsWith("/chat/completions")) {
            return URI.create(clean);
        }
        return URI.create(clean + "/chat/completions");
    }

    @Override
    protected Map<String, String> buildHeaders(Optional<String> apiKey) {
        Map<String, String> headers = new LinkedHashMap<>();
        apiKey.ifPresent(k -> {
            if (!k.isBlank()) {
                headers.put("Authorization", "Bearer " + k.trim());
            }
        });
        if (profile.getBaseUrl().contains("openrouter.ai")) {
            headers.put("HTTP-Referer", "https://aegissoft.com.tr");
            headers.put("X-Title", "aegisAI Studio");
        }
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
            if (obj.has("error") && !obj.get("error").isJsonNull()) {
                String errMsg = obj.get("error").isJsonObject() && obj.getAsJsonObject("error").has("message")
                    ? obj.getAsJsonObject("error").get("message").getAsString()
                    : obj.get("error").toString();
                listener.onError(new ConnectionException(profile.getId(), profile.getDisplayName() + " akış hatası: " + errMsg, null));
                return true;
            }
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
                        } else if (delta.has("reasoning") && !delta.get("reasoning").isJsonNull()) {
                            String reasoning = delta.get("reasoning").getAsString();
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
        }
        return false;
    }

    @Override
    public List<String> listModels() throws ProviderException {
        long startNs = System.nanoTime();
        try {
            String rawBase = profile.getBaseUrl().trim();
            String base = rawBase.endsWith("/") ? rawBase.substring(0, rawBase.length() - 1) : rawBase;
            URI uri = URI.create(base.endsWith("/models") ? base : base + "/models");
            HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(uri)
                .timeout(Duration.ofSeconds(12))
                .header("Accept", "application/json")
                .GET();

            Map<String, String> headers = buildHeaders(keyVaultService.resolveKey(profile));
            for (Map.Entry<String, String> h : headers.entrySet()) {
                builder.header(h.getKey(), h.getValue());
            }

            HttpResponse<String> response = activeHttpClient().send(
                builder.build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
            );
            long latencyMs = Math.max(1L, (System.nanoTime() - startNs) / 1_000_000L);
            profile.setLastLatencyMs(latencyMs);

            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                if (profile.getPreset() == ProviderPreset.GOOGLE_GEMINI) {
                    Optional<List<String>> geminiModels = tryGoogleGeminiNativeModelList();
                    if (geminiModels.isPresent() && !geminiModels.get().isEmpty()) {
                        profile.setCachedModels(geminiModels.get());
                        return geminiModels.get();
                    }
                }
                throw mapHttpStatusToException(response.statusCode(), response.body());
            }

            List<String> models = parseModelListPayload(response.body());
            if (models.isEmpty()) {
                models = new ArrayList<>(profile.getPreset().getSuggestedModels());
                if (models.isEmpty()) {
                    models.add(profile.getDefaultModel());
                }
            }
            profile.setCachedModels(models);
            return models;
        } catch (ProviderException pe) {
            throw pe;
        } catch (Exception e) {
            throw new ConnectionException(profile.getId(), "Model listesi alınamadı: " + e.getMessage(), e);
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
                "Aktif bağlantı doğrulandı (" + models.size() + " model sorgulandı, " + elapsedMs + " ms)"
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

    private Optional<List<String>> tryGoogleGeminiNativeModelList() {
        Optional<String> keyOpt = keyVaultService.resolveKey(profile);
        if (keyOpt.isEmpty() || keyOpt.get().isBlank()) {
            return Optional.empty();
        }
        try {
            String url = "https://generativelanguage.googleapis.com/v1beta/models?key=" + keyOpt.get().trim();
            HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(12))
                .header("Accept", "application/json")
                .GET()
                .build();
            HttpResponse<String> resp = activeHttpClient().send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
                List<String> models = parseModelListPayload(resp.body());
                return Optional.of(models);
            }
        } catch (Exception ignored) {
        }
        return Optional.empty();
    }

    private List<String> parseModelListPayload(String rawBody) {
        Set<String> models = new LinkedHashSet<>();
        if (rawBody == null || rawBody.isBlank()) {
            return List.of();
        }
        JsonElement rootEl = JsonParser.parseString(rawBody);
        if (rootEl.isJsonObject()) {
            JsonObject root = rootEl.getAsJsonObject();
            if (root.has("data") && root.get("data").isJsonArray()) {
                extractModelIdsFromArray(root.getAsJsonArray("data"), models);
            } else if (root.has("models") && root.get("models").isJsonArray()) {
                extractModelIdsFromArray(root.getAsJsonArray("models"), models);
            } else if (root.has("result") && root.get("result").isJsonArray()) {
                extractModelIdsFromArray(root.getAsJsonArray("result"), models);
            }
        } else if (rootEl.isJsonArray()) {
            extractModelIdsFromArray(rootEl.getAsJsonArray(), models);
        }
        return new ArrayList<>(models);
    }

    private void extractModelIdsFromArray(JsonArray arr, Set<String> target) {
        for (JsonElement el : arr) {
            if (el.isJsonPrimitive()) {
                String val = el.getAsString().trim();
                if (isChatCapableModelId(val)) {
                    target.add(stripModelsPrefix(val));
                }
            } else if (el.isJsonObject()) {
                JsonObject obj = el.getAsJsonObject();
                String id = null;
                if (obj.has("id") && !obj.get("id").isJsonNull()) {
                    id = obj.get("id").getAsString();
                } else if (obj.has("name") && !obj.get("name").isJsonNull()) {
                    id = obj.get("name").getAsString();
                } else if (obj.has("model") && !obj.get("model").isJsonNull()) {
                    id = obj.get("model").getAsString();
                }
                if (id != null && !id.isBlank()) {
                    String cleaned = stripModelsPrefix(id.trim());
                    if (isChatCapableModelId(cleaned)) {
                        target.add(cleaned);
                    }
                }
            }
        }
    }

    private static String stripModelsPrefix(String modelId) {
        if (modelId.startsWith("models/")) {
            return modelId.substring("models/".length());
        }
        return modelId;
    }

    private static boolean isChatCapableModelId(String modelId) {
        if (modelId == null || modelId.isBlank()) {
            return false;
        }
        String lower = modelId.toLowerCase(Locale.ROOT);
        return !lower.contains("embedding")
            && !lower.contains("text-embedding")
            && !lower.contains("tts-")
            && !lower.contains("whisper")
            && !lower.contains("dall-e")
            && !lower.contains("moderation")
            && !lower.contains("rerank")
            && !lower.contains("babbage")
            && !lower.contains("davinci-002");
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
