# aegisAI Studio — UML Diyagramları Dokümantasyonu

Bu dokümanda **aegisAI Studio** sisteminin mimari yapısını, kullanım senaryolarını, çalışma zamanı mesaj akışını ve yaşam döngüsünü gösteren 5 UML diyagramı hem görsel (PNG) hem düzenlenebilir Mermaid kodu olarak sunulmuştur. Tüm diyagramların PlantUML kaynak kodu [`03-UML-Mimari-Diyagramlari.puml`](03-UML-Mimari-Diyagramlari.puml) dosyasında bulunur.

---

## 1. Kullanım Senaryosu Diyagramı (Use-Case Diagram)

![Kullanım Senaryosu Diyagramı](gorseller/uml-01-kullanim-senaryosu.png)

```mermaid
flowchart LR
    User(["Kullanıcı / Yazılım Mühendisi"])
    Brain(["Harici / Yerel LLM Sağlayıcıları"])

    subgraph aegisAI Studio Sistemi
        UC1(["Kalıcı Persona Seç / Oluştur / Düzenle"])
        UC2(["Sohbet Başlat & Canlı Akış Al"])
        UC3(["Canlı Beyin Nakli Yap (Model/Sağlayıcı Değiştir)"])
        UC4(["Otonom Araç & Alt Ajan Çalıştır"])
        UC5(["Oturum Sonu Bilişsel Yansıma & Snapshot Geri Yükle"])
        UC6(["Çoklu Persona Konsey Odasında Tartışma Yönet"])
        UC7(["AES-256-GCM Kasada API Anahtarı & Parola Yönet"])
        UC8([".aegis Kapsülü Dışa/İçe Aktar (SHA-256)"])
        UC9(["Otomatik/Manuel Bağlam Sıkıştırma Yap"])
    end

    User --> UC1
    User --> UC2
    User --> UC3
    User --> UC5
    User --> UC6
    User --> UC7
    User --> UC8
    User --> UC9

    UC2 -.->|"«include»"| UC4
    UC2 -.->|"«extend»"| UC9
    UC2 --> Brain
    UC4 --> Brain
    UC5 --> Brain
    UC6 --> Brain
```

---

## 2. Sınıf Diyagramı (Class Diagram — Çekirdek OOP İlişkileri)

![Sınıf Diyagramı](gorseller/uml-02-sinif-diyagrami.png)

```mermaid
classDiagram
    direction TB

    class Persona {
        -String id
        -String name
        -String roleTitle
        -String identityFrame
        -List~String~ coreValues
        -Mood mood
        -List~Opinion~ opinions
        -List~Goal~ goals
        -List~ReflectionRecord~ reflectionJournal
        -List~PersonaSnapshot~ snapshots
        -int evolutionGeneration
        +captureSnapshot(String reasonLabel) void
        +restoreSnapshot(PersonaSnapshot snapshot) void
        +upsertOpinion(String topic, String stance, double confidence, String rationale) void
        +addReflectionRecord(ReflectionRecord record) void
    }

    class Mood {
        -double valence
        -double energy
        -double trust
        -double curiosity
        -String statusSummary
        +applyDelta(double dV, double dE, double dT, double dC, String summary) void
        +relaxTowardNeutral() void
    }

    class Conversation {
        -String id
        -String title
        -String personaId
        -String activeProfileId
        -String activeModel
        -List~ChatMessage~ messages
        +addMessage(ChatMessage msg) void
        +removeLastAssistantMessage() boolean
    }

    class ChatMessage {
        -String id
        -Role role
        -String content
        -String reasoningContent
        -String modelName
        -long elapsedMs
    }

    class LLMProvider {
        <<interface>>
        +getId() String
        +getProfile() ProviderProfile
        +chat(ChatRequest req, StreamListener listener) StreamSession
        +listModels() List~String~
        +probeModelsAndHealth() ProviderProbeResult
    }

    class AbstractHttpProvider {
        <<abstract>>
        #ProviderProfile profile
        #KeyVaultService keyVaultService
        +chat(ChatRequest req, StreamListener listener) StreamSession
        #buildChatEndpointUri()* URI
        #buildHeaders(Optional~String~ apiKey)* Map
        #buildRequestBody(ChatRequest req)* String
        #parseStreamLine(String line, StreamListener l, StringBuilder acc)* boolean
    }

    class OpenAiCompatibleProvider
    class OllamaProvider
    class AnthropicProvider

    class ProviderFactory {
        +create(ProviderProfile profile, KeyVaultService vault)$ LLMProvider
    }

    class MemoryStore {
        <<interface>>
        +add(String personaId, MemoryEntry entry) void
        +all(String personaId) List~MemoryEntry~
        +update(String personaId, MemoryEntry updated) void
        +delete(String personaId, String entryId) void
    }

    class MemoryRetriever {
        <<interface>>
        +relevant(Persona persona, String query, int limit) List~MemoryEntry~
    }

    class HybridMemoryRetriever {
        -MemoryStore memoryStore
        +relevant(Persona persona, String query, int limit) List~MemoryEntry~
        +computeScore(MemoryEntry e, Set~String~ q, long nowMs) double
    }

    class ChatService {
        -ProviderRegistry providerRegistry
        -MemoryRetriever memoryRetriever
        -PersonaPromptBuilder promptBuilder
        -ReflectionService reflectionService
        +prepareContext(Conversation conv, String prompt) PreparedContext
        +sendMessage(...) StreamSession
        +triggerReflection(Conversation conv) CompletableFuture
    }

    class Tool {
        <<interface>>
        +getDefinition() ToolDefinition
        +execute(String argument) CompletableFuture~ToolResult~
    }

    class ToolRegistry {
        +getTool(String name) Optional~Tool~
        +buildToolsSystemInstruction() String
    }

    class SubagentTool
    class AgentTeamsTool

    Persona *-- "1" Mood : Composition
    Persona *-- "0..*" Opinion : Composition
    Persona *-- "0..*" Goal : Composition
    Persona *-- "0..*" ReflectionRecord : Composition
    Persona *-- "0..*" PersonaSnapshot : Composition
    Conversation *-- "0..*" ChatMessage : Composition
    Conversation --> "1" Persona : Association (personaId)

    LLMProvider <|.. AbstractHttpProvider
    AbstractHttpProvider <|-- OpenAiCompatibleProvider
    AbstractHttpProvider <|-- OllamaProvider
    AbstractHttpProvider <|-- AnthropicProvider
    ProviderFactory ..> LLMProvider : creates

    MemoryRetriever <|.. HybridMemoryRetriever
    HybridMemoryRetriever --> MemoryStore
    ChatService --> MemoryRetriever
    ChatService --> PersonaPromptBuilder
    ChatService --> LLMProvider
    ChatService --> ReflectionService

    Tool <|.. SubagentTool
    Tool <|.. AgentTeamsTool
    ToolRegistry o-- Tool : Aggregation
    SubagentTool --> LLMProvider
    AgentTeamsTool --> LLMProvider
```

---

## 3. Sıralama Diyagramı (Sequence Diagram — Canlı Beyin Nakli ve Otonom Araç Döngüsü)

![Sıralama Diyagramı](gorseller/uml-03-siralama-diyagrami.png)

```mermaid
sequenceDiagram
    actor U as Kullanıcı
    participant UI as ChatController & ChatPane
    participant CS as ChatService
    participant MR as HybridMemoryRetriever
    participant PB as PersonaPromptBuilder
    participant P as LLMProvider (Örn: Claude / Ollama)
    participant TE as ToolExecutionService

    U->>UI: Mesaj gönderir (örn: "Kodu analiz et")
    UI->>CS: sendMessage(conversation, userPrompt)
    CS->>MR: relevant(persona, userPrompt, maxMemories)
    MR-->>CS: En yüksek skorlu MemoryEntry listesi
    CS->>PB: buildSystemContext(persona, memories, userPrompt, isLocal)
    PB-->>CS: Derlenmiş <aegis_persona_matrix> + aktif Tool listesi
    CS->>P: chat(ChatRequest, StreamListener)
    P-->>UI: onReasoningToken(...) / onToken(...)
    Note over UI,P: Model yanıt içinde [TOOL_CALL: read_file | pom.xml] üretirse
    P-->>UI: onComplete(fullTextWithToolCall)
    UI->>TE: executeParsedCall(ptc)
    TE-->>UI: ToolResult (Doğrulanmış gerçek dosya/web çıktısı)
    UI->>CS: sendMessage(synthesisPrompt) (Sentez turu)
    P-->>UI: onComplete(finalSynthesizedAnswer)
    Note over U,P: Kullanıcı üst çubuktan modeli Ollama Qwen'e çevirir (Beyin Nakli)
    U->>UI: Yeni mesaj gönderir (Aynı Persona + Yeni LLMProvider)
    UI->>CS: prepareContext() -> Yeni beyin aynı Persona hafızasını devralır
```

---

## 4. Durum Diyagramı (State Machine Diagram — `Persona` Evrim Yaşam Döngüsü)

![Durum Diyagramı](gorseller/uml-04-durum-diyagrami.png)

```mermaid
stateDiagram-v2
    [*] --> Seeded : Varsayılan veya Yeni Persona Oluşturma
    Seeded --> ActiveContext : Sohbete Bağlanır (prepareContext)
    ActiveContext --> BrainSwapped : Model / Sağlayıcı Değişir (Beyin Nakli)
    BrainSwapped --> ActiveContext : Kimlik, Mood & Anılar Yeni Beyne Enjekte Edilir
    ActiveContext --> Reflecting : Oturum Sonu / /reflect Tetiklenir
    Reflecting --> SnapshotSaved : captureSnapshot() ile Güvenli Yedek Alınır
    SnapshotSaved --> Evolved : Mood + Opinion + MemoryStore Güncellenir (Gen +1)
    SnapshotSaved --> ActiveContext : Bozuk JSON Olursa Mevcut Durum Korunur
    Evolved --> ActiveContext : Yeni Turda Güncel Bilgi Kullanılır
    Evolved --> Restored : Durum Geri Yükleme (restoreSnapshot)
    Restored --> ActiveContext
```

---

## 5. Katman / Paket Mimarisi Diyagramı (Package Diagram)

![Paket Mimarisi Diyagramı](gorseller/uml-05-paket-mimarisi.png)

```mermaid
flowchart TB
    UI["ui (JavaFX Material You GUI, MarkdownRenderer, SettingsDialog, PersonaRoomPane)"]
    SRV["service (ChatService, KeyVaultService, ProviderRegistry, ContextCompressionService, ExportService, StatsService)"]
    PER["persona & memory (PersonaPromptBuilder, AutonomyPolicy, ReflectionService, PersonaPackService, HybridMemoryRetriever)"]
    TOOL["tool (ToolRegistry, ToolExecutionService, SubagentTool, AgentTeamsTool, Shell/Web/ReadFile)"]
    PROV["provider (LLMProvider, AbstractHttpProvider, OpenAiCompatible, Ollama, Anthropic, ThinkingTagDemuxer)"]
    MOD["model & storage & exception (Persona, Conversation, ProviderProfile, JsonRepositories, AegisException)"]

    UI --> SRV
    UI --> TOOL
    UI --> PER
    SRV --> PER
    SRV --> PROV
    TOOL --> PROV
    TOOL --> PER
    PER --> PROV
    SRV --> MOD
    PER --> MOD
    PROV --> MOD
    TOOL --> MOD
```
