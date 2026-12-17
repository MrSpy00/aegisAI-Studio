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

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

public final class SubagentTool implements Tool {
    private static final ToolDefinition DEFINITION = new ToolDefinition(
        "subagent_call",
        "Belirli bir uzman Persona ve aktif LLM beyni üzerinden gerçek bir alt ajan görevi yürütür.",
        "Agents",
        "subagent_call Sentinel | Bu koddaki güvenlik ve yarış durumu risklerini denetle"
    );

    private static final long TIMEOUT_SECONDS = 35;

    private final Supplier<Optional<LLMProvider>> brainSupplier;
    private final Repository<Persona, String> personaRepository;
    private final MemoryRetriever memoryRetriever;
    private final PersonaPromptBuilder promptBuilder;

    public SubagentTool() {
        this(Optional::empty, null, null, null);
    }

    public SubagentTool(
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
                return ToolResult.error("subagent_call", "Alt ajan hedefi ve görevi boş olamaz.", System.currentTimeMillis() - start);
            }

            String clean = query.trim();
            String personaTarget = "";
            String task = clean;

            if (clean.contains("|")) {
                String[] parts = clean.split("\\|", 2);
                personaTarget = parts[0].trim();
                task = parts[1].trim();
            } else if (clean.contains(":")) {
                String[] parts = clean.split(":", 2);
                personaTarget = parts[0].trim();
                task = parts[1].trim();
            }

            if (task.isBlank()) {
                return ToolResult.error("subagent_call", "Alt ajan görevi belirtilmedi.", System.currentTimeMillis() - start);
            }

            Optional<LLMProvider> brainOpt = brainSupplier.get();
            if (brainOpt.isEmpty()) {
                return ToolResult.error(
                    "subagent_call",
                    "Alt ajan çalıştırılamadı: Aktif ve anahtarı yapılandırılmış bir LLM sağlayıcı bulunamadı.",
                    System.currentTimeMillis() - start
                );
            }

            LLMProvider brain = brainOpt.get();
            Persona targetPersona = resolvePersona(personaTarget);
            List<MemoryEntry> memories = (memoryRetriever != null)
                ? memoryRetriever.relevant(targetPersona, task, 5)
                : List.of();

            String systemContext = buildSubagentSystemContext(targetPersona, memories, task, brain);
            String model = (brain.getProfile() != null && !brain.getProfile().getDefaultModel().isBlank())
                ? brain.getProfile().getDefaultModel()
                : "default";

            ChatRequest request = ChatRequest.builder()
                .model(model)
                .temperature(0.35)
                .maxTokens(Math.min(2048, brain.getProfile() != null ? brain.getProfile().getMaxTokens() : 2048))
                .systemContext(systemContext)
                .addMessage(ChatMessage.userMessage("[ALT AJAN GÖREVİ]\n" + task, List.of()))
                .stream(true)
                .build();

            StringBuffer outputBuf = new StringBuffer();
            AtomicReference<ProviderException> errorRef = new AtomicReference<>();
            CountDownLatch latch = new CountDownLatch(1);

            StreamSession session = brain.chat(request, new StreamListener() {
                @Override
                public void onToken(String token) {
                    outputBuf.append(token);
                }

                @Override
                public void onComplete(String fullText, long elapsedMs) {
                    if (outputBuf.isEmpty() && fullText != null && !fullText.isBlank()) {
                        outputBuf.append(fullText);
                    }
                    latch.countDown();
                }

                @Override
                public void onError(ProviderException exception) {
                    errorRef.set(exception);
                    latch.countDown();
                }
            });

            try {
                boolean finished = latch.await(TIMEOUT_SECONDS, TimeUnit.SECONDS);
                long elapsed = System.currentTimeMillis() - start;
                if (!finished) {
                    if (session != null) {
                        session.cancel();
                    }
                    return ToolResult.error("subagent_call", "Alt ajan zaman aşımına uğradı (" + TIMEOUT_SECONDS + " sn).", elapsed);
                }
                if (errorRef.get() != null) {
                    return ToolResult.error("subagent_call", "Alt ajan sağlayıcı hatası: " + errorRef.get().getMessage(), elapsed);
                }
                String response = outputBuf.toString().trim();
                if (response.isEmpty()) {
                    return ToolResult.error("subagent_call", "Alt ajandan boş yanıt döndü.", elapsed);
                }
                String header = "### Alt Ajan Çıktısı: " + targetPersona.getName()
                    + " (" + targetPersona.getRoleTitle() + " · " + brain.getProfile().getDisplayName() + " / " + model + ")\n\n";
                return ToolResult.ok("subagent_call", header + response, elapsed);
            } catch (InterruptedException e) {
                if (session != null) {
                    session.cancel();
                }
                Thread.currentThread().interrupt();
                return ToolResult.error("subagent_call", "Alt ajan çağrısı kesintiye uğradı.", System.currentTimeMillis() - start);
            }
        });
    }

    private Persona resolvePersona(String target) {
        if (personaRepository != null) {
            List<Persona> all = personaRepository.findAll();
            if (!target.isBlank()) {
                String lower = target.toLowerCase(Locale.ROOT);
                for (Persona p : all) {
                    if (p.getId().equalsIgnoreCase(target)
                        || p.getName().toLowerCase(Locale.ROOT).contains(lower)
                        || p.getRoleTitle().toLowerCase(Locale.ROOT).contains(lower)) {
                        return p;
                    }
                }
            }
            if (!all.isEmpty()) {
                return all.get(0);
            }
        }
        String name = target.isBlank() ? "Uzman Alt Ajan" : target;
        return new Persona("subagent-custom", name, "Uzman Analist",
            "Sen '" + name + "' rolünde çalışan yüksek hassasiyetli uzman alt ajansın. Kanıta dayalı, net ve teknik derinlikli yanıt ver.");
    }

    private String buildSubagentSystemContext(Persona persona, List<MemoryEntry> memories, String task, LLMProvider brain) {
        if (promptBuilder != null) {
            return promptBuilder.buildSystemContext(persona, memories, task, brain.getProfile().isLocalEndpoint())
                + "\n\n[SUBAGENT_DIRECTIVE]\n"
                + "Şu anda bir üst orkestratör tarafından alt uzman ajan olarak çağrıldın. "
                + "Tekrar araç çağırmadan doğrudan kendi uzmanlık analizini, riskleri ve somut önerilerini üret.";
        }
        return "Sen '" + persona.getName() + "' (" + persona.getRoleTitle() + ") olarak çalışan bir alt ajansın.\n"
            + persona.getIdentityFrame()
            + "\nDoğrudan teknik analiz üret, varsayım veya uydurma bilgi ekleme.";
    }
}
