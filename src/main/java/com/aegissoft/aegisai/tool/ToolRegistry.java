package com.aegissoft.aegisai.tool;

import com.aegissoft.aegisai.model.AppSettings;
import com.aegissoft.aegisai.storage.AppPaths;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class ToolRegistry {
    private final Map<String, Tool> tools = new ConcurrentHashMap<>();
    private final AppSettings settings;
    private final AppPaths appPaths;

    public ToolRegistry(AppSettings settings) {
        this(settings, new AppPaths());
    }

    public ToolRegistry(AppSettings settings, AppPaths appPaths) {
        this.settings = Objects.requireNonNull(settings, "settings null olamaz.");
        this.appPaths = Objects.requireNonNull(appPaths, "appPaths null olamaz.");
        registerDefaults();
    }

    private void registerDefaults() {
        register(new CalculatorTool());
        register(new SystemInfoTool());
        register(new WorkspaceSearchTool());
        register(new ReadFileTool());
        register(new WebSearchTool());
        register(new ShellCommandTool(settings));
        register(new SessionSearchTool(appPaths));
        register(new MemoryInspectorTool(appPaths));
        register(new SubagentTool());
        register(new AgentTeamsTool());
    }

    public void register(Tool tool) {
        Objects.requireNonNull(tool, "tool null olamaz.");
        tools.put(tool.getDefinition().getName().toLowerCase(), tool);
    }

    public Optional<Tool> getTool(String name) {
        if (name == null || name.isBlank()) {
            return Optional.empty();
        }
        String key = name.trim().toLowerCase();
        Tool tool = tools.get(key);
        if (tool == null) {
            return Optional.empty();
        }
        if (!isToolEnabledInSettings(key)) {
            return Optional.empty();
        }
        return Optional.of(tool);
    }

    public boolean isToolEnabledInSettings(String toolName) {
        if ("web_search".equals(toolName)) {
            return settings.isPluginWebSearchEnabled();
        }
        if ("read_file".equals(toolName) || "workspace_search".equals(toolName) || "shell_exec".equals(toolName)) {
            return settings.isPluginShellEnabled();
        }
        if ("session_search".equals(toolName) || "memory_inspector".equals(toolName)) {
            return settings.isPluginSessionSearchEnabled();
        }
        if ("subagent_call".equals(toolName)) {
            return settings.isPluginSubagentEnabled();
        }
        if ("agent_teams".equals(toolName)) {
            return settings.isPluginAgentTeamsEnabled();
        }
        return true;
    }

    public List<ToolDefinition> getAllDefinitions() {
        List<ToolDefinition> list = new ArrayList<>();
        for (Tool t : tools.values()) {
            if (isToolEnabledInSettings(t.getDefinition().getName())) {
                list.add(t.getDefinition());
            }
        }
        return Collections.unmodifiableList(list);
    }

    public String buildToolsSystemInstruction() {
        List<ToolDefinition> defs = getAllDefinitions();
        if (defs.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("<available_tools>\n");
        sb.append("Aşağıdaki yerel sistem araçlarını kullanabilirsin. Bir aracı tetiklemek için yanıtında doğrudan şu formatı kullan:\n");
        sb.append("[TOOL_CALL: araç_adı | argüman]\n");
        sb.append("veya <tool_call name=\"araç_adı\">argüman</tool_call>\n\n");
        for (ToolDefinition d : defs) {
            sb.append("- ").append(d.getName()).append(": ").append(d.getDescription()).append(" (Örnek: `").append(d.getUsageExample()).append("`)\n");
        }
        sb.append("</available_tools>\n");
        return sb.toString();
    }
}
