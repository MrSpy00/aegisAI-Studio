package com.aegissoft.aegisai.persona;

import com.aegissoft.aegisai.model.Goal;
import com.aegissoft.aegisai.model.MemoryEntry;
import com.aegissoft.aegisai.model.MemoryType;
import com.aegissoft.aegisai.model.Mood;
import com.aegissoft.aegisai.model.Opinion;
import com.aegissoft.aegisai.model.Persona;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Compiles a living Persona entity (Identity, Values, Mood, Opinions, Goals, and Retrieved Memories)
 * into a structured, model-agnostic SYSTEM context (<aegis_persona_matrix>).
 *
 * This class is the heart of "Kişi Kalır, Model Değişir" (Brain Transplant):
 * Any LLMProvider receiving this compiled context immediately embodies the exact same Persona
 * with full continuity of memory and worldview.
 */
public class PersonaPromptBuilder {
    private final AutonomyPolicy autonomyPolicy;
    private boolean maskPersonalFactsForCloud = false;

    public PersonaPromptBuilder() {
        this(new AutonomyPolicy());
    }

    public PersonaPromptBuilder(AutonomyPolicy autonomyPolicy) {
        this.autonomyPolicy = Objects.requireNonNull(autonomyPolicy, "AutonomyPolicy null olamaz.");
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

        sb.append("[BEHAVIORAL_CONTRACT]\n");
        sb.append("1. Sen geçici bir sohbet botu değilsin; yukarıdaki kimliğe, görüşlere ve anılara sahip kalıcı bir varlıksın.\n");
        sb.append("2. Yanıtlarında hafızandaki ([RETRIEVED_PERSISTENT_MEMORIES]) gerçekleri ve görüşlerini ([EVOLVING_OPINIONS]) doğal biçimde kullan.\n");
        sb.append("3. Asla yapay bilinç iddiasında bulunma veya kullanıcıda suçluluk duygusu yaratma; dürüst, net ve yüksek mühendislik kalitesinde kal.\n");
        sb.append("</aegis_persona_matrix>");

        return sb.toString();
    }
}
