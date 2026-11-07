package com.aegissoft.aegisai.provider;

import com.aegissoft.aegisai.exception.ProviderException;

public interface StreamListener {
    void onToken(String token);

    default void onReasoningToken(String thinkingToken) {
    }

    void onComplete(String fullText, long elapsedMs);

    void onError(ProviderException exception);
}
