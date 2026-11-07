<div align="center">

<img src="assets/logo/aegis-kraken-logo.svg" alt="aegisAI Studio — Crimson Kraken Emblem" width="148" height="148" />

# aegisAI Studio

### **"Kişi Kalır, Model Değişir" — Kalıcı Persona Varlığı & Çoklu-Sağlayıcı Yapay Zeka İş İstasyonu**
### **"The Persona Persists, The Model Changes" — Persistent Persona Entity & Multi-Provider AI Workstation**

[![Java 21+](https://img.shields.io/badge/Java-21%2B-B71C1C?style=for-the-badge&logo=openjdk&logoColor=white)](https://openjdk.org/projects/jdk/21/)
[![JavaFX 21](https://img.shields.io/badge/JavaFX-21.0.5-D32F2F?style=for-the-badge&logo=java&logoColor=white)](https://openjfx.io/)
[![Design System](https://img.shields.io/badge/UI%2FUX-Material%20You%20(M3)-8E24AA?style=for-the-badge)](src/main/resources/styles/material-you-base.css)
[![Security](https://img.shields.io/badge/Vault-AES--256--GCM%20Zero--Leak-2E7D32?style=for-the-badge)](src/main/java/com/aegissoft/aegisai/service/KeyVaultService.java)
[![License: MIT](https://img.shields.io/badge/License-MIT-1E1A1D?style=for-the-badge)](LICENSE)

**[🇹🇷 Türkçe Dokümantasyon](#-türkçe-dokümantasyon)** &nbsp;|&nbsp; **[🇬🇧 English Documentation](#-english-documentation)** &nbsp;|&nbsp; **[📐 UML & CRC Savunma Rehberi](docs/DEFENSE-PLAYBOOK.md)** &nbsp;|&nbsp; **[📘 Tam Master Blueprint](docs/MASTER-BLUEPRINT-COMPLETE.md)**

</div>

---

# 🇹🇷 Türkçe Dokümantasyon

## 1. Vizyon ve Çekirdek Felsefe: *"Kişi Kalır, Model Değişir"*

Geleneksel yapay zeka masaüstü ve web istemcilerinde bir "karakter" veya "asistan" yalnızca modele gönderilen geçici bir `systemPrompt` metninden ibarettir. Modeli değiştirdiğinizde, yeni bir sohbet açtığınızda veya uygulamayı kapattığınızda o varlığın hafızası, deneyimleri, içsel çıkarımları ve sizinle kurduğu entelektüel bağ tamamen silinir.

**aegisAI Studio**, bu paradigmayı kökten değiştirir:

> **Model yalnızca değiştirilebilir bir "Beyin"dir (`LLMProvider`); asıl varlık ise yerel diskinizde yaşayan, öğrenen, görüş geliştiren ve evrilen "Kişi"dir (`Persona`).**

1. **Yaşayan Kalıcı Varlık (`Persona`):** Her Persona; kendi **Kimlik Çerçevesine (`identityFrame`)**, **Çekirdek Değerlerine (`coreValues`)**, 4 boyutlu **Duygu ve Biliş Vektörüne (`Mood`: Valence, Energy, Trust, Curiosity)**, konular üzerindeki **Evrilen Görüşlerine (`List<Opinion>`)**, **Otonom Hedeflerine (`List<Goal>`)**, **İçsel Yansıma Günlüğüne (`List<ReflectionRecord>`)**, **Zaman Yolculuğu Durum Kopyalarına (`List<PersonaSnapshot>`)** ve kendine ait **Uzun Süreli Hafıza Deposuna (`MemoryStore`)** sahiptir.
2. **Canlı Beyin Nakli (*Live Brain Transplant*):** Bir sohbetin tam ortasında buluttaki **Claude 3.7 Sonnet**, **DeepSeek R1** veya **Nous Hermes 3** modelinden yerel ekran kartınızda (**Ollama** veya **LM Studio** üzerinde çalışan **Qwen 3.8 27B**) çalışan bir modele tek tıklamayla geçiş yapabilirsiniz. `PersonaPromptBuilder` ve `HybridMemoryRetriever`, personanın o ana kadarki tüm anılarını, ruh halini ve görüşlerini yeni beyne enjekte eder; **model değişir ama karşınızdaki "Kişi" aynı kalır.**
3. **Oturum Sonu Bilişsel Evrim (`ReflectionService`):** Görüşme sonunda Persona, diyaloğu arka planda analiz ederek yeni bilgiler (`USER_FACT`, `TECHNICAL_CONTEXT`, `EPISODIC`, `SELF_OPINION`) çıkarır, konular hakkındaki görüş güven skorlarını günceller ve kendi ağzından birinci tekil şahıs bir içsel günlük yazar.
4. **Yapıcı Teknik İtiraz (`AutonomyPolicy`):** Sıradan asistanların "dalkavukluk" (*sycophancy*) hastalığına karşı `AutonomyPolicy`, kullanıcının kendi çekirdek değerleriyle veya sağlam yazılım mimarisi ilkeleriyle çelişen taleplerine (ör. *"API anahtarını doğrudan koda gömelim"*, *"Tüm sınıfları tek dosyada birleştirelim"*) kanıta dayalı, saygılı ama net biçimde itiraz etme yeteneği kazandırır.

---

## 2. Öne Çıkan Özellikler

| Özellik | Teknik Karşılığı | Açıklama |
| :--- | :--- | :--- |
| **Canlı Beyin Nakli (Brain Swap)** | `ChatService.prepareContext()` + `PersonaPromptBuilder` | Aktif Persona'nın kimliğini, `Mood` vektörünü, `Opinion` listesini ve en alakalı anılarını birleştirerek herhangi bir `LLMProvider` beynine çalışma zamanında aktarır. |
| **Hibrit Hafıza Arama Motoru** | `HybridMemoryRetriever` (`MemoryRetriever` Stratejisi) | BM25 benzeri kelime/kök örtüşmesi, anlamsal etiket eşleşmesi, önem ağırlığı (`[0.0 - 1.0]`), üstel zaman aşımı (recency decay) ve sabitlenmiş (pinned) anı önceliğini birleştirir. |
| **Hata-Toleranslı Yansıma Motoru** | `ReflectionService.parseAndApplyReflectionSafely()` | Küçük yerel modeller bozuk JSON veya Markdown kod bloğu üretse dahi çökmez; değişiklik öncesi otomatik `PersonaSnapshot` alır ve veri bütünlüğünü %100 korur. |
| **Konsey Odası (Multi-Persona Council)** | `PersonaRoomService` + `PersonaRoomPane` | Birden fazla Persona'yı (ör. *Aegis Prime*, *Prof. Ada*, *Sentinel*, *Hermes Polymath*) aynı teknik problem etrafında çok turlu tartışmaya sokar ve ortak sentez üretir. |
| **Taşınabilir `.aegis` Kapsülleri** | `PersonaPackService` | Bir Persona'yı tüm hafızası, görüşleri ve evrim geçmişiyle birlikte **SHA-256** doğrulamalı `.aegis` dosyası olarak dışa/içe aktarır (**API anahtarları asla kapsüle dahil edilmez**). |
| **Sıfır-Sızıntı Şifreli Anahtar Kasası** | `KeyVaultService` | API anahtarlarını asla düz metin JSON'a yazmaz. **Ortam Değişkeni (`ENV_VAR`)**, **Geçici Oturum Belleği (`SESSION_MEMORY`)** veya **AES-256-GCM + PBKDF2WithHmacSHA256 (`ENCRYPTED_VAULT`)** seçeneklerini destekler. |
| **Gerçek Zamanlı Akış & Anında İptal** | `AbstractHttpProvider` + `StreamSession` | SSE ve NDJSON akışlarını UI thread'ini bloklamadan okur; `Durdur` butonuna basıldığında doğrudan `InputStream.close()` çağrısıyla soketi anında keser. |
| **Material You (M3) Tonal Tasarım** | `ThemeManager` + `MotionEngine` + `AegisIcons` | Siber-noir veya yapay zeka klişelerinden (*AI slop*) tamamen arındırılmış; 4 canlı tonal palet (*Crimson Kraken*, *Alabaster Monet*, *Midnight Lavender*, *Sage Forest*), 60 FPS cubic-bezier animasyonlar ve %100 vektörel `SVGPath` ikon seti. |

---

## 3. Mimari Yapı ve Paket Organizasyonu

Proje, katı **Tek Sorumluluk Prensibi (SRP)** ve **Katmanlı Mimari** kurallarına göre 7 ana pakete ayrılmıştır:

```text
com.aegissoft.aegisai
├── App.java & Launcher.java                  # JavaFX uygulama giriş noktası ve yaşam döngüsü
├── model/                                    # Kapsüllenmiş Domain Varlıkları (POJO / Value Objects)
│   ├── Persona.java                          # Kalıcı Kişi varlığı (Kimlik + Mood + Opinion + Goal + Snapshot)
│   ├── Mood.java                             # 4 boyutlu duygu/biliş vektörü ve nötr sönümleme (relaxTowardNeutral)
│   ├── Opinion.java                          # Konu bazlı gelişen görüş ve güven skoru [0.0 - 1.0]
│   ├── Goal.java                             # Öncelikli bilişsel hedefler ve ilerleme takibi
│   ├── ReflectionRecord.java                 # Oturum sonu birinci tekil şahıs yansıma günlüğü kaydı
│   ├── PersonaSnapshot.java                  # Zaman yolculuğu (Time-Travel Rollback) durum kopyası
│   ├── MemoryEntry.java & MemoryType.java    # Çok katmanlı uzun süreli anı birimi ve kategorileri
│   ├── Conversation.java & ChatMessage.java  # Sohbet oturumu ve düşünme izi (<think>) destekli mesajlar
│   ├── ProviderProfile.java                  # Sağlayıcı profili (sıcaklık, token, protokol, anahtar kaynağı)
│   ├── ProviderPreset.java                   # Hazır yerel ve bulut sağlayıcı şablonları
│   ├── ProviderProtocol.java                 # Ağ protokolü ayrımı (OPENAI_COMPATIBLE, OLLAMA_NATIVE, ANTHROPIC_NATIVE, MOCK_OFFLINE)
│   ├── KeySourceType.java & Role.java        # Güvenli anahtar kaynağı ve mesaj rolü enumları
│   └── ChatRequest.java                      # Builder deseniyle üretilen değişmez (immutable) istek nesnesi
├── provider/                                 # Çok Biçimli (Polymorphic) "Beyin" Katmanı
│   ├── LLMProvider.java                      # Tüm sağlayıcıların uyguladığı soyut beyin sözleşmesi
│   ├── StreamListener.java                   # Observer deseniyle gerçek zamanlı token ve <think> dinleyicisi
│   ├── StreamSession.java                    # Aktif HTTP InputStream referansını tutan deterministik iptal denetleyicisi
│   ├── AbstractHttpProvider.java             # Template Method deseniyle ortak HTTP/SSE, zaman aşımı ve hata yönetimi
│   ├── OpenAiCompatibleProvider.java         # OpenAI, LM Studio, vLLM, DeepSeek, Groq, OpenRouter, Nous Hermes (SSE)
│   ├── OllamaProvider.java                   # Yerel Ollama sunucusu için yerel NDJSON akış ayrıştırıcısı
│   ├── AnthropicProvider.java                # Anthropic Claude yerel Messages API (x-api-key + content_block_delta)
│   ├── MockProvider.java                     # İnternetsiz/sunucusuz ortamlar için hafıza-duyarlı bilişsel simülatör
│   └── ProviderFactory.java                  # Factory deseniyle protokole göre sağlayıcı üreticisi
├── memory/                                   # Uzun Süreli Hafıza ve Geri Çağırma Katmanı
│   ├── MemoryStore.java & JsonMemoryStore.java
│   └── MemoryRetriever.java & HybridMemoryRetriever.java
├── persona/                                  # Bilişsel Evrim, Beyin Nakli ve Konsey Motoru
│   ├── PersonaPromptBuilder.java             # Persona ruhunu ve anılarını modele enjekte eden Beyin Nakli derleyicisi
│   ├── AutonomyPolicy.java                   # Yapıcı teknik itiraz ve anti-dalkavukluk (anti-sycophancy) politikası
│   ├── ReflectionService.java                # Oturum sonu bilişsel evrim ve hata-toleranslı JSON ayrıştırıcısı
│   ├── PersonaPackService.java               # SHA-256 doğrulamalı taşınabilir .aegis kapsül dışa/içe aktarıcısı
│   └── PersonaRoomService.java               # Çoklu-Persona Konsey Odası orkestratörü
├── storage/                                  # Yerel Disk Kalıcılık Katmanı (~/.aegisai/)
│   ├── AppPaths.java & Repository.java       # Jenerik Repository<T, ID> sözleşmesi ve atomik dosya yazımı
│   ├── JsonConversationRepository.java
│   ├── JsonPersonaRepository.java
│   └── JsonProfileRepository.java
├── service/                                  # Uygulama Servisleri ve Güvenlik Katmanı
│   ├── ChatService.java                      # Sohbet, beyin nakli, hafıza geri çağırma ve yansıma orkestratörü
│   ├── ProviderRegistry.java                 # Aktif beyinlerin yaşam döngüsü ve yedek (fallback) yönlendiricisi
│   ├── KeyVaultService.java                  # AES-256-GCM + PBKDF2 şifreli yerel anahtar kasası
│   ├── ExportService.java                    # Güvenli kaynak kod eki okuma ve Markdown/JSON dışa aktarım
│   └── StatsService.java                     # Oturum ve sağlayıcı bazlı gecikme/token analitiği
├── exception/                                # Özel İstisna (Exception) Hiyerarşisi
│   └── AegisException, ProviderException, AuthException, RateLimitException, ConnectionException, StorageException
└── ui/                                       # Material You (M3) JavaFX Arayüz Katmanı
    ├── ThemeManager.java & MotionEngine.java # 4 canlı M3 tonal tema ve 60 FPS cubic-bezier animasyon motoru
    ├── AegisIcons.java & KrakenLogoView.java # %100 vektörel SVGPath ikonları ve Kızıl/Beyaz Kraken amblemi
    ├── MainView.java & ChatController.java   # MVC görünüm kökü ve olay denetleyicisi
    ├── SidebarPane.java & ChatPane.java      # Sol navigasyon çekmecesi ve akıcı sohbet sahnesi
    ├── InnerVoicePane.java                   # "İç Ses ve Hafıza" sağ denetim çekmecesi (Mood, Opinion, Memory, Snapshot)
    ├── MessageCell.java & MessageViewModel.java # Sanallaştırılmış mesaj hücresi ve katlanabilir <think> kutusu
    ├── PersonaDialog.java & ProfileDialog.java  # Persona ve Beyin profili yapılandırma pencereleri
    ├── PersonaRoomPane.java                  # Çoklu-Persona Konsey Odası tartışma arayüzü
    └── CommandPaletteDialog.java             # Ctrl+K hızlı komut ve beyin değiştirme paleti
```

---

## 4. Nesne Tabanlı Programlama (NTP / OOP) İlkeleri ve Tasarım Kalıpları

Bu proje, üniversite düzeyinde **Nesne Tabanlı Programlama (NTP)** dersinin tüm teorik gereksinimlerini gerçek bir mühendislik ürününde kanıtlamak üzere tasarlanmıştır:

### 4.1. OOP 4 Temel Sütunu
1. **Kapsülleme (*Encapsulation*):** Tüm model sınıflarında alanlar `private` erişim belirleyicisiyle korunur. Örneğin `Mood` sınıfında tüm duygu boyutları `[0.0, 1.0]` aralığına sıkıştırılır (`clampUnit`), `applyDelta()` metodu ise tek seferlik değişimleri `[-0.25, +0.25]` ile sınırlar. `ProviderProfile.setTemperature()` `[0.0, 2.0]` dışındaki değerlerde `IllegalArgumentException` fırlatır.
2. **Soyutlama (*Abstraction*):** Üst katman servisleri (`ChatService`, `ChatController`) somut sınıflara değil; `LLMProvider`, `MemoryStore`, `MemoryRetriever`, `Repository<T, ID>` ve `StreamListener` arayüzlerine bağımlıdır.
3. **Kalıtım (*Inheritance*):** `AbstractHttpProvider` soyut sınıfı; HTTP istemci yapılandırmasını, zaman aşımı yönetimini, `401`/`429` durum kodu ayrıştırmasını ve arka plan thread yönetimini üstlenir. `OpenAiCompatibleProvider`, `OllamaProvider` ve `AnthropicProvider` bu sınıftan türeyerek kod tekrarını sıfıra indirir.
4. **Çok Biçimlilik (*Polymorphism*):** Sahte kalıtım (*Taxonomania*) tuzağından kaçınılmıştır. Aynı protokolü konuşan sağlayıcılar (`OpenAI`, `DeepSeek`, `Groq`, `LM Studio`, `Nous Hermes`) veri katmanında `ProviderPreset` ile temsil edilirken; gerçekten farklı ağ protokolü konuşanlar (`OpenAiCompatibleProvider` SSE, `OllamaProvider` NDJSON, `AnthropicProvider` Anthropic SSE, `MockProvider` yerel simülasyon) polimorfik alt sınıflar olarak ayrılmıştır.

### 4.2. Kullanılan GoF Tasarım Kalıpları
* **Strategy Pattern:** `LLMProvider` (değiştirilebilir beyin stratejisi) ve `MemoryRetriever` (`HybridMemoryRetriever` puanlama stratejisi).
* **Template Method Pattern:** `AbstractHttpProvider.chat()` algoritmik iskeleti korurken `buildHttpRequest()` ve `parseStreamLine()` adımlarını alt sınıflara devreder.
* **Factory Pattern:** `ProviderFactory.create(profile, keyVault)` — `ProviderProtocol` değerine göre uygun sağlayıcı nesnesini üretir.
* **Builder Pattern:** `ChatRequest.builder()` — değişmez (*immutable*) istek nesnesini akıcı ve güvenli biçimde inşa eder.
* **Observer Pattern:** `StreamListener` arayüzü — arka plan ağ akışından gelen her bir tokenı ve `<think>` düşünme adımını JavaFX UI katmanına bildirir.
* **Repository Pattern:** `Repository<T, ID>` — yerel JSON dosya sistemi işlemlerini iş mantığından soyutlar.

---

## 5. CRC (Class-Responsibility-Collaborator) Kartları Özeti

| Sınıf / Arayüz | Bilişsel Sorumluluk (*Neyi Bilir?*) | Davranışsal Sorumluluk (*Neyi Yapar?*) | İşbirlikçiler (*Collaborators*) |
| :--- | :--- | :--- | :--- |
| **`Persona`** | Kimlik çerçevesi, çekirdek değerler, `Mood`, `Opinion` listesi, `Goal` listesi, `ReflectionRecord` günlüğü ve `PersonaSnapshot` geçmişi | Görüşleri günceller (`upsertOpinion`), durum kopyası alır (`captureSnapshot`) ve geçmiş bir duruma geri döner (`restoreSnapshot`) | `Mood`, `Opinion`, `Goal`, `ReflectionRecord`, `PersonaSnapshot` |
| **`PersonaPromptBuilder`** | Modelden bağımsız bilişsel bağlam şablonu ve yerel/bulut token bütçesi kuralları | `Persona` kimliğini, aktif ruh halini, görüşlerini, otonom itiraz politikasını ve seçilen anıları birleştirerek sistem istemini derler | `Persona`, `MemoryEntry`, `AutonomyPolicy` |
| **`HybridMemoryRetriever`** | Kelime/kök örtüşmesi, etiket ağırlığı, önem derecesi ve üstel zaman sönümlemesi katsayıları | Kullanıcı mesajına en uygun anıları puanlayıp sıralar (`relevant`, `computeScore`) | `MemoryStore`, `MemoryEntry`, `Persona` |
| **`ReflectionService`** | Yansıma JSON şeması ve hata-toleranslı ayrıştırma kuralları | Oturum sonunda diyalogdan yeni anılar, görüş güncellemeleri ve ruh hali değişimleri çıkarır (`reflectAsync`, `parseAndApplyReflectionSafely`) | `MemoryStore`, `Repository<Persona, String>`, `LLMProvider` |
| **`LLMProvider`** *(Arayüz)* | Bağlı olduğu `ProviderProfile` yapılandırması | `ChatRequest` nesnesini alıp gerçek zamanlı akış başlatır (`chat`), sağlık kontrolü yapar (`healthCheck`) | `ChatRequest`, `StreamListener`, `StreamSession` |
| **`AbstractHttpProvider`** | `HttpClient`, zaman aşımı süreleri ve HTTP durum kodu $\rightarrow$ `ProviderException` eşlemesi | Ağ isteğini yürütür, satır satır akışı okur ve iptal durumunda soketi kapatır | `KeyVaultService`, `StreamSession`, `StreamListener` |
| **`KeyVaultService`** | `AES-256-GCM` şifreleme parametreleri (`PBKDF2WithHmacSHA256`, 65536 iterasyon, 128-bit GCM etiketi) | API anahtarlarını ortam değişkeninden, RAM'den veya şifreli yerel kasadan çözer (`resolveKey`, `putVaultKey`) | `AppPaths`, `ProviderProfile` |
| **`ChatService`** | Aktif oturum, persona, beyin ve hafıza bileşenlerinin çalışma sırası | Beyin nakli bağlamını hazırlar (`prepareContext`), mesaj akışını yönetir (`sendMessage`) ve yansımayı tetikler | `ProviderRegistry`, `MemoryRetriever`, `PersonaPromptBuilder`, `ReflectionService` |

---

## 6. Kurulum, Çalıştırma ve Testler

### Gereksinimler
* **JDK 21** veya üzeri (Java 21 / 25 LTS tam uyumlu)
* **Maven 3.9+** (Proje içinde hazır `mvnw` / `mvnw.cmd` sarmalayıcısı mevcuttur)

### 1. Birim ve Entegrasyon Testlerini Çalıştırma
Proje; kapsülleme, JSON kalıcılığı, **Canlı Beyin Nakli**, **Hibrit Hafıza Sıralaması**, gömülü HTTP sunucusu üzerinde **SSE/NDJSON akışı** ve **AES-256-GCM anahtar kasası** güvenliğini doğrulayan **14 kapsamlı JUnit 5 testi** içerir:

```bash
./mvnw clean test
```

### 2. Masaüstü Uygulamasını Başlatma (JavaFX)
```bash
./mvnw javafx:run
```

> **Hızlı Başlangıç İpucu:** Uygulama ilk kez açıldığında herhangi bir API anahtarı veya yerel sunucu kurulumu gerektirmeden hemen test edebilmeniz için **"Offline Mock Brain (Demo)"** profili ve **4 hazır Tohum Persona** (*Aegis Prime*, *Prof. Ada*, *Sentinel*, *Hermes Polymath*) yüklü gelir. Üst bardaki **Beyin (Brain)** seçicisinden dilediğiniz anda yerel **Ollama / LM Studio** veya bulut (**Claude, DeepSeek, Nous Hermes, OpenRouter, Groq, OpenAI**) profillerine geçiş yapabilirsiniz.

---
---

# 🇬🇧 English Documentation

## 1. Vision & Core Thesis: *"The Persona Persists, The Model Changes"*

In conventional AI desktop and web clients, a "persona" or "assistant" is nothing more than a transient `systemPrompt` string sent to an API endpoint. Whenever you switch models, start a new chat, or restart the client, that entity's memory, lived context, evolving technical opinions, and intellectual rapport with you vanish completely.

**aegisAI Studio** fundamentally redefines this architecture:

> **An LLM is merely a replaceable "Brain" (`LLMProvider`); the true entity is the "Persona" (`Persona`) that lives, remembers, forms opinions, and evolves on your local disk.**

1. **Persistent Living Entity (`Persona`):** Every Persona owns its **Identity Frame (`identityFrame`)**, **Core Values (`coreValues`)**, a 4-dimensional **Psychological & Cognitive Vector (`Mood`: Valence, Energy, Trust, Curiosity)**, **Evolving Opinions (`List<Opinion>`)**, **Autonomous Goals (`List<Goal>`)**, an **Inner Reflection Journal (`List<ReflectionRecord>`)**, **Time-Travel State Snapshots (`List<PersonaSnapshot>`)**, and a dedicated **Long-Term Memory Store (`MemoryStore`)**.
2. **Live Brain Transplant (*Runtime Model Swapping*):** Mid-conversation, you can seamlessly switch from a cloud model (**Claude 3.7 Sonnet**, **DeepSeek R1**, **Nous Hermes 3**) to a local quantized model running on your GPU via **Ollama** or **LM Studio** (**Qwen 3.8 27B**). `PersonaPromptBuilder` and `HybridMemoryRetriever` dynamically compile the Persona's identity, current mood, relevant opinions, and highest-scoring memories into a model-agnostic cognitive frame—**the model changes, but the Persona stays the same.**
3. **Post-Session Cognitive Evolution (`ReflectionService`):** At the end of a session, the Persona asynchronously reflects on the dialogue, extracts durable memories (`USER_FACT`, `TECHNICAL_CONTEXT`, `EPISODIC`, `SELF_OPINION`), updates its opinion confidence scores, adjusts its mood vector, and writes a first-person journal entry.
4. **Principled Technical Objection (`AutonomyPolicy`):** Built-in anti-sycophancy guidelines empower the Persona to respectfully challenge architectural anti-patterns or requests that violate its core engineering values (e.g., hardcoding credentials or breaking Single Responsibility).

---

## 2. Key Architectural Highlights

| Capability | Implementation Class | Engineering Detail |
| :--- | :--- | :--- |
| **Live Brain Transplant** | `ChatService.prepareContext()` + `PersonaPromptBuilder` | Decouples `Persona` state from `LLMProvider` execution; injects living identity, mood, opinions, and retrieved memories into any target model at runtime. |
| **Hybrid Memory Retrieval** | `HybridMemoryRetriever` (`MemoryRetriever` Strategy) | Combines BM25-inspired token/stem overlap, semantic tag matching, importance weighting (`[0.0 - 1.0]`), exponential recency decay, and pinned memory boosts. |
| **Fault-Tolerant Reflection** | `ReflectionService.parseAndApplyReflectionSafely()` | Strips markdown wrappers, captures an automatic `PersonaSnapshot` prior to mutation, and guarantees that malformed JSON from small local models never corrupts state. |
| **Multi-Persona Council Room** | `PersonaRoomService` + `PersonaRoomPane` | Orchestrates structured multi-turn debates among multiple Personas (*Aegis Prime*, *Prof. Ada*, *Sentinel*, *Hermes Polymath*) and synthesizes an actionable architectural verdict. |
| **Portable `.aegis` Capsules** | `PersonaPackService` | Exports and imports a Persona with all of its memories and snapshots as a **SHA-256** verified `.aegis` capsule (**zero API keys or endpoints are ever included**). |
| **Zero-Leakage AES-256-GCM Vault** | `KeyVaultService` | Never persists plaintext API keys in JSON configs. Supports **Environment Variables (`ENV_VAR`)**, **Volatile Session RAM (`SESSION_MEMORY`)**, and **AES-256-GCM + PBKDF2 (`ENCRYPTED_VAULT`)**. |
| **True Stream Cancellation** | `AbstractHttpProvider` + `StreamSession` | Streams SSE and NDJSON chunks off the JavaFX UI thread; pressing `Stop` invokes `InputStream.close()` directly on the active HTTP socket for instant termination. |
| **Material You (M3) UI & Motion** | `ThemeManager` + `MotionEngine` + `AegisIcons` | Crafted with Material Design 3 tonal surface hierarchy (zero cyber-noir cliches, zero AI slop), 4 live tonal themes (*Crimson Kraken*, *Alabaster Monet*, *Midnight Lavender*, *Sage Forest*), 60 FPS cubic-bezier animations, and crisp vector `SVGPath` icons. |

---

## 3. Object-Oriented Programming (OOP) & Design Patterns Proof

### 3.1. The Four Pillars of OOP
* **Encapsulation:** All domain fields are `private` with strict invariant enforcement. `Mood` clamps all psychological metrics to `[0.0, 1.0]` and bounds single-session deltas to `[-0.25, +0.25]`. `ProviderProfile` validates temperature (`[0.0, 2.0]`), token limits (`[64, 131072]`), and URL normalization. Collections are exposed via `Collections.unmodifiableList()`.
* **Abstraction:** High-level services depend strictly on `LLMProvider`, `MemoryStore`, `MemoryRetriever`, `Repository<T, ID>`, and `StreamListener` interfaces rather than concrete implementations.
* **Inheritance:** `AbstractHttpProvider` centralizes HTTP connection management, timeout handling, HTTP status-to-exception mapping (`401` $\rightarrow$ `AuthException`, `429` $\rightarrow$ `RateLimitException`), and stream lifecycle control.
* **Polymorphism:** Avoids the *Taxonomania* (fake inheritance) anti-pattern. Providers sharing the exact same OpenAI SSE wire protocol (`OpenAI`, `LM Studio`, `vLLM`, `DeepSeek`, `Groq`, `OpenRouter`, `Nous Hermes`) are parameterized via `ProviderPreset` and handled by `OpenAiCompatibleProvider`, whereas distinct wire protocols (`OllamaProvider` NDJSON, `AnthropicProvider` Anthropic Messages SSE, `MockProvider` local cognitive simulator) override `buildHttpRequest()` and `parseStreamLine()`.

### 3.2. GoF Design Patterns Applied
1. **Strategy Pattern:** `LLMProvider` and `MemoryRetriever` (`HybridMemoryRetriever`).
2. **Template Method Pattern:** `AbstractHttpProvider.chat()` defines the streaming skeleton while deferring protocol-specific request construction and line parsing to subclasses.
3. **Factory Pattern:** `ProviderFactory.create(profile, keyVault)` instantiates the appropriate `LLMProvider` based on `ProviderProtocol`.
4. **Builder Pattern:** `ChatRequest.builder()` constructs immutable request payloads.
5. **Observer Pattern:** `StreamListener` decouples background network streaming threads from JavaFX UI updates (`Platform.runLater`).
6. **Repository Pattern:** `Repository<T, ID>` abstracts atomic JSON persistence (`JsonConversationRepository`, `JsonPersonaRepository`, `JsonProfileRepository`).

---

## 4. Build, Run & Test Instructions

### Prerequisites
* **JDK 21+** (Tested on Java 21 & Java 25 LTS)
* **Maven 3.9+** (Included via `./mvnw` and `mvnw.cmd` wrapper)

### Run the Automated JUnit 5 Test Suite
```bash
./mvnw clean test
```

### Launch the Material You Desktop Application
```bash
./mvnw javafx:run
```

---

## 5. License

Distributed under the **MIT License**. See [`LICENSE`](LICENSE) for full details.

<div align="center">
  <sub>Architected & Engineered by <b>MrSpy (aegisSoft — aegissoft.com.tr)</b></sub>
</div>
