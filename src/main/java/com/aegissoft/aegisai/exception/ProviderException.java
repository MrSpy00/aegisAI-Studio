package com.aegissoft.aegisai.exception;

public class ProviderException extends AegisException {
    private final String providerId;
    private final int httpStatus;

    public ProviderException(String providerId, int httpStatus, String errorCode, String message, String userHint) {
        super(errorCode, message, userHint);
        this.providerId = providerId;
        this.httpStatus = httpStatus;
    }

    public ProviderException(String providerId, int httpStatus, String errorCode, String message, String userHint, Throwable cause) {
        super(errorCode, message, userHint, cause);
        this.providerId = providerId;
        this.httpStatus = httpStatus;
    }

    public String getProviderId() {
        return providerId;
    }

    public int getHttpStatus() {
        return httpStatus;
    }
}
