package com.aegissoft.aegisai.provider;

import com.aegissoft.aegisai.exception.AuthException;
import com.aegissoft.aegisai.exception.ConnectionException;
import com.aegissoft.aegisai.exception.ProviderException;
import com.aegissoft.aegisai.exception.RateLimitException;
import com.aegissoft.aegisai.model.ChatRequest;
import com.aegissoft.aegisai.model.ProviderProfile;
import com.aegissoft.aegisai.service.KeyVaultService;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public abstract class AbstractHttpProvider implements LLMProvider {
    protected static final ExecutorService VIRTUAL_EXECUTOR = Executors.newVirtualThreadPerTaskExecutor();

    protected final ProviderProfile profile;
    protected final KeyVaultService keyVaultService;
    protected final HttpClient httpClient;

    protected AbstractHttpProvider(ProviderProfile profile, KeyVaultService keyVaultService) {
        this.profile = Objects.requireNonNull(profile, "ProviderProfile null olamaz.");
        this.keyVaultService = Objects.requireNonNull(keyVaultService, "KeyVaultService null olamaz.");

        HttpClient.Builder builder = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(15))
            .executor(VIRTUAL_EXECUTOR);

        SSLContext sc = createPermissiveSslContext();
        if (sc != null) {
            builder.sslContext(sc);
            SSLParameters sslParams = new SSLParameters();
            sslParams.setEndpointIdentificationAlgorithm("");
            builder.sslParameters(sslParams);
        }
        this.httpClient = builder.build();
    }

    private static SSLContext createPermissiveSslContext() {
        try {
            TrustManager[] trustAllCerts = new TrustManager[]{
                new X509TrustManager() {
                    @Override
                    public java.security.cert.X509Certificate[] getAcceptedIssuers() {
                        return new java.security.cert.X509Certificate[0];
                    }
                    @Override
                    public void checkClientTrusted(java.security.cert.X509Certificate[] certs, String authType) {
                    }
                    @Override
                    public void checkServerTrusted(java.security.cert.X509Certificate[] certs, String authType) {
                    }
                }
            };
            SSLContext sslContext = SSLContext.getInstance("TLS");
            sslContext.init(null, trustAllCerts, new java.security.SecureRandom());
            return sslContext;
        } catch (Exception e) {
            try {
                return SSLContext.getDefault();
            } catch (Exception ex) {
                return null;
            }
        }
    }

    @Override
    public String getId() {
        return profile.getId();
    }

    @Override
    public ProviderProfile getProfile() {
        return profile;
    }

    @Override
    public final StreamSession chat(ChatRequest request, StreamListener listener) {
        Objects.requireNonNull(request, "ChatRequest null olamaz.");
        Objects.requireNonNull(listener, "StreamListener null olamaz.");

        CompletableFuture<Void> future = new CompletableFuture<>();
        StreamSession session = new StreamSession(future);

        VIRTUAL_EXECUTOR.submit(() -> {
            long startNs = System.nanoTime();
            StringBuilder accumulated = new StringBuilder();
            try {
                Optional<String> apiKey = keyVaultService.resolveKey(profile);
                URI endpoint = buildChatEndpointUri();
                String jsonBody = buildRequestBody(request);

                HttpRequest.Builder reqBuilder = HttpRequest.newBuilder()
                    .uri(endpoint)
                    .timeout(Duration.ofSeconds(90))
                    .header("Content-Type", "application/json")
                    .header("Accept", "text/event-stream, application/x-ndjson, application/json");

                for (Map.Entry<String, String> header : buildHeaders(apiKey).entrySet()) {
                    reqBuilder.header(header.getKey(), header.getValue());
                }

                HttpRequest httpRequest = reqBuilder
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody, StandardCharsets.UTF_8))
                    .build();

                HttpResponse<InputStream> response = httpClient.send(
                    httpRequest,
                    HttpResponse.BodyHandlers.ofInputStream()
                );

                int status = response.statusCode();
                if (status != 200) {
                    String errBody = readErrorBodySafely(response.body());
                    throw mapHttpStatusToException(status, errBody);
                }

                InputStream bodyStream = response.body();
                session.attachStream(bodyStream);

                try (BufferedReader reader = new BufferedReader(new InputStreamReader(bodyStream, StandardCharsets.UTF_8))) {
                    String line;
                    while (!session.isCancelled() && (line = reader.readLine()) != null) {
                        boolean done = parseStreamLine(line, listener, accumulated);
                        if (done) {
                            break;
                        }
                    }
                }

                long elapsedMs = (System.nanoTime() - startNs) / 1_000_000L;
                listener.onComplete(accumulated.toString(), elapsedMs);
                future.complete(null);
            } catch (ProviderException pe) {
                if (session.isCancelled()) {
                    long elapsedMs = (System.nanoTime() - startNs) / 1_000_000L;
                    listener.onComplete(accumulated.toString(), elapsedMs);
                    future.complete(null);
                } else {
                    listener.onError(pe);
                    future.completeExceptionally(pe);
                }
            } catch (Exception ex) {
                if (session.isCancelled()) {
                    long elapsedMs = (System.nanoTime() - startNs) / 1_000_000L;
                    listener.onComplete(accumulated.toString(), elapsedMs);
                    future.complete(null);
                } else {
                    ConnectionException ce = new ConnectionException(
                        profile.getId(),
                        profile.getDisplayName() + " bağlantı hatası: " + ex.getMessage(),
                        ex
                    );
                    listener.onError(ce);
                    future.completeExceptionally(ce);
                }
            }
        });

        return session;
    }

    protected ProviderException mapHttpStatusToException(int status, String errorBody) {
        String snippet = (errorBody != null && !errorBody.isBlank())
            ? (errorBody.length() > 220 ? errorBody.substring(0, 220) + "..." : errorBody)
            : "HTTP " + status;
        if (status == 401 || status == 403) {
            return new AuthException(profile.getId(), status, profile.getDisplayName() + " kimlik doğrulama hatası (" + status + "): " + snippet);
        }
        if (status == 429) {
            return new RateLimitException(profile.getId(), profile.getDisplayName() + " istek sınırı aşıldı (429): " + snippet);
        }
        return new ConnectionException(profile.getId(), status, profile.getDisplayName() + " sunucu hatası (" + status + "): " + snippet);
    }

    private static String readErrorBodySafely(InputStream stream) {
        if (stream == null) {
            return "";
        }
        try (InputStream in = stream) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return "";
        }
    }

    protected abstract URI buildChatEndpointUri();

    protected abstract Map<String, String> buildHeaders(Optional<String> apiKey);

    protected abstract String buildRequestBody(ChatRequest request);

    protected abstract boolean parseStreamLine(String line, StreamListener listener, StringBuilder accumulated);
}
