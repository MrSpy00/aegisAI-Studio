package com.aegissoft.aegisai.tool;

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
        "Ağ üzerinde canlı arama yaparak en alakalı teknik dokümantasyon ve web sonuçlarını getirir.",
        "Built-in",
        "web_search Java 21 Virtual Threads"
    );

    private static final Pattern TITLE_SNIPPET_PATTERN = Pattern.compile(
        "<a[^>]+class=\"result__url\"[^>]*href=\"([^\"]+)\"[^>]*>.*?<a[^>]+class=\"result__snippet\"[^>]*>(.*?)</a>",
        Pattern.DOTALL
    );

    private final HttpClient httpClient;

    public WebSearchTool() {
        this.httpClient = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_2)
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();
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

        String encoded = URLEncoder.encode(query.trim(), StandardCharsets.UTF_8);
        URI uri = URI.create("https://html.duckduckgo.com/html/?q=" + encoded);

        HttpRequest request = HttpRequest.newBuilder()
            .uri(uri)
            .timeout(Duration.ofSeconds(12))
            .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36")
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            .GET()
            .build();

        return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
            .thenApply(response -> {
                long elapsed = System.currentTimeMillis() - start;
                if (response.statusCode() != 200) {
                    return ToolResult.error("web_search", "Arama servisi durum kodu: " + response.statusCode(), elapsed);
                }
                String body = response.body();
                List<String> results = parseResults(body);
                if (results.isEmpty()) {
                    return ToolResult.ok("web_search", "Arama sonucu bulunamadı: " + query.trim(), elapsed);
                }
                StringBuilder sb = new StringBuilder();
                sb.append("Web Arama Sonuçları (Sorgu: ").append(query.trim()).append("):\n\n");
                for (int i = 0; i < results.size(); i++) {
                    sb.append(i + 1).append(". ").append(results.get(i)).append("\n\n");
                }
                return ToolResult.ok("web_search", sb.toString().trim(), elapsed);
            })
            .exceptionally(ex -> ToolResult.error("web_search", "Bağlantı hatası: " + ex.getMessage(), System.currentTimeMillis() - start));
    }

    private List<String> parseResults(String html) {
        List<String> results = new ArrayList<>();
        Pattern resultPattern = Pattern.compile(
            "<a[^>]+class=\"result__snippet\"[^>]*>(.*?)</a>",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL
        );
        Matcher matcher = resultPattern.matcher(html);
        while (matcher.find() && results.size() < 5) {
            String rawSnippet = matcher.group(1);
            String clean = rawSnippet.replaceAll("<[^>]+>", "").replace("&quot;", "\"").replace("&amp;", "&").replace("&#x27;", "'").trim();
            if (!clean.isBlank()) {
                results.add(clean);
            }
        }
        return results;
    }
}
