package com.aegissoft.aegisai.tool;

import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ToolExecutionService {
    private static final Pattern TOOL_CALL_BRACKET = Pattern.compile(
        "\\[TOOL_CALL:\\s*([a-zA-Z0-9_-]+)\\s*(?:\\|\\s*(.*?))?\\]",
        Pattern.DOTALL
    );

    private static final Pattern TOOL_CALL_XML = Pattern.compile(
        "<(?:tool_call|function_call)\\s+name=[\"']([a-zA-Z0-9_-]+)[\"']>(.*?)</(?:tool_call|function_call)>",
        Pattern.DOTALL
    );

    private static final Pattern DOTS_FUNCTION_CALL = Pattern.compile(
        "<dots_function_call(?:[^>]*?=\"?([a-zA-Z0-9_-]+)\"?)?>([\\s\\S]*?)(?:</invoke>\\s*)*</dots_function_call>",
        Pattern.DOTALL
    );

    private static final Pattern INVOKE_TAG = Pattern.compile(
        "<invoke(?:\\s+name=[\"']([a-zA-Z0-9_-]+)[\"'])?>([\\s\\S]*?)</invoke>",
        Pattern.DOTALL
    );

    private static final Pattern JSON_TOOL_CALL = Pattern.compile(
        "\\{\\s*\"(?:tool|name|function)\"\\s*:\\s*\"([a-zA-Z0-9_-]+)\"[^}]*\"(?:query|argument|input|parameters|expr|command)\"\\s*:\\s*\"?([^\"\\n}]+)\"?\\s*\\}",
        Pattern.DOTALL
    );

    private static final Pattern QUERY_JSON_EXTRACTOR = Pattern.compile(
        "\"query\"\\s*:\\s*\"([^\"]+)\"",
        Pattern.DOTALL
    );

    private static final Pattern TOOL_CALL_FENCE = Pattern.compile(
        "```(?:tool:([a-zA-Z0-9_-]+)|json)\\s*\\n\\s*(?:\\{\\s*\"(?:tool|name)\"\\s*:\\s*\"([a-zA-Z0-9_-]+)\"[^}]*\"(?:argument|arguments|input|parameters|expr)\"\\s*:\\s*\"?([^\"\\n}]+)\"?\\s*\\}|(.*?))\\s*```",
        Pattern.DOTALL
    );

    private static final Pattern MATH_INTENT = Pattern.compile(
        "(?i)(?:^|\\s)(\\d+(?:[.,]\\d+)?)\\s*(?:kere|çarpı|x|\\*)\\s*(\\d+(?:[.,]\\d+)?)(?:\\s*(?:kaç(?:tır)?|eder|\\?))?"
    );

    private static final Pattern SYSINFO_INTENT = Pattern.compile(
        "(?i)(?:sistem|donanım)\\s+(?:bilgi(?:si|lerini|leri)?|özellikleri|durumu)"
    );

    private static final Pattern WEBSEARCH_INTENT_PREFIX = Pattern.compile(
        "(?i)^\\s*(?:internette|webde|google(?:da|'da)?|duckduckgo(?:da|'da)?)\\s+ara(?:ştır|ştırma\\s+yap|t)?[:\\s]+(.+)"
    );

    private static final Pattern WEBSEARCH_INTENT_SUFFIX = Pattern.compile(
        "(?i)(.+?)(?:\\s+(?:yi|yı|yu|yü|i|ı|u|ü)?\\s*(?:internette|webde|google(?:da|'da)?|duckduckgo(?:da|'da)?)\\s+ara(?:ştırır\\s+mısın|ştırır\\s+mısınız|ştır|t|ma\\s+yap)?)\\s*$"
    );

    private static final Pattern SHELL_INTENT = Pattern.compile(
        "(?i)^(?:terminalde|konsolda|powershell'de|cmd'de|komut\\s+satırında)\\s+(?:çalıştır|yürüt)[:\\s]+(.+)"
    );

    private final ToolRegistry registry;

    public record ParsedToolCall(String toolName, String argument) {}

    public ToolExecutionService(ToolRegistry registry) {
        this.registry = Objects.requireNonNull(registry, "registry null olamaz.");
    }

    public boolean hasToolCall(String text) {
        if (text == null || text.isBlank()) {
            return false;
        }
        return parseFirstToolCall(text).isPresent();
    }

    public Optional<ParsedToolCall> parseFirstToolCall(String text) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }

        Matcher dots = DOTS_FUNCTION_CALL.matcher(text);
        if (dots.find() || text.contains("<dots_function_call") || text.contains("<invoke")) {
            String name = "web_search";
            String lower = text.toLowerCase();
            if (lower.contains("web_search")) {
                name = "web_search";
            } else if (lower.contains("calculator")) {
                name = "calculator";
            } else if (lower.contains("system_info")) {
                name = "system_info";
            } else if (lower.contains("shell_exec")) {
                name = "shell_exec";
            } else if (lower.contains("session_search")) {
                name = "session_search";
            } else if (lower.contains("subagent_call")) {
                name = "subagent_call";
            } else if (lower.contains("workspace_search")) {
                name = "workspace_search";
            } else if (lower.contains("read_file")) {
                name = "read_file";
            }
            String arg = extractArgumentFromBody(text);
            return Optional.of(new ParsedToolCall(name, arg));
        }

        Matcher invoke = INVOKE_TAG.matcher(text);
        if (invoke.find()) {
            String name = invoke.group(1) != null ? invoke.group(1).trim() : "web_search";
            String body = invoke.group(2) != null ? invoke.group(2).trim() : "";
            String arg = extractArgumentFromBody(body);
            return Optional.of(new ParsedToolCall(name, arg));
        }

        Matcher bracket = TOOL_CALL_BRACKET.matcher(text);
        if (bracket.find()) {
            String name = bracket.group(1).trim();
            String arg = bracket.group(2) != null ? bracket.group(2).trim() : "";
            return Optional.of(new ParsedToolCall(name, arg));
        }

        Matcher xml = TOOL_CALL_XML.matcher(text);
        if (xml.find()) {
            String name = xml.group(1).trim();
            String arg = xml.group(2) != null ? xml.group(2).trim() : "";
            return Optional.of(new ParsedToolCall(name, extractArgumentFromBody(arg)));
        }

        Matcher fence = TOOL_CALL_FENCE.matcher(text);
        if (fence.find()) {
            String name = fence.group(1) != null ? fence.group(1) : fence.group(2);
            String arg = fence.group(3) != null ? fence.group(3) : fence.group(4);
            if (name != null) {
                return Optional.of(new ParsedToolCall(name.trim(), arg != null ? extractArgumentFromBody(arg.trim()) : ""));
            }
        }

        Matcher json = JSON_TOOL_CALL.matcher(text);
        if (json.find()) {
            String name = json.group(1).trim();
            String arg = json.group(2) != null ? json.group(2).trim() : "";
            return Optional.of(new ParsedToolCall(name, arg));
        }

        return Optional.empty();
    }

    public static String stripToolCalls(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }
        String clean = text;
        clean = DOTS_FUNCTION_CALL.matcher(clean).replaceAll("");
        clean = Pattern.compile("<dots_function_call[\\s\\S]*?</dots_function_call>", Pattern.DOTALL).matcher(clean).replaceAll("");
        clean = INVOKE_TAG.matcher(clean).replaceAll("");
        clean = TOOL_CALL_XML.matcher(clean).replaceAll("");
        clean = TOOL_CALL_BRACKET.matcher(clean).replaceAll("");
        clean = TOOL_CALL_FENCE.matcher(clean).replaceAll("");
        clean = clean.replaceAll("(?i)</?(?:dots_function_call|invoke|tool_call|function_call)[^>]*>", "");
        clean = clean.replaceAll("\\{\\s*\"(?:tool|query|argument|name)\"\\s*:[^}]*\\}", "");
        clean = clean.replaceAll("(?m)^\\s*\\{[^}]*\"query\"\\s*:[^}]*\\}\\s*$", "");
        return clean.trim();
    }

    private String extractArgumentFromBody(String body) {
        if (body == null || body.isBlank()) {
            return "";
        }
        Matcher qm = QUERY_JSON_EXTRACTOR.matcher(body);
        if (qm.find()) {
            return qm.group(1).trim();
        }
        String clean = body.replaceAll("<[^>]+>", "").replace("\r", "").replace("\n", " ").trim();
        if (clean.contains("\"query\":")) {
            Matcher qm2 = Pattern.compile("\"query\"\\s*:\\s*\"([^\"]+)\"").matcher(clean);
            if (qm2.find()) {
                return qm2.group(1).trim();
            }
        }
        if (clean.startsWith("{") && clean.endsWith("}")) {
            Matcher inner = Pattern.compile("\"(?:query|argument|input|command|url)\"\\s*:\\s*\"([^\"]+)\"").matcher(clean);
            if (inner.find()) {
                return inner.group(1).trim();
            }
        }
        return clean;
    }

    public Optional<ParsedToolCall> detectUserIntent(String userInput) {
        if (userInput == null || userInput.isBlank()) {
            return Optional.empty();
        }
        String clean = userInput.trim();
        String lower = clean.toLowerCase();

        Matcher math = MATH_INTENT.matcher(clean);
        if (math.find()) {
            String left = math.group(1).replace(',', '.');
            String right = math.group(2).replace(',', '.');
            return Optional.of(new ParsedToolCall("calculator", left + " * " + right));
        }

        if (lower.startsWith("hesapla:") || lower.startsWith("hesapla ")) {
            String expr = clean.substring(8).trim();
            if (!expr.isBlank()) {
                return Optional.of(new ParsedToolCall("calculator", expr));
            }
        }

        if (SYSINFO_INTENT.matcher(clean).find() || lower.contains("sistem bilgisi") || lower.contains("donanım özellikleri")) {
            return Optional.of(new ParsedToolCall("system_info", "all"));
        }

        if (lower.contains("aegissoft.com.tr")) {
            return Optional.of(new ParsedToolCall("web_search", "aegissoft.com.tr"));
        }

        Matcher searchPrefix = WEBSEARCH_INTENT_PREFIX.matcher(clean);
        if (searchPrefix.find()) {
            return Optional.of(new ParsedToolCall("web_search", searchPrefix.group(1).trim()));
        }

        Matcher searchSuffix = WEBSEARCH_INTENT_SUFFIX.matcher(clean);
        if (searchSuffix.find()) {
            String q = searchSuffix.group(1).trim();
            q = q.replaceAll("(?i)['\"]|\\s*(?:yi|yı|yu|yü|i|ı|u|ü)$", "").trim();
            q = q.replaceAll("(?i)\\s+(?:hakkında|için|ile\\s+ilgili)$", "").trim();
            if (!q.isBlank()) {
                return Optional.of(new ParsedToolCall("web_search", q));
            }
        }

        if (lower.startsWith("araştır:") || lower.startsWith("web:") || lower.startsWith("ara:")) {
            String q = clean.substring(clean.indexOf(':') + 1).trim();
            if (!q.isBlank()) {
                return Optional.of(new ParsedToolCall("web_search", q));
            }
        }

        Matcher shell = SHELL_INTENT.matcher(clean);
        if (shell.find()) {
            return Optional.of(new ParsedToolCall("shell_exec", shell.group(1).trim()));
        }

        if (lower.startsWith("hafızada ara:") || lower.startsWith("oturumda ara:") || lower.startsWith("geçmişte ara:")) {
            String query = clean.substring(clean.indexOf(':') + 1).trim();
            return Optional.of(new ParsedToolCall("session_search", query));
        }

        if (lower.startsWith("projede ara:") || lower.startsWith("dosyalarda ara:") || lower.startsWith("kodda ara:")) {
            String query = clean.substring(clean.indexOf(':') + 1).trim();
            return Optional.of(new ParsedToolCall("workspace_search", query));
        }

        if (lower.startsWith("dosya oku:") || lower.startsWith("dosyayı aç:") || lower.startsWith("oku:")) {
            String path = clean.substring(clean.indexOf(':') + 1).trim();
            return Optional.of(new ParsedToolCall("read_file", path));
        }

        if (lower.startsWith("alt ajan:") || lower.startsWith("uzmana danış:")) {
            String task = clean.substring(clean.indexOf(':') + 1).trim();
            return Optional.of(new ParsedToolCall("subagent_call", task));
        }

        if (lower.startsWith("ekibe sor:") || lower.startsWith("konsey incelemesi:") || lower.startsWith("agent teams:")) {
            String task = clean.substring(clean.indexOf(':') + 1).trim();
            return Optional.of(new ParsedToolCall("agent_teams", task));
        }

        return Optional.empty();
    }

    public CompletableFuture<Optional<ToolResult>> executeParsedCall(ParsedToolCall ptc) {
        if (ptc == null) {
            return CompletableFuture.completedFuture(Optional.empty());
        }
        Optional<Tool> tool = registry.getTool(ptc.toolName());
        if (tool.isEmpty()) {
            return CompletableFuture.completedFuture(Optional.of(
                ToolResult.error(ptc.toolName(), "Böyle bir araç tanımlı veya aktif değil: " + ptc.toolName(), 0)
            ));
        }
        return tool.get().execute(ptc.argument()).thenApply(Optional::of);
    }

    public CompletableFuture<Optional<ToolResult>> executeFirstToolCall(String text) {
        Optional<ParsedToolCall> parsed = parseFirstToolCall(text);
        if (parsed.isEmpty()) {
            return CompletableFuture.completedFuture(Optional.empty());
        }
        return executeParsedCall(parsed.get());
    }
}
