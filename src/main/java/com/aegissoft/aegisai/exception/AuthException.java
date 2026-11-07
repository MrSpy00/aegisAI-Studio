package com.aegissoft.aegisai.exception;

public class AuthException extends ProviderException {
    public AuthException(String providerId, int httpStatus, String message) {
        super(
            providerId,
            httpStatus,
            "AUTH_FAILED",
            message,
            "API anahtarınızı veya ortam değişkenini (ENV) kontrol edin. Anahtar Kasası üzerinden geçerli bir anahtar tanımlayabilirsiniz."
        );
    }
}
