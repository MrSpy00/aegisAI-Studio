<div align="center">

<img src="assets/logo/aegis-kraken-logo.svg" alt="aegisAI Studio — Crimson Kraken Emblem" width="152" height="152" />

# aegisAI Studio

### **"Kişi Kalır, Model Değişir" — Kalıcı Persona Varlığı & 42 Sağlayıcılı Yapay Zeka İş İstasyonu**
### **"The Persona Persists, The Model Changes" — Persistent Persona Entity & 42-Provider AI Workstation**

[![Java 21+](https://img.shields.io/badge/Java-21%2B-B71C1C?style=for-the-badge&logo=openjdk&logoColor=white)](https://openjdk.org/projects/jdk/21/)
[![JavaFX 21](https://img.shields.io/badge/JavaFX-21.0.5-D32F2F?style=for-the-badge&logo=java&logoColor=white)](https://openjfx.io/)
[![Providers](https://img.shields.io/badge/Providers-42%20Live%20Endpoints-1565C0?style=for-the-badge)](src/main/java/com/aegissoft/aegisai/model/ProviderPreset.java)
[![Design System](https://img.shields.io/badge/UI%2FUX-Material%20You%20(M3)-8E24AA?style=for-the-badge)](src/main/resources/styles/material-you-base.css)
[![Security](https://img.shields.io/badge/Vault-AES--256--GCM%20Zero--Leak-2E7D32?style=for-the-badge)](src/main/java/com/aegissoft/aegisai/service/KeyVaultService.java)
[![Tests](https://img.shields.io/badge/JUnit%205-60%20Passing%20(100%25)-2E7D32?style=for-the-badge&logo=junit5&logoColor=white)](src/test/java)
[![Release](https://img.shields.io/github/v/release/MrSpy00/aegisAI-Studio?style=for-the-badge&label=Release&color=2E7D32)](https://github.com/MrSpy00/aegisAI-Studio/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/MrSpy00/aegisAI-Studio/total?style=for-the-badge&logo=github&color=1565C0)](https://github.com/MrSpy00/aegisAI-Studio/releases/latest)
[![aegisSoft](https://img.shields.io/badge/aegisSoft-aegissoft.com.tr-B71C1C?style=for-the-badge)](https://aegissoft.com.tr)
[![GitHub](https://img.shields.io/badge/GitHub-MrSpy00-181717?style=for-the-badge&logo=github&logoColor=white)](https://github.com/MrSpy00/aegisAI-Studio)
[![License: MIT](https://img.shields.io/badge/License-MIT-1E1A1D?style=for-the-badge)](LICENSE)

<br/>

<a href="#türkçe-dokümantasyon"><img src="assets/icons/flag-tr.svg" width="22" height="15" alt="" align="absmiddle" /> <b>Türkçe Dokümantasyon</b></a>
&nbsp;&nbsp;|&nbsp;&nbsp;
<a href="#english-documentation"><img src="assets/icons/flag-gb.svg" width="22" height="15" alt="" align="absmiddle" /> <b>English Documentation</b></a>
&nbsp;&nbsp;|&nbsp;&nbsp;
<a href="docs/DEFENSE-PLAYBOOK.md"><b>UML &amp; CRC Savunma Rehberi</b></a>
&nbsp;&nbsp;|&nbsp;&nbsp;
<a href="classroom/01-Proje-Senaryosu-Amac-ve-Gereksinim.md"><b>Proje Senaryosu &amp; Gereksinimler</b></a>
&nbsp;&nbsp;|&nbsp;&nbsp;
<a href="https://github.com/MrSpy00/aegisAI-Studio/releases/latest"><b>Release İndir</b></a>

</div>

---

<a id="türkçe-dokümantasyon"></a>
# <img src="assets/icons/flag-tr.svg" width="28" height="19" alt="" align="absmiddle" /> Türkçe Dokümantasyon

## 1. Vizyon ve Çekirdek Felsefe: *"Kişi Kalır, Model Değişir"*

Geleneksel yapay zeka masaüstü ve web istemcilerinde bir "karakter" veya "asistan" yalnızca modele gönderilen geçici bir `systemPrompt` metninden ibarettir. Modeli değiştirdiğinizde, yeni bir sohbet açtığınızda veya uygulamayı kapattığınızda o oturuma ait hafıza, çıkarımlar ve çalışma bağlamı tamamen kaybolur.

**[aegisSoft (aegissoft.com.tr)](https://aegissoft.com.tr)** bünyesinde **[MrSpy00](https://github.com/MrSpy00)** tarafından geliştirilen **aegisAI Studio**, bu sorunu basit bir ayrım yaparak çözer:

> **Model yalnızca değiştirilebilir bir "Beyin"dir (`LLMProvider`); asıl kalıcı yapı ise yerel diskinizde saklanan, öğrenen ve güncellenen "Kişi"dir (`Persona`).**

1. **Kalıcı `Persona` Modeli:** Her Persona; kendi **Kimlik Çerçevesine (`identityFrame`)**, **Temel İlkelerine (`coreValues`)**, 4 boyutlu **Duygu Vektörüne (`Mood`: Valence, Energy, Trust, Curiosity)**, konu bazlı **Görüşlerine (`List<Opinion>`)**, **Hedeflerine (`List<Goal>`)**, **Yansıma Günlüğüne (`List<ReflectionRecord>`)**, **Durum Yedeklerine (`List<PersonaSnapshot>`)** ve kendine ait **Uzun Süreli Hafıza Deposuna (`MemoryStore`)** sahiptir.
2. **Canlı Beyin Nakli (*Live Brain Transplant*):** Bir sohbetin tam ortasında buluttaki **Claude Sonnet 4**, **DeepSeek R1**, **OpenCode Zen**, **NVIDIA NIM**, **EVREN LLM** veya **Nous Hermes 3** modelinden yerel ekran kartınızda (**Ollama**, **LM Studio**, **vLLM** veya **llama.cpp** üzerinde çalışan **Qwen 3.8 27B**) çalışan bir modele tek tıklamayla geçiş yapabilirsiniz. `PersonaPromptBuilder` ve `HybridMemoryRetriever`, personanın o ana kadarki tüm anılarını, ruh halini ve görüşlerini yeni beyne enjekte eder; **model değişir ama karşınızdaki "Kişi" aynı kalır.**
3. **Oturum Sonu Yansıma (`ReflectionService`):** Görüşme sonunda Persona, diyaloğu arka planda inceleyerek yeni bilgiler (`USER_FACT`, `TECHNICAL_CONTEXT`, `EPISODIC`, `SELF_OPINION`) çıkarır, konular hakkındaki görüş güven skorlarını günceller ve kendi ağzından birinci tekil şahıs bir günlük kaydı ekler.
4. **Yapıcı Teknik İtiraz (`AutonomyPolicy`):** Asistanın her fikri sorgusuz onaylamasını önlemek için `AutonomyPolicy`, kullanıcının kendi ilkeleriyle veya temel yazılım mimarisi kurallarıyla çelişen taleplerine (ör. *"API anahtarını doğrudan koda gömelim"*, *"Tüm sınıfları tek dosyada birleştirelim"*) kanıta dayalı, saygılı ama net biçimde itiraz eder.

---

## 2. Öne Çıkan Özellikler

| Özellik | Teknik Karşılığı | Açıklama |
| :--- | :--- | :--- |
| **Canlı Beyin Nakli (Brain Swap)** | `ChatService.prepareContext()` + `PersonaPromptBuilder` | Aktif Persona'nın kimliğini, `Mood` vektörünü, `Opinion` listesini ve en alakalı anılarını birleştirerek herhangi bir `LLMProvider` beynine çalışma zamanında aktarır. |
| **42 Gerçek Sağlayıcı & Canlı Model Sorgulama** | `ProviderPreset` + `LLMProvider.probeModelsAndHealth()` | Tek tıkla sunucu gecikmesini (`ms`) ölçer ve sağlayıcının `/v1/models`, `/v1beta/models` veya `/api/tags` uç noktasından gerçek aktif modelleri canlı olarak çeker. |
| **Otonom Araç & Ajan Takımları Döngüsü** | `ToolRegistry` + `ToolExecutionService` | Canlı Web Arama (DuckDuckGo), Ajan Ekipleri (konsensüs), Alt Ajan Delege Etme, Yetki Denetimli Kabuk Komutları, Hesap Makinesi, Sistem Bilgisi ve Çalışma Alanı Arama araçlarını otomatik yürütür. |
| **Canlı Akış Maskeleme & Tek Kabarcık Sentezi** | `ChatController` + `toolCallDetectedInStream` | Canlı akışta ham XML/fonksiyon etiketlerini kullanıcıya göstermeden maskeler, arka planda aracı çalıştırır ve doğrulanmış gerçek çıktıyla tek mesajda akıcı sentez üretir. |
| **Pürüzsüz Otomatik Kaydırma (Auto-Scroll Lock)** | `ChatPane.scrollToBottom()` + `ScrollBar` | Uzun mesajlar akarken veya yeni mesaj eklendiğinde çift-darbeli (two-pulse) `ScrollBar` kilitlemesiyle sohbet ekranını sürekli en alt satırda tutar. |
| **Büzüşme Önleyici Markdown Tablo Motoru** | `MarkdownRenderer.flushTable()` + `ColumnConstraints` | Tablo sütunlarının tek harf genişliğine çökmesini engelleyen katı sütun kısıtlamaları, başlık kartları ve yatay kaydırma (`ScrollPane`) desteği. |
| **Vektörel SVG İkon Sistemi (`AegisIcons`)** | `AegisIcons` + JavaFX `SVGPath` | Tüm arayüz butonlarında sistem fontu bağımlılıklarını ortadan kaldıran, kırık kutu (`[]`) gliflerini sıfırlayan yüksek çözünürlüklü vektör SVG grafikleri. |
| **70+ Yazılım Dilinde Kod ve Sohbet Aktarımı** | `ExportService` + `FileChooser` Filtreleri | C++, Rust, Go, Python, Java, TypeScript, Kotlin, Dart dahil 70'ten fazla dilde kanonik sözdizimi tespiti ve Markdown/JSON/TXT dışa aktarma. |
| **Temaya Entegre Özel Pencere Çerçevesi** | `StageStyle.UNDECORATED` + `WindowChromeHelper` | Standart Windows başlık çubuğunu kaldırarak temayla bütünleşik özel başlık çubuğu (`─`, `□`/`❐`, `✕`), sürükleme, çift tıkla ekranı kaplama ve 8 yönlü kenar boyutlandırma sunar. |
| **8 Kategorili Ayarlar Merkezi** | `SettingsDialog` + `AppSettings` + `AegisToggleSwitch` | Sağlayıcılar & Canlı Modeller, Çıkarım Motoru, Persona/Hafıza/Otonomi, USER/SOUL Kimliği, Görünüm/Tema, AES-256 Kasa & Güvenlik, Eklentiler & Araçlar ile Depolama & Kısayollar sekmelerini tek merkezde toplar. |
| **Hibrit Hafıza Arama Motoru** | `HybridMemoryRetriever` (`MemoryRetriever` Stratejisi) | BM25 benzeri kelime/kök örtüşmesi, anlamsal etiket eşleşmesi, önem ağırlığı (`[0.0 - 1.0]`), üstel zaman aşımı (recency decay) ve sabitlenmiş (pinned) anı önceliğini birleştirir. |
| **Konsey Odası (Multi-Persona Council)** | `PersonaRoomService` + `PersonaRoomPane` | Birden fazla Persona'yı (*aegisAI*, *Prof. Ada*, *Sentinel*, *Hermes Polymath*) farklı beyinlerle aynı teknik problem etrafında çok turlu tartışmaya sokar. |
| **Taşınabilir `.aegis` Kapsülleri** | `PersonaPackService` | Bir Persona'yı tüm hafızası, görüşleri ve evrim geçmişiyle birlikte **SHA-256** doğrulamalı `.aegis` dosyası olarak dışa/içe aktarır (**API anahtarları asla kapsüle dahil edilmez**). |
| **4 Katmanlı API Güvenlik ve Anahtar Kasası** | `KeyVaultService` | `.env` otomatik yükleyici, ortam değişkenleri (`ENV_VAR`), uçucu RAM (`SESSION_MEMORY`) ve **AES-256-GCM + PBKDF2WithHmacSHA256 (`ENCRYPTED_VAULT`)** şifreli kasa mimarisi. |

---

## 3. Desteklenen 42 Yerel ve Küresel Sağlayıcı (`ProviderPreset`)

**aegisAI Studio**, hiçbir sahte/mock veri barındırmadan **42 gerçek sağlayıcı şablonu** ile gelir ve her sağlayıcıda **Canlı Bağlantı Testi + Aktif Modelleri Sorgula (`probeModelsAndHealth`)** özelliğini destekler:

* **Kodlama Ajanları & Akıllı Ağ Geçitleri:** **OpenCode (Zen Gateway)**, **CommandCode AI**, **Morph (Fast Apply & Routing)**, **GitHub Copilot / GitHub Models**, **Kilo Gateway**, **Abacus AI (RouteLLM)**, **OpenRouter**, **Nous Research Portal (Hermes)**.
* **Öncü Bulut Modelleri (Frontier Cloud):** **OpenAI**, **Anthropic Claude**, **Google Gemini (OpenAI Uyumlu)**, **Google Vertex AI**, **DeepSeek**, **xAI (Grok)**, **Mistral AI**, **Cohere**, **Perplexity (Sonar)**, **Meta Llama API**.
* **Yüksek Hızlı Çıkarım Bulutları (Fast Inference):** **Groq (LPU)**, **NVIDIA NIM**, **Cerebras Inference**, **SambaNova Cloud**, **Fireworks AI**, **Together AI**, **DeepInfra**, **Hugging Face Router**, **Novita AI**, **Venice AI (Uncensored)**.
* **Küresel & Türkiye Yapay Zeka Ekosistemi:** **EVREN LLM ([evren.ssyz.org.tr](http://evren.ssyz.org.tr/) — `https://evren-llmapi.ssyz.org.tr/v1`)**, **Kimi (Moonshot Global)**, **Moonshot AI**, **Z.ai (Zhipu GLM)**, **MiniMax**, **Xiaomi MiMo**, **Alibaba Cloud DashScope (Qwen)**, **SiliconFlow**.
* **Yerel GPU Sunucuları & Özel Uç Noktalar:** **Ollama (`:11434`)**, **LM Studio (`:1234`)**, **vLLM (`:8000`)**, **llama.cpp Server (`:8080`)**, **LocalAI (`:8080`)**, **Özel OpenAI Uyumlu Sunucu (`Custom Endpoint`)**.

---

## 4. Çok Katmanlı API Kimlik Doğrulama ve Sır Güvenliği (`KeyVaultService`)

**aegisAI Studio**, açık kaynak ve kurumsal güvenlik standartlarına uygun olarak **sıfır sızıntı (*Zero-Leakage*)** prensibiyle çalışır. Sohbet kayıtlarına (`conversations/*.json`), persona dosyalarına (`personas/*.json`), profil yapılandırmalarına (`profiles.json`) veya `.aegis` kapsüllerine **asla düz metin API anahtarı yazılmaz**.

1. **Katman 1 — Şifreli Yerel Kasa (`ENCRYPTED_VAULT` — `~/.aegisai/vault.enc`):** Anahtarlar diskte `AES/GCM/NoPadding` (**256-bit AES**, **128-bit GCM kimlik doğrulama etiketi**) ve `PBKDF2WithHmacSHA256` (**65.536 iterasyon**, **128-bit Salt**, **96-bit IV**) ile şifrelenir.
2. **Katman 2 — Otomatik `.env` ve Ortam Değişkeni Çözücü (`ENV_VAR`):** Uygulama açılışında `./.env`, `~/.aegisai/.env` ve işletim sistemi ortam değişkenlerini (`System.getenv`) otomatik olarak tarar (tüm 37 değişken için [`.env.example`](.env.example) dosyasına bakabilirsiniz).
3. **Katman 3 — Uçucu Oturum Belleği (`SESSION_MEMORY`):** Yalnızca aktif RAM (`ConcurrentHashMap`) üzerinde tutulur; uygulama kapatıldığında tamamen silinir.
4. **Katman 4 — Yerel Sunucu / Anahtarsız Mod (`NONE`) & Protokol Başlık İzolasyonu:** `OpenAiCompatibleProvider` standart `Authorization: Bearer <token>` başlığını kullanırken, `AnthropicProvider` yerel `x-api-key: <token>` ve `anthropic-version: 2023-06-01` başlıklarını izole biçimde uygular.

---

## 5. Mimari Yapı ve Paket Organizasyonu

```text
com.aegissoft.aegisai
├── App.java & Launcher.java                  # Çerçevesiz (Undecorated) JavaFX giriş noktası ve Portable başlatıcı
├── model/                                    # Kapsüllenmiş Domain Varlıkları
│   ├── Persona.java, Mood.java, Opinion.java, Goal.java, ReflectionRecord.java, PersonaSnapshot.java
│   ├── MemoryEntry.java & MemoryType.java    # Çok katmanlı uzun süreli anı birimi ve kategorileri
│   ├── Conversation.java & ChatMessage.java  # Sohbet oturumu ve düşünme izi (<think>) destekli mesajlar
│   ├── ProviderProfile.java & ProviderPreset.java # 42 gerçek sağlayıcı şablonu ve profil yapılandırması
│   ├── ProviderProbeResult.java              # Canlı bağlantı testi ve aktif model sorgulama sonucu
│   ├── AppSettings.java                      # Kalıcı uygulama, arayüz, model ve güvenlik ayarları modeli
│   └── ProviderProtocol.java, KeySourceType.java, Role.java, ChatRequest.java
├── provider/                                 # Çok Biçimli (Polymorphic) "Beyin" Katmanı
│   ├── LLMProvider.java, StreamListener.java, StreamSession.java
│   ├── AbstractHttpProvider.java             # Template Method deseniyle ortak HTTP/SSE, zaman aşımı ve hata yönetimi
│   ├── OpenAiCompatibleProvider.java         # OpenAI, OpenRouter, Gemini, DeepSeek, Groq, EVREN LLM, NIM vb.
│   ├── OllamaProvider.java                   # Yerel Ollama sunucusu (/api/chat NDJSON & /api/tags model keşfi)
│   ├── AnthropicProvider.java                # Anthropic Claude yerel Messages API & /v1/models keşfi
│   └── ProviderFactory.java                  # Factory deseniyle protokole göre sağlayıcı üreticisi
├── memory/                                   # Uzun Süreli Hafıza ve Hibrit Geri Çağırma Katmanı
│   └── MemoryStore.java, JsonMemoryStore.java, MemoryRetriever.java, HybridMemoryRetriever.java
├── persona/                                  # Yansıma, Beyin Nakli ve Konsey Motoru
│   └── PersonaPromptBuilder.java, AutonomyPolicy.java, ReflectionService.java, PersonaPackService.java, PersonaRoomService.java
├── storage/                                  # Yerel Disk Kalıcılık Katmanı (~/.aegisai/)
│   └── AppPaths.java, Repository.java, JsonConversationRepository.java, JsonPersonaRepository.java, JsonProfileRepository.java, JsonSettingsRepository.java
├── service/                                  # Uygulama Servisleri ve Güvenlik Katmanı
│   └── ChatService.java, ProviderRegistry.java, KeyVaultService.java, ExportService.java, StatsService.java
├── exception/                                # Özel İstisna (Exception) Hiyerarşisi
│   └── AegisException, ProviderException, AuthException, RateLimitException, ConnectionException, StorageException
└── ui/                                       # Material You (M3) JavaFX Arayüz Katmanı
    ├── WindowChromeHelper.java               # Özel başlık çubuğu sürükleme ve 8 yönlü kenar boyutlandırma motoru
    ├── SettingsDialog.java & AegisToggleSwitch.java # 8 kategorili Ayarlar & 42 Sağlayıcı Merkezi
    ├── MarkdownRenderer.java & MessageCell.java # Zengin Markdown ve kod bloğu oluşturucu
    ├── ThemeManager.java, MotionEngine.java, AegisIcons.java, KrakenLogoView.java
    └── MainView.java, ChatController.java, SidebarPane.java, ChatPane.java, InnerVoicePane.java, PersonaRoomPane.java
```

---

## 6. Kurulum, Portable Derleme (.jar / .exe) ve Otomatik Test Sistemi

### Yöntem 0 — Hazır Release Paketini İndir ve Çalıştır (Önerilen)
En son sürüm ve tüm paketler: **[GitHub Releases](https://github.com/MrSpy00/aegisAI-Studio/releases/latest)**

| Release Paketi | Açıklama |
| :--- | :--- |
| `aegisAI-Studio-1.0.0-windows-x64.zip` | Gömülü Java 21 runtime içeren bağımsız Windows x64 uygulaması. Arşivi çıkarıp `aegisAI-Studio.exe` dosyasını çalıştırın; JDK kurulumu gerekmez. |
| `aegisAI-Studio-1.0.0-windows-portable.zip` | `aegisAI-Studio.exe`, `aegisAI-Studio.bat` ve taşınabilir Fat-JAR içeren hafif paket. Java 21+ gerektirir. |
| `aegisai-studio-1.0.0-portable.jar` | Tek dosyalık taşınabilir Fat-JAR. `java -jar aegisai-studio-1.0.0-portable.jar` ile çalışır. |
| `SHA256SUMS.txt` | Tüm release dosyalarının SHA-256 doğrulama özetleri. |

### Yöntem 1 — Tek Tıkla Başlatma (`aegisAI-Studio.bat`)
Proje kök dizinindeki **[`aegisAI-Studio.bat`](aegisAI-Studio.bat)** dosyasına çift tıklamanız yeterlidir. Maven Wrapper (`mvnw` / `mvnw.cmd`) eksik Maven sürümünü otomatik indirir.

### Yöntem 2 — Taşınabilir Tek Dosya JAR (`Portable Fat-JAR`) ve Yerel EXE (`aegisAI-Studio.exe`) ile Başlatma
Doğrudan proje kök dizinindeki derlenmiş taşınabilir çalıştırıcıları kullanabilirsiniz:
```powershell
# Yerel C# Windows Başlatıcı (Özel Kraken simgesiyle Java runtime'ı otomatik bulur ve başlatır)
.\aegisAI-Studio.exe

# veya doğrudan Taşınabilir Fat-JAR
java -jar aegisai-studio-1.0.0-portable.jar
```
Yeniden derlemek için:
```powershell
.\mvnw.cmd clean package
```

### Yöntem 3 — Yerel Windows `.exe` Uygulaması Üretme (`jpackage`)
Çok çözünürlüklü Kraken `.ico` simgesiyle gömülü çalışma zamanına sahip **`dist\aegisAI-Studio\aegisAI-Studio.exe`** paketini oluşturmak için:
```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\build-portable-exe.ps1
```

### Yöntem 4 — Geliştirici Modunda Çalıştırma ve 60 Otomatik Denetim Testi
```powershell
.\mvnw.cmd clean test
.\mvnw.cmd javafx:run
```

---
---

<a id="english-documentation"></a>
# <img src="assets/icons/flag-gb.svg" width="28" height="19" alt="" align="absmiddle" /> English Documentation

## 1. Vision & Core Thesis: *"The Persona Persists, The Model Changes"*

In conventional AI desktop and web clients, a "persona" or "assistant" is nothing more than a transient `systemPrompt` string sent to an API endpoint. Whenever you switch models, start a new chat, or restart the client, that entity's memory, lived context, evolving technical opinions, and intellectual rapport with you vanish completely.

Architected by **[MrSpy00](https://github.com/MrSpy00)** at **[aegisSoft (aegissoft.com.tr)](https://aegissoft.com.tr)**, **aegisAI Studio** solves this with a clean separation:

> **An LLM is merely a replaceable "Brain" (`LLMProvider`); the persistent entity is the "Persona" (`Persona`) stored with its memory and opinions on your local disk.**

1. **Persistent `Persona` Model:** Every Persona owns its **Identity Frame (`identityFrame`)**, **Core Values (`coreValues`)**, a 4-dimensional **Mood Vector (`Mood`: Valence, Energy, Trust, Curiosity)**, **Opinions (`List<Opinion>`)**, **Goals (`List<Goal>`)**, a **Reflection Journal (`List<ReflectionRecord>`)**, **State Snapshots (`List<PersonaSnapshot>`)**, and a dedicated **Long-Term Memory Store (`MemoryStore`)**.
2. **Live Brain Transplant (*Runtime Model Swapping*):** Mid-conversation, you can seamlessly switch across **42 real cloud and local providers** (**OpenCode**, **Anthropic Claude**, **Google Gemini**, **NVIDIA NIM**, **DeepSeek**, **EVREN LLM**, **OpenRouter**, **Nous Hermes**, **Ollama**, **LM Studio**, **vLLM**). `PersonaPromptBuilder` and `HybridMemoryRetriever` dynamically compile the Persona's identity, current mood, relevant opinions, and highest-scoring memories into a model-agnostic prompt block—**the model changes, but the Persona stays the same.**
3. **Post-Session Reflection (`ReflectionService`):** At the end of a session, the Persona asynchronously reviews the dialogue, extracts durable memories (`USER_FACT`, `TECHNICAL_CONTEXT`, `EPISODIC`, `SELF_OPINION`), updates its opinion confidence scores, adjusts its mood vector, and writes a first-person journal entry.
4. **Principled Technical Objection (`AutonomyPolicy`):** Built-in anti-sycophancy guidelines empower the Persona to respectfully challenge architectural anti-patterns or requests that violate its core engineering values.

---

## 2. Key Architectural Highlights

| Capability | Implementation Class | Engineering Detail |
| :--- | :--- | :--- |
| **Live Brain Transplant** | `ChatService.prepareContext()` + `PersonaPromptBuilder` | Decouples `Persona` state from `LLMProvider` execution; injects living identity, mood, opinions, and retrieved memories into any target model at runtime. |
| **42 Real Providers & Live Model Discovery** | `ProviderPreset` + `LLMProvider.probeModelsAndHealth()` | Measures live endpoint latency (`ms`) and queries `/v1/models`, `/v1beta/models`, or `/api/tags` to populate the real active models served by each provider. |
| **Autonomous Multi-Tool & Sub-Agent Loop** | `ToolRegistry` + `ToolExecutionService` | Automatically executes live DuckDuckGo web search, agent teams (consensus), subagent delegation, sandboxed shell commands, calculator, system info, and workspace search. |
| **Live Stream Masking & Single-Bubble Synthesis** | `ChatController` + `toolCallDetectedInStream` | Intercepts raw tool/function call syntax in live SSE streams, executes the tool in the background, and generates a clean, single-bubble synthesis response with verified tool data. |
| **Smooth Auto-Scroll Lock** | `ChatPane.scrollToBottom()` + `ScrollBar` | Enforces two-pulse `ScrollBar` bottom lock during high-speed token generation and cell additions, keeping the newest messages pinned into view. |
| **Anti-Collapse Markdown Table Engine** | `MarkdownRenderer.flushTable()` + `ColumnConstraints` | Prevents table columns from squishing to single-character width using rigid column constraints, styled header cards, and horizontal `ScrollPane` containment. |
| **High-DPI Vector SVG Icons (`AegisIcons`)** | `AegisIcons` + JavaFX `SVGPath` | Eliminates OS font-dependent emoji glyphs with crisp vector SVG paths, preventing broken square box (`[]`) tofu artifacts across all Windows versions. |
| **70+ Language Code & Chat Export** | `ExportService` + `FileChooser` Filters | Canonical syntax detection across 70+ languages (C++, Rust, Go, Python, Java, TS, Kotlin, Dart) and Markdown/JSON/TXT export filters. |
| **Custom Theme-Integrated Window Chrome** | `StageStyle.UNDECORATED` + `WindowChromeHelper` | Replaces the native OS titlebar with a theme-integrated header bar (`─`, `□`/`❐`, `✕`), window drag, double-click maximize/restore, and 8-edge resize. |
| **8-Category Settings Center** | `SettingsDialog` + `AppSettings` + `AegisToggleSwitch` | Centralizes Providers & Live Probing, Inference Parameters, Persona/Memory/Autonomy, USER/SOUL Profile, Appearance/Theme, Security & AES-256 Vault, Tools & Plugins, and Storage & Shortcuts. |
| **Rich Native Markdown Renderer** | `MarkdownRenderer` + `MessageCell` | Converts headings, bold/italic spans, inline code badges, tables, blockquotes, lists, and copyable fenced code blocks into styled JavaFX nodes. |
| **Hybrid Memory Retrieval** | `HybridMemoryRetriever` (`MemoryRetriever` Strategy) | Combines BM25-inspired token/stem overlap, semantic tag matching, importance weighting (`[0.0 - 1.0]`), exponential recency decay, and pinned memory boosts. |
| **4-Tier Zero-Leak Key Vault** | `KeyVaultService` | Supports automatic `.env` parsing, OS environment variables (`ENV_VAR`), volatile RAM (`SESSION_MEMORY`), and **AES-256-GCM + PBKDF2 (`ENCRYPTED_VAULT`)**. |

---

## 3. Build, Portable Packaging (`.jar` / `.exe`) & Automated Verification

### 0. Download Prebuilt Release (Recommended)
Latest version and all packages: **[GitHub Releases](https://github.com/MrSpy00/aegisAI-Studio/releases/latest)**

| Release Package | Description |
| :--- | :--- |
| `aegisAI-Studio-1.0.0-windows-x64.zip` | Self-contained Windows x64 app image with bundled Java 21 runtime. Extract and run `aegisAI-Studio.exe`; no JDK installation required. |
| `aegisAI-Studio-1.0.0-windows-portable.zip` | Lightweight bundle with `aegisAI-Studio.exe`, `aegisAI-Studio.bat`, and the portable Fat-JAR. Requires Java 21+. |
| `aegisai-studio-1.0.0-portable.jar` | Standalone portable Fat-JAR; run with `java -jar aegisai-studio-1.0.0-portable.jar`. |
| `SHA256SUMS.txt` | SHA-256 checksums for all release assets. |

### 1. One-Click Windows Launch (`aegisAI-Studio.bat` / `aegisAI-Studio.exe`)
Double-click **[`aegisAI-Studio.bat`](aegisAI-Studio.bat)** or **[`aegisAI-Studio.exe`](aegisAI-Studio.exe)** in the project root. The Maven Wrapper (`mvnw` / `mvnw.cmd`) downloads Maven automatically if it is missing.

### 2. Build Portable Executable Fat-JAR
```powershell
.\mvnw.cmd clean package
java -jar aegisai-studio-1.0.0-portable.jar
```

### 3. Build Native Windows `.exe` Application Bundle (`jpackage`)
```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\build-portable-exe.ps1
```

### 4. Run the 60 Automated JUnit 5 Verification & Security Audit Tests
```powershell
.\mvnw.cmd clean test
```

---

## 4. License & Author

Distributed under the **MIT License**. See [`LICENSE`](LICENSE) for full details.

<div align="center">
  <sub>Architected &amp; Engineered by <a href="https://github.com/MrSpy00"><b>MrSpy00</b></a> &middot; <a href="https://aegissoft.com.tr"><b>aegisSoft (aegissoft.com.tr)</b></a> &middot; <a href="https://github.com/MrSpy00/aegisAI-Studio"><b>GitHub Repository</b></a></sub>
</div>
