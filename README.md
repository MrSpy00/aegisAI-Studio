<div align="center">

<img src="assets/logo/aegis-kraken-logo.svg" alt="aegisAI Studio — Crimson Kraken Emblem" width="152" height="152" />

# aegisAI Studio

### **"Kişi Kalır, Model Değişir" — Kalıcı Persona Varlığı & Çoklu-Sağlayıcı Yapay Zeka İş İstasyonu**
### **"The Persona Persists, The Model Changes" — Persistent Persona Entity & Multi-Provider AI Workstation**

[![Java 21+](https://img.shields.io/badge/Java-21%2B-B71C1C?style=for-the-badge&logo=openjdk&logoColor=white)](https://openjdk.org/projects/jdk/21/)
[![JavaFX 21](https://img.shields.io/badge/JavaFX-21.0.5-D32F2F?style=for-the-badge&logo=java&logoColor=white)](https://openjfx.io/)
[![Design System](https://img.shields.io/badge/UI%2FUX-Material%20You%20(M3)-8E24AA?style=for-the-badge)](src/main/resources/styles/material-you-base.css)
[![Security](https://img.shields.io/badge/Vault-AES--256--GCM%20Zero--Leak-2E7D32?style=for-the-badge)](src/main/java/com/aegissoft/aegisai/service/KeyVaultService.java)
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
<a href="docs/MASTER-BLUEPRINT-COMPLETE.md"><b>Tam Master Blueprint</b></a>

</div>

---

<a id="türkçe-dokümantasyon"></a>
# <img src="assets/icons/flag-tr.svg" width="28" height="19" alt="" align="absmiddle" /> Türkçe Dokümantasyon

## 1. Vizyon ve Çekirdek Felsefe: *"Kişi Kalır, Model Değişir"*

Geleneksel yapay zeka masaüstü ve web istemcilerinde bir "karakter" veya "asistan" yalnızca modele gönderilen geçici bir `systemPrompt` metninden ibarettir. Modeli değiştirdiğinizde, yeni bir sohbet açtığınızda veya uygulamayı kapattığınızda o varlığın hafızası, deneyimleri, içsel çıkarımları ve sizinle kurduğu entelektüel bağ tamamen silinir.

**[aegisSoft (aegissoft.com.tr)](https://aegissoft.com.tr)** bünyesinde **[MrSpy00](https://github.com/MrSpy00)** tarafından geliştirilen **aegisAI Studio**, bu paradigmayı kökten değiştirir:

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
| **Konsey Odası (Multi-Persona Council)** | `PersonaRoomService` + `PersonaRoomPane` | Birden fazla Persona'yı (*Aegis Prime*, *Prof. Ada*, *Sentinel*, *Hermes Polymath*) aynı teknik problem etrafında çok turlu tartışmaya sokar ve ortak sentez üretir. |
| **Taşınabilir `.aegis` Kapsülleri** | `PersonaPackService` | Bir Persona'yı tüm hafızası, görüşleri ve evrim geçmişiyle birlikte **SHA-256** doğrulamalı `.aegis` dosyası olarak dışa/içe aktarır (**API anahtarları asla kapsüle dahil edilmez**). |
| **4 Katmanlı API Güvenlik ve Anahtar Kasası** | `KeyVaultService` | `.env` otomatik yükleyici, ortam değişkenleri (`ENV_VAR`), uçucu RAM (`SESSION_MEMORY`) ve **AES-256-GCM + PBKDF2WithHmacSHA256 (`ENCRYPTED_VAULT`)** şifreli kasa mimarisi. |
| **Gerçek Zamanlı Akış & Anında İptal** | `AbstractHttpProvider` + `StreamSession` | SSE ve NDJSON akışlarını UI thread'ini bloklamadan okur; `Durdur` butonuna basıldığında doğrudan `InputStream.close()` çağrısıyla soketi anında keser. |
| **Material You (M3) Tonal Tasarım** | `ThemeManager` + `MotionEngine` + `AegisIcons` | Siber-noir veya yapay zeka klişelerinden (*AI slop*) tamamen arındırılmış; 4 canlı tonal palet (*Crimson Kraken*, *Alabaster Monet*, *Midnight Lavender*, *Sage Forest*), 60 FPS cubic-bezier animasyonlar ve %100 vektörel `SVGPath` ikon seti. |

---

## 3. Çok Katmanlı API Kimlik Doğrulama ve Sır Güvenliği (`KeyVaultService`)

**aegisAI Studio**, açık kaynak ve kurumsal güvenlik standartlarına uygun olarak **sıfır sızıntı (*Zero-Leakage*)** prensibiyle çalışır. Sohbet kayıtlarına (`conversations/*.json`), persona dosyalarına (`personas/*.json`), profil yapılandırmalarına (`profiles.json`) veya `.aegis` kapsüllerine **asla düz metin API anahtarı yazılmaz**.

Her sağlayıcı profili (`ProviderProfile`), kendi kimlik doğrulama kaynağını (`KeySourceType`) bağımsız olarak seçebilir:

1. **Katman 1 — Şifreli Yerel Kasa (`ENCRYPTED_VAULT` — `~/.aegisai/vault.enc`):**
   * Anahtarlar diskte `AES/GCM/NoPadding` (**256-bit AES**, **128-bit GCM kimlik doğrulama etiketi**) ile şifrelenir.
   * Şifreleme anahtarı, kullanıcının ana parolasından `PBKDF2WithHmacSHA256` (**65.536 iterasyon**, her kayıtta kriptografik `SecureRandom` ile üretilen **128-bit Salt** ve **96-bit IV**) ile türetilir.
   * Hatalı parola veya değiştirilmiş dosya durumunda GCM bütünlük doğrulaması anında `StorageException` fırlatır.
2. **Katman 2 — Otomatik `.env` ve Ortam Değişkeni Çözücü (`ENV_VAR`):**
   * Uygulama açılışında hem çalışma dizinindeki `.env` dosyasını hem `~/.aegisai/.env` dosyasını hem de işletim sistemi ortam değişkenlerini (`System.getenv`) otomatik olarak tarar (`OPENAI_API_KEY`, `ANTHROPIC_API_KEY`, `DEEPSEEK_API_KEY`, `NOUS_API_KEY`, `OPENROUTER_API_KEY`, `GROQ_API_KEY`).
   * `.gitignore` kuralları `.env` ve `vault.enc` dosyalarının Git'e eklenmesini kesin olarak engeller (örnek şablon için [`.env.example`](.env.example) dosyasına bakabilirsiniz).
3. **Katman 3 — Uçucu Oturum Belleği (`SESSION_MEMORY`):**
   * Yalnızca aktif RAM (`ConcurrentHashMap`) üzerinde tutulur; diske hiçbir bayt yazılmaz ve uygulama kapatıldığında veya `wipeSessionMemory()` çağrıldığında tamamen silinir.
4. **Katman 4 — Yerel Sunucu / Anahtarsız Mod (`NONE`) & Protokol Başlık İzolasyonu:**
   * **Ollama**, **LM Studio**, **vLLM** ve **Offline Mock Brain** yerel profilleri anahtarsız çalışır; uzak/tünellenmiş yerel sunucular için isteğe bağlı anahtar eklenebilir.
   * `OpenAiCompatibleProvider` standart `Authorization: Bearer <token>` başlığını kullanırken, `AnthropicProvider` yerel `x-api-key: <token>` ve `anthropic-version: 2023-06-01` başlıklarını izole biçimde uygular. `KeyVaultService.maskSecret()` metodu tüm günlüklerde anahtarları `nous...8899` biçiminde maskeler.

---

## 4. Mimari Yapı ve Paket Organizasyonu

Proje, katı **Tek Sorumluluk Prensibi (SRP)** ve **Katmanlı Mimari** kurallarına göre 7 ana pakete ayrılmıştır:

```text
com.aegissoft.aegisai
├── App.java & Launcher.java                  # JavaFX uygulama giriş noktası ve Portable JAR başlatıcısı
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
│   ├── KeyVaultService.java                  # AES-256-GCM + PBKDF2 şifreli yerel anahtar kasası ve .env yükleyici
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

## 5. Nesne Tabanlı Programlama (NTP / OOP) İlkeleri ve CRC Özeti

### 5.1. OOP 4 Temel Sütunu ve Tasarım Kalıpları
* **Kapsülleme (*Encapsulation*):** Tüm model sınıflarında alanlar `private` erişim belirleyicisiyle korunur. `Mood` sınıfında tüm duygu boyutları `[0.0, 1.0]` aralığına sıkıştırılır (`clampUnit`), `applyDelta()` ise tek seferlik değişimleri `[-0.25, +0.25]` ile sınırlar. `ProviderProfile.setTemperature()` `[0.0, 2.0]` dışındaki değerlerde `IllegalArgumentException` fırlatır.
* **Soyutlama (*Abstraction*):** Üst katman servisleri somut sınıflara değil; `LLMProvider`, `MemoryStore`, `MemoryRetriever`, `Repository<T, ID>` ve `StreamListener` arayüzlerine bağımlıdır.
* **Kalıtım (*Inheritance*):** `AbstractHttpProvider` soyut sınıfı; HTTP istemci yapılandırmasını, zaman aşımı yönetimini, `401`/`429` durum kodu ayrıştırmasını ve arka plan thread yönetimini üstlenir.
* **Çok Biçimlilik (*Polymorphism*):** Sahte kalıtım (*Taxonomania*) tuzağından kaçınılmıştır. Aynı protokolü konuşan sağlayıcılar (`OpenAI`, `DeepSeek`, `Groq`, `LM Studio`, `Nous Hermes`) veri katmanında `ProviderPreset` ile temsil edilirken; farklı ağ protokolü konuşanlar (`OpenAiCompatibleProvider` SSE, `OllamaProvider` NDJSON, `AnthropicProvider` Anthropic SSE, `MockProvider` yerel simülasyon) polimorfik alt sınıflar olarak ayrılmıştır.
* **GoF Tasarım Kalıpları:** **Strategy** (`LLMProvider`, `MemoryRetriever`), **Template Method** (`AbstractHttpProvider`), **Factory** (`ProviderFactory`), **Builder** (`ChatRequest.Builder`), **Observer** (`StreamListener`) ve **Repository** (`Repository<T, ID>`).

### 5.2. CRC (Class-Responsibility-Collaborator) Tablosu

| Sınıf / Arayüz | Bilişsel Sorumluluk (*Neyi Bilir?*) | Davranışsal Sorumluluk (*Neyi Yapar?*) | İşbirlikçiler (*Collaborators*) |
| :--- | :--- | :--- | :--- |
| **`Persona`** | Kimlik çerçevesi, çekirdek değerler, `Mood`, `Opinion` listesi, `Goal` listesi, `ReflectionRecord` günlüğü ve `PersonaSnapshot` geçmişi | Görüşleri günceller (`upsertOpinion`), durum kopyası alır (`captureSnapshot`) ve geçmiş bir duruma geri döner (`restoreSnapshot`) | `Mood`, `Opinion`, `Goal`, `ReflectionRecord`, `PersonaSnapshot` |
| **`PersonaPromptBuilder`** | Modelden bağımsız bilişsel bağlam şablonu ve yerel/bulut token bütçesi kuralları | `Persona` kimliğini, aktif ruh halini, görüşlerini, otonom itiraz politikasını ve seçilen anıları birleştirerek sistem istemini derler | `Persona`, `MemoryEntry`, `AutonomyPolicy` |
| **`HybridMemoryRetriever`** | Kelime/kök örtüşmesi, etiket ağırlığı, önem derecesi ve üstel zaman sönümlemesi katsayıları | Kullanıcı mesajına en uygun anıları puanlayıp sıralar (`relevant`, `computeScore`) | `MemoryStore`, `MemoryEntry`, `Persona` |
| **`ReflectionService`** | Yansıma JSON şeması ve hata-toleranslı ayrıştırma kuralları | Oturum sonunda diyalogdan yeni anılar, görüş güncellemeleri ve ruh hali değişimleri çıkarır (`reflectAsync`, `parseAndApplyReflectionSafely`) | `MemoryStore`, `Repository<Persona, String>`, `LLMProvider` |
| **`LLMProvider`** *(Arayüz)* | Bağlı olduğu `ProviderProfile` yapılandırması | `ChatRequest` nesnesini alıp gerçek zamanlı akış başlatır (`chat`), sağlık kontrolü yapar (`healthCheck`) | `ChatRequest`, `StreamListener`, `StreamSession` |
| **`AbstractHttpProvider`** | `HttpClient`, zaman aşımı süreleri ve HTTP durum kodu $\rightarrow$ `ProviderException` eşlemesi | Ağ isteğini yürütür, satır satır akışı okur ve iptal durumunda soketi kapatır | `KeyVaultService`, `StreamSession`, `StreamListener` |
| **`KeyVaultService`** | `AES-256-GCM` şifreleme parametreleri (`PBKDF2WithHmacSHA256`), `.env` önbelleği ve oturum RAM tablosu | API anahtarlarını `.env`, ortam değişkeni, RAM veya şifreli yerel kasadan çözer ve maskeler (`resolveKey`, `putVaultKey`, `maskSecret`) | `AppPaths`, `ProviderProfile` |
| **`ChatService`** | Aktif oturum, persona, beyin ve hafıza bileşenlerinin çalışma sırası | Beyin nakli bağlamını hazırlar (`prepareContext`), mesaj akışını yönetir (`sendMessage`) ve yansımayı tetikler | `ProviderRegistry`, `MemoryRetriever`, `PersonaPromptBuilder`, `ReflectionService` |

---

## 6. Kurulum, Portable Derleme (.jar / .exe) ve Otomatik Test Sistemi

**aegisAI Studio** hem geliştirici komut satırından hem **tek tıkla taşınabilir (Portable) Fat-JAR** olarak hem de **yerel Windows `.exe` uygulaması** olarak çalıştırılabilir:

### Yöntem 1 — Tek Tıkla Başlatma (`aegisAI-Studio.bat`)
Proje kök dizinindeki **[`aegisAI-Studio.bat`](aegisAI-Studio.bat)** dosyasına çift tıklamanız yeterlidir. Eğer portable paket henüz derlenmemişse otomatik olarak derler ve konsol penceresi açmadan doğrudan masaüstü arayüzünü başlatır.

### Yöntem 2 — Taşınabilir Tek Dosya JAR (`Portable Fat-JAR`) Üretme ve Çalıştırma
`maven-shade-plugin` yapılandırması sayesinde tüm JavaFX ve Gson bağımlılıklarını içeren tek dosyalık taşınabilir JAR üretilir:

```powershell
.\mvnw.cmd clean package
java -jar target\aegisai-studio-1.0.0-portable.jar
```

### Yöntem 3 — Yerel Windows `.exe` Uygulaması Üretme (`jpackage`)
JDK 21'in yerleşik `jpackage` aracıyla kendi gömülü çalışma zamanına sahip taşınabilir **`dist\aegisAI-Studio\aegisAI-Studio.exe`** paketini oluşturmak için:

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\build-portable-exe.ps1
```

### Yöntem 4 — Geliştirici Modunda Çalıştırma ve 19 Otomatik Denetim Testi
Projedeki **5 test sınıfı (toplam 19 otomatik test)**; tüm domain kapsüllemesini, Canlı Beyin Naklini, Hibrit Hafızayı, gömülü HTTP sunucusu üzerinde gerçek SSE/NDJSON akışını, Konsey Odasını, `AutonomyPolicy` itiraz motorunu, `.env` + `AES-256-GCM` anahtar kasasını ve **kaynak kodda sıfır sızıntı / sıfır yorum satırı** denetimini otomatik olarak doğrular:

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

Architected by **[MrSpy00](https://github.com/MrSpy00)** at **[aegisSoft (aegissoft.com.tr)](https://aegissoft.com.tr)**, **aegisAI Studio** fundamentally redefines this paradigm:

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
| **4-Tier Zero-Leak Key Vault** | `KeyVaultService` | Supports automatic `.env` parsing, OS environment variables (`ENV_VAR`), volatile RAM (`SESSION_MEMORY`), and **AES-256-GCM + PBKDF2 (`ENCRYPTED_VAULT`)**. |
| **True Stream Cancellation** | `AbstractHttpProvider` + `StreamSession` | Streams SSE and NDJSON chunks off the JavaFX UI thread; pressing `Stop` invokes `InputStream.close()` directly on the active HTTP socket for instant termination. |
| **Material You (M3) UI & Motion** | `ThemeManager` + `MotionEngine` + `AegisIcons` | Crafted with Material Design 3 tonal surface hierarchy (zero cyber-noir cliches, zero AI slop), 4 live tonal themes (*Crimson Kraken*, *Alabaster Monet*, *Midnight Lavender*, *Sage Forest*), 60 FPS cubic-bezier animations, and crisp vector `SVGPath` icons. |

---

## 3. Defense-in-Depth Authentication & Secret Management (`KeyVaultService`)

**aegisAI Studio** enforces a strict **Zero-Leakage** security posture. Plaintext API keys are never written to conversation logs, persona JSON files, profile configs, or `.aegis` capsules:

1. **Tier 1 — AES-256-GCM Authenticated Local Vault (`ENCRYPTED_VAULT` — `~/.aegisai/vault.enc`):** Encrypts keys at rest using `AES/GCM/NoPadding` (256-bit key, 128-bit authentication tag) derived via `PBKDF2WithHmacSHA256` (65,536 iterations, fresh 128-bit cryptographic salt and 96-bit IV per write).
2. **Tier 2 — Automatic `.env` & Environment Variable Resolver (`ENV_VAR`):** Automatically loads variables from `./.env`, `~/.aegisai/.env`, and OS environment variables (`System.getenv`). See [`.env.example`](.env.example).
3. **Tier 3 — Volatile Session Memory (`SESSION_MEMORY`):** Holds temporary keys strictly in process RAM (`ConcurrentHashMap`) and wipes them via `wipeSessionMemory()`.
4. **Tier 4 — Protocol-Specific Auth Headers & Secret Masking:** Automatically dispatches `Authorization: Bearer <key>` for OpenAI-compatible endpoints and `x-api-key: <key>` + `anthropic-version: 2023-06-01` for Anthropic Claude, while `KeyVaultService.maskSecret()` redacts keys across all diagnostic strings.

---

## 4. Object-Oriented Programming (OOP) & Design Patterns Proof

* **Encapsulation:** All domain fields are `private` with strict invariant enforcement (`Mood` clamps metrics to `[0.0, 1.0]`; `ProviderProfile` validates temperature `[0.0, 2.0]` and token bounds).
* **Abstraction:** High-level services depend strictly on `LLMProvider`, `MemoryStore`, `MemoryRetriever`, `Repository<T, ID>`, and `StreamListener` interfaces.
* **Inheritance:** `AbstractHttpProvider` centralizes HTTP connection management, timeout handling, HTTP status-to-exception mapping (`401` $\rightarrow$ `AuthException`, `429` $\rightarrow$ `RateLimitException`), and stream lifecycle control.
* **Polymorphism:** Avoids the *Taxonomania* (fake inheritance) anti-pattern. Providers sharing the OpenAI SSE wire protocol (`OpenAI`, `LM Studio`, `vLLM`, `DeepSeek`, `Groq`, `OpenRouter`, `Nous Hermes`) are parameterized via `ProviderPreset` and handled by `OpenAiCompatibleProvider`, whereas distinct wire protocols (`OllamaProvider` NDJSON, `AnthropicProvider` Anthropic Messages SSE, `MockProvider` local cognitive simulator) override `buildHttpRequest()` and `parseStreamLine()`.
* **GoF Design Patterns Applied:** **Strategy**, **Template Method**, **Factory**, **Builder**, **Observer**, and **Repository**.

---

## 5. Build, Portable Packaging (`.jar` / `.exe`) & Automated Verification

### 1. One-Click Windows Launch (`aegisAI-Studio.bat`)
Double-click **[`aegisAI-Studio.bat`](aegisAI-Studio.bat)** in the project root. It automatically builds `target/aegisai-studio-1.0.0-portable.jar` on first run and launches the desktop workstation via `javaw`.

### 2. Build Portable Executable Fat-JAR
```powershell
.\mvnw.cmd clean package
java -jar target\aegisai-studio-1.0.0-portable.jar
```

### 3. Build Native Windows `.exe` Application Bundle (`jpackage`)
```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\build-portable-exe.ps1
```

### 4. Run the 19 Automated JUnit 5 Verification & Security Audit Tests
```powershell
.\mvnw.cmd clean test
```

---

## 6. License & Author

Distributed under the **MIT License**. See [`LICENSE`](LICENSE) for full details.

<div align="center">
  <sub>Architected &amp; Engineered by <a href="https://github.com/MrSpy00"><b>MrSpy00</b></a> &middot; <a href="https://aegissoft.com.tr"><b>aegisSoft (aegissoft.com.tr)</b></a> &middot; <a href="https://github.com/MrSpy00/aegisAI-Studio"><b>GitHub Repository</b></a></sub>
</div>
