package com.aegissoft.aegisai.model;

public final class AppSettings {
    private String themePreset = "CRIMSON_KRAKEN";
    private boolean compactMode = false;
    private boolean showInnerVoiceByDefault = true;
    private boolean showLeftSidebarByDefault = true;
    private boolean enableMarkdownRendering = true;
    private boolean showMessageTelemetry = true;
    private boolean showReasoningBlocks = true;
    private boolean enterToSend = true;
    private boolean maskPersonalFactsInCloud = false;
    private int uiFontSizePx = 13;

    private String userNickname = "Kullanıcı";
    private String userRoleOrBio = "";
    private String userAvatarPath = "";
    private boolean injectHermesMdFiles = true;
    private boolean autoEnrichUserMd = true;
    private boolean autoFallbackEnabled = true;
    private boolean autoRetryOnRateLimitEnabled = true;
    private int maxRateLimitRetries = 2;
    private boolean autoGenerateChatTitle = true;
    private boolean autoScrollDuringStream = true;

    private boolean pluginSubagentEnabled = true;
    private boolean pluginWebSearchEnabled = true;
    private boolean pluginAgentLoopEnabled = true;
    private boolean pluginShellEnabled = true;
    private boolean pluginAgentTeamsEnabled = true;
    private boolean pluginVoiceInputEnabled = false;
    private boolean pluginAutoAuthReviewEnabled = true;
    private boolean pluginDevToolsEnabled = true;
    private boolean pluginReasoningTranslationEnabled = false;
    private boolean pluginPersistentTerminalsEnabled = true;
    private boolean pluginSessionSearchEnabled = true;

    private String defaultProfileId = ProviderPreset.OPENROUTER.getProfileId();
    private String defaultModel = ProviderPreset.OPENROUTER.getDefaultModel();
    private double globalTemperature = 0.7;
    private int globalMaxTokens = 4096;
    private int requestTimeoutSeconds = 90;
    private boolean streamResponses = true;
    private boolean autoDiscoverModelsOnSelect = true;
    private String globalSystemInstructionPrefix = "";

    private String defaultPersonaId = "persona-aegis";
    private boolean autoCompressEnabled = false;
    private int autoCompressMessageThreshold = 36;
    private int autoCompressTokenThreshold = 36000;
    private boolean autonomousReflectionEnabled = true;
    private boolean autoMemoryExtractionEnabled = true;
    private int maxInjectedMemories = 8;
    private boolean showBrainTransplantNotification = true;

    private boolean preferVaultOverEnv = true;
    private boolean strictTlsVerification = true;
    private boolean redactSecretsInLogs = true;

    public AppSettings() {
    }

    public String getThemePreset() {
        return themePreset != null ? themePreset : "CRIMSON_KRAKEN";
    }

    public void setThemePreset(String themePreset) {
        this.themePreset = themePreset != null ? themePreset : "CRIMSON_KRAKEN";
    }

    public String getThemeName() {
        return getThemePreset();
    }

    public void setThemeName(String themeName) {
        setThemePreset(themeName);
    }

    public boolean isCompactMode() {
        return compactMode;
    }

    public void setCompactMode(boolean compactMode) {
        this.compactMode = compactMode;
    }

    public boolean isShowInnerVoiceByDefault() {
        return showInnerVoiceByDefault;
    }

    public void setShowInnerVoiceByDefault(boolean showInnerVoiceByDefault) {
        this.showInnerVoiceByDefault = showInnerVoiceByDefault;
    }

    public boolean isShowInnerVoicePanel() {
        return showInnerVoiceByDefault;
    }

    public void setShowInnerVoicePanel(boolean showInnerVoicePanel) {
        this.showInnerVoiceByDefault = showInnerVoicePanel;
    }

    public boolean isShowLeftSidebarByDefault() {
        return showLeftSidebarByDefault;
    }

    public void setShowLeftSidebarByDefault(boolean showLeftSidebarByDefault) {
        this.showLeftSidebarByDefault = showLeftSidebarByDefault;
    }

    public boolean isShowSidebarPanel() {
        return showLeftSidebarByDefault;
    }

    public void setShowSidebarPanel(boolean showSidebarPanel) {
        this.showLeftSidebarByDefault = showSidebarPanel;
    }

    public boolean isEnableMarkdownRendering() {
        return enableMarkdownRendering;
    }

    public void setEnableMarkdownRendering(boolean enableMarkdownRendering) {
        this.enableMarkdownRendering = enableMarkdownRendering;
    }

    public boolean isShowMessageTelemetry() {
        return showMessageTelemetry;
    }

    public void setShowMessageTelemetry(boolean showMessageTelemetry) {
        this.showMessageTelemetry = showMessageTelemetry;
    }

    public boolean isShowReasoningBlocks() {
        return showReasoningBlocks;
    }

    public void setShowReasoningBlocks(boolean showReasoningBlocks) {
        this.showReasoningBlocks = showReasoningBlocks;
    }

    public boolean isEnterToSend() {
        return enterToSend;
    }

    public void setEnterToSend(boolean enterToSend) {
        this.enterToSend = enterToSend;
    }

    public boolean isMaskPersonalFactsInCloud() {
        return maskPersonalFactsInCloud;
    }

    public void setMaskPersonalFactsInCloud(boolean maskPersonalFactsInCloud) {
        this.maskPersonalFactsInCloud = maskPersonalFactsInCloud;
    }

    public int getUiFontSizePx() {
        return Math.max(11, Math.min(18, uiFontSizePx));
    }

    public void setUiFontSizePx(int uiFontSizePx) {
        this.uiFontSizePx = Math.max(11, Math.min(18, uiFontSizePx));
    }

    public String getDefaultProfileId() {
        if (defaultProfileId == null || defaultProfileId.isBlank() || defaultProfileId.contains("mock")) {
            return ProviderPreset.OPENROUTER.getProfileId();
        }
        return defaultProfileId;
    }

    public void setDefaultProfileId(String defaultProfileId) {
        this.defaultProfileId = defaultProfileId;
    }

    public String getDefaultModel() {
        if (defaultModel == null || defaultModel.isBlank() || defaultModel.contains("neural-sim")) {
            return ProviderPreset.OPENROUTER.getDefaultModel();
        }
        return defaultModel;
    }

    public void setDefaultModel(String defaultModel) {
        this.defaultModel = defaultModel;
    }

    public double getGlobalTemperature() {
        return Math.max(0.0, Math.min(2.0, globalTemperature));
    }

    public void setGlobalTemperature(double globalTemperature) {
        this.globalTemperature = Math.max(0.0, Math.min(2.0, globalTemperature));
    }

    public double getDefaultTemperature() {
        return getGlobalTemperature();
    }

    public void setDefaultTemperature(double defaultTemperature) {
        setGlobalTemperature(defaultTemperature);
    }

    public int getGlobalMaxTokens() {
        return Math.max(128, Math.min(128000, globalMaxTokens));
    }

    public void setGlobalMaxTokens(int globalMaxTokens) {
        this.globalMaxTokens = Math.max(128, Math.min(128000, globalMaxTokens));
    }

    public int getRequestTimeoutSeconds() {
        return Math.max(10, Math.min(600, requestTimeoutSeconds));
    }

    public void setRequestTimeoutSeconds(int requestTimeoutSeconds) {
        this.requestTimeoutSeconds = Math.max(10, Math.min(600, requestTimeoutSeconds));
    }

    public boolean isStreamResponses() {
        return streamResponses;
    }

    public void setStreamResponses(boolean streamResponses) {
        this.streamResponses = streamResponses;
    }

    public boolean isAutoDiscoverModelsOnSelect() {
        return autoDiscoverModelsOnSelect;
    }

    public void setAutoDiscoverModelsOnSelect(boolean autoDiscoverModelsOnSelect) {
        this.autoDiscoverModelsOnSelect = autoDiscoverModelsOnSelect;
    }

    public boolean isAutoFetchModelsOnStartup() {
        return autoDiscoverModelsOnSelect;
    }

    public void setAutoFetchModelsOnStartup(boolean autoFetchModelsOnStartup) {
        this.autoDiscoverModelsOnSelect = autoFetchModelsOnStartup;
    }

    public String getGlobalSystemInstructionPrefix() {
        return globalSystemInstructionPrefix != null ? globalSystemInstructionPrefix : "";
    }

    public void setGlobalSystemInstructionPrefix(String globalSystemInstructionPrefix) {
        this.globalSystemInstructionPrefix = globalSystemInstructionPrefix != null ? globalSystemInstructionPrefix : "";
    }

    public String getDefaultPersonaId() {
        if (defaultPersonaId == null || defaultPersonaId.isBlank()
            || "persona-aegis-prime".equals(defaultPersonaId)
            || "persona-aegis-ai".equals(defaultPersonaId)) {
            return "persona-aegis";
        }
        return defaultPersonaId;
    }

    public void setDefaultPersonaId(String defaultPersonaId) {
        this.defaultPersonaId = defaultPersonaId;
    }

    public boolean isAutoCompressEnabled() {
        return autoCompressEnabled;
    }

    public void setAutoCompressEnabled(boolean autoCompressEnabled) {
        this.autoCompressEnabled = autoCompressEnabled;
    }

    public int getAutoCompressMessageThreshold() {
        return Math.max(4, Math.min(100, autoCompressMessageThreshold));
    }

    public void setAutoCompressMessageThreshold(int autoCompressMessageThreshold) {
        this.autoCompressMessageThreshold = Math.max(4, Math.min(100, autoCompressMessageThreshold));
    }

    public int getAutoCompressTokenThreshold() {
        return Math.max(1000, Math.min(128000, autoCompressTokenThreshold));
    }

    public void setAutoCompressTokenThreshold(int autoCompressTokenThreshold) {
        this.autoCompressTokenThreshold = Math.max(1000, Math.min(128000, autoCompressTokenThreshold));
    }

    public boolean isAutonomousReflectionEnabled() {
        return autonomousReflectionEnabled;
    }

    public void setAutonomousReflectionEnabled(boolean autonomousReflectionEnabled) {
        this.autonomousReflectionEnabled = autonomousReflectionEnabled;
    }

    public boolean isAutoReflectionEnabled() {
        return autonomousReflectionEnabled;
    }

    public void setAutoReflectionEnabled(boolean autoReflectionEnabled) {
        this.autonomousReflectionEnabled = autoReflectionEnabled;
    }

    public boolean isAutoMemoryExtractionEnabled() {
        return autoMemoryExtractionEnabled;
    }

    public void setAutoMemoryExtractionEnabled(boolean autoMemoryExtractionEnabled) {
        this.autoMemoryExtractionEnabled = autoMemoryExtractionEnabled;
    }

    public int getMaxInjectedMemories() {
        return Math.max(1, Math.min(30, maxInjectedMemories));
    }

    public void setMaxInjectedMemories(int maxInjectedMemories) {
        this.maxInjectedMemories = Math.max(1, Math.min(30, maxInjectedMemories));
    }

    public boolean isShowBrainTransplantNotification() {
        return showBrainTransplantNotification;
    }

    public void setShowBrainTransplantNotification(boolean showBrainTransplantNotification) {
        this.showBrainTransplantNotification = showBrainTransplantNotification;
    }

    public boolean isPreferVaultOverEnv() {
        return preferVaultOverEnv;
    }

    public void setPreferVaultOverEnv(boolean preferVaultOverEnv) {
        this.preferVaultOverEnv = preferVaultOverEnv;
    }

    public boolean isStrictTlsVerification() {
        return strictTlsVerification;
    }

    public void setStrictTlsVerification(boolean strictTlsVerification) {
        this.strictTlsVerification = strictTlsVerification;
    }

    public boolean isRedactSecretsInLogs() {
        return redactSecretsInLogs;
    }

    public void setRedactSecretsInLogs(boolean redactSecretsInLogs) {
        this.redactSecretsInLogs = redactSecretsInLogs;
    }

    public boolean isPluginSubagentEnabled() {
        return pluginSubagentEnabled;
    }

    public void setPluginSubagentEnabled(boolean pluginSubagentEnabled) {
        this.pluginSubagentEnabled = pluginSubagentEnabled;
    }

    public boolean isPluginWebSearchEnabled() {
        return pluginWebSearchEnabled;
    }

    public void setPluginWebSearchEnabled(boolean pluginWebSearchEnabled) {
        this.pluginWebSearchEnabled = pluginWebSearchEnabled;
    }

    public boolean isPluginAgentLoopEnabled() {
        return pluginAgentLoopEnabled;
    }

    public void setPluginAgentLoopEnabled(boolean pluginAgentLoopEnabled) {
        this.pluginAgentLoopEnabled = pluginAgentLoopEnabled;
    }

    public boolean isPluginShellEnabled() {
        return pluginShellEnabled;
    }

    public void setPluginShellEnabled(boolean pluginShellEnabled) {
        this.pluginShellEnabled = pluginShellEnabled;
    }

    public boolean isPluginAgentTeamsEnabled() {
        return pluginAgentTeamsEnabled;
    }

    public void setPluginAgentTeamsEnabled(boolean pluginAgentTeamsEnabled) {
        this.pluginAgentTeamsEnabled = pluginAgentTeamsEnabled;
    }

    public boolean isPluginVoiceInputEnabled() {
        return pluginVoiceInputEnabled;
    }

    public void setPluginVoiceInputEnabled(boolean pluginVoiceInputEnabled) {
        this.pluginVoiceInputEnabled = pluginVoiceInputEnabled;
    }

    public boolean isPluginAutoAuthReviewEnabled() {
        return pluginAutoAuthReviewEnabled;
    }

    public void setPluginAutoAuthReviewEnabled(boolean pluginAutoAuthReviewEnabled) {
        this.pluginAutoAuthReviewEnabled = pluginAutoAuthReviewEnabled;
    }

    public boolean isPluginDevToolsEnabled() {
        return pluginDevToolsEnabled;
    }

    public void setPluginDevToolsEnabled(boolean pluginDevToolsEnabled) {
        this.pluginDevToolsEnabled = pluginDevToolsEnabled;
    }

    public boolean isPluginReasoningTranslationEnabled() {
        return pluginReasoningTranslationEnabled;
    }

    public void setPluginReasoningTranslationEnabled(boolean pluginReasoningTranslationEnabled) {
        this.pluginReasoningTranslationEnabled = pluginReasoningTranslationEnabled;
    }

    public boolean isPluginPersistentTerminalsEnabled() {
        return pluginPersistentTerminalsEnabled;
    }

    public void setPluginPersistentTerminalsEnabled(boolean pluginPersistentTerminalsEnabled) {
        this.pluginPersistentTerminalsEnabled = pluginPersistentTerminalsEnabled;
    }

    public boolean isPluginSessionSearchEnabled() {
        return pluginSessionSearchEnabled;
    }

    public void setPluginSessionSearchEnabled(boolean pluginSessionSearchEnabled) {
        this.pluginSessionSearchEnabled = pluginSessionSearchEnabled;
    }

    public String getUserNickname() {
        return userNickname;
    }

    public void setUserNickname(String userNickname) {
        this.userNickname = userNickname != null && !userNickname.isBlank() ? userNickname.trim() : "Kullanıcı";
    }

    public String getUserRoleOrBio() {
        return userRoleOrBio;
    }

    public void setUserRoleOrBio(String userRoleOrBio) {
        this.userRoleOrBio = userRoleOrBio != null ? userRoleOrBio : "";
    }

    public String getUserAvatarPath() {
        return userAvatarPath;
    }

    public void setUserAvatarPath(String userAvatarPath) {
        this.userAvatarPath = userAvatarPath != null ? userAvatarPath.trim() : "";
    }

    public boolean isInjectHermesMdFiles() {
        return injectHermesMdFiles;
    }

    public void setInjectHermesMdFiles(boolean injectHermesMdFiles) {
        this.injectHermesMdFiles = injectHermesMdFiles;
    }

    public boolean isAutoEnrichUserMd() {
        return autoEnrichUserMd;
    }

    public void setAutoEnrichUserMd(boolean autoEnrichUserMd) {
        this.autoEnrichUserMd = autoEnrichUserMd;
    }

    public boolean isAutoFallbackEnabled() {
        return autoFallbackEnabled;
    }

    public void setAutoFallbackEnabled(boolean autoFallbackEnabled) {
        this.autoFallbackEnabled = autoFallbackEnabled;
    }

    public boolean isAutoRetryOnRateLimitEnabled() {
        return autoRetryOnRateLimitEnabled;
    }

    public void setAutoRetryOnRateLimitEnabled(boolean autoRetryOnRateLimitEnabled) {
        this.autoRetryOnRateLimitEnabled = autoRetryOnRateLimitEnabled;
    }

    public int getMaxRateLimitRetries() {
        return maxRateLimitRetries;
    }

    public void setMaxRateLimitRetries(int maxRateLimitRetries) {
        this.maxRateLimitRetries = Math.max(0, Math.min(4, maxRateLimitRetries));
    }

    public boolean isAutoGenerateChatTitle() {
        return autoGenerateChatTitle;
    }

    public void setAutoGenerateChatTitle(boolean autoGenerateChatTitle) {
        this.autoGenerateChatTitle = autoGenerateChatTitle;
    }

    public boolean isAutoScrollDuringStream() {
        return autoScrollDuringStream;
    }

    public void setAutoScrollDuringStream(boolean autoScrollDuringStream) {
        this.autoScrollDuringStream = autoScrollDuringStream;
    }
}
