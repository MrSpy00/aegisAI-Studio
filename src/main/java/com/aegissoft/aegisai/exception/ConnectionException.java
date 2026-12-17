package com.aegissoft.aegisai.exception;

public class ConnectionException extends ProviderException {
    public ConnectionException(String providerId, String message, Throwable cause) {
        super(
            providerId,
            0,
            "CONNECTION_FAILED",
            message,
            "Sunucuya ulaşılamadı. Yerel sunucunun (LM Studio / Ollama) veya uzak uç noktanın açık olduğunu ve ağ bağlantınızı doğrulayın.",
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
