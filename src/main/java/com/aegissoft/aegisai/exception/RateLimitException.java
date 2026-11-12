package com.aegissoft.aegisai.exception;

public class RateLimitException extends ProviderException {
    private final long retryAfterSeconds;

    public RateLimitException(String providerId, String message) {
        this(providerId, message, 0L);
    }

    public RateLimitException(String providerId, String message, long retryAfterSeconds) {
        super(
            providerId,
            429,
            "RATE_LIMIT_EXCEEDED",
            message,
            "İstek sınırı veya kota doldu (HTTP 429). Akıllı tekrar deneme / yedek sağlayıcıya geçiş açık değilse birkaç saniye bekleyip farklı bir Beyin seçin."
        );
        this.retryAfterSeconds = Math.max(0L, retryAfterSeconds);
    }

    public long getRetryAfterSeconds() {
        return retryAfterSeconds;
    }
}
