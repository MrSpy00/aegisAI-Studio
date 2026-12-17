package com.aegissoft.aegisai.tool;

import com.aegissoft.aegisai.exception.ProviderException;
import com.aegissoft.aegisai.memory.MemoryRetriever;
import com.aegissoft.aegisai.model.ChatMessage;
import com.aegissoft.aegisai.model.ChatRequest;
import com.aegissoft.aegisai.model.MemoryEntry;
import com.aegissoft.aegisai.model.Persona;
import com.aegissoft.aegisai.persona.PersonaPromptBuilder;
import com.aegissoft.aegisai.provider.LLMProvider;
import com.aegissoft.aegisai.provider.StreamListener;
import com.aegissoft.aegisai.provider.StreamSession;
import com.aegissoft.aegisai.storage.Repository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

public final class AgentTeamsTool implements Tool {
    private static final ToolDefinition DEFINITION = new ToolDefinition(
        "agent_teams",
        "Birden fazla uzman Persona'yı gerçek LLM çağrılarıyla paralel çalıştırarak çoklu perspektif konsensüs analizi üretir.",
        "Agents",
        "agent_teams Mimari ve güvenlik denetimi | Sentinel, Prof. Ada, Hermes"
    );

    private static final long MEMBER_TIMEOUT_SECONDS = 35;

    private final Supplier<Optional<LLMProvider>> brainSupplier;
    private final Repository<Persona, String> personaRepository;
    private final MemoryRetriever memoryRetriever;
    private final PersonaPromptBuilder promptBuilder;

    public AgentTeamsTool() {
        this(Optional::empty, null, null, null);
    }

    public AgentTeamsTool(
        Supplier<Optional<LLMProvider>> brainSupplier,
        Repository<Persona, String> personaRepository,
        MemoryRetriever memoryRetriever,
        PersonaPromptBuilder promptBuilder
    ) {
        this.brainSupplier = brainSupplier != null ? brainSupplier : Optional::empty;
        this.personaRepository = personaRepository;
        this.memoryRetriever = memoryRetriever;
        this.promptBuilder = promptBuilder;
    }

    @Override
    public ToolDefinition getDefinition() {
        return DEFINITION;
    }

    @Override
    public CompletableFuture<ToolResult> execute(String query) {
        return CompletableFuture.supplyAsync(() -> {
            long start = System.currentTimeMillis();
            if (query == null || query.isBlank()) {
                return ToolResult.error("agent_teams", "Takım görevi boş olamaz.", System.currentTimeMillis() - start);
            }

            String clean = query.trim();
            String task = clean;
            String requestedRoles = "";
            if (clean.contains("|")) {
                String[] parts = clean.split("\\|", 2);
                task = parts[0].trim();
                requestedRoles = parts[1].trim();
            }

            if (task.isBlank()) {
                return ToolResult.error("agent_teams", "Takım görevi belirtilmedi.", System.currentTimeMillis() - start);
            }

            Optional<LLMProvider> brainOpt = brainSupplier.get();
            if (brainOpt.isEmpty()) {
                return ToolResult.error(
                    "agent_teams",
                    "Ajan takımı çalıştırılamadı: Aktif ve anahtarı yapılandırılmış bir LLM sağlayıcı bulunamadı.",
                    System.currentTimeMillis() - start
                );
            }

            LLMProvider brain = brainOpt.get();
            List<Persona> teamMembers = selectTeamPersonas(requestedRoles);
            if (teamMembers.isEmpty()) {
                return ToolResult.error("agent_teams", "Takım için uygun Persona bulunamadı.", System.currentTimeMillis() - start);
            }

            final String finalTask = task;
            Map<Persona, CompletableFuture<String>> futures = new LinkedHashMap<>();
            for (Persona member : teamMembers) {
                futures.put(member, CompletableFuture.supplyAsync(() -> runMemberEvaluation(member, finalTask, brain)));
            }

            StringBuilder report = new StringBuilder();
            report.append("### aegisAI Agent Teams — Gerçek Çoklu Persona Analizi\n");
            report.append("**Görev:** ").append(task).append("\n");
            report.append("**Beyin:** ").append(brain.getProfile().getDisplayName())
                .append(" (`").append(brain.getProfile().getDefaultModel()).append("`)\n\n");

            int successCount = 0;
            int idx = 1;
            for (Map.Entry<Persona, CompletableFuture<String>> entry : futures.entrySet()) {
                Persona member = entry.getKey();
                String memberOutput;
                try {
                    memberOutput = entry.getValue().get(MEMBER_TIMEOUT_SECONDS + 5, TimeUnit.SECONDS);
                } catch (Exception ex) {
                    memberOutput = "[Üye hatası: " + ex.getMessage() + "]";
                }
                if (!memberOutput.startsWith("[Üye hatası")) {
                    successCount++;
                }
                report.append("#### ").append(idx++).append(". ")
                    .append(member.getName()).append(" (").append(member.getRoleTitle()).append(")\n")
                    .append(memberOutput.trim()).append("\n\n");
            }

            long elapsed = System.currentTimeMillis() - start;
            if (successCount == 0) {
                return ToolResult.error("agent_teams", report.toString().trim(), elapsed);
            }
            return ToolResult.ok("agent_teams", report.toString().trim(), elapsed);
        });
    }

    private List<Persona> selectTeamPersonas(String requestedRoles) {
        if (personaRepository == null) {
            return Persona.createDefaultSeedPersonas().stream().limit(3).toList();
        }
        List<Persona> all = personaRepository.findAll();
        if (all.isEmpty()) {
            return List.of();
        }
        List<Persona> selected = new ArrayList<>();
        if (!requestedRoles.isBlank()) {
            String[] tokens = requestedRoles.split("[,;]+");
            for (String rawTok : tokens) {
                String tok = rawTok.trim().toLowerCase(Locale.ROOT);
                if (tok.isEmpty()) {
                    continue;
                }
                for (Persona p : all) {
                    if (!selected.contains(p) && (p.getName().toLowerCase(Locale.ROOT).contains(tok)
                        || p.getRoleTitle().toLowerCase(Locale.ROOT).contains(tok))) {
                        selected.add(p);
                        break;
                    }
                }
                if (selected.size() >= 3) {
                    break;
                }
            }
        }
        for (Persona p : all) {
            if (selected.size() >= 3) {
                break;
            }
            if (!selected.contains(p)) {
                selected.add(p);
            }
        }
        return selected;
    }

    private String runMemberEvaluation(Persona member, String task, LLMProvider brain) {
        List<MemoryEntry> memories = memoryRetriever != null
            ? memoryRetriever.relevant(member, task, 4)
            : List.of();
        String baseSystem = promptBuilder != null
            ? promptBuilder.buildSystemContext(member, memories, task, brain.getProfile().isLocalEndpoint())
            : member.getIdentityFrame();

        String directive = baseSystem + "\n\n[AGENT_TEAM_MEMBER_DIRECTIVE]\n"
            + "Şu anda çoklu uzman ajan takımının (Agent Teams) '" + member.getName() + " — " + member.getRoleTitle() + "' üyesisin.\n"
            + "Görev hakkında yalnızca kendi uzmanlık perspektifinden kısa, yoğun ve somut (en fazla 4-5 madde) değerlendirme sun. Araç çağrısı üretme.";

        String model = !brain.getProfile().getDefaultModel().isBlank()
            ? brain.getProfile().getDefaultModel()
            : "default";

        ChatRequest request = ChatRequest.builder()
            .model(model)
            .temperature(0.35)
            .maxTokens(900)
            .systemContext(directive)
            .addMessage(ChatMessage.userMessage(task, List.of()))
            .stream(true)
            .build();

        StringBuffer buf = new StringBuffer();
        AtomicReference<ProviderException> errRef = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);

        StreamSession session = brain.chat(request, new StreamListener() {
            @Override
            public void onToken(String token) {
                buf.append(token);
            }

            @Override
            public void onComplete(String fullText, long elapsedMs) {
                if (buf.isEmpty() && fullText != null && !fullText.isBlank()) {
                    buf.append(fullText);
                }
                latch.countDown();
            }

            @Override
            public void onError(ProviderException exception) {
                errRef.set(exception);
                latch.countDown();
            }
        });

        try {
            boolean done = latch.await(MEMBER_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            if (!done) {
                if (session != null) {
                    session.cancel();
                }
                return "[Üye hatası: Zaman aşımı (" + MEMBER_TIMEOUT_SECONDS + " sn)]";
            }
            if (errRef.get() != null) {
                return "[Üye hatası: " + errRef.get().getMessage() + "]";
            }
            String out = buf.toString().trim();
            return out.isEmpty() ? "[Üye hatası: Boş yanıt]" : out;
        } catch (InterruptedException e) {
            if (session != null) {
                session.cancel();
            }
            Thread.currentThread().interrupt();
            return "[Üye hatası: Kesintiye uğradı]";
        }
    }
}
