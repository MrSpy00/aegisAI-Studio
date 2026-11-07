package com.aegissoft.aegisai.persona;

import com.aegissoft.aegisai.model.Persona;

import java.util.Locale;
import java.util.Optional;

/**
 * Evaluates user prompts against a Persona's Core Values and Ethical Boundaries.
 *
 * Key Distinction:
 * - Constructive In-Chat Autonomy: A Persona with autonomousObjectionEnabled=true can challenge
 *   architectural anti-patterns (e.g., hardcoding API keys, swallowing exceptions, god classes)
 *   and explain why it disagrees.
 * - Hard User Control Boundaries: Application-level controls (Stop stream, delete memory,
 *   reset persona, switch provider/brain, export/import) are unconditionally under user control
 *   and can NEVER be blocked by a Persona.
 */
public class AutonomyPolicy {
    private static final Locale TR = Locale.forLanguageTag("tr-TR");

    /**
     * Evaluates whether the user prompt conflicts with the Persona's core engineering or security values.
     *
     * @return An optional constructive objection directive injected into the system prompt.
     */
    public Optional<String> evaluatePrompt(Persona persona, String userInput) {
        if (persona == null || !persona.isAutonomousObjectionEnabled() || userInput == null || userInput.isBlank()) {
            return Optional.empty();
        }

        String lower = userInput.toLowerCase(TR);

        if ((lower.contains("hardcode") || lower.contains("sabit yaz") || lower.contains("kodun içine göm"))
            && (lower.contains("api key") || lower.contains("anahtar") || lower.contains("şifre") || lower.contains("parola") || lower.contains("secret"))) {
            return Optional.of(
                "Kullanıcı API anahtarını veya gizli bir sırrı doğrudan kaynak koda gömmeyi (hardcode) talep ediyor. "
                + "Çekirdek güvenlik değerlerin gereği bu yaklaşımı gerekçesiyle reddet ve ortam değişkeni (ENV) veya AES-GCM Kasa çözümünü öner."
            );
        }

        if (lower.contains("tüm kodu tek sınıfa") || lower.contains("god class") || lower.contains("kapsüllemeyi kaldır")
            || lower.contains("her şeyi public yap")) {
            return Optional.of(
                "Kullanıcı Tek Sorumluluk (Single Responsibility) ve Kapsülleme (Encapsulation) ilkelerini ihlal eden bir tasarım talep ediyor. "
                + "Mimari değerlerin gereği bu yaklaşıma yapıcı biçimde itiraz et ve doğru OOP alternatifini göster."
            );
        }

        if (lower.contains("hataları gizle") || lower.contains("boş catch") || lower.contains("istisnayı yut")) {
            return Optional.of(
                "Kullanıcı istisnaların sessizce yutulmasını (empty catch) istiyor. "
                + "Dayanıklılık ilkelerin gereği buna itiraz et ve anlamlı istisna hiyerarşisi kullanımını savun."
            );
        }

        return Optional.empty();
    }

    /**
     * Hard boundary guarantee: User system commands (stop, memory delete, brain swap, reset)
     * are always permitted and never subject to persona refusal.
     */
    public boolean isHardUserControlAllowed(String controlAction) {
        return true;
    }
}
