# aegisAI Studio — CRC (Class-Responsibility-Collaborator) Kartları

Bu dokümanda **aegisAI Studio** projesinin tüm katmanlarındaki temel sınıf ve arayüzlerin **CRC Kartları** yer alır. Her kart, ilgili sınıfın kod tabanındaki gerçek sorumluluklarını ve doğrudan işbirliği yaptığı sınıfları listeler.

![aegisAI Studio CRC Kartları Matrisi](gorseller/crc-kartlari-semasi.png)

---

## 1. Domain ve Veri Modeli Katmanı (`com.aegissoft.aegisai.model`)

### CRC Kartı 1: `Persona`
| **Sınıf Adı:** `Persona` | **Tür:** Concrete Entity Class |
| :--- | :--- |
| **Sorumluluklar (Responsibilities)** | **İşbirlikçiler (Collaborators)** |
| - Kalıcı kimlik bilgilerini (`id`, `name`, `roleTitle`, `identityFrame`, `communicationStyle`) kapsüllemek ve doğrulamak | - `Mood` (1..1 Composition) |
| - Çekirdek değerleri (`coreValues`) ve evrim neslini (`evolutionGeneration`) korumak | - `Opinion` (0..* Composition) |
| - Görüş ekleme/güncelleme (`upsertOpinion`) ve yansıma kaydı ekleme (`addReflectionRecord`) işlemlerini yönetmek | - `Goal` (0..* Composition) |
| - Durum yedekleri için anlık kopyalar oluşturmak (`captureSnapshot`) ve geri yüklemek (`restoreSnapshot`) | - `ReflectionRecord` (0..* Composition) |
| - Dış listeleri `Collections.unmodifiableList()` ile mutasyona karşı korumak | - `PersonaSnapshot` (0..* Composition) |

### CRC Kartı 2: `Mood`
| **Sınıf Adı:** `Mood` | **Tür:** Value / Component Class |
| :--- | :--- |
| **Sorumluluklar (Responsibilities)** | **İşbirlikçiler (Collaborators)** |
| - 4 boyutlu bilişsel/duygusal durumu (`valence`, `energy`, `trust`, `curiosity`) tutmak | - `Persona` (Sahip Varlık) |
| - Değerleri `[0.0, 1.0]` aralığına sıkıştırarak (`clampUnit`) veri tutarlılığını garanti etmek | |
| - Oturum sonu değişimlerini (`applyDelta`) uygulamak ve nötr dengeye (`relaxTowardNeutral`) çekmek | |

### CRC Kartı 3: `Conversation` & `ChatMessage`
| **Sınıf Adı:** `Conversation` / `ChatMessage` | **Tür:** Aggregate Root & Entity |
| :--- | :--- |
| **Sorumluluklar (Responsibilities)** | **İşbirlikçiler (Collaborators)** |
| - Aktif oturumun `personaId`, `activeProfileId` ve `activeModel` bağlamını saklamak | - `ChatMessage` (0..* Composition) |
| - Mesaj ekleme, son asistan yanıtını silme (yeniden üretim için) ve güncellenme zamanını tutma | - `Persona` (Association via `personaId`) |
| - Her mesajda yazar kimliği, kullanılan model, geçen süre (`elapsedMs`) ve düşünce izini (`reasoningContent`) saklamak | - `Role` (`SYSTEM`, `USER`, `ASSISTANT`, `COUNCIL_MEMBER`) |

### CRC Kartı 4: `ProviderProfile`, `ProviderPreset`, `ChatRequest` & `AppSettings`
| **Sınıf Adı:** `ProviderProfile` / `ChatRequest` / `AppSettings` | **Tür:** Configuration & Immutable Request Builder |
| :--- | :--- |
| **Sorumluluklar (Responsibilities)** | **İşbirlikçiler (Collaborators)** |
| - 42 yerleşik sağlayıcı şablonunu (`ProviderPreset`) uç nokta URL, protokol ve ortam değişkenleriyle sağlamak | - `ProviderProtocol` |
| - Sıcaklık (`[0.0, 2.0]`), `maxTokens` ve zaman aşımı sınırlarını kapsüllemek | - `KeySourceType` |
| - `ChatRequest.builder()` ile çok parametreli ve değişmez (immutable) LLM istek nesnesi inşa etmek | - `ChatMessage` |
| - Uygulama geneli tema, sıkıştırma, eklenti ve güvenlik tercihlerini (`AppSettings`) doğrulamak | |

---

## 2. Polimorfik Sağlayıcı ("Beyin") Katmanı (`com.aegissoft.aegisai.provider`)

### CRC Kartı 5: `LLMProvider` (Arayüz) & `ProviderFactory`
| **Sınıf Adı:** `LLMProvider` / `ProviderFactory` | **Tür:** Strategy Interface & Factory |
| :--- | :--- |
| **Sorumluluklar (Responsibilities)** | **İşbirlikçiler (Collaborators)** |
| - Sağlayıcıdan bağımsız asenkron akış (`chat`), canlı model listeleme (`listModels`) ve sağlık testi (`probeModelsAndHealth`) sözleşmesini tanımlamak | - `ChatRequest`, `StreamListener`, `StreamSession` |
| - `ProviderProtocol` değerine göre doğru somut sağlayıcı sınıfını (`OpenAiCompatibleProvider`, `OllamaProvider`, `AnthropicProvider`) üretmek | - `ProviderProfile`, `KeyVaultService` |

### CRC Kartı 6: `AbstractHttpProvider`
| **Sınıf Adı:** `AbstractHttpProvider` | **Tür:** Abstract Base Class (Template Method) |
| :--- | :--- |
| **Sorumluluklar (Responsibilities)** | **İşbirlikçiler (Collaborators)** |
| - Java 21 Sanal İş Parçacıkları (`VIRTUAL_EXECUTOR`) ve paylaşımlı `HttpClient` havuzunu yönetmek | - `LLMProvider`, `KeyVaultService` |
| - HTTP 429/502/503/529 hatalarında `Retry-After` destekli akıllı yeniden deneme (backoff) yürütmek | - `StreamSession`, `ThinkingTagDemuxer` |
| - HTTP hata kodlarını özel istisna hiyerarşisine (`AuthException`, `RateLimitException`, `ConnectionException`) dönüştürmek | - `StreamListener` |
| - Alt sınıflara yalnızca protokol-özel `buildChatEndpointUri`, `buildHeaders`, `buildRequestBody`, `parseStreamLine` adımlarını bırakmak | |

### CRC Kartı 7: `OpenAiCompatibleProvider`, `OllamaProvider`, `AnthropicProvider`
| **Sınıf Adı:** Protokol Alt Sınıfları | **Tür:** Concrete Strategy / Subclasses |
| :--- | :--- |
| **Sorumluluklar (Responsibilities)** | **İşbirlikçiler (Collaborators)** |
| - **`OpenAiCompatibleProvider`:** `/chat/completions` JSON gövdesi, `Authorization: Bearer`, `data: {...}` SSE ayrıştırma ve `/models` (Gemini `/v1beta/models` dahil) keşfi | - `AbstractHttpProvider` |
| - **`OllamaProvider`:** `/api/chat` NDJSON akışı, `options` haritalaması ve `/api/tags` yerel model sorgulama | - `KeyVaultService` |
| - **`AnthropicProvider`:** `/v1/messages`, `x-api-key` + `anthropic-version`, `Role.SYSTEM` birleştirme ve `content_block_delta` SSE ayrıştırma | - `ChatRequest`, `StreamListener` |

### CRC Kartı 8: `ThinkingTagDemuxer` & `StreamSession`
| **Sınıf Adı:** `ThinkingTagDemuxer` / `StreamSession` | **Tür:** Stream Filter & Cancellation Handle |
| :--- | :--- |
| **Sorumluluklar (Responsibilities)** | **İşbirlikçiler (Collaborators)** |
| - Parçalı token akışında `<think>...</think>` bloklarını gerçek zamanlı ayıklayıp `onReasoningToken` kanalına aktarmak (kapanmamış blokları da temizlemek) | - `StreamListener` |
| - Aktif HTTP `InputStream` referansını tutarak `cancel()` çağrıldığında soket okumasını milisaniyeler içinde kesmek | - `CompletableFuture<Void>`, `Closeable` |

---

## 3. Hafıza, Persona ve Konsey Katmanı (`memory` & `persona`)

### CRC Kartı 9: `JsonMemoryStore` & `HybridMemoryRetriever`
| **Sınıf Adı:** `JsonMemoryStore` / `HybridMemoryRetriever` | **Tür:** Repository & Strategy Implementation |
| :--- | :--- |
| **Sorumluluklar (Responsibilities)** | **İşbirlikçiler (Collaborators)** |
| - Persona bazlı anıları bellek içi önbellek (`ConcurrentHashMap`) ve atomik JSON dosyalarıyla yönetmek, yinelenen anıları tekilleştirmek | - `MemoryStore`, `MemoryRetriever` |
| - Sorgu anında kelime/kök örtüşmesi (`2.2x`), etiket eşleşmesi (`1.6x`), önem ağırlığı (`1.1x`), üstel zaman aşımı (`0.45x`) ve sabitleme bonusunu (`+0.65`) hesaplayıp en alakalı anıları seçmek | - `MemoryEntry`, `Persona`, `AppPaths` |

### CRC Kartı 10: `PersonaPromptBuilder` & `AutonomyPolicy`
| **Sınıf Adı:** `PersonaPromptBuilder` / `AutonomyPolicy` | **Tür:** Context Compiler & Policy Guard |
| :--- | :--- |
| **Sorumluluklar (Responsibilities)** | **İşbirlikçiler (Collaborators)** |
| - Persona kimliği, `Mood`, `Opinion`, `Goal`, `USER.md`/`SOUL.md`, hafıza ve izinli araçları `<aegis_persona_matrix>` içine derlemek | - `Persona`, `MemoryEntry`, `ToolRegistry` |
| - Bulut sağlayıcılarda `USER_FACT` gizlilik maskelemesini (`maskPersonalFactsForCloud`) uygulamak | - `WorkspaceIdentityService`, `AppSettings` |
| - Kullanıcının mimari/güvenlik ilkelerini ihlal eden taleplerini tespit edip yapıcı teknik itiraz direktifi üretmek | - `AutonomyPolicy` |

### CRC Kartı 11: `ReflectionService`, `PersonaPackService` & `PersonaRoomService`
| **Sınıf Adı:** Yansıma, Kapsül & Konsey Servisleri | **Tür:** Domain Services |
| :--- | :--- |
| **Sorumluluklar (Responsibilities)** | **İşbirlikçiler (Collaborators)** |
| - **`ReflectionService`:** Oturum dökümünü kırpıp LLM'e analiz ettirmek, öncesinde `PersonaSnapshot` alıp bozuk JSON'a karşı güvenli biçimde anı/görüş/ruh hali güncellemek | - `Persona`, `MemoryStore`, `Repository<Persona, String>`, `LLMProvider` |
| - **`PersonaPackService`:** Personayı ve anılarını anahtarsız `.aegis` kapsülüne dönüştürmek ve tam içerik SHA-256 özetini doğrulamak | - `Persona`, `MemoryStore` |
| - **`PersonaRoomService`:** Çoklu Persona Konsey Odasında katılımcı kadrosu farkındalığıyla tur yönetimi ve moderatör sentezi yürütmek | - `MemoryRetriever`, `PersonaPromptBuilder`, `LLMProvider` |

---

## 4. Uygulama Servisleri, Güvenlik & Depolama Katmanı (`service` & `storage`)

### CRC Kartı 12: `ChatService` & `ContextCompressionService`
| **Sınıf Adı:** `ChatService` / `ContextCompressionService` | **Tür:** Application Orchestrators |
| :--- | :--- |
| **Sorumluluklar (Responsibilities)** | **İşbirlikçiler (Collaborators)** |
| - `prepareContext()` ile aktif `Persona` ve seçili `LLMProvider` arasında çalışma zamanı Beyin Nakli köprüsü kurmak | - `ProviderRegistry`, `PersonaPromptBuilder`, `MemoryRetriever` |
| - Kullanıcı ve asistan mesajlarını sohbete kaydedip akışı koordine etmek | - `Repository<Conversation, String>`, `ReflectionService` |
| - Mesaj/token eşikleri aşıldığında eski turları semantik özet matrisine sıkıştırıp kritik teknik gerçekleri kalıcı hafızaya aktarmak | - `MemoryStore`, `JsonConversationRepository`, `AppSettings` |

### CRC Kartı 13: `KeyVaultService` & `ProviderRegistry`
| **Sınıf Adı:** `KeyVaultService` / `ProviderRegistry` | **Tür:** Security Vault & Registry |
| :--- | :--- |
| **Sorumluluklar (Responsibilities)** | **İşbirlikçiler (Collaborators)** |
| - API anahtarlarını `AES/GCM/NoPadding` (256-bit) + `PBKDF2WithHmacSHA256` (65.536 iterasyon) ile `~/.aegisai/vault.enc` dosyasında şifrelemek ve ana parola döndürmek | - `AppPaths`, `ProviderProfile` |
| - `.env` ve OS ortam değişkenlerini otomatik çözmek, `preferVaultOverEnv` öncelik kuralını uygulamak ve loglarda sır maskelemek | - `ProviderFactory` |
| - Tüm profilleri bellekte indeksleyip istenen `LLMProvider` ve yedek (`fallback`) sağlayıcıyı döndürmek | - `Repository<ProviderProfile, String>` |

### CRC Kartı 14: `WorkspaceIdentityService`, `ExportService`, `StatsService` & `Repository<T, ID>`
| **Sınıf Adı:** Kimlik, Dışa Aktarım, Telemetri & Depolama | **Tür:** Services & Generic Repositories |
| :--- | :--- |
| **Sorumluluklar (Responsibilities)** | **İşbirlikçiler (Collaborators)** |
| - `USER.md` ve `SOUL.md` dosyalarını atomik olarak yönetmek ve öğrenilen gerçekleri tekilleştirerek işlemek | - `AppPaths`, `AppSettings` |
| - 70+ dilde ekli kaynak kodları güvenli okumak ve sohbetleri Markdown/JSON olarak dışa aktarmak | - `Conversation`, `ChatMessage` |
| - Sağlayıcı bazlı yanıt sayısı, ortalama gecikme ve token hacmi istatistiklerini hesaplamak | - `JsonConversationRepository`, `JsonPersonaRepository`, `JsonProfileRepository`, `JsonSettingsRepository` |

---

## 5. Otonom Araç & Ajan Delegasyon Katmanı (`com.aegissoft.aegisai.tool`)

### CRC Kartı 15: `Tool` (Arayüz), `ToolRegistry` & `ToolExecutionService`
| **Sınıf Adı:** `Tool` / `ToolRegistry` / `ToolExecutionService` | **Tür:** Plugin Registry & Parser/Executor |
| :--- | :--- |
| **Sorumluluklar (Responsibilities)** | **İşbirlikçiler (Collaborators)** |
| - `AppSettings` eklenti izinlerine göre aktif araçları kayıt altına almak ve modele dinamik araç yönergesi üretmek | - `AppSettings`, `AppPaths`, `MemoryStore` |
| - Model çıktısındaki `[TOOL_CALL: ...]` / XML / JSON / kod bloğu biçimindeki araç çağrılarını ayrıştırıp çalıştırmak | - `CalculatorTool`, `WebSearchTool`, `ReadFileTool`, `WorkspaceSearchTool`, `ShellCommandTool`, `SystemInfoTool`, `SessionSearchTool`, `MemoryInspectorTool`, `SubagentTool`, `AgentTeamsTool` |

### CRC Kartı 16: `SubagentTool` & `AgentTeamsTool`
| **Sınıf Adı:** `SubagentTool` / `AgentTeamsTool` | **Tür:** Real Multi-Agent Tool Executors |
| :--- | :--- |
| **Sorumluluklar (Responsibilities)** | **İşbirlikçiler (Collaborators)** |
| - Hedef `Persona` kimliğini ve anılarını yükleyip aktif `LLMProvider` üzerinden gerçek alt ajan analizi yürütmek | - `LLMProvider`, `Repository<Persona, String>` |
| - Çoklu uzman personaları paralel sanal iş parçacıklarında çalıştırıp gerçek çoklu-perspektif konsensüs raporu üretmek | - `MemoryRetriever`, `PersonaPromptBuilder` |

---

## 6. JavaFX Material You Arayüz Katmanı (`com.aegissoft.aegisai.ui`)

### CRC Kartı 17: `App`, `MainView`, `ChatController` & `WindowChromeHelper`
| **Sınıf Adı:** `App` / `MainView` / `ChatController` / `WindowChromeHelper` | **Tür:** MVC/MVVM Controller & Root Shell |
| :--- | :--- |
| **Sorumluluklar (Responsibilities)** | **İşbirlikçiler (Collaborators)** |
| - Çerçevesiz (`StageStyle.UNDECORATED`) pencere, özel başlık çubuğu, 8 yönlü boyutlandırma ve klavye kısayollarını yönetmek | - `SidebarPane`, `ChatPane`, `InnerVoicePane` |
| - Kullanıcı mesajı, çoklu-adımlı araç döngüsü (`MAX_TOOL_HOPS`), otomatik yedek beyin (`Auto Fallback`), otomatik sıkıştırma ve yansıma akışlarını orkestre etmek | - `ChatService`, `ToolExecutionService`, `ContextCompressionService` |

### CRC Kartı 18: `ChatPane`, `MessageCell`, `MarkdownRenderer`, `InnerVoicePane`, `PersonaRoomPane`, `SettingsDialog`
| **Sınıf Adı:** Görünüm Bileşenleri | **Tür:** JavaFX View Components |
| :--- | :--- |
| **Sorumluluklar (Responsibilities)** | **İşbirlikçiler (Collaborators)** |
| - **`ChatPane` & `MessageCell`:** Otomatik büyüyen mesaj girişi, `/` slash menüsü, sürükle-bırak dosya ekleme, throttle'lı akış render'ı ve akıllı en-alta-kaydırma kilidi | - `MessageViewModel`, `MarkdownRenderer`, `SlashCommandPopup`, `MotionEngine` |
| - **`InnerVoicePane`:** Canlı `Mood` çubukları, `Opinion` ve `MemoryEntry` CRUD, yansıma günlüğü, `PersonaSnapshot` geri yükleme ve derlenen sistem bağlamı önizlemesi | - `Persona`, `MemoryStore`, `StatsService` |
| - **`PersonaRoomPane` & `SettingsDialog`:** 3 koltuklu Konsey Odası (ve sohbete aktarım), 8 kategorili Ayarlar Merkezi, Persona Stüdyosu ve AES Kasa Parolası yönetimi | - `PersonaRoomService`, `SettingsDialog`, `ThemeManager`, `MaterialDialog`, `CommandPaletteDialog` |
