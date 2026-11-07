package com.aegissoft.aegisai.exception;

public class AegisException extends Exception {
    private final String errorCode;
    private final String userHint;

    public AegisException(String errorCode, String message, String userHint) {
        super(message);
        this.errorCode = errorCode != null ? errorCode : "AEGIS_ERR";
        this.userHint = userHint != null ? userHint : "";
    }

    public AegisException(String errorCode, String message, String userHint, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode != null ? errorCode : "AEGIS_ERR";
        this.userHint = userHint != null ? userHint : "";
    }

    public String getErrorCode() {
        return errorCode;
    }

    public String getUserHint() {
        return userHint;
    }
}
