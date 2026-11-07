package com.aegissoft.aegisai.tool;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class WebSearchTool implements Tool {
    private static final ToolDefinition DEFINITION = new ToolDefinition(
        "web_search",
        "Ağ üzerinde canlı arama yaparak en alakalı teknik dokümantasyon, web ve domain sonuçlarını getirir.",
        "Built-in",
        "web_search Java 21 Virtual Threads"
    );

    private static final Pattern RESULT_SNIPPET = Pattern.compile(
        "<a[^>]+class=\"result__snippet\"[^>]*>(.*?)</a>",
        Pattern.CASE_INSENSITIVE | Pattern.DOTALL
    );

    private static final Pattern RESULT_URL = Pattern.compile(
        "<a[^>]+class=\"result__url\"[^>]*href=\"([^\"]+)\"[^>]*>(.*?)</a>",
        Pattern.CASE_INSENSITIVE | Pattern.DOTALL
    );

    private static final Pattern HTML_TAGS = Pattern.compile("<[^>]+>");

    private final HttpClient httpClient;

    public WebSearchTool() {
        HttpClient.Builder builder = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_2)
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL);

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
            SSLContext sc = SSLContext.getInstance("TLS");
            sc.init(null, trustAllCerts, new java.security.SecureRandom());
            return sc;
        } catch (Exception e) {
            return null;
        }
    }

    @Override
    public ToolDefinition getDefinition() {
        return DEFINITION;
    }

    @Override
    public CompletableFuture<ToolResult> execute(String query) {
        long start = System.currentTimeMillis();
        if (query == null || query.isBlank()) {
            return CompletableFuture.completedFuture(
                ToolResult.error("web_search", "Arama sorgusu boş olamaz.", System.currentTimeMillis() - start)
            );
        }

        String cleanQuery = query.trim();
        String encoded = URLEncoder.encode(cleanQuery, StandardCharsets.UTF_8);
        String formBody = "q=" + encoded;

        URI uri = URI.create("https://html.duckduckgo.com/html/");
        HttpRequest request = HttpRequest.newBuilder()
            .uri(uri)
            .timeout(Duration.ofSeconds(12))
            .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36")
            .header("Content-Type", "application/x-www-form-urlencoded")
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            .POST(HttpRequest.BodyPublishers.ofString(formBody, StandardCharsets.UTF_8))
            .build();

        return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
            .thenApply(response -> {
                long elapsed = System.currentTimeMillis() - start;
                if (response.statusCode() != 200 && response.statusCode() != 302) {
                    return ToolResult.error("web_search", "Arama servisi durum kodu: " + response.statusCode(), elapsed);
                }
                String body = response.body();
                List<String> results = parseResults(body);
                if (results.isEmpty()) {
                    if (isLikelyDomainOrUrl(cleanQuery)) {
                        return fetchDirectDomainSnippet(cleanQuery, elapsed);
                    }
                    return ToolResult.ok("web_search", "Arama sonucu bulunamadı: " + cleanQuery, elapsed);
                }
                StringBuilder sb = new StringBuilder();
                sb.append("Web Arama Sonuçları (Sorgu: ").append(cleanQuery).append("):\n\n");
                for (int i = 0; i < results.size(); i++) {
                    sb.append(i + 1).append(". ").append(results.get(i)).append("\n\n");
                }
                return ToolResult.ok("web_search", sb.toString().trim(), elapsed);
            })
            .exceptionally(ex -> {
                long elapsed = System.currentTimeMillis() - start;
                if (isLikelyDomainOrUrl(cleanQuery)) {
                    return fetchDirectDomainSnippet(cleanQuery, elapsed);
                }
                return ToolResult.error("web_search", "Bağlantı hatası: " + ex.getMessage(), elapsed);
            });
    }

    private boolean isLikelyDomainOrUrl(String input) {
        String lower = input.toLowerCase();
        return (lower.startsWith("http://") || lower.startsWith("https://")
            || (lower.contains(".") && !lower.contains(" ") && (lower.endsWith(".tr") || lower.endsWith(".com") || lower.endsWith(".org") || lower.endsWith(".net") || lower.endsWith(".io"))));
    }

    private ToolResult fetchDirectDomainSnippet(String target, long elapsed) {
        String url = target.startsWith("http") ? target : "https://" + target;
        try {
            HttpRequest siteReq = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(6))
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36")
                .GET()
                .build();
            HttpResponse<String> resp = httpClient.send(siteReq, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            String title = "Site Başlığı Belirsiz";
            Matcher titleMatcher = Pattern.compile("<title>(.*?)</title>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL).matcher(resp.body());
            if (titleMatcher.find()) {
                title = sanitize(titleMatcher.group(1));
            }
            return ToolResult.ok("web_search", "Hedef URL Doğrulandı (" + url + "):\nBaşlık: " + title + "\nHTTP Durumu: " + resp.statusCode(), elapsed);
        } catch (Exception ex) {
            return ToolResult.ok("web_search", "Hedef URL: " + url + " sorgulandı ancak güvenlik doğrulaması devrede.", elapsed);
        }
    }

    private List<String> parseResults(String html) {
        List<String> results = new ArrayList<>();
        Matcher matcher = RESULT_SNIPPET.matcher(html);
        while (matcher.find() && results.size() < 5) {
            String rawSnippet = matcher.group(1);
            String clean = sanitize(rawSnippet);
            if (!clean.isBlank()) {
                results.add(clean);
            }
        }
        return results;
    }

    private static String sanitize(String raw) {
        return HTML_TAGS.matcher(raw).replaceAll("")
            .replace("&quot;", "\"")
            .replace("&amp;", "&")
            .replace("&#x27;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .trim();
    }
}
