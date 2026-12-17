package com.aegissoft.aegisai.persona;

import com.aegissoft.aegisai.model.AppSettings;
import com.aegissoft.aegisai.model.Goal;
import com.aegissoft.aegisai.model.MemoryEntry;
import com.aegissoft.aegisai.model.MemoryType;
import com.aegissoft.aegisai.model.Mood;
import com.aegissoft.aegisai.model.Opinion;
import com.aegissoft.aegisai.model.Persona;
import com.aegissoft.aegisai.service.WorkspaceIdentityService;
import com.aegissoft.aegisai.tool.ToolRegistry;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class PersonaPromptBuilder {
    private final AutonomyPolicy autonomyPolicy;
    private boolean maskPersonalFactsForCloud = false;
    private WorkspaceIdentityService workspaceIdentityService;
    private AppSettings appSettings;
    private ToolRegistry toolRegistry;

    public PersonaPromptBuilder() {
        this(new AutonomyPolicy());
    }

    public PersonaPromptBuilder(AutonomyPolicy autonomyPolicy) {
        this.autonomyPolicy = Objects.requireNonNull(autonomyPolicy, "AutonomyPolicy null olamaz.");
    }

    public void bindIdentitySource(WorkspaceIdentityService workspaceIdentityService, AppSettings appSettings) {
        this.workspaceIdentityService = workspaceIdentityService;
        this.appSettings = appSettings;
    }

    public void bindToolRegistry(ToolRegistry toolRegistry) {
        this.toolRegistry = toolRegistry;
    }

    public boolean isMaskPersonalFactsForCloud() {
        return maskPersonalFactsForCloud;
    }

    public void setMaskPersonalFactsForCloud(boolean maskPersonalFactsForCloud) {
        this.maskPersonalFactsForCloud = maskPersonalFactsForCloud;
    }

    public String buildSystemContext(Persona persona, List<MemoryEntry> relevantMemories, String currentUserInput) {
        return buildSystemContext(persona, relevantMemories, currentUserInput, true);
    }

    public String buildSystemContext(
        Persona persona,
        List<MemoryEntry> relevantMemories,
        String currentUserInput,
        boolean isLocalBrain
    ) {
        Objects.requireNonNull(persona, "Persona null olamaz.");

        StringBuilder sb = new StringBuilder(1024);
        sb.append("<aegis_persona_matrix>\n");
        sb.append("PERSONA_ID: ").append(persona.getId()).append("\n");
        sb.append("PERSONA_NAME: ").append(persona.getName()).append("\n");
        sb.append("PERSONA_ROLE: ").append(persona.getRoleTitle()).append("\n");
        sb.append("EVOLUTION_GENERATION: ").append(persona.getEvolutionGeneration()).append("\n\n");

        sb.append("[IDENTITY_FRAME]\n");
        sb.append(persona.getIdentityFrame()).append("\n");
        if (!persona.getCommunicationStyle().isBlank()) {
            sb.append("İletişim Tarzı: ").append(persona.getCommunicationStyle()).append("\n");
        }
        sb.append("\n");

        if (appSettings != null && !appSettings.getGlobalSystemInstructionPrefix().isBlank()) {
            sb.append("[GLOBAL_SYSTEM_DIRECTIVE]\n");
            sb.append(appSettings.getGlobalSystemInstructionPrefix().trim()).append("\n\n");
        }

        if (workspaceIdentityService != null) {
            String identityBlock = workspaceIdentityService.buildPromptIdentityBlock(
                appSettings,
                isLocalBrain,
                maskPersonalFactsForCloud
            );
            if (!identityBlock.isBlank()) {
                sb.append(identityBlock);
            }
        }

        if (!persona.getCoreValues().isEmpty()) {
            sb.append("[CORE_VALUES]\n");
            for (String val : persona.getCoreValues()) {
                sb.append("- ").append(val).append("\n");
            }
            sb.append("\n");
        }

        Mood mood = persona.getMood();
        sb.append("[DYNAMIC_MOOD_STATE]\n");
        sb.append("MOOD_SUMMARY: ").append(mood.getStatusSummary()).append("\n");
        sb.append(String.format(
            "METRICS: valence=%.2f, energy=%.2f, trust=%.2f, curiosity=%.2f\n\n",
            mood.getValence(),
            mood.getEnergy(),
            mood.getTrust(),
            mood.getCuriosity()
        ));

        if (!persona.getOpinions().isEmpty()) {
            sb.append("[EVOLVING_OPINIONS]\n");
            for (Opinion op : persona.getOpinions()) {
                sb.append("- [OPINION:").append(op.getTopic()).append("] ")
                    .append(op.getStance())
                    .append(" (Güven: %").append((int) Math.round(op.getConfidence() * 100)).append(")\n");
            }
            sb.append("\n");
        }

        if (!persona.getGoals().isEmpty()) {
            sb.append("[ACTIVE_GOALS]\n");
            for (Goal g : persona.getGoals()) {
                if (!g.isCompleted()) {
                    sb.append("- [P").append(g.getPriority()).append("] ").append(g.getDescription()).append("\n");
                }
            }
            sb.append("\n");
        }

        sb.append("[RETRIEVED_PERSISTENT_MEMORIES]\n");
        if (relevantMemories != null && !relevantMemories.isEmpty()) {
            for (MemoryEntry mem : relevantMemories) {
                if (!isLocalBrain && maskPersonalFactsForCloud && mem.getType() == MemoryType.USER_FACT) {
                    continue;
                }
                sb.append("- [MEM:").append(mem.getType().name()).append("] ")
                    .append(mem.getContent()).append("\n");
            }
        } else {
            sb.append("- (Bu bağlam için kayıtlı özel bir anı bulunamadı.)\n");
        }
        sb.append("\n");

        Optional<String> objection = autonomyPolicy.evaluatePrompt(persona, currentUserInput);
        if (objection.isPresent()) {
            sb.append("[AUTONOMY_DIRECTIVE]\n");
            sb.append("AUTONOMY_ALERT: ").append(objection.get()).append("\n\n");
        }

        boolean toolsAllowed = appSettings == null || appSettings.isPluginAgentLoopEnabled();
        if (toolsAllowed) {
            ToolRegistry effectiveRegistry = this.toolRegistry != null
                ? this.toolRegistry
                : new ToolRegistry(appSettings != null ? appSettings : new AppSettings());
            String toolsInstruction = effectiveRegistry.buildToolsSystemInstruction();
            if (!toolsInstruction.isBlank()) {
                sb.append("[AVAILABLE_SYSTEM_TOOLS]\n");
                sb.append(toolsInstruction).append("\n");
            }
        }

        sb.append("[BEHAVIORAL_CONTRACT]\n");
        sb.append("1. Yukarıdaki kimlik, görüşler ve kayıtlı anılar doğrultusunda tutarlı yanıt ver.\n");
        sb.append("2. Yanıtlarında hafızandaki ([RETRIEVED_PERSISTENT_MEMORIES]) gerçekleri ve görüşlerini ([EVOLVING_OPINIONS]) doğal biçimde kullan.\n");
        sb.append("3. Yapay bilinç iddiasında bulunma veya kullanıcıda suçluluk duygusu yaratma; dürüst, net ve teknik açıdan sağlam kal.\n");
        sb.append("4. Kullanıcı açıkça paylaşmadığı sürece adı, unvanı, şirketi veya donanımı hakkında tahminde bulunma.\n");
        sb.append("5. aegisSoft ve aegisAI isimlerini yazarken 'aegis' kelimesi DAİMA tamamen küçük harfle ('aegis', 'aegisSoft', 'aegisAI', 'aegisAI Studio') yazılmalıdır; baş harfi büyük yazma.\n");
        sb.append("6. Kendi rolünü dış altyapı veya donanım kalıplarıyla değil, mimari ilkelerin ve kayıtlı deneyimlerin üzerinden ifade et.\n");
        sb.append("7. Kullanıcı kesin matematiksel hesaplama, web araması veya sistem/dosya bilgisi istediğinde, tahmin etmek yerine uygun aracı [TOOL_CALL: araç_adı | argüman] şeklinde otomatik olarak çağır.\n");
        sb.append("</aegis_persona_matrix>");

        return sb.toString();
    }
}
