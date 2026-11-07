package com.aegissoft.aegisai.exception;

/**
 * Thrown when a local or remote LLM server is unreachable, times out, or drops the connection.
 */
public class ConnectionException extends ProviderException {
    public ConnectionException(String providerId, String message, Throwable cause) {
        super(
            providerId,
            0,
            "CONNECTION_FAILED",
            message,
            "Sunucuya ulaşılamadı. LM Studio / Ollama sunucusunun açık olduğundan emin olun veya çevrimdışı demo için 'Offline Mock Brain' seçin.",
            cause
        );
    }

    public ConnectionException(String providerId, int statusCode, String message) {
        super(
            providerId,
            statusCode,
            "CONNECTION_HTTP_ERR",
            message,
            "Sunucu beklenmeyen bir durum kodu döndürdü (HTTP " + statusCode + "). Model adını ve uç nokta adresini doğrulayın."
        );
    }
}
