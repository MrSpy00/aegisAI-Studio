package com.aegissoft.aegisai.tool;

import java.util.Objects;

public final class ToolResult {
    private final String toolName;
    private final String output;
    private final boolean success;
    private final long executionTimeMs;

    public ToolResult(String toolName, String output, boolean success, long executionTimeMs) {
        this.toolName = Objects.requireNonNull(toolName, "toolName null olamaz.");
        this.output = Objects.requireNonNull(output, "output null olamaz.");
        this.success = success;
        this.executionTimeMs = executionTimeMs;
    }

    public static ToolResult ok(String toolName, String output, long elapsedMs) {
        return new ToolResult(toolName, output, true, elapsedMs);
    }

    public static ToolResult error(String toolName, String errorMsg, long elapsedMs) {
        return new ToolResult(toolName, "HATA: " + errorMsg, false, elapsedMs);
    }

    public String getToolName() {
        return toolName;
    }

    public String toolName() {
        return toolName;
    }

    public String getOutput() {
        return output;
    }

    public String output() {
        return output;
    }

    public boolean isSuccess() {
        return success;
    }

    public boolean success() {
        return success;
    }

    public long getExecutionTimeMs() {
        return executionTimeMs;
    }

    public long executionTimeMs() {
        return executionTimeMs;
    }

    public long elapsedMs() {
        return executionTimeMs;
    }
}
