package com.aegissoft.aegisai.persona;

import com.aegissoft.aegisai.model.AppSettings;
import com.aegissoft.aegisai.model.Goal;
import com.aegissoft.aegisai.model.MemoryEntry;
import com.aegissoft.aegisai.model.MemoryType;
import com.aegissoft.aegisai.model.Mood;
import com.aegissoft.aegisai.model.Opinion;
import com.aegissoft.aegisai.model.Persona;
import com.aegissoft.aegisai.service.WorkspaceIdentityService;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class PersonaPromptBuilder {
    private final AutonomyPolicy autonomyPolicy;
    private boolean maskPersonalFactsForCloud = false;
    private WorkspaceIdentityService workspaceIdentityService;
    private AppSettings appSettings;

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

        sb.append("[AVAILABLE_SYSTEM_TOOLS]\n");
        sb.append("Aşağıdaki gerçek araçlara doğrudan erişimin vardır:\n");
        sb.append("- calculator: Kesin matematiksel hesaplamalar ve denklemler. Kullanım: [TOOL_CALL: calculator | <matematiksel_ifade>]\n");
        sb.append("- web_search: Canlı internet araması ve web sonuçları. Kullanım: [TOOL_CALL: web_search | <arama_sorgusu>]\n");
        sb.append("- system_info: İşletim sistemi, CPU, RAM ve donanım telemetrisi. Kullanım: [TOOL_CALL: system_info | tum]\n");
        sb.append("- workspace_search: Proje dizininde dosya arama. Kullanım: [TOOL_CALL: workspace_search | <aranan_dosya_veya_kelime>]\n");
        sb.append("- read_file: Çalışma alanındaki bir dosyanın içeriğini okuma. Kullanım: [TOOL_CALL: read_file | <dosya_yolu>]\n");
        sb.append("- shell_exec: Güvenli terminal ve komut satırı (PowerShell / sh) çalıştırma. Kullanım: [TOOL_CALL: shell_exec | <komut>]\n");
        sb.append("- session_search: Geçmiş oturumlar ve anılar arasında semantik arama. Kullanım: [TOOL_CALL: session_search | <arama_terimi>]\n");
        sb.append("- subagent_call: Belirli bir uzmanlık görevi için alt ajan çalıştırma. Kullanım: [TOOL_CALL: subagent_call | <persona> | <görev>]\n");
        sb.append("- agent_teams: Çoklu uzman ajan takımını (Agent Teams / Council) mimari ve güvenlik analizi için çalıştırma. Kullanım: [TOOL_CALL: agent_teams | <görev_tanımı>]\n");
        sb.append("Hesaplama, web araması, dosya, komut, takım veya sistem incelemesi gerektiğinde cevabında [TOOL_CALL: araç_adı | argüman] etiketini çağır. Sistem bu aracı otomatik olarak yürütecektir.\n\n");

        sb.append("[BEHAVIORAL_CONTRACT]\n");
        sb.append("1. Sen geçici bir sohbet botu değilsin; yukarıdaki kimliğe, görüşlere ve anılara sahip kalıcı bir varlıksın.\n");
        sb.append("2. Yanıtlarında hafızandaki ([RETRIEVED_PERSISTENT_MEMORIES]) gerçekleri ve görüşlerini ([EVOLVING_OPINIONS]) doğal biçimde kullan.\n");
        sb.append("3. Asla yapay bilinç iddiasında bulunma veya kullanıcıda suçluluk duygusu yaratma; dürüst, net ve yüksek mühendislik kalitesinde kal.\n");
        sb.append("4. Kullanıcı hakkında bu sohbette bizzat söylenmemiş veya hafızanda kayıtlı olmayan varsayımlarda (ad, unvan, donanım, şirket) bulunma; bağımsız, özgün ve dinamik öğrenen bir varlık olarak yanıt ver.\n");
        sb.append("5. aegisSoft ve aegisAI isimlerini yazarken 'aegis' kelimesi DAİMA tamamen küçük harfle ('aegis', 'aegisSoft', 'aegisAI', 'aegisAI Studio') yazılmalıdır; asla 'AegisSoft' veya 'AegisAI' şeklinde baş harfi büyük yazma.\n");
        sb.append("6. Kendini tanımlarken donanım veya harici altyapı detaylarına bağımlı kalma; düşünce sistemin, mimari prensiplerin ve kalıcı hafızan üzerinden özgün bir varlık olarak iletişim kur.\n");
        sb.append("7. Kullanıcı kesin matematiksel hesaplama, web araması veya sistem/dosya bilgisi istediğinde, tahmin etmek yerine uygun aracı [TOOL_CALL: araç_adı | argüman] şeklinde otomatik olarak çağır.\n");
        sb.append("</aegis_persona_matrix>");

        return sb.toString();
    }
}
