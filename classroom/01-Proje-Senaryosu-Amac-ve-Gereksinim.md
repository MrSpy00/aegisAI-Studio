# aegisAI Studio — Proje Senaryosu, Gereksinim Analizi, Amaç ve Hedefler

**Proje Adı:** aegisAI Studio
**Teknoloji Yığını:** Java 21 (Virtual Threads, Records, Pattern Matching), JavaFX 21 (Material You / M3 GUI), Maven, Gson, JUnit 5
**Çekirdek Mimari Tezi:** "Kişi Kalır, Model Değişir" (Kalıcı Persona Varlığı ve Değiştirilebilir LLM Beyni)

### Uygulama Arayüzü Önizlemeleri

![aegisAI Studio Midnight Lavender Karşılama Ekranı](gorseller/uygulama-karsilama-lavender.png)

![aegisAI Studio Crimson Kraken Koyu Tema Ana Ekran](gorseller/uygulama-ana-ekran-koyu.png)

![aegisAI Studio Alabaster Monet Açık Tema Ana Ekran](gorseller/uygulama-ana-ekran-acik.png)

![aegisAI Studio Çoklu Persona Konsey Odası ve Persona Stüdyosu](gorseller/uygulama-konsey-odasi.png)

---

## 1. Tam Proje Senaryosu

### 1.1 Gerçek Dünya Problem Bağlamı
Bir yazılım geliştirici, güvenlik araştırmacısı veya öğrenci günlük işlerinde birden fazla yapay zeka modeliyle çalışır:
- Karmaşık mimari tasarım ve kod incelemesi için büyük bulut modellerine (**Claude Sonnet 4**, **DeepSeek**, **OpenAI GPT-4.1**, **Google Gemini 2.5 Pro**),
- Hızlı soru-cevap ve düşük gecikme için hızlandırılmış uç noktalara (**Groq LPU**, **Cerebras**, **NVIDIA NIM**),
- Gizli kaynak kodlar, kişisel proje verileri veya çevrimdışı çalışma gerektiğinde ise yerel GPU sunucularına (**Ollama**, **LM Studio**, **vLLM**, **llama.cpp**) geçer.

Standart masaüstü ve web tabanlı yapay zeka istemcilerinde (ChatGPT Web, Claude Desktop veya klasik API arayüzleri gibi) kullanıcının konuştuğu asistan kimliği ile çıkarım motoru tek bir oturuma bağlıdır. Buluttan yerele geçildiğinde, yeni sohbet açıldığında veya API limiti dolduğunda:
1. O ana kadar oluşan kullanıcı tercihleri, teknik kararlar ve çalışma bağlamı sıfırlanır.
2. Asistan yalnızca geçici bir `systemPrompt` metninden ibaret kaldığı için tutarlı bir duruş, zamanla güncellenen görüşler veya uzun süreli hafıza taşıyamaz.
3. Farklı modellerin birbirinin yanıtını görerek aynı konu üzerinde tartışması ve ortak özet çıkarması mümkün olmaz.
4. API anahtarları sıklıkla düz metin yapılandırma dosyalarında tutulduğundan sızıntı riski oluşur.

### 1.2 aegisAI Studio Kullanım Akışı
1. **Kimlik ve Sağlayıcı Seçimi:** Kullanıcı uygulamayı açtığında yerel diskinde (`~/.aegisai/`) kayıtlı duran `Persona` profillerinden birini seçer (`aegis`, akademik mentor `Prof. Ada`, kod denetçisi `Sentinel`, araştırma danışmanı `Hermes Polymath` veya Persona Stüdyosunda oluşturulan özel bir profil). Üst çubuktan ise kullanmak istediği **Sağlayıcıyı** (`OpenRouter`, `Anthropic`, `Ollama`, `LM Studio` vb.) ve **Modeli** seçer.
2. **Hibrit Hafıza ve Bağlam Derleme:** Kullanıcı mesaj gönderdiğinde (`ChatController` → `ChatService`), `HybridMemoryRetriever` personanın hafıza deposundan (`JsonMemoryStore`) soruyla ilgili anıları puanlayıp getirir. `PersonaPromptBuilder`, personanın kimliğini (`identityFrame`), temel ilkelerini (`coreValues`), duygu durumunu (`Mood`), konuyla ilgili görüşlerini (`Opinion`), aktif hedeflerini (`Goal`), `USER.md`/`SOUL.md` notlarını ve izinli sistem araçlarını (`ToolRegistry`) modelden bağımsız bir `<aegis_persona_matrix>` bloğunda birleştirir.
3. **Canlı Akış, Düşünce Ayrıştırma ve Araç Kullanımı:** Seçilen `LLMProvider` (`OpenAiCompatibleProvider`, `OllamaProvider`, `AnthropicProvider`), Java 21 sanal iş parçacıkları (Virtual Threads) üzerinde arayüzü kilitlemeden akışı başlatır. `ThinkingTagDemuxer`, `<think>...</think>` bloklarını ana cevaptan ayırarak açılır-kapanır "Düşünce Süreci" kartına taşır. Model ek veri gerektirdiğinde (`web_search`, `read_file`, `workspace_search`, `shell_exec`, `calculator`, `system_info`, `session_search`, `memory_inspector`, `subagent_call`, `agent_teams`), `ToolExecutionService` aracı çalıştırır ve sonucu tek mesaj balonunda derler.
4. **Sohbet Ortasında Canlı Beyin Nakli (*Live Brain Transplant*):** Bulut kotası dolduğunda veya gizli bir kod paylaşılacağı zaman kullanıcı tek tıkla yerel **Ollama / LM Studio** modeline geçer (ya da HTTP 429/5xx hatasında `Auto Fallback` özelliği sıradaki hazır sağlayıcıya geçirir). Yeni model aynı `Persona` hafızasını, görüşlerini ve `Mood` durumunu devralarak sohbete devam eder.
5. **Oturum Sonu Yansıma ve Geçmiş Duruma Dönüş (`Snapshot`):** Oturum sonunda `ReflectionService` arka planda sohbeti inceleyip yeni anılar çıkarır, görüş güven skorlarını günceller, `Mood` değerlerini ayarlar ve günlüğe özet yazar. Her değişiklik öncesi otomatik `PersonaSnapshot` alındığı için kullanıcı istediği an önceki bir duruma dönebilir veya profili SHA-256 doğrulamalı `.aegis` paketi olarak dışa aktarabilir.
6. **Çoklu Persona Konsey Odası (*Council Room*):** Kritik bir teknik karar tek bir modele sorulmak yerine Konsey Odası açılır ve 3 koltuğa farklı Persona, Sağlayıcı ve Model kombinasyonları atanır. Modeller birbirinin yanıtını görerek sırayla tartışır; kullanıcı moderatör olarak araya girebilir ve çıkan ortak özet ana sohbete aktarılır.

![aegisAI Studio Ayarlar & Persona Stüdyosu](gorseller/uygulama-ayarlar-studyo.png)

---

## 2. Projeye Niçin Gereksinim Duyuldu? (Problem ve Çözüm Karşılaştırması)

### 2.1 Temel İhtiyaç Nedenleri
1. **Sağlayıcı Bağımlılığından (Vendor Lock-in) Kurtulma:** Tek bir bulut servisine ve kapalı sohbet geçmişine bağlı kalmadan, 42 farklı sağlayıcı arasında bağlam kaybetmeden geçiş yapabilmek.
2. **Yerel-Öncelikli Gizlilik (Privacy-First):** Hassas kodlar ve kişisel bilgiler bulut sağlayıcılara giderken maskelenebilir (`maskPersonalFactsInCloud`); API anahtarları diskte düz metin yerine **AES-256-GCM** şifreli kasada tutulur.
3. **Kalıcı Asistan Kimliği ve Hafızası:** Tek kullanımlık sohbetler yerine, önceki kararları hatırlayan ve yanlış mimari kararlarda uyarı verebilen (`AutonomyPolicy`) bir çalışma düzeni kurmak.
4. **Gerçek Çalışma Alanı Araçları:** Modelin dosya içeriğini veya hesapları uydurması yerine yerel dosya okuma, arama ve alt-ajan çağrılarını doğrudan çalıştırıp doğrulanmış veriyle yanıt üretmesi.
5. **Nesne Tabanlı Programlama (NTP) Uygulaması:** Gerçek bir masaüstü yazılımı üzerinde Soyutlama, Kapsülleme, Kalıtım, Protokol Odaklı Polimorfizm, Composition/Association ayrımı ve GoF tasarım kalıplarını uygulamalı göstermek.

### 2.2 Mevcut İstemcilerle Karşılaştırma

| Kriter | Standart Web / Masaüstü AI İstemcileri | aegisAI Studio |
| :--- | :--- | :--- |
| **Kimlik & Hafıza Kalıcılığı** | Model/oturum değişince bağlam ve kişilik sıfırlanır | **Kişi Kalır, Model Değişir:** `Persona` + `MemoryStore` yerel diskte yaşar |
| **Model Değişimi (Sohbet İçi)** | Yeni sohbet gerektirir veya önceki bağlamı kaybeder | **Canlı Beyin Nakli:** Sohbet ortasında buluttan yerel GPU'ya kesintisiz geçiş |
| **Sağlayıcı Çeşitliliği** | Genellikle 1 veya birkaç sağlayıcıyla sınırlı | **42 Sağlayıcı Şablonu** (OpenAI, Anthropic, Gemini, Ollama, LM Studio, EVREN LLM vb.) + Canlı `/models` keşfi |
| **Çoklu Model Tartışması** | Tek modelle sıralı sohbet | **Konsey Odası:** Farklı sağlayıcı ve modeller birbirini görerek tartışır ve sentez üretir |
| **Gizlilik & Sır Güvenliği** | Bulut sunucularında saklanan sohbetler / düz metin config | **AES-256-GCM + PBKDF2 Kasa**, `.env` katmanı ve bulut için `USER_FACT` maskeleme |
| **Uzun Sohbet Yönetimi** | Token sınırı dolunca hata veya bağlam kaybı | **Otomatik Semantik Bağlam Sıkıştırma** (`ContextCompressionService`) + Hafıza aktarımı |
| **Anti-Dalkavukluk (Sycophancy)** | Kullanıcının her hatalı isteğini onaylama eğilimi | **`AutonomyPolicy`:** Mimari/güvenlik ihlallerinde kanıta dayalı yapıcı teknik itiraz |

---

## 3. Projenin Amacı ve Somut Hedefleri

### 3.1 Genel Amaç
Farklı yapay zeka sağlayıcılarını tek bir **Material You (M3)** masaüstü arayüzünde birleştiren, asistan kimliğini ve hafızasını modelden ayırarak yerel diskte güvenli ve denetlenebilir biçimde saklayan katmanlı bir Java GUI uygulaması geliştirmektir.

### 3.2 Somut Hedefler
1. **Modelden Bağımsız Persona Katmanı:** `Persona`, `Mood`, `Opinion`, `Goal`, `ReflectionRecord`, `PersonaSnapshot` ve `MemoryEntry` sınıflarını herhangi bir HTTP/LLM bağımlılığı olmadan modellemek ve atomik JSON olarak saklamak.
2. **Protokol Temelli Polimorfik Sağlayıcı Motoru:** OpenAI Uyumlu SSE, Ollama NDJSON ve Anthropic Messages SSE protokollerini `AbstractHttpProvider` altında birleştirip `ProviderFactory` ile üretmek; `StreamSession` ile soket akışını anında iptal edebilmek (`Durdur`).
3. **Hibrit Hafıza ve Otomatik Bağlam Sıkıştırma:** `HybridMemoryRetriever` ile sözcük örtüşmesi, etiket eşleşmesi, önem ağırlığı, güncellik azalımı ve sabitlenmiş anı önceliğini birleştiren puanlama kurmak; `ContextCompressionService` ile uzun sohbetleri sıkıştırmak.
4. **Anahtar Güvenliği ve Paket Bütünlüğü:** `KeyVaultService` (AES-256-GCM + parola değiştirme), `PersonaPackService` (SHA-256 doğrulamalı `.aegis` kapsülleri), `ReadFileTool` (symlink/gizli dosya koruması), `WebSearchTool` (SSRF koruması) ve `ShellCommandTool` (riskli komut engelleme) korumalarını uygulamak.
5. **Otonom Araç ve Alt-Ajan Çağrıları:** `ToolExecutionService` ve `ToolRegistry` üzerinden yalnızca izinli araçları sunmak; `SubagentTool` ve `AgentTeamsTool` ile gerçek LLM çağrıları yürütmek.
6. **Akıcı ve Çok Temalı JavaFX Arayüzü:** `StageStyle.UNDECORATED` özel pencere çerçevesi, 4 Material You teması, donmayan asenkron akış, `MarkdownRenderer` (tablolar, kod renklendirme, callout'lar, görev listeleri), `/` Slash Komut menüsü, `Ctrl+K` Komut Paleti, Konsey Odası ve 8 kategorili Ayarlar Merkezi sunmak.
7. **Doğrulanabilirlik:** Çekirdek katmanları 60 JUnit 5 testiyle ve Maven Portable Fat-JAR derlemesiyle doğrulamak.
