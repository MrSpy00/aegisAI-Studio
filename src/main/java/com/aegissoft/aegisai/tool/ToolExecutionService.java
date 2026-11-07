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
        "<tool_call\\s+name=[\"']([a-zA-Z0-9_-]+)[\"']>(.*?)</tool_call>",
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
        "(?i)^\\s*(?:sistem|donanım)\\s+(?:bilgi(?:si|lerini|leri)?|özellikleri|durumu)"
    );
    private static final Pattern WEBSEARCH_INTENT = Pattern.compile(
        "(?i)^\\s*(?:internette|webde|google(?:da)?|duckduckgo(?:da)?)\\s+ara(?:ştır)?[:\\s]+(.+)"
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
            return Optional.of(new ParsedToolCall(name, arg));
        }
        Matcher fence = TOOL_CALL_FENCE.matcher(text);
        if (fence.find()) {
            String name = fence.group(1) != null ? fence.group(1) : fence.group(2);
            String arg = fence.group(3) != null ? fence.group(3) : fence.group(4);
            if (name != null) {
                return Optional.of(new ParsedToolCall(name.trim(), arg != null ? arg.trim() : ""));
            }
        }
        return Optional.empty();
    }

    public Optional<ParsedToolCall> detectUserIntent(String userInput) {
        if (userInput == null || userInput.isBlank()) {
            return Optional.empty();
        }
        String clean = userInput.trim();
        Matcher math = MATH_INTENT.matcher(clean);
        if (math.find()) {
            String left = math.group(1).replace(',', '.');
            String right = math.group(2).replace(',', '.');
            return Optional.of(new ParsedToolCall("calculator", left + " * " + right));
        }
        if (SYSINFO_INTENT.matcher(clean).find()) {
            return Optional.of(new ParsedToolCall("system_info", "all"));
        }
        Matcher search = WEBSEARCH_INTENT.matcher(clean);
        if (search.find()) {
            return Optional.of(new ParsedToolCall("web_search", search.group(1).trim()));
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
