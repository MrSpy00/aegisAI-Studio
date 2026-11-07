package com.aegissoft.aegisai.tool;

import java.util.concurrent.CompletableFuture;

public interface Tool {
    ToolDefinition getDefinition();
    CompletableFuture<ToolResult> execute(String argument);
}
