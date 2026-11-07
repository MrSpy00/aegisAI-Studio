package com.aegissoft.aegisai.provider;

import com.aegissoft.aegisai.exception.ProviderException;

/**
 * Observer contract for receiving real-time streaming tokens and reasoning steps from an LLMProvider.
 */
public interface StreamListener {
    void onToken(String token);

    default void onReasoningToken(String thinkingToken) {
        // Optional hook for DeepSeek R1 / Qwen3 <think> tokens
    }

    void onComplete(String fullText, long elapsedMs);

    void onError(ProviderException exception);
}
