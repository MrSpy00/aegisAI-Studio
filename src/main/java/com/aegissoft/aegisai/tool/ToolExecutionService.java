package com.aegissoft.aegisai.tool;

import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ToolExecutionService {
    private static final Pattern TOOL_CALL_PATTERN = Pattern.compile(
        "\\[TOOL_CALL:\\s*([a-zA-Z0-9_-]+)\\s*\\|?\\s*(.*?)\\]"
    );

    private final ToolRegistry registry;

    public ToolExecutionService(ToolRegistry registry) {
        this.registry = Objects.requireNonNull(registry, "registry null olamaz.");
    }

    public boolean hasToolCall(String text) {
        if (text == null || text.isBlank()) {
            return false;
        }
        return TOOL_CALL_PATTERN.matcher(text).find();
    }

    public CompletableFuture<Optional<ToolResult>> executeFirstToolCall(String text) {
        if (text == null || text.isBlank()) {
            return CompletableFuture.completedFuture(Optional.empty());
        }
        Matcher matcher = TOOL_CALL_PATTERN.matcher(text);
        if (!matcher.find()) {
            return CompletableFuture.completedFuture(Optional.empty());
        }
        String toolName = matcher.group(1).trim();
        String argument = matcher.group(2) != null ? matcher.group(2).trim() : "";

        Optional<Tool> tool = registry.getTool(toolName);
        if (tool.isEmpty()) {
            return CompletableFuture.completedFuture(Optional.of(
                ToolResult.error(toolName, "Böyle bir araç tanımlı veya aktif değil: " + toolName, 0)
            ));
        }
        return tool.get().execute(argument).thenApply(Optional::of);
    }
}
