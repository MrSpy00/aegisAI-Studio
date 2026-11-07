package com.aegissoft.aegisai.model;

/**
 * Built-in presets for local and cloud AI brains.
 * No API keys are hardcoded; cloud presets reference standard environment variable names.
 */
public enum ProviderPreset {
    OFFLINE_MOCK(
        "Offline Mock Brain (Demo)",
        ProviderProtocol.MOCK_OFFLINE,
        "mock://aegis-cognitive-sim",
        "aegis-neural-sim-v1",
        KeySourceType.NONE,
        "",
        true
    ),
    LM_STUDIO(
        "LM Studio (Local Server)",
        ProviderProtocol.OPENAI_COMPATIBLE,
        "http://localhost:1234/v1",
        "qwen3.8-27b-instruct",
        KeySourceType.NONE,
        "",
        true
    ),
    OLLAMA(
        "Ollama (Native Local)",
        ProviderProtocol.OLLAMA_NATIVE,
        "http://localhost:11434",
        "qwen2.5-coder:14b",
        KeySourceType.NONE,
        "",
        true
    ),
    LOCAL_VLLM(
        "vLLM / llama.cpp Server",
        ProviderProtocol.OPENAI_COMPATIBLE,
        "http://localhost:8080/v1",
        "local-gguf-model",
        KeySourceType.NONE,
        "",
        true
    ),
    DEEPSEEK(
        "DeepSeek API (R1 / V3)",
        ProviderProtocol.OPENAI_COMPATIBLE,
        "https://api.deepseek.com/v1",
        "deepseek-chat",
        KeySourceType.ENV_VAR,
        "DEEPSEEK_API_KEY",
        false
    ),
    ANTHROPIC(
        "Anthropic Claude (Native)",
        ProviderProtocol.ANTHROPIC_NATIVE,
        "https://api.anthropic.com",
        "claude-3-7-sonnet-latest",
        KeySourceType.ENV_VAR,
        "ANTHROPIC_API_KEY",
        false
    ),
    OPENROUTER(
        "OpenRouter (Multi-Model Gateway)",
        ProviderProtocol.OPENAI_COMPATIBLE,
        "https://openrouter.ai/api/v1",
        "nousresearch/hermes-3-llama-3.1-405b",
        KeySourceType.ENV_VAR,
        "OPENROUTER_API_KEY",
        false
    ),
    NOUS_HERMES(
        "Nous Portal (Hermes 3)",
        ProviderProtocol.OPENAI_COMPATIBLE,
        "https://inference-api.nousresearch.com/v1",
        "Hermes-3-Llama-3.1-70B",
        KeySourceType.ENV_VAR,
        "NOUS_API_KEY",
        false
    ),
    GROQ(
        "Groq LPU Inference",
        ProviderProtocol.OPENAI_COMPATIBLE,
        "https://api.groq.com/openai/v1",
        "llama-3.3-70b-versatile",
        KeySourceType.ENV_VAR,
        "GROQ_API_KEY",
        false
    ),
    OPENAI(
        "OpenAI Official API",
        ProviderProtocol.OPENAI_COMPATIBLE,
        "https://api.openai.com/v1",
        "gpt-4o",
        KeySourceType.ENV_VAR,
        "OPENAI_API_KEY",
        false
    );

    private final String displayName;
    private final ProviderProtocol protocol;
    private final String defaultBaseUrl;
    private final String defaultModel;
    private final KeySourceType defaultKeySource;
    private final String defaultEnvVar;
    private final boolean localEndpoint;

    ProviderPreset(
        String displayName,
        ProviderProtocol protocol,
        String defaultBaseUrl,
        String defaultModel,
        KeySourceType defaultKeySource,
        String defaultEnvVar,
        boolean localEndpoint
    ) {
        this.displayName = displayName;
        this.protocol = protocol;
        this.defaultBaseUrl = defaultBaseUrl;
        this.defaultModel = defaultModel;
        this.defaultKeySource = defaultKeySource;
        this.defaultEnvVar = defaultEnvVar;
        this.localEndpoint = localEndpoint;
    }

    public String getDisplayName() {
        return displayName;
    }

    public ProviderProtocol getProtocol() {
        return protocol;
    }

    public String getDefaultBaseUrl() {
        return defaultBaseUrl;
    }

    public String getDefaultModel() {
        return defaultModel;
    }

    public KeySourceType getDefaultKeySource() {
        return defaultKeySource;
    }

    public String getDefaultEnvVar() {
        return defaultEnvVar;
    }

    public boolean isLocalEndpoint() {
        return localEndpoint;
    }
}
