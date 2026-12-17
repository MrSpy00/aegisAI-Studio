package com.aegissoft.aegisai.tool;

import com.aegissoft.aegisai.memory.JsonMemoryStore;
import com.aegissoft.aegisai.memory.MemoryRetriever;
import com.aegissoft.aegisai.memory.MemoryStore;
import com.aegissoft.aegisai.model.AppSettings;
import com.aegissoft.aegisai.model.Persona;
import com.aegissoft.aegisai.persona.PersonaPromptBuilder;
import com.aegissoft.aegisai.provider.LLMProvider;
import com.aegissoft.aegisai.storage.AppPaths;
import com.aegissoft.aegisai.storage.Repository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public final class ToolRegistry {
    private final Map<String, Tool> tools = new ConcurrentHashMap<>();
    private final AppSettings settings;
    private final AppPaths appPaths;
    private final MemoryStore memoryStore;
    private final Supplier<Optional<LLMProvider>> activeBrainSupplier;
    private final Repository<Persona, String> personaRepository;
    private final MemoryRetriever memoryRetriever;
    private final PersonaPromptBuilder promptBuilder;

    public ToolRegistry(AppSettings settings) {
        this(settings, new AppPaths());
    }

    public ToolRegistry(AppSettings settings, AppPaths appPaths) {
        this(settings, appPaths, new JsonMemoryStore(appPaths), Optional::empty, null, null, null);
    }

    public ToolRegistry(
        AppSettings settings,
        AppPaths appPaths,
        MemoryStore memoryStore,
        Supplier<Optional<LLMProvider>> activeBrainSupplier,
        Repository<Persona, String> personaRepository,
        MemoryRetriever memoryRetriever,
        PersonaPromptBuilder promptBuilder
    ) {
        this.settings = Objects.requireNonNull(settings, "settings null olamaz.");
        this.appPaths = Objects.requireNonNull(appPaths, "appPaths null olamaz.");
        this.memoryStore = memoryStore != null ? memoryStore : new JsonMemoryStore(appPaths);
        this.activeBrainSupplier = activeBrainSupplier != null ? activeBrainSupplier : Optional::empty;
        this.personaRepository = personaRepository;
        this.memoryRetriever = memoryRetriever;
        this.promptBuilder = promptBuilder;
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
        register(new MemoryInspectorTool(appPaths, memoryStore));
        register(new SubagentTool(activeBrainSupplier, personaRepository, memoryRetriever, promptBuilder));
        register(new AgentTeamsTool(activeBrainSupplier, personaRepository, memoryRetriever, promptBuilder));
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
        list.sort((a, b) -> a.getName().compareToIgnoreCase(b.getName()));
        return Collections.unmodifiableList(list);
    }

    public String buildToolsSystemInstruction() {
        List<ToolDefinition> defs = getAllDefinitions();
        if (defs.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Aşağıdaki gerçek yerel/çevrimiçi araçlara doğrudan erişimin vardır. ");
        sb.append("Bir aracı tetiklemek istediğinde yanıtında yalnızca şu formatı kullan:\n");
        sb.append("[TOOL_CALL: araç_adı | argüman]\n\n");
        for (ToolDefinition d : defs) {
            sb.append("- ").append(d.getName()).append(": ").append(d.getDescription())
              .append(" (Kullanım: `[TOOL_CALL: ").append(d.getName()).append(" | argüman]`, Örnek: `")
              .append(d.getUsageExample()).append("`)\n");
        }
        sb.append("Doğrulanması gereken hesaplama, web araması, dosya/kod incelemesi veya sistem bilgisi istendiğinde tahmin yürütmek yerine ilgili aracı çağır.");
        return sb.toString();
    }
}
