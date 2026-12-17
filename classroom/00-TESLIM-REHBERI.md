# aegisAI Studio — Ders Projesi Teslim Paketi (`classroom/`)

Bu klasör, **Nesne Tabanlı Programlama (NTP / OOP) ve GUI Tasarımı** dersi proje ödevi için hazırlanan tüm akademik dokümantasyonu, UML ve CRC görsellerini, tanıtım videosunu ve sunum dosyasını içerir. Derlenebilir Java 21 + JavaFX 21 + Maven projesi, testler ve taşınabilir JAR bu deponun kök dizinindedir (`../`).

## Klasör İçeriği

| Dosya / Dizin | Açıklama |
| :--- | :--- |
| [`01-Proje-Senaryosu-Amac-ve-Gereksinim.md`](01-Proje-Senaryosu-Amac-ve-Gereksinim.md) | Tam proje senaryosu, projeye neden ihtiyaç duyulduğu, amaç/hedefler, arayüz görüntüleri ve mevcut araçlardan teknik farkları. |
| [`02-CRC-Kartlari.md`](02-CRC-Kartlari.md) | Tüm sistem sınıf ve arayüzlerinin Sorumluluk ve İşbirlikçi ilişkilerini gösteren CRC kartları ve görsel matrisi. |
| [`03-UML-Diyagramlari.md`](03-UML-Diyagramlari.md) & [`03-UML-Mimari-Diyagramlari.puml`](03-UML-Mimari-Diyagramlari.puml) | Kullanım Senaryosu, Sınıf, Sıralama, Durum ve Paket UML diyagramları (Mermaid kaynak kodu, PlantUML dosyası ve PNG çıktıları). |
| [`04-Hoca-Savunma-ve-Soru-Cevap-Kilavuzu.md`](04-Hoca-Savunma-ve-Soru-Cevap-Kilavuzu.md) | Ders yürütücüsü / jüri karşısında sorulabilecek mimari, OOP ve güvenlik sorularına kod tabanından kanıtlı cevaplar. |
| [`gorseller/`](gorseller/) | Gerçek JavaFX arayüz ekran görüntüleri (koyu/açık tema, Konsey Odası, Ayarlar Stüdyosu), CRC matrisi ve 5 UML diyagramının yüksek çözünürlüklü PNG dosyaları. |
| [`tanitim-videosu/`](tanitim-videosu/) | Dış ses olmadan Türkçe ekran metinleriyle hazırlanan tanıtım videosu (`aegisAI-Studio-Tanitim-Videosu.mp4`), kapak görseli ve kısa özet metni. |
| [`aegisAI-Studio-Kisi-Kalir-Model-Degisir.pptx`](aegisAI-Studio-Kisi-Kalir-Model-Degisir.pptx) | Proje sunumu için hazırlanan PowerPoint dosyası. |

> Not: Önceki teslim paketlerinde bulunan kopya proje klasörü ve `.rar` arşivleri depoya dahil edilmez; kanonik kaynak kod ve taşınabilir JAR depo kökündedir.

---

## Java GUI Projesini Çalıştırma ve Test Etme

Proje kök dizininde (`../`) aşağıdaki yöntemlerden biri kullanılabilir:

### 1. Tek Komutla Taşınabilir Çalıştırma (JDK/JRE 21+ ile)
```powershell
cd ..
java -jar aegisai-studio-1.0.0-portable.jar
```
*(Windows ortamında `aegisAI-Studio.bat` dosyasına çift tıklanabilir.)*

### 2. Maven ile Kaynak Koddan Derleme ve GUI Başlatma
```powershell
cd ..
.\mvnw.cmd javafx:run
```

### 3. Otomatik Birim ve Güvenlik Testlerini Çalıştırma (60 JUnit 5 Testi)
```powershell
cd ..
.\mvnw.cmd clean test
```
