# aegisAI Studio — NTP Akademik Savunma ve CRC Rehberi (Defense Playbook)

Bu doküman, **Nesne Tabanlı Programlama (NTP / OOP)** jürisi önünde **aegisAI Studio** projesini savunurken kullanılabilecek **CRC (Class-Responsibility-Collaborator)** kartlarını, **SOLID** prensiplerini, **GoF Tasarım Kalıplarını** ve olası jüri sorularına verilecek kanıta dayalı yanıtları içerir.

---

## 1. Projenin Çekirdek Tezi: "Kişi Kalır, Model Değişir" (Persistent Persona & Brain Transplant)

Sıradan yapay zeka istemcilerinde "Persona" yalnızca modele gönderilen geçici bir `String systemPrompt` değeridir; model değiştirildiğinde veya uygulama kapatıldığında tüm bilişsel durum sıfırlanır.

**aegisAI Studio**'da ise:
1. **`Persona` (Kişi / Kalıcı Profil):** Yerel diskte (`~/.aegisai/personas/`) saklanan, kendine ait **Kimlik Çerçevesine (`identityFrame`)**, **Temel İlkelerine (`coreValues`)**, **Duygu Durumu (`Mood`)**, **Görüşlerine (`List<Opinion>`)**, **Hedeflerine (`List<Goal>`)**, **Yansıma Günlüğüne (`List<ReflectionRecord>`)**, **Durum Yedeklerine (`List<PersonaSnapshot>`)** ve önbellekli **Uzun Süreli Hafıza Deposuna (`MemoryStore`)** sahiptir (`aegis`, `Prof. Ada`, `Sentinel`, `Hermes Polymath`).
2. **`LLMProvider` (Beyin / Çıkarım Motoru):** Yalnızca kendisine verilen `ChatRequest` nesnesini ağ protokolü üzerinden işleyen, istendiği anda değiştirilebilen (**Beyin Nakli / Brain Transplant**) soyut bir arayüzdür.
3. **`PersonaPromptBuilder` (Beyin Nakli Köprüsü):** Kullanıcı mesaj gönderdiği anda `Persona`'nın o anki kimliğini, `Mood` vektörünü, konuyla ilgili `Opinion`larını, `ToolRegistry` üzerinden yalnızca izinli araçları ve `HybridMemoryRetriever` tarafından seçilen en alakalı anıları birleştirerek modelden bağımsız bir bilişsel bağlam inşa eder. Böylece sohbetin ortasında **Claude Sonnet 4**'ten yerel **Qwen (Ollama / LM Studio)** modeline geçildiğinde bile **Kişi (Persona) aynı kalır**.

---

## 2. OOP 4 Temel Sütununun Kod Tabanındaki Kanıtları

| OOP İlkesi | Uygulandığı Sınıflar | Jüriye Gösterilecek Somut Kanıt |
| :--- | :--- | :--- |
| **1. Kapsülleme (Encapsulation)** | `Mood`, `ProviderProfile`, `Goal`, `MemoryEntry` | Tüm alanlar `private` tanımlanmıştır. `Mood.setValence()` değerleri `[0.0, 1.0]` aralığına sıkıştırır (`clampUnit`). `ProviderProfile.setTemperature()` `[0.0, 2.0]` dışındaki değerlerde `IllegalArgumentException` fırlatır. Koleksiyonlar `Collections.unmodifiableList()` ile dış mutasyona kapatılmıştır. |
| **2. Soyutlama (Abstraction)** | `LLMProvider`, `MemoryStore`, `MemoryRetriever`, `Repository<T, ID>`, `StreamListener` | `ChatService` hiçbir zaman HTTP başlıklarını, SSE formatını veya JSON dosya yollarını bilmez; yalnızca bu 5 soyut arayüz üzerinden konuşur. |
| **3. Kalıtım (Inheritance)** | `AbstractHttpProvider` $\rightarrow$ `OpenAiCompatibleProvider`, `OllamaProvider`, `AnthropicProvider` ve `AegisException` hiyerarşisi | Ortak HTTP bağlantı havuzu, zaman aşımı, hata sınıflandırması (`401` $\rightarrow$ `AuthException`, `429` $\rightarrow$ `RateLimitException`) ve akış iptali `AbstractHttpProvider` içinde toplanmıştır (**Template Method Pattern**). Alt sınıflar yalnızca protokole özgü `buildHttpRequest()` ve `parseStreamLine()` metotlarını ezer. |
| **4. Çok Biçimlilik (Polymorphism)** | `OpenAiCompatibleProvider` (`data: {...}` SSE), `OllamaProvider` (NDJSON), `AnthropicProvider` (`content_block_delta` SSE) | **Sahte kalıtım tuzağına düşülmemiştir:** `LMStudioProvider` ve `OpenAiProvider` ayrı sınıflar olarak yazılmamıştır çünkü ikisi de aynı protokolü konuşur (`ProviderPreset` ile ayrılırlar). Gerçek polimorfizm, tel protokolü ve akış ayrıştırma davranışı değiştiğinde (`parseStreamLine`) ortaya çıkar. |

---

## 3. İlişki Türleri: Composition vs. Aggregation vs. Association

1. **Bileşim (Composition — Kuvvetli Sahiplik):**
   - `Conversation` $\leftrightarrow$ `List<ChatMessage>`: Mesajlar yalnızca ait oldukları sohbetin parçasıdır; `Conversation` silindiğinde mesajları da silinir.
   - `Persona` $\leftrightarrow$ `Mood`, `Opinion`, `Goal`, `ReflectionRecord`, `PersonaSnapshot`: Bu bilişsel bileşenler `Persona`'nın içsel varlığını oluşturur.
2. **İlişkilendirme / Gevşek Bağ (Association):**
   - `Conversation` $\rightarrow$ `Persona` (`personaId` üzerinden): Bir sohbet silinse bile `Persona` ve onun `MemoryStore` içindeki anıları **yaşamaya devam eder**.
   - `Persona` $\leftrightarrow$ `LLMProvider`: Aralarında kalıcı bağımlılık yoktur; `ChatService` çalışma zamanında herhangi bir `Persona`'yı herhangi bir `LLMProvider` ile eşleştirebilir.

---

## 4. Kullanılan GoF Tasarım Kalıpları (Design Patterns)

1. **Strategy Pattern:** `LLMProvider` ve `MemoryRetriever` (`HybridMemoryRetriever`).
2. **Template Method Pattern:** `AbstractHttpProvider.chat()` iskeleti sabit tutarken `buildHttpRequest()` ve `parseStreamLine()` adımlarını alt sınıflara bırakır.
3. **Factory Pattern:** `ProviderFactory.create(profile, keyVault)` — `ProviderProtocol` enum değerine göre doğru somut sağlayıcıyı üretir.
4. **Builder Pattern:** `ChatRequest.builder()` — çok parametreli ve değişmez (immutable) istek nesnesini güvenli biçimde inşa eder.
5. **Observer Pattern:** `StreamListener` (`onToken`, `onReasoningToken`, `onComplete`, `onError`) — arka plan ağ thread'inden gelen tokenları `Platform.runLater` ile JavaFX UI bileşenlerine aktarır.
6. **Repository Pattern:** `Repository<T, ID>` (`JsonConversationRepository`, `JsonPersonaRepository`, `JsonProfileRepository`).

---

## 5. Olası Jüri Soruları ve Yanıt Anahtarı

### Soru 1: "Neden `OpenAiProvider`, `DeepSeekProvider`, `GroqProvider`, `LMStudioProvider` diye 10 ayrı sınıf açmadınız?"
> **Yanıt:** "Hocam, Nesne Tabanlı Programlamada alt sınıf (subclass) yalnızca **davranış (behavior)** değiştiğinde oluşturulmalıdır; yalnızca URL veya model adı değiştiğinde sınıf açmak literatürde *Taxonomania (Sahte Kalıtım)* anti-pattern'idir. OpenAI, DeepSeek, Groq, Nous Hermes ve LM Studio birebir aynı `/v1/chat/completions` JSON + SSE protokolünü konuşur; bu yüzden onlar veri katmanında `ProviderPreset` olarak modellenmiş ve `OpenAiCompatibleProvider` tarafından işlenmiştir. Buna karşılık **Ollama** (`NDJSON` satır akışı) ve **Anthropic** (`x-api-key` + `event: content_block_delta`) farklı ağ protokolleri konuştuğu için ayrı alt sınıflardır. Böylece kodumuzdaki her alt sınıf %100 gerçek polimorfik davranış farkına sahiptir."

### Soru 2: "Sohbet akarken 'Durdur' (Stop) butonuna basıldığında arka plandaki HTTP bağlantısı gerçekten kesiliyor mu?"
> **Yanıt:** "Evet hocam. Java'da `CompletableFuture.cancel(true)` tek başına bloklanan ağ akışını kesmeye yetmez. Bu yüzden `StreamSession` sınıfımız hem `AtomicBoolean cancelled` bayrağını tutar hem de aktif HTTP yanıtının `InputStream` referansını saklar. Kullanıcı `Durdur` butonuna bastığında `StreamSession.cancel()` doğrudan `inputStream.close()` çağrısı yaparak soket okumasını milisaniyeler içinde sonlandırır."

### Soru 3: "Kullandığınız küçük bir yerel model oturum sonu yansımasında (Reflection) bozuk JSON üretirse uygulama çöker mi?"
> **Yanıt:** "Hayır hocam. `ReflectionService.parseAndApplyReflectionSafely()` metodumuz önce model çıktısındaki olası Markdown kod bloklarını (` ```json `) temizler, ardından alanı doğrular ve değişiklikleri uygulamadan önce `persona.captureSnapshot()` ile otomatik yedek alır. Eğer JSON bozuksa istisnayı güvenli biçimde yakalar, `Optional.empty()` döner ve mevcut `Persona` ya da `MemoryStore` verisini asla bozmaz. Bunu `PersonaBrainTransplantAndMemoryTest` birim testimizde doğrudan kanıtladık."
