package com.aegissoft.aegisai.tool;

import java.util.Objects;

public final class ToolDefinition {
    private final String name;
    private final String description;
    private final String category;
    private final String usageExample;

    public ToolDefinition(String name, String description, String category, String usageExample) {
        this.name = Objects.requireNonNull(name, "name null olamaz.");
        this.description = Objects.requireNonNull(description, "description null olamaz.");
        this.category = Objects.requireNonNull(category, "category null olamaz.");
        this.usageExample = Objects.requireNonNull(usageExample, "usageExample null olamaz.");
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getCategory() {
        return category;
    }

    public String getUsageExample() {
        return usageExample;
    }
}
