# aegisAI Studio — Öğretim Üyesi / Jüri Savunma Kılavuzu (Soru & Cevap)

Bu kılavuz, proje sunumu sırasında gelebilecek **"Bu projeye neden ihtiyaç duyulur?"**, **"Mevcut AI araçlarından farkı nedir?"** ve **"OOP / Mimari prensiplerini nasıl uyguladınız?"** sorularına kod tabanından somut sınıf ve metot adlarıyla yanıt vermeniz için hazırlanmıştır.

---

## Bölüm 1: "Bu Projeye Neden İhtiyaç Duyulur? Farkları Neler?"

### Soru 1: "Zaten ChatGPT, Claude, OpenWebUI veya LM Studio var. Bu uygulamaya neden ihtiyaç duyulur?"
> **Yanıt:**
> "Mevcut yapay zeka istemcilerinin neredeyse tamamı model merkezlidir. Bir sohbete başladığınızda asistanın hafızası, üslubu ve çalışma bağlamı seçtiğiniz tek modele veya bulut hesabına bağlı kalır. Model değiştirdiğinizde ya da internet kesilip yerel modele (Ollama/LM Studio) geçtiğinizde karşınızdaki asistan önceki bağlamı kaybeder.
>
> **aegisAI Studio** burada persona merkezli bir ayrım kurar: **'Kişi Kalır, Model Değişir.'**
> - Bizde model yalnızca değiştirilebilir bir **'Beyin' (`LLMProvider`)**, kalıcı muhatap ise diskinizde yaşayan, hafızası, ruh hali (`Mood`), konu bazlı görüşleri (`Opinion`), hedefleri ve günlüğü bulunan **`Persona`** nesnesidir.
> - Sohbetin ortasında buluttaki Claude veya OpenAI modelinden bilgisayarınızdaki yerel Qwen modeline geçseniz bile (`Live Brain Transplant`), `PersonaPromptBuilder` ve `HybridMemoryRetriever` personanın tüm birikimini yeni modele aktarır."

### Soru 2: "Bu uygulamayı diğerlerinden ayıran en somut 5 teknik fark nedir?"
1. **Canlı Beyin Nakli ve Otomatik Yedek Beyin:** 42 küresel ve yerel sağlayıcı arasında tek tıkla geçiş yapılır. HTTP 429 kota hatasında veya kesintide sistem sohbeti kesmeden sıradaki hazır sağlayıcıya devreder.
2. **Çoklu Persona Konsey Odası (`PersonaRoomPane`):** Tek bir modele soru sormak yerine, aynı odaya 3 farklı uzman persona (`aegis`, `Prof. Ada`, `Sentinel`) ve 3 farklı model/sağlayıcı yerleştirip birbirinin yanıtını okuyarak tartışmalarını ve moderatör özeti üretmelerini sağlayabiliriz.
3. **Yapıcı Teknik İtiraz (`AutonomyPolicy`) ve Oturum Sonu Güncelleme (`ReflectionService`):** Standart asistanlar kullanıcının her hatalı isteğini onaylama eğilimindedir. Buradaki persona ise çekirdek değerleriyle çelişen durumlarda gerekçeli teknik itiraz üretir; her oturum sonunda kendi günlüğünü yazıp hafızasını (`MemoryStore`) günceller ve `PersonaSnapshot` ile önceki durumlara geri dönüş sunar.
4. **Yerel Kasa Güvenliği (`KeyVaultService` ve `PersonaPackService`):** API anahtarları diskte **AES-256-GCM + PBKDF2WithHmacSHA256** ile şifrelenir ve ana parola değiştirilebilir. Bulut modellere giderken kişisel `USER_FACT` anıları maskelenebilir. Personalar anahtarsız ve tam içerik **SHA-256** doğrulamalı `.aegis` kapsülleri olarak paylaşılabilir.
5. **Gerçek Çoklu Araç ve Ajan Delegasyonu:** `SubagentTool` ve `AgentTeamsTool` sabit veya sahte çıktı döndürmez; gerçekten hedef Persona'nın kimliğiyle aktif `LLMProvider` üzerinden paralel alt analiz yürütür. `WebSearchTool` SSRF korumalı, `ReadFileTool` symlink ve gizli dosya korumalı, `ShellCommandTool` ise kilitlenmesiz zaman aşımı korumalıdır.

---

## Bölüm 2: Nesne Tabanlı Programlama (NTP / OOP) ve Tasarım Kalıpları Soruları

### Soru 3: "Kalıtım ve Çok Biçimliliği (Polymorphism) nasıl uyguladınız? Neden her sağlayıcı için ayrı sınıf açmadınız?"
> **Yanıt:**
> "OOP tasarımında yalnızca URL veya model adı değiştiğinde yeni alt sınıf üretmek *Taxonomania* (gereksiz sınıf patlaması) hatasıdır. OpenAI, DeepSeek, Groq, OpenRouter, NVIDIA NIM ve LM Studio aynı `/v1/chat/completions` JSON/SSE protokolünü konuşur. Bu yüzden onları veri katmanında `ProviderPreset` enum'uyla tanımlayıp tek `OpenAiCompatibleProvider` sınıfında topladık.
>
> Polimorfizmi ise yalnızca **tel protokolü ve akış ayrıştırma davranışı** gerçekten değiştiğinde kurduk:
> - `AbstractHttpProvider` ortak HTTP bağlantı havuzu, `Retry-After` destekli yeniden deneme, hata sınıflandırma (`AuthException`, `RateLimitException`, `ConnectionException`) ve sanal iş parçacığı yönetimini üstlenir (**Template Method**).
> - `OpenAiCompatibleProvider` (`data: {...}` SSE), `OllamaProvider` (NDJSON + `/api/tags`) ve `AnthropicProvider` (`x-api-key` + `content_block_delta` SSE) yalnızca kendi protokol adımlarını ezer."

### Soru 4: "Composition (Bileşim) ve Association (İlişkilendirme) farkını projenizde nasıl gösterdiniz?"
> **Yanıt:**
> - **Bileşim (Composition — Kuvvetli Sahiplik):** `Conversation` nesnesi `List<ChatMessage>`'a sahiptir; sohbet silindiğinde mesajlar da yok olur. Benzer şekilde `Persona` da `Mood`, `Opinion`, `Goal`, `ReflectionRecord` ve `PersonaSnapshot` nesnelerinin yaşam döngüsünü sahiplenir.
> - **İlişkilendirme (Association — Gevşek Bağ):** `Conversation`, `Persona`'yı yalnızca `personaId` üzerinden referanslar. Bir sohbet silinse bile `Persona` ve `MemoryStore` içindeki anıları diskte yaşamaya devam eder. `Persona` ile `LLMProvider` arasında da sabit bir bağ yoktur; çalışma zamanında `ChatService` tarafından eşleştirilirler."

### Soru 5: "Kapsülleme (Encapsulation) için somut örnek verebilir misiniz?"
> **Yanıt:**
> "Domain sınıflarımızın tamamında alanlar `private` tanımlıdır. Örneğin `Mood` sınıfı `valence`, `energy`, `trust` ve `curiosity` değerlerini `[0.0, 1.0]` aralığına sıkıştırır (`clampUnit`). `ProviderProfile` geçersiz sıcaklık değerlerinde (`< 0` veya `> 2`) `IllegalArgumentException` fırlatır. `Persona` sınıfı ise `getCoreValues()`, `getOpinions()` ve `getSnapshots()` gibi getter metotlarında `Collections.unmodifiableList()` dönerek dışarıdan kontrolsüz liste mutasyonunu engeller."

### Soru 6: "Projede hangi GoF Tasarım Kalıplarını kullandınız?"
1. **Strategy:** `LLMProvider` (farklı beyin protokolleri) ve `MemoryRetriever` → `HybridMemoryRetriever` (hibrit anı puanlama stratejisi).
2. **Template Method:** `AbstractHttpProvider.chat()` ortak HTTP/akış iskeletini sabit tutup protokol adımlarını alt sınıflara bırakır.
3. **Factory:** `ProviderFactory.create(profile, keyVault)` `ProviderProtocol` değerine göre doğru somut sağlayıcıyı üretir.
4. **Builder:** `ChatRequest.builder()` ile çok parametreli ve değişmez istek nesnesi oluşturulur.
5. **Observer:** `StreamListener` (`onToken`, `onReasoningToken`, `onComplete`, `onError`) arka plan akış olaylarını `Platform.runLater` ile JavaFX arayüzüne iletir.
6. **Repository:** `Repository<T, ID>` genel arayüzü üzerinden `JsonConversationRepository`, `JsonPersonaRepository` ve `JsonProfileRepository` disk kalıcılığını soyutlar.

---

## Bölüm 3: Teknik Dayanıklılık, Performans ve Güvenlik Soruları

### Soru 7: "Arayüz streaming sırasında donuyor mu? Durdur butonuna basınca ağ bağlantısı gerçekten kesiliyor mu?"
> **Yanıt:**
> "Ağ istekleri Java 21 Sanal İş Parçacıkları (`Executors.newVirtualThreadPerTaskExecutor()`) üzerinde çalışır. Arayüz güncellemeleri `Platform.runLater` ile JavaFX thread'ine aktarılır ve `MessageCell` 75 ms'lik `PauseTransition` biriktirme + içerik fark kontrolü sayesinde gereksiz Markdown yeniden çizimini önler.
>
> `Durdur` butonuna basıldığında yalnızca `Future.cancel()` çağırmak bloklanan soket okumasını hemen kesmez; bu nedenle `StreamSession` aktif `InputStream` referansını tutar ve `cancel()` çağrısında `inputStream.close()` ile soketi milisaniyeler içinde kapatır."

### Soru 8: "Küçük yerel modeller Reflection sırasında bozuk JSON üretirse ne olur?"
> **Yanıt:**
> "`ReflectionService.parseAndApplyReflectionSafely()` önce olası Markdown kod çitlerini temizler, uzun sohbetlerde dökümü son 14.000 karakterlik pencerede kırpar ve güncellemeden önce `persona.captureSnapshot()` ile yedek alır. JSON ayrıştırılamazsa istisna yakalanır, `Optional.empty()` döner ve mevcut persona verisi bozulmaz. Bu davranış `PersonaBrainTransplantAndMemoryTest` içinde otomatik testle doğrulanmıştır."

### Soru 9: "Projenin test edilebilirliğini nasıl sağladınız?"
> **Yanıt:**
> "HTTP katmanını `com.sun.net.httpserver.HttpServer` ile gerçek yerel test sunucuları kurarak, disk katmanını ise JUnit 5 `@TempDir` geçici dizinleriyle izole ederek test ettik. Toplam **60 JUnit 5 birim ve entegrasyon testi** (`.\mvnw.cmd clean test`) hatasız geçmektedir."
