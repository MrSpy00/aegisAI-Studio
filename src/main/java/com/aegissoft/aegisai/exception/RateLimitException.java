package com.aegissoft.aegisai.exception;

/**
 * Thrown when HTTP 429 (Rate Limit / Quota Exceeded) is returned by a provider.
 */
public class RateLimitException extends ProviderException {
    public RateLimitException(String providerId, String message) {
        super(
            providerId,
            429,
            "RATE_LIMIT_EXCEEDED",
            message,
            "İstek sınırı veya kota doldu (HTTP 429). Birkaç saniye bekleyin veya üst çubuktan farklı bir Beyin (Sağlayıcı) seçin."
        );
    }
}
