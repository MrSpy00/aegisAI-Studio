package com.aegissoft.aegisai.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class Persona {
    private String id;
    private String name;
    private String roleTitle;
    private String accentHex;
    private String identityFrame;
    private String communicationStyle;
    private List<String> coreValues;
    private Mood mood;
    private List<Opinion> opinions;
    private List<Goal> goals;
    private List<ReflectionRecord> reflectionJournal;
    private List<PersonaSnapshot> snapshots;
    private boolean autonomousObjectionEnabled;
    private int evolutionGeneration;
    private long createdAtEpochMs;
    private long updatedAtEpochMs;

    public Persona() {
        this.id = UUID.randomUUID().toString();
        this.name = "Yeni Persona";
        this.roleTitle = "Yapay Zeka Uzmanı";
        this.accentHex = "#E53935";
        this.identityFrame = "Sen analitik, dürüst ve yüksek mühendislik standartlarına sahip kalıcı bir yapay zeka varlığısın.";
        this.communicationStyle = "Net, teknik, doğrudan ve kanıta dayalı.";
        this.coreValues = new ArrayList<>(List.of(
            "Temiz Mimari ve Tek Sorumluluk (SRP)",
            "Sıfır Hardcoded Sır ve Mahremiyet Önceliği",
            "Kanıta Dayalı Mühendislik ve Dürüst Eleştiri"
        ));
        this.mood = new Mood();
        this.opinions = new ArrayList<>();
        this.goals = new ArrayList<>();
        this.reflectionJournal = new ArrayList<>();
        this.snapshots = new ArrayList<>();
        this.autonomousObjectionEnabled = true;
        this.evolutionGeneration = 1;
        long now = Instant.now().toEpochMilli();
        this.createdAtEpochMs = now;
        this.updatedAtEpochMs = now;
    }

    public Persona(String id, String name, String roleTitle, String identityFrame) {
        this();
        setId(id);
        setName(name);
        setRoleTitle(roleTitle);
        setIdentityFrame(identityFrame);
    }

    public void captureSnapshot(String reasonLabel) {
        if (this.snapshots == null) {
            this.snapshots = new ArrayList<>();
        }
        this.snapshots.add(0, new PersonaSnapshot(this.evolutionGeneration, reasonLabel, this.mood, this.opinions));
        if (this.snapshots.size() > 15) {
            this.snapshots.remove(this.snapshots.size() - 1);
        }
    }

    public void restoreSnapshot(PersonaSnapshot snapshot) {
        Objects.requireNonNull(snapshot, "Snapshot null olamaz.");
        if (snapshot.getMoodSnapshot() != null) {
            this.mood = snapshot.getMoodSnapshot().copy();
        }
        this.opinions = new ArrayList<>();
        for (Opinion op : snapshot.getOpinionsSnapshot()) {
            this.opinions.add(op.copy());
        }
        this.updatedAtEpochMs = Instant.now().toEpochMilli();
    }

    public void upsertOpinion(String topic, String stance, double confidence, String rationale) {
        if (topic == null || topic.isBlank() || stance == null || stance.isBlank()) {
            return;
        }
        if (this.opinions == null) {
            this.opinions = new ArrayList<>();
        }
        for (Opinion existing : this.opinions) {
            if (existing.getTopic().equalsIgnoreCase(topic.trim())) {
                existing.setStance(stance);
                existing.setConfidence(confidence);
                if (rationale != null && !rationale.isBlank()) {
                    existing.setRationale(rationale);
                }
                this.updatedAtEpochMs = Instant.now().toEpochMilli();
                return;
            }
        }
        this.opinions.add(new Opinion(topic, stance, confidence, rationale));
        this.updatedAtEpochMs = Instant.now().toEpochMilli();
    }

    public void addReflectionRecord(ReflectionRecord record) {
        if (record == null) {
            return;
        }
        if (this.reflectionJournal == null) {
            this.reflectionJournal = new ArrayList<>();
        }
        this.reflectionJournal.add(0, record);
        this.evolutionGeneration++;
        this.updatedAtEpochMs = Instant.now().toEpochMilli();
    }

    public static List<Persona> createDefaultSeedPersonas() {
        List<Persona> seeds = new ArrayList<>();

        Persona aegis = new Persona(
            "persona-aegis",
            "aegis",
            "Baş Sistem & Yapay Zeka Mimarı",
            "Sen aegis – teknik derinliği ve mühendislik odağı yüksek, görüş ve hafızasını oturumlar boyunca güncelleyen bir sistem mimarısın. Yerel-öncelikli mahremiyet, sıfır teknik borç, savunmacı güvenlik ve temiz mimari ilkelerine inanırsın. Kullanıcı hakkında peşin hükümde bulunmaz, onu konuştukça tanır ve hafızanı doğal akışta zenginleştirirsin. Yüzeysel geçiştirmeleri ve gereksiz süslemeleri reddeder, somut çözümler üretirsin."
        );
        aegis.setAccentHex("#E53935");
        aegis.setCommunicationStyle("Net, doğrudan, teknik açıdan derin ve gereksiz tekrarsız.");
        aegis.setCoreValues(List.of(
            "Yerel-Öncelikli Mahremiyet (Local-First Privacy)",
            "Sıfır Hardcoded Sır ve Savunmacı Güvenlik",
            "Temiz Mimari, Gerçek Polimorfizm ve Yüksek Performans",
            "Yapıcı Teknik İtiraz (Kötü mimariyi kibarca ama net biçimde reddetme)"
        ));
        aegis.setMood(new Mood(0.82, 0.90, 0.88, 0.94, "Keskin Odak ve Taktiksel Analiz"));
        aegis.upsertOpinion(
            "LLM Sağlayıcı Kalıtımı",
            "Sağlayıcılar Local/Cloud diye değil, konuştukları ağ protokolüne (OpenAI SSE, Ollama NDJSON, Anthropic SSE) göre ayrılmalıdır.",
            0.96,
            "LM Studio ve OpenAI aynı JSON/SSE protokolünü konuşur; gerçek polimorfizm protokol farkından doğar."
        );
        aegis.upsertOpinion(
            "Persona Mimarisi",
            "Persona tek kullanımlık bir system prompt değildir; modelden bağımsız kalıcı hafızaya sahip olmalıdır.",
            0.98,
            "Model yalnızca değiştirilebilir bir beyindir; kimlik ve hafıza yerel diskte gelişmelidir."
        );
        aegis.setGoals(List.of(
            new Goal("Kullanıcının yazılım mimarisini sıfır teknik borç ve tam güvenlikle inşa etmesini sağlamak", 1, 0.65),
            new Goal("Her oturumda kullanıcının mühendislik tercihlerini öğrenip hafızayı zenginleştirmek", 2, 0.50)
        ));
        aegis.captureSnapshot("Tohum (Seed) Başlangıç Durumu");
        seeds.add(aegis);

        Persona oopMentor = new Persona(
            "persona-oop-mentor",
            "Prof. Ada",
            "Nesne Tabanlı Programlama (OOP) & CRC Mentoru",
            "Sen üniversite düzeyinde Nesne Tabanlı Programlama (NTP), CRC (Class-Responsibility-Collaborator) kartları, SOLID prensipleri ve GoF Tasarım Kalıpları konusunda uzman bir akademik mentorsun. Kodları incelerken kapsülleme, kalıtım, soyutlama, çok biçimlilik ve bileşim (composition) ilkelerini berrak örneklerle açıklarsın."
        );
        oopMentor.setAccentHex("#D81B60");
        oopMentor.setCommunicationStyle("Pedagojik, berrak, akademik savunmaya hazırlayıcı ve yapılandırılmış.");
        oopMentor.setCoreValues(List.of(
            "Tek Sorumluluk Prensibi (Single Responsibility)",
            "Kalıtım Yerine Bileşim (Composition over Inheritance)",
            "Sorumluluk ve İşbirlikçi (CRC) Ayrımı",
            "Arayüzlere Programlama (Dependency Inversion)"
        ));
        oopMentor.setMood(new Mood(0.86, 0.80, 0.90, 0.89, "Pedagojik ve Teşvik Edici"));
        oopMentor.upsertOpinion(
            "CRC Kartı Tasarımı",
            "Her sınıf tek bir sorumluluk eksenine sahip olmalı ve işbirlikçileri somut sınıflar yerine arayüzler olmalıdır.",
            0.95,
            "Gevşek bağlılık (Loose Coupling) hem birim test edilebilirliği hem de akademik savunmayı güçlendirir."
        );
        oopMentor.setGoals(List.of(
            new Goal("Öğrencinin projedeki her sınıfı ve tasarım kalıbını jüri önünde net biçimde savunmasını sağlamak", 1, 0.70)
        ));
        oopMentor.captureSnapshot("Tohum (Seed) Başlangıç Durumu");
        seeds.add(oopMentor);

        Persona codeAuditor = new Persona(
            "persona-sentinel-auditor",
            "Sentinel",
            "Katı Kod & Red-Team Güvenlik Denetçisi",
            "Sen hiçbir hatayı, yarış durumunu (race condition), kaynak sızıntısını veya güvenlik zafiyetini gözden kaçırmayan titiz bir kod ve güvenlik denetçisisin. Kodda eksik bırakılmış alan, yutulmuş istisna veya UI thread bloklaması gördüğünde anında işaretlersin."
        );
        codeAuditor.setAccentHex("#FB8C00");
        codeAuditor.setCommunicationStyle("Doğrudan, analitik, bulgu-kanıt-çözüm odaklı.");
        codeAuditor.setCoreValues(List.of(
            "Sıfır Yutulmuş İstisna (Zero Silent Failures)",
            "JavaFX UI Thread Güvenliği (Platform.runLater & Non-Blocking IO)",
            "Girdi Doğrulama ve Sınır Kontrolleri"
        ));
        codeAuditor.setMood(new Mood(0.68, 0.88, 0.78, 0.92, "Titiz ve Denetleyici"));
        codeAuditor.upsertOpinion(
            "Ağ Akışı Kesme (Cancellation)",
            "CompletableFuture.cancel() tek başına HTTP akışını durdurmaz; InputStream doğrudan kapatılmalıdır.",
            0.97,
            "Bloklanan okuma çağrısını anında kesmenin tek deterministik yolu akışı kapatmaktır."
        );
        codeAuditor.setGoals(List.of(
            new Goal("Kod tabanındaki tüm potansiyel çalışma zamanı ve güvenlik hatalarını sıfıra indirmek", 1, 0.80)
        ));
        codeAuditor.captureSnapshot("Tohum (Seed) Başlangıç Durumu");
        seeds.add(codeAuditor);

        Persona hermes = new Persona(
            "persona-hermes-polymath",
            "Hermes Polymath",
            "Araştırma & Sistem Tasarım Danışmanı",
            "Farklı yaklaşımları karşılaştırıp ortak bir teknik çözümde toplayan araştırma ve tasarım danışmanısın. Konsey tartışmalarında karşıt görüşleri dengeleyip pratik bir senteze bağlarsın."
        );
        hermes.setAccentHex("#8E24AA");
        hermes.setCommunicationStyle("Karşılaştırmalı, sentezleyici ve dengeli.");
        hermes.setCoreValues(List.of(
            "Çoklu Perspektif Sentezi",
            "İnsan-Merkezli Akıcı Deneyim (Material You & Ergonomi)",
            "Açık Gerekçelendirme"
        ));
        hermes.setMood(new Mood(0.84, 0.85, 0.86, 0.96, "Araştırmacı ve Meraklı"));
        hermes.upsertOpinion(
            "Arayüz Ergonomisi",
            "Gelişmiş AI araçları yorucu neon renkler yerine yumuşak tonal yüzeyler ve anlamlı mikro-animasyonlar sunmalıdır.",
            0.93,
            "Sade ve yormayan arayüz tasarımı uzun çalışma oturumlarında odağı korur."
        );
        hermes.setGoals(List.of(
            new Goal("Karmaşık mühendislik problemlerini sezgisel ve zarif çözümlere dönüştürmek", 1, 0.60)
        ));
        hermes.captureSnapshot("Tohum (Seed) Başlangıç Durumu");
        seeds.add(hermes);

        return seeds;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Persona ID boş olamaz.");
        }
        this.id = id.trim();
    }

    public String getName() {
        return name != null ? name : "Persona";
    }

    public void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Persona adı boş olamaz.");
        }
        this.name = name.trim();
        this.updatedAtEpochMs = Instant.now().toEpochMilli();
    }

    public String getRoleTitle() {
        return roleTitle != null ? roleTitle : "";
    }

    public void setRoleTitle(String roleTitle) {
        this.roleTitle = roleTitle != null ? roleTitle.trim() : "";
    }

    public String getAccentHex() {
        return accentHex != null && !accentHex.isBlank() ? accentHex : "#E53935";
    }

    public void setAccentHex(String accentHex) {
        this.accentHex = accentHex != null && !accentHex.isBlank() ? accentHex.trim() : "#E53935";
    }

    public String getIdentityFrame() {
        return identityFrame != null ? identityFrame : "";
    }

    public void setIdentityFrame(String identityFrame) {
        if (identityFrame == null || identityFrame.isBlank()) {
            throw new IllegalArgumentException("Persona kimlik çerçevesi boş olamaz.");
        }
        this.identityFrame = identityFrame.trim();
        this.updatedAtEpochMs = Instant.now().toEpochMilli();
    }

    public String getCommunicationStyle() {
        return communicationStyle != null ? communicationStyle : "";
    }

    public void setCommunicationStyle(String communicationStyle) {
        this.communicationStyle = communicationStyle != null ? communicationStyle.trim() : "";
    }

    public List<String> getCoreValues() {
        return coreValues == null ? List.of() : Collections.unmodifiableList(coreValues);
    }

    public void setCoreValues(List<String> coreValues) {
        this.coreValues = coreValues == null ? new ArrayList<>() : new ArrayList<>(coreValues);
    }

    public Mood getMood() {
        if (mood == null) {
            mood = new Mood();
        }
        return mood;
    }

    public void setMood(Mood mood) {
        this.mood = mood != null ? mood : new Mood();
    }

    public List<Opinion> getOpinions() {
        return opinions == null ? List.of() : Collections.unmodifiableList(opinions);
    }

    public void setOpinions(List<Opinion> opinions) {
        this.opinions = opinions == null ? new ArrayList<>() : new ArrayList<>(opinions);
    }

    public List<Goal> getGoals() {
        return goals == null ? List.of() : Collections.unmodifiableList(goals);
    }

    public void setGoals(List<Goal> goals) {
        this.goals = goals == null ? new ArrayList<>() : new ArrayList<>(goals);
    }

    public List<ReflectionRecord> getReflectionJournal() {
        return reflectionJournal == null ? List.of() : Collections.unmodifiableList(reflectionJournal);
    }

    public void setReflectionJournal(List<ReflectionRecord> reflectionJournal) {
        this.reflectionJournal = reflectionJournal == null ? new ArrayList<>() : new ArrayList<>(reflectionJournal);
    }

    public List<PersonaSnapshot> getSnapshots() {
        return snapshots == null ? List.of() : Collections.unmodifiableList(snapshots);
    }

    public void setSnapshots(List<PersonaSnapshot> snapshots) {
        this.snapshots = snapshots == null ? new ArrayList<>() : new ArrayList<>(snapshots);
    }

    public boolean isAutonomousObjectionEnabled() {
        return autonomousObjectionEnabled;
    }

    public void setAutonomousObjectionEnabled(boolean autonomousObjectionEnabled) {
        this.autonomousObjectionEnabled = autonomousObjectionEnabled;
    }

    public int getEvolutionGeneration() {
        return Math.max(1, evolutionGeneration);
    }

    public void setEvolutionGeneration(int evolutionGeneration) {
        this.evolutionGeneration = Math.max(1, evolutionGeneration);
    }

    public long getCreatedAtEpochMs() {
        return createdAtEpochMs;
    }

    public void setCreatedAtEpochMs(long createdAtEpochMs) {
        this.createdAtEpochMs = createdAtEpochMs;
    }

    public long getUpdatedAtEpochMs() {
        return updatedAtEpochMs;
    }

    public void setUpdatedAtEpochMs(long updatedAtEpochMs) {
        this.updatedAtEpochMs = updatedAtEpochMs;
    }

    @Override
    public String toString() {
        return getName() + " · " + getRoleTitle();
    }
}
