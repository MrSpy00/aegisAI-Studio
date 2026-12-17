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
        "Ağ üzerinde canlı arama yaparak en alakalı teknik dokümantasyon, web ve domain sonuçlarını getirir.",
        "Built-in",
        "web_search Java 21 Virtual Threads"
    );

    private static final Pattern RESULT_TITLE_LINK = Pattern.compile(
        "<a[^>]+class=\"result__a\"[^>]*href=\"([^\"]+)\"[^>]*>(.*?)</a>",
        Pattern.CASE_INSENSITIVE | Pattern.DOTALL
    );

    private static final Pattern RESULT_SNIPPET = Pattern.compile(
        "<a[^>]+class=\"result__snippet\"[^>]*>(.*?)</a>",
        Pattern.CASE_INSENSITIVE | Pattern.DOTALL
    );

    private static final Pattern HTML_TAGS = Pattern.compile("<[^>]+>");

    private final HttpClient httpClient;
    private final HttpClient directHttpClient;

    public WebSearchTool() {
        this.httpClient = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_2)
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();
        this.directHttpClient = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_2)
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NEVER)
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
        String input = target.startsWith("http") ? target : "https://" + target;
        URI currentUri;
        try {
            currentUri = URI.create(input);
        } catch (Exception ex) {
            return ToolResult.error("web_search", "Geçersiz URL: " + input, elapsed);
        }
        for (int hop = 0; hop <= 3; hop++) {
            String scheme = currentUri.getScheme() == null ? "" : currentUri.getScheme().toLowerCase(java.util.Locale.ROOT);
            if (!scheme.equals("http") && !scheme.equals("https")) {
                return ToolResult.error("web_search", "Güvenlik kuralı: Yalnızca HTTP/HTTPS adresleri sorgulanabilir: " + currentUri, elapsed);
            }
            if (isPrivateOrLoopbackHost(currentUri)) {
                return ToolResult.error("web_search", "Güvenlik kuralı: Yerel veya özel ağ adresleri (SSRF) sorgulanamaz: " + currentUri, elapsed);
            }
            try {
                HttpRequest siteReq = HttpRequest.newBuilder()
                    .uri(currentUri)
                    .timeout(Duration.ofSeconds(6))
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36")
                    .GET()
                    .build();
                HttpResponse<String> resp = directHttpClient.send(siteReq, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
                if (isRedirectStatus(resp.statusCode())) {
                    String location = resp.headers().firstValue("location").orElse("").trim();
                    if (!location.isEmpty() && hop < 3) {
                        currentUri = currentUri.resolve(location);
                        continue;
                    }
                }
                String title = "Site Başlığı Belirsiz";
                Matcher titleMatcher = Pattern.compile("<title>(.*?)</title>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL).matcher(resp.body());
                if (titleMatcher.find()) {
                    title = sanitize(titleMatcher.group(1));
                }
                return ToolResult.ok("web_search", "Hedef URL Doğrulandı (" + currentUri + "):\nBaşlık: " + title + "\nHTTP Durumu: " + resp.statusCode(), elapsed);
            } catch (Exception ex) {
                return ToolResult.error("web_search", "Hedef URL sorgulanamadı (" + currentUri + "): " + ex.getMessage(), elapsed);
            }
        }
        return ToolResult.error("web_search", "Hedef URL çok fazla yönlendirme içeriyor: " + input, elapsed);
    }

    private static boolean isRedirectStatus(int status) {
        return status == 301 || status == 302 || status == 303 || status == 307 || status == 308;
    }

    public static boolean isPrivateOrLoopbackHost(URI uri) {
        if (uri == null || uri.getHost() == null || uri.getHost().isBlank()) {
            return true;
        }
        String host = uri.getHost().trim().toLowerCase();
        if ("localhost".equals(host) || host.endsWith(".local") || host.endsWith(".internal")) {
            return true;
        }
        try {
            java.net.InetAddress[] addresses = java.net.InetAddress.getAllByName(host);
            if (addresses.length == 0) {
                return true;
            }
            for (java.net.InetAddress addr : addresses) {
                if (addr.isAnyLocalAddress()
                    || addr.isLoopbackAddress()
                    || addr.isLinkLocalAddress()
                    || addr.isSiteLocalAddress()
                    || addr.isMulticastAddress()
                    || isNonPublicAddress(addr)) {
                    return true;
                }
            }
            return false;
        } catch (Exception e) {
            return true;
        }
    }

    private static boolean isNonPublicAddress(java.net.InetAddress addr) {
        byte[] bytes = addr.getAddress();
        if (bytes.length == 4) {
            int b0 = bytes[0] & 0xFF;
            int b1 = bytes[1] & 0xFF;
            int b2 = bytes[2] & 0xFF;
            if (b0 == 0 || b0 >= 240) {
                return true;
            }
            if (b0 == 100 && b1 >= 64 && b1 <= 127) {
                return true;
            }
            if (b0 == 192 && b1 == 0 && b2 == 0) {
                return true;
            }
            if (b0 == 198 && (b1 == 18 || b1 == 19)) {
                return true;
            }
            return false;
        }
        if (bytes.length == 16) {
            int first = bytes[0] & 0xFF;
            return first == 0xFC || first == 0xFD;
        }
        return false;
    }

    private List<String> parseResults(String html) {
        List<String> titles = new ArrayList<>();
        List<String> urls = new ArrayList<>();
        Matcher linkMatcher = RESULT_TITLE_LINK.matcher(html);
        while (linkMatcher.find() && titles.size() < 5) {
            String rawHref = decodeDdgHref(linkMatcher.group(1));
            String cleanTitle = sanitize(linkMatcher.group(2));
            if (!cleanTitle.isBlank()) {
                titles.add(cleanTitle);
                urls.add(rawHref);
            }
        }

        List<String> snippets = new ArrayList<>();
        Matcher snippetMatcher = RESULT_SNIPPET.matcher(html);
        while (snippetMatcher.find() && snippets.size() < 5) {
            String clean = sanitize(snippetMatcher.group(1));
            if (!clean.isBlank()) {
                snippets.add(clean);
            }
        }

        int count = Math.max(titles.size(), snippets.size());
        List<String> results = new ArrayList<>();
        for (int i = 0; i < Math.min(count, 5); i++) {
            StringBuilder item = new StringBuilder();
            if (i < titles.size()) {
                item.append("**").append(titles.get(i)).append("**");
                if (i < urls.size() && !urls.get(i).isBlank()) {
                    item.append(" (").append(urls.get(i)).append(")");
                }
            }
            if (i < snippets.size()) {
                if (!item.isEmpty()) {
                    item.append("\n   ");
                }
                item.append(snippets.get(i));
            }
            if (!item.isEmpty()) {
                results.add(item.toString());
            }
        }
        return results;
    }

    private static String decodeDdgHref(String href) {
        if (href == null || href.isBlank()) {
            return "";
        }
        String clean = href.replace("&amp;", "&");
        int idx = clean.indexOf("uddg=");
        if (idx >= 0) {
            String encoded = clean.substring(idx + 5);
            int amp = encoded.indexOf('&');
            if (amp >= 0) {
                encoded = encoded.substring(0, amp);
            }
            try {
                return java.net.URLDecoder.decode(encoded, StandardCharsets.UTF_8);
            } catch (Exception ignored) {
            }
        }
        if (clean.startsWith("//")) {
            return "https:" + clean;
        }
        return clean;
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
