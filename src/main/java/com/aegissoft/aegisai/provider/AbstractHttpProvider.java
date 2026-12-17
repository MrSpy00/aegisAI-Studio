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
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public abstract class AbstractHttpProvider implements LLMProvider {
    protected static final ExecutorService VIRTUAL_EXECUTOR = Executors.newVirtualThreadPerTaskExecutor();
    private static final Pattern RETRY_IN_SECONDS_PATTERN = Pattern.compile("(?i)try\\s+again\\s+in\\s+(\\d+(?:\\.\\d+)?)\\s*s");
    private static volatile boolean strictTlsVerification = true;
    private static volatile boolean autoRetryOnRateLimitEnabled = true;
    private static volatile int maxRateLimitRetries = 2;
    private static volatile boolean redactSecretsInLogs = true;

    private static volatile HttpClient sharedStrictClient;
    private static volatile HttpClient sharedPermissiveClient;

    protected final ProviderProfile profile;
    protected final KeyVaultService keyVaultService;
    protected final HttpClient httpClient;

    protected AbstractHttpProvider(ProviderProfile profile, KeyVaultService keyVaultService) {
        this.profile = Objects.requireNonNull(profile, "ProviderProfile null olamaz.");
        this.keyVaultService = Objects.requireNonNull(keyVaultService, "KeyVaultService null olamaz.");
        this.httpClient = activeHttpClient();
    }

    public static void setStrictTlsVerification(boolean strict) {
        strictTlsVerification = strict;
    }

    public static boolean isStrictTlsVerification() {
        return strictTlsVerification;
    }

    public static void setRedactSecretsInLogs(boolean redact) {
        redactSecretsInLogs = redact;
    }

    public static void setRetryPolicy(boolean enabled, int maxRetries) {
        autoRetryOnRateLimitEnabled = enabled;
        maxRateLimitRetries = Math.max(0, Math.min(4, maxRetries));
    }

    protected HttpClient activeHttpClient() {
        boolean allowCustomCert = !strictTlsVerification || profile.isLocalEndpoint();
        return resolveHttpClient(!allowCustomCert);
    }

    private static HttpClient resolveHttpClient(boolean strict) {
        if (strict) {
            if (sharedStrictClient == null) {
                synchronized (AbstractHttpProvider.class) {
                    if (sharedStrictClient == null) {
                        sharedStrictClient = HttpClient.newBuilder()
                            .connectTimeout(Duration.ofSeconds(15))
                            .executor(VIRTUAL_EXECUTOR)
                            .build();
                    }
                }
            }
            return sharedStrictClient;
        }
        if (sharedPermissiveClient == null) {
            synchronized (AbstractHttpProvider.class) {
                if (sharedPermissiveClient == null) {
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
                    sharedPermissiveClient = builder.build();
                }
            }
        }
        return sharedPermissiveClient;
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

                int timeoutSec = Math.max(10, profile.getTimeoutSeconds());
                HttpRequest.Builder reqBuilder = HttpRequest.newBuilder()
                    .uri(endpoint)
                    .timeout(Duration.ofSeconds(timeoutSec))
                    .header("Content-Type", "application/json")
                    .header("Accept", "text/event-stream, application/x-ndjson, application/json");

                for (Map.Entry<String, String> header : buildHeaders(apiKey).entrySet()) {
                    reqBuilder.header(header.getKey(), header.getValue());
                }

                HttpRequest httpRequest = reqBuilder
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody, StandardCharsets.UTF_8))
                    .build();

                HttpResponse<InputStream> response = null;
                int attemptsAllowed = autoRetryOnRateLimitEnabled ? Math.max(0, maxRateLimitRetries) : 0;
                for (int attempt = 0; attempt <= attemptsAllowed; attempt++) {
                    if (session.isCancelled()) {
                        break;
                    }
                    response = activeHttpClient().send(
                        httpRequest,
                        HttpResponse.BodyHandlers.ofInputStream()
                    );
                    int status = response.statusCode();
                    if (status == 200) {
                        break;
                    }
                    String errBody = readErrorBodySafely(response.body());
                    long retryAfterSec = parseRetryAfterSeconds(response, errBody);
                    boolean retryableStatus = status == 429 || status == 502 || status == 503 || status == 529;
                    if (!retryableStatus || attempt >= attemptsAllowed || retryAfterSec > 12L) {
                        throw mapHttpStatusToException(status, errBody, retryAfterSec);
                    }
                    long waitMs = retryAfterSec > 0
                        ? Math.min(6500L, retryAfterSec * 1000L + 350L)
                        : Math.min(4500L, 1200L * (attempt + 1L));
                    Thread.sleep(waitMs);
                }

                if (session.isCancelled() || response == null) {
                    long elapsedMs = (System.nanoTime() - startNs) / 1_000_000L;
                    listener.onComplete(ThinkingTagDemuxer.cleanThinkTags(accumulated.toString()), elapsedMs);
                    future.complete(null);
                    return;
                }

                InputStream bodyStream = response.body();
                session.attachStream(bodyStream);

                final java.util.concurrent.atomic.AtomicBoolean streamErrored = new java.util.concurrent.atomic.AtomicBoolean(false);
                StreamListener errorTrackingListener = new StreamListener() {
                    @Override
                    public void onToken(String token) {
                        listener.onToken(token);
                    }

                    @Override
                    public void onReasoningToken(String thinkingToken) {
                        listener.onReasoningToken(thinkingToken);
                    }

                    @Override
                    public void onComplete(String fullText, long elapsedMs) {
                        if (!streamErrored.get()) {
                            listener.onComplete(fullText, elapsedMs);
                        }
                    }

                    @Override
                    public void onError(ProviderException exception) {
                        streamErrored.set(true);
                        listener.onError(exception);
                        future.completeExceptionally(exception);
                    }
                };

                ThinkingTagDemuxer demuxer = new ThinkingTagDemuxer(errorTrackingListener, accumulated);
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(bodyStream, StandardCharsets.UTF_8))) {
                    String line;
                    while (!session.isCancelled() && !streamErrored.get() && (line = reader.readLine()) != null) {
                        boolean done = parseStreamLine(line, demuxer, accumulated);
                        if (done) {
                            break;
                        }
                    }
                }

                long elapsedMs = (System.nanoTime() - startNs) / 1_000_000L;
                if (!streamErrored.get()) {
                    demuxer.onComplete(accumulated.toString(), elapsedMs);
                    future.complete(null);
                }
            } catch (ProviderException pe) {
                if (session.isCancelled()) {
                    long elapsedMs = (System.nanoTime() - startNs) / 1_000_000L;
                    listener.onComplete(ThinkingTagDemuxer.cleanThinkTags(accumulated.toString()), elapsedMs);
                    future.complete(null);
                } else {
                    listener.onError(pe);
                    future.completeExceptionally(pe);
                }
            } catch (Exception ex) {
                if (session.isCancelled()) {
                    long elapsedMs = (System.nanoTime() - startNs) / 1_000_000L;
                    listener.onComplete(ThinkingTagDemuxer.cleanThinkTags(accumulated.toString()), elapsedMs);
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
        return mapHttpStatusToException(status, errorBody, 0L);
    }

    protected ProviderException mapHttpStatusToException(int status, String errorBody, long retryAfterSeconds) {
        String snippet = (errorBody != null && !errorBody.isBlank())
            ? (errorBody.length() > 260 ? errorBody.substring(0, 260) + "..." : errorBody)
            : "HTTP " + status;
        if (redactSecretsInLogs) {
            snippet = snippet.replaceAll("(?i)(Bearer\\s+|sk-|nvapi-|AIza|gsk_|evren_llm_|hf_|xai-|csk-)[A-Za-z0-9._-]{8,}", "$1***REDACTED***");
        }
        if (status == 401 || status == 403) {
            return new AuthException(profile.getId(), status, profile.getDisplayName() + " kimlik doğrulama hatası (" + status + "): " + snippet);
        }
        if (status == 429) {
            return new RateLimitException(profile.getId(), profile.getDisplayName() + " istek sınırı aşıldı (429): " + snippet, retryAfterSeconds);
        }
        return new ConnectionException(profile.getId(), status, profile.getDisplayName() + " sunucu hatası (" + status + "): " + snippet);
    }

    private static long parseRetryAfterSeconds(HttpResponse<?> response, String errBody) {
        if (response != null) {
            Optional<String> hdr = response.headers().firstValue("retry-after");
            if (hdr.isPresent()) {
                try {
                    return Math.max(0L, Long.parseLong(hdr.get().trim()));
                } catch (NumberFormatException ignored) {
                }
            }
        }
        if (errBody != null && !errBody.isBlank()) {
            Matcher m = RETRY_IN_SECONDS_PATTERN.matcher(errBody);
            if (m.find()) {
                try {
                    return Math.max(1L, (long) Math.ceil(Double.parseDouble(m.group(1))));
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return 0L;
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
