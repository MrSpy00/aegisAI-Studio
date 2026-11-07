package com.aegissoft.aegisai.model;

import java.util.List;

public enum ProviderPreset {
    OPENAI(
        "OpenAI",
        ProviderProtocol.OPENAI_COMPATIBLE,
        "https://api.openai.com/v1",
        "gpt-4.1",
        List.of("gpt-4.1", "gpt-4.1-mini", "gpt-4o", "gpt-4o-mini", "o3-mini", "o4-mini"),
        KeySourceType.ENV_VAR,
        "OPENAI_API_KEY",
        false,
        "Global Bulut",
        "https://platform.openai.com/api-keys"
    ),
    ANTHROPIC(
        "Anthropic Claude",
        ProviderProtocol.ANTHROPIC_NATIVE,
        "https://api.anthropic.com",
        "claude-sonnet-4-20250514",
        List.of("claude-sonnet-4-20250514", "claude-3-7-sonnet-latest", "claude-3-5-sonnet-latest", "claude-3-5-haiku-latest"),
        KeySourceType.ENV_VAR,
        "ANTHROPIC_API_KEY",
        false,
        "Global Bulut",
        "https://console.anthropic.com/settings/keys"
    ),
    GOOGLE_GEMINI(
        "Google Gemini",
        ProviderProtocol.OPENAI_COMPATIBLE,
        "https://generativelanguage.googleapis.com/v1beta/openai",
        "gemini-2.5-pro",
        List.of("gemini-2.5-pro", "gemini-2.5-flash", "gemini-2.0-flash", "gemini-1.5-pro"),
        KeySourceType.ENV_VAR,
        "GEMINI_API_KEY",
        false,
        "Global Bulut",
        "https://aistudio.google.com/app/apikey"
    ),
    GOOGLE_VERTEX(
        "Google Vertex AI",
        ProviderProtocol.OPENAI_COMPATIBLE,
        "https://us-central1-aiplatform.googleapis.com/v1beta1/projects/YOUR_PROJECT/locations/us-central1/endpoints/openapi",
        "google/gemini-2.5-pro",
        List.of("google/gemini-2.5-pro", "google/gemini-2.5-flash", "anthropic/claude-3-7-sonnet"),
        KeySourceType.ENV_VAR,
        "VERTEX_API_KEY",
        false,
        "Global Bulut",
        "https://console.cloud.google.com/vertex-ai"
    ),
    DEEPSEEK(
        "DeepSeek",
        ProviderProtocol.OPENAI_COMPATIBLE,
        "https://api.deepseek.com/v1",
        "deepseek-chat",
        List.of("deepseek-chat", "deepseek-reasoner"),
        KeySourceType.ENV_VAR,
        "DEEPSEEK_API_KEY",
        false,
        "Global Bulut",
        "https://platform.deepseek.com/api_keys"
    ),
    GROQ(
        "Groq (LPU Ultra-Fast)",
        ProviderProtocol.OPENAI_COMPATIBLE,
        "https://api.groq.com/openai/v1",
        "llama-3.3-70b-versatile",
        List.of("llama-3.3-70b-versatile", "deepseek-r1-distill-llama-70b", "qwen-qwq-32b", "llama-3.1-8b-instant"),
        KeySourceType.ENV_VAR,
        "GROQ_API_KEY",
        false,
        "Yüksek Hızlı Bulut",
        "https://console.groq.com/keys"
    ),
    OPENROUTER(
        "OpenRouter",
        ProviderProtocol.OPENAI_COMPATIBLE,
        "https://openrouter.ai/api/v1",
        "nousresearch/hermes-3-llama-3.1-405b",
        List.of(
            "nousresearch/hermes-3-llama-3.1-405b",
            "anthropic/claude-3.7-sonnet",
            "deepseek/deepseek-r1",
            "google/gemini-2.5-pro-preview",
            "qwen/qwen-2.5-coder-32b-instruct"
        ),
        KeySourceType.ENV_VAR,
        "OPENROUTER_API_KEY",
        false,
        "Ağ Geçidi & Router",
        "https://openrouter.ai/keys"
    ),
    XAI_GROK(
        "xAI (Grok)",
        ProviderProtocol.OPENAI_COMPATIBLE,
        "https://api.x.ai/v1",
        "grok-3-beta",
        List.of("grok-3-beta", "grok-3-mini-beta", "grok-2-latest", "grok-2-vision-latest"),
        KeySourceType.ENV_VAR,
        "XAI_API_KEY",
        false,
        "Global Bulut",
        "https://console.x.ai"
    ),
    NVIDIA_NIM(
        "NVIDIA NIM",
        ProviderProtocol.OPENAI_COMPATIBLE,
        "https://integrate.api.nvidia.com/v1",
        "nvidia/llama-3.1-nemotron-70b-instruct",
        List.of(
            "nvidia/llama-3.1-nemotron-70b-instruct",
            "deepseek-ai/deepseek-r1",
            "meta/llama-3.3-70b-instruct",
            "qwen/qwen2.5-coder-32b-instruct"
        ),
        KeySourceType.ENV_VAR,
        "NVIDIA_API_KEY",
        false,
        "Global Bulut",
        "https://build.nvidia.com"
    ),
    MISTRAL_AI(
        "Mistral AI",
        ProviderProtocol.OPENAI_COMPATIBLE,
        "https://api.mistral.ai/v1",
        "mistral-large-latest",
        List.of("mistral-large-latest", "codestral-latest", "pixtral-large-latest", "ministral-8b-latest"),
        KeySourceType.ENV_VAR,
        "MISTRAL_API_KEY",
        false,
        "Global Bulut",
        "https://console.mistral.ai/api-keys"
    ),
    DEEPINFRA(
        "DeepInfra",
        ProviderProtocol.OPENAI_COMPATIBLE,
        "https://api.deepinfra.com/v1/openai",
        "meta-llama/Llama-3.3-70B-Instruct-Turbo",
        List.of(
            "meta-llama/Llama-3.3-70B-Instruct-Turbo",
            "deepseek-ai/DeepSeek-R1",
            "Qwen/Qwen2.5-Coder-32B-Instruct",
            "NousResearch/Hermes-3-Llama-3.1-405B"
        ),
        KeySourceType.ENV_VAR,
        "DEEPINFRA_API_KEY",
        false,
        "Yüksek Hızlı Bulut",
        "https://deepinfra.com/dash/api_keys"
    ),
    TOGETHER_AI(
        "Together AI",
        ProviderProtocol.OPENAI_COMPATIBLE,
        "https://api.together.xyz/v1",
        "meta-llama/Llama-3.3-70B-Instruct-Turbo",
        List.of(
            "meta-llama/Llama-3.3-70B-Instruct-Turbo",
            "deepseek-ai/DeepSeek-R1",
            "Qwen/Qwen2.5-Coder-32B-Instruct",
            "Qwen/QwQ-32B"
        ),
        KeySourceType.ENV_VAR,
        "TOGETHER_API_KEY",
        false,
        "Yüksek Hızlı Bulut",
        "https://api.together.xyz/settings/api-keys"
    ),
    PERPLEXITY(
        "Perplexity (Sonar)",
        ProviderProtocol.OPENAI_COMPATIBLE,
        "https://api.perplexity.ai",
        "sonar-pro",
        List.of("sonar-pro", "sonar-reasoning-pro", "sonar-reasoning", "sonar-deep-research", "sonar"),
        KeySourceType.ENV_VAR,
        "PERPLEXITY_API_KEY",
        false,
        "Arama & Araştırma",
        "https://www.perplexity.ai/settings/api"
    ),
    KIMI(
        "Kimi (Moonshot Kimi)",
        ProviderProtocol.OPENAI_COMPATIBLE,
        "https://api.moonshot.ai/v1",
        "kimi-latest",
        List.of("kimi-latest", "kimi-k2-0711-preview", "kimi-thinking-preview", "moonshot-v1-128k"),
        KeySourceType.ENV_VAR,
        "KIMI_API_KEY",
        false,
        "Asya & Küresel Bulut",
        "https://platform.moonshot.ai"
    ),
    MOONSHOT_AI(
        "Moonshot AI",
        ProviderProtocol.OPENAI_COMPATIBLE,
        "https://api.moonshot.cn/v1",
        "moonshot-v1-128k",
        List.of("moonshot-v1-128k", "moonshot-v1-32k", "moonshot-v1-8k", "kimi-latest"),
        KeySourceType.ENV_VAR,
        "MOONSHOT_API_KEY",
        false,
        "Asya & Küresel Bulut",
        "https://platform.moonshot.cn"
    ),
    XIAOMI_MIMO(
        "Xiaomi MiMo",
        ProviderProtocol.OPENAI_COMPATIBLE,
        "https://api.xiaomimimo.com/v1",
        "MiMo-7B-RL",
        List.of("MiMo-7B-RL", "MiMo-7B-SFT", "MiMo-VL-7B-RL"),
        KeySourceType.ENV_VAR,
        "XIAOMI_MIMO_API_KEY",
        false,
        "Asya & Küresel Bulut",
        "https://huggingface.co/XiaomiMiMo"
    ),
    ZAI_GLM(
        "Z.ai (Zhipu GLM)",
        ProviderProtocol.OPENAI_COMPATIBLE,
        "https://open.bigmodel.cn/api/paas/v4",
        "glm-4-plus",
        List.of("glm-4-plus", "glm-4-air", "glm-4-flash", "glm-zero-preview", "codegeex-4"),
        KeySourceType.ENV_VAR,
        "ZAI_API_KEY",
        false,
        "Asya & Küresel Bulut",
        "https://open.bigmodel.cn"
    ),
    MINIMAX(
        "MiniMax",
        ProviderProtocol.OPENAI_COMPATIBLE,
        "https://api.minimaxi.chat/v1",
        "MiniMax-Text-01",
        List.of("MiniMax-Text-01", "abab6.5s-chat", "MiniMax-VL-01"),
        KeySourceType.ENV_VAR,
        "MINIMAX_API_KEY",
        false,
        "Asya & Küresel Bulut",
        "https://platform.minimaxi.com"
    ),
    META_LLAMA(
        "Meta Llama API",
        ProviderProtocol.OPENAI_COMPATIBLE,
        "https://api.llama.com/compat/v1",
        "Llama-4-Maverick-17B-128E-Instruct-FP8",
        List.of(
            "Llama-4-Maverick-17B-128E-Instruct-FP8",
            "Llama-4-Scout-17B-16E-Instruct-FP8",
            "Llama-3.3-70B-Instruct"
        ),
        KeySourceType.ENV_VAR,
        "LLAMA_API_KEY",
        false,
        "Global Bulut",
        "https://llama.developer.meta.com"
    ),
    HUGGINGFACE(
        "Hugging Face Inference",
        ProviderProtocol.OPENAI_COMPATIBLE,
        "https://router.huggingface.co/v1",
        "Qwen/Qwen2.5-Coder-32B-Instruct",
        List.of(
            "Qwen/Qwen2.5-Coder-32B-Instruct",
            "deepseek-ai/DeepSeek-R1",
            "meta-llama/Llama-3.3-70B-Instruct",
            "XiaomiMiMo/MiMo-7B-RL"
        ),
        KeySourceType.ENV_VAR,
        "HF_TOKEN",
        false,
        "Ağ Geçidi & Router",
        "https://huggingface.co/settings/tokens"
    ),
    GITHUB_COPILOT(
        "GitHub Copilot / Models",
        ProviderProtocol.OPENAI_COMPATIBLE,
        "https://models.inference.ai.azure.com",
        "gpt-4o",
        List.of("gpt-4o", "gpt-4o-mini", "o3-mini", "DeepSeek-R1", "Llama-3.3-70B-Instruct"),
        KeySourceType.ENV_VAR,
        "GITHUB_TOKEN",
        false,
        "Kodlama & Ajan Ağları",
        "https://github.com/settings/tokens"
    ),
    OPENCODE(
        "OpenCode (Zen Gateway)",
        ProviderProtocol.OPENAI_COMPATIBLE,
        "https://opencode.ai/zen/v1",
        "claude-sonnet-4",
        List.of("claude-sonnet-4", "gpt-4.1", "gemini-2.5-pro", "deepseek-r1"),
        KeySourceType.ENV_VAR,
        "OPENCODE_API_KEY",
        false,
        "Kodlama & Ajan Ağları",
        "https://opencode.ai"
    ),
    COMMANDCODE(
        "CommandCode AI",
        ProviderProtocol.OPENAI_COMPATIBLE,
        "https://api.commandcode.ai/v1",
        "commandcode-pro",
        List.of("commandcode-pro", "commandcode-fast", "claude-sonnet-4"),
        KeySourceType.ENV_VAR,
        "COMMANDCODE_API_KEY",
        false,
        "Kodlama & Ajan Ağları",
        "https://commandcode.ai"
    ),
    KILO_GATEWAY(
        "Kilo Code Gateway",
        ProviderProtocol.OPENAI_COMPATIBLE,
        "https://api.kilocode.ai/api/openrouter/v1",
        "anthropic/claude-sonnet-4",
        List.of("anthropic/claude-sonnet-4", "google/gemini-2.5-pro", "deepseek/deepseek-chat"),
        KeySourceType.ENV_VAR,
        "KILOCODE_API_KEY",
        false,
        "Kodlama & Ajan Ağları",
        "https://kilocode.ai"
    ),
    MORPH(
        "Morph LLM (Fast Apply)",
        ProviderProtocol.OPENAI_COMPATIBLE,
        "https://api.morphllm.com/v1",
        "morph-v3-large",
        List.of("morph-v3-large", "morph-v3-fast", "auto"),
        KeySourceType.ENV_VAR,
        "MORPH_API_KEY",
        false,
        "Kodlama & Ajan Ağları",
        "https://morphllm.com"
    ),
    ABACUS_AI(
        "Abacus AI (RouteLLM)",
        ProviderProtocol.OPENAI_COMPATIBLE,
        "https://routellm.abacus.ai/v1",
        "route-llm",
        List.of("route-llm", "gpt-4o", "claude-3-7-sonnet", "deepseek-r1", "gemini-2.5-pro"),
        KeySourceType.ENV_VAR,
        "ABACUS_API_KEY",
        false,
        "Ağ Geçidi & Router",
        "https://abacus.ai"
    ),
    EVREN_LLM(
        "EVREN LLM (SSYZ Türkiye)",
        ProviderProtocol.OPENAI_COMPATIBLE,
        "https://evren-llmapi.ssyz.org.tr/v1",
        "Qwen3-30B-A3B",
        List.of("Qwen3-30B-A3B", "Qwen2.5-72B-Instruct", "DeepSeek-R1-Distill-Qwen-32B"),
        KeySourceType.ENV_VAR,
        "EVREN_API_KEY",
        false,
        "Özel & Ulusal Bulut",
        "http://evren.ssyz.org.tr/"
    ),
    NOUS_HERMES(
        "Nous Research Portal",
        ProviderProtocol.OPENAI_COMPATIBLE,
        "https://inference-api.nousresearch.com/v1",
        "Hermes-3-Llama-3.1-70B",
        List.of("Hermes-3-Llama-3.1-70B", "Hermes-3-Llama-3.1-405B", "DeepHermes-3-Llama-3-8B-Preview"),
        KeySourceType.ENV_VAR,
        "NOUS_API_KEY",
        false,
        "Global Bulut",
        "https://portal.nousresearch.com"
    ),
    CEREBRAS(
        "Cerebras Inference",
        ProviderProtocol.OPENAI_COMPATIBLE,
        "https://api.cerebras.ai/v1",
        "llama-3.3-70b",
        List.of("llama-3.3-70b", "llama3.1-8b", "qwen-3-32b", "deepseek-r1-distill-llama-70b"),
        KeySourceType.ENV_VAR,
        "CEREBRAS_API_KEY",
        false,
        "Yüksek Hızlı Bulut",
        "https://cloud.cerebras.ai"
    ),
    FIREWORKS_AI(
        "Fireworks AI",
        ProviderProtocol.OPENAI_COMPATIBLE,
        "https://api.fireworks.ai/inference/v1",
        "accounts/fireworks/models/deepseek-v3",
        List.of(
            "accounts/fireworks/models/deepseek-v3",
            "accounts/fireworks/models/deepseek-r1",
            "accounts/fireworks/models/llama-v3p3-70b-instruct",
            "accounts/fireworks/models/qwen2p5-coder-32b-instruct"
        ),
        KeySourceType.ENV_VAR,
        "FIREWORKS_API_KEY",
        false,
        "Yüksek Hızlı Bulut",
        "https://fireworks.ai/account/api-keys"
    ),
    SAMBANOVA(
        "SambaNova Cloud",
        ProviderProtocol.OPENAI_COMPATIBLE,
        "https://api.sambanova.ai/v1",
        "Meta-Llama-3.3-70B-Instruct",
        List.of("Meta-Llama-3.3-70B-Instruct", "DeepSeek-R1", "DeepSeek-V3-0324", "Qwen2.5-Coder-32B-Instruct"),
        KeySourceType.ENV_VAR,
        "SAMBANOVA_API_KEY",
        false,
        "Yüksek Hızlı Bulut",
        "https://cloud.sambanova.ai"
    ),
    SILICONFLOW(
        "SiliconFlow",
        ProviderProtocol.OPENAI_COMPATIBLE,
        "https://api.siliconflow.cn/v1",
        "deepseek-ai/DeepSeek-V3",
        List.of("deepseek-ai/DeepSeek-V3", "deepseek-ai/DeepSeek-R1", "Qwen/Qwen2.5-Coder-32B-Instruct"),
        KeySourceType.ENV_VAR,
        "SILICONFLOW_API_KEY",
        false,
        "Asya & Küresel Bulut",
        "https://cloud.siliconflow.cn"
    ),
    NOVITA_AI(
        "Novita AI",
        ProviderProtocol.OPENAI_COMPATIBLE,
        "https://api.novita.ai/v3/openai",
        "deepseek/deepseek-v3",
        List.of("deepseek/deepseek-v3", "deepseek/deepseek-r1", "meta-llama/llama-3.3-70b-instruct"),
        KeySourceType.ENV_VAR,
        "NOVITA_API_KEY",
        false,
        "Yüksek Hızlı Bulut",
        "https://novita.ai/settings/key-management"
    ),
    ALIBABA_QWEN(
        "Alibaba DashScope (Qwen)",
        ProviderProtocol.OPENAI_COMPATIBLE,
        "https://dashscope-intl.aliyuncs.com/compatible-mode/v1",
        "qwen-max",
        List.of("qwen-max", "qwen-plus", "qwen-turbo", "qwen-coder-plus", "qwq-32b"),
        KeySourceType.ENV_VAR,
        "DASHSCOPE_API_KEY",
        false,
        "Asya & Küresel Bulut",
        "https://modelstudio.console.alibabacloud.com"
    ),
    COHERE(
        "Cohere",
        ProviderProtocol.OPENAI_COMPATIBLE,
        "https://api.cohere.ai/compatibility/v1",
        "command-a-03-2025",
        List.of("command-a-03-2025", "command-r-plus-08-2024", "command-r-08-2024", "c4ai-aya-expanse-32b"),
        KeySourceType.ENV_VAR,
        "COHERE_API_KEY",
        false,
        "Global Bulut",
        "https://dashboard.cohere.com/api-keys"
    ),
    VENICE_AI(
        "Venice AI (Uncensored Privacy)",
        ProviderProtocol.OPENAI_COMPATIBLE,
        "https://api.venice.ai/api/v1",
        "llama-3.3-70b",
        List.of("llama-3.3-70b", "deepseek-r1-671b", "qwen-2.5-coder-32b", "dolphin-2.9.2-qwen2-72b"),
        KeySourceType.ENV_VAR,
        "VENICE_API_KEY",
        false,
        "Özel & Ulusal Bulut",
        "https://venice.ai/settings/api"
    ),
    OLLAMA(
        "Ollama (Yerel Sunucu)",
        ProviderProtocol.OLLAMA_NATIVE,
        "http://127.0.0.1:11434",
        "qwen2.5-coder:14b",
        List.of("qwen3:30b-a3b", "qwen2.5-coder:32b", "qwen2.5-coder:14b", "deepseek-r1:14b", "llama3.2:latest"),
        KeySourceType.NONE,
        "",
        true,
        "Yerel GPU Motoru",
        "https://ollama.com"
    ),
    LM_STUDIO(
        "LM Studio (Yerel OpenAI)",
        ProviderProtocol.OPENAI_COMPATIBLE,
        "http://127.0.0.1:1234/v1",
        "qwen3.8-27b-gsq-rco",
        List.of("qwen3.8-27b-gsq-rco", "qwen2.5-coder-14b-instruct", "deepseek-r1-distill-qwen-14b"),
        KeySourceType.NONE,
        "",
        true,
        "Yerel GPU Motoru",
        "https://lmstudio.ai"
    ),
    LOCAL_VLLM(
        "vLLM (Yerel GPU Cluster)",
        ProviderProtocol.OPENAI_COMPATIBLE,
        "http://127.0.0.1:8000/v1",
        "Qwen/Qwen2.5-Coder-32B-Instruct",
        List.of("Qwen/Qwen2.5-Coder-32B-Instruct", "NousResearch/Hermes-3-Llama-3.1-8B"),
        KeySourceType.NONE,
        "",
        true,
        "Yerel GPU Motoru",
        "https://docs.vllm.ai"
    ),
    LLAMACPP(
        "llama.cpp Server (Yerel GGUF)",
        ProviderProtocol.OPENAI_COMPATIBLE,
        "http://127.0.0.1:8080/v1",
        "local-gguf-model",
        List.of("local-gguf-model", "qwen3.8-27b-iq3_xxs"),
        KeySourceType.NONE,
        "",
        true,
        "Yerel GPU Motoru",
        "https://github.com/ggml-org/llama.cpp"
    ),
    LOCALAI(
        "LocalAI (Yerel Sunucu)",
        ProviderProtocol.OPENAI_COMPATIBLE,
        "http://127.0.0.1:8081/v1",
        "gpt-4",
        List.of("gpt-4", "qwen2.5-coder"),
        KeySourceType.NONE,
        "",
        true,
        "Yerel GPU Motoru",
        "https://localai.io"
    ),
    CUSTOM_ENDPOINT(
        "Özel Endpoint (Self-Hosted / Proxy)",
        ProviderProtocol.OPENAI_COMPATIBLE,
        "http://127.0.0.1:8080/v1",
        "default",
        List.of("default"),
        KeySourceType.ENV_VAR,
        "CUSTOM_LLM_API_KEY",
        false,
        "Özel & Ulusal Bulut",
        ""
    );

    private final String displayName;
    private final ProviderProtocol protocol;
    private final String defaultBaseUrl;
    private final String defaultModel;
    private final List<String> suggestedModels;
    private final KeySourceType defaultKeySource;
    private final String defaultEnvVar;
    private final boolean localEndpoint;
    private final String category;
    private final String portalUrl;

    ProviderPreset(
        String displayName,
        ProviderProtocol protocol,
        String defaultBaseUrl,
        String defaultModel,
        List<String> suggestedModels,
        KeySourceType defaultKeySource,
        String defaultEnvVar,
        boolean localEndpoint,
        String category,
        String portalUrl
    ) {
        this.displayName = displayName;
        this.protocol = protocol;
        this.defaultBaseUrl = defaultBaseUrl;
        this.defaultModel = defaultModel;
        this.suggestedModels = suggestedModels;
        this.defaultKeySource = defaultKeySource;
        this.defaultEnvVar = defaultEnvVar;
        this.localEndpoint = localEndpoint;
        this.category = category;
        this.portalUrl = portalUrl;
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

    public List<String> getSuggestedModels() {
        return suggestedModels;
    }

    public KeySourceType getDefaultKeySource() {
        return defaultKeySource;
    }

    public String getDefaultEnvVar() {
        return defaultEnvVar;
    }

    public String getDefaultKeyRef() {
        return defaultEnvVar;
    }

    public boolean isLocalEndpoint() {
        return localEndpoint;
    }

    public String getCategory() {
        return category;
    }

    public String getPortalUrl() {
        return portalUrl;
    }

    public String getProfileId() {
        return "profile-" + name().toLowerCase().replace('_', '-');
    }

    public ProviderProfile toDefaultProfile(String id) {
        return ProviderProfile.fromPreset(id != null ? id : getProfileId(), this);
    }
}
