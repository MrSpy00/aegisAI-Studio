package com.aegissoft.aegisai.model;

import java.util.Objects;
import java.util.UUID;

/**
 * Encapsulates an LLM provider ("Brain") configuration profile.
 * Never stores raw API keys in JSON; instead references KeySourceType and envVarName/vault alias.
 */
public class ProviderProfile {
    private String id;
    private String displayName;
    private ProviderPreset preset;
    private ProviderProtocol protocol;
    private String baseUrl;
    private String defaultModel;
    private String reflectionModel;
    private double temperature;
    private int maxTokens;
    private KeySourceType keySourceType;
    private String envVarName;
    private String fallbackProfileId;
    private boolean localEndpoint;

    public ProviderProfile() {
        this.id = UUID.randomUUID().toString();
        this.preset = ProviderPreset.OFFLINE_MOCK;
        this.protocol = ProviderProtocol.MOCK_OFFLINE;
        this.displayName = ProviderPreset.OFFLINE_MOCK.getDisplayName();
        this.baseUrl = ProviderPreset.OFFLINE_MOCK.getDefaultBaseUrl();
        this.defaultModel = ProviderPreset.OFFLINE_MOCK.getDefaultModel();
        this.reflectionModel = "";
        this.temperature = 0.7;
        this.maxTokens = 4096;
        this.keySourceType = KeySourceType.NONE;
        this.envVarName = "";
        this.fallbackProfileId = "";
        this.localEndpoint = true;
    }

    public static ProviderProfile fromPreset(String id, ProviderPreset preset) {
        Objects.requireNonNull(preset, "Preset boş olamaz");
        ProviderProfile profile = new ProviderProfile();
        profile.setId(id != null && !id.isBlank() ? id : UUID.randomUUID().toString());
        profile.setPreset(preset);
        profile.setProtocol(preset.getProtocol());
        profile.setDisplayName(preset.getDisplayName());
        profile.setBaseUrl(preset.getDefaultBaseUrl());
        profile.setDefaultModel(preset.getDefaultModel());
        profile.setKeySourceType(preset.getDefaultKeySource());
        profile.setEnvVarName(preset.getDefaultEnvVar());
        profile.setLocalEndpoint(preset.isLocalEndpoint());
        return profile;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Profil ID boş olamaz.");
        }
        this.id = id.trim();
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        if (displayName == null || displayName.isBlank()) {
            throw new IllegalArgumentException("Profil adı boş olamaz.");
        }
        this.displayName = displayName.trim();
    }

    public ProviderPreset getPreset() {
        return preset != null ? preset : ProviderPreset.LM_STUDIO;
    }

    public void setPreset(ProviderPreset preset) {
        this.preset = Objects.requireNonNull(preset, "Preset boş olamaz.");
    }

    public ProviderProtocol getProtocol() {
        return protocol != null ? protocol : getPreset().getProtocol();
    }

    public void setProtocol(ProviderProtocol protocol) {
        this.protocol = Objects.requireNonNull(protocol, "Protokol boş olamaz.");
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        if (baseUrl == null || baseUrl.isBlank()) {
            throw new IllegalArgumentException("Sunucu URL adresi boş olamaz.");
        }
        String trimmed = baseUrl.trim();
        while (trimmed.endsWith("/") && trimmed.length() > 8) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        this.baseUrl = trimmed;
    }

    public String getDefaultModel() {
        return defaultModel;
    }

    public void setDefaultModel(String defaultModel) {
        if (defaultModel == null || defaultModel.isBlank()) {
            throw new IllegalArgumentException("Varsayılan model adı boş olamaz.");
        }
        this.defaultModel = defaultModel.trim();
    }

    public String getReflectionModel() {
        return reflectionModel != null && !reflectionModel.isBlank() ? reflectionModel : defaultModel;
    }

    public void setReflectionModel(String reflectionModel) {
        this.reflectionModel = reflectionModel != null ? reflectionModel.trim() : "";
    }

    public double getTemperature() {
        return temperature;
    }

    public void setTemperature(double temperature) {
        if (Double.isNaN(temperature) || temperature < 0.0 || temperature > 2.0) {
            throw new IllegalArgumentException("Sıcaklık (temperature) 0.0 ile 2.0 arasında olmalıdır.");
        }
        this.temperature = Math.round(temperature * 100.0) / 100.0;
    }

    public int getMaxTokens() {
        return maxTokens;
    }

    public void setMaxTokens(int maxTokens) {
        if (maxTokens < 64 || maxTokens > 131072) {
            throw new IllegalArgumentException("Max token değeri 64 ile 131072 arasında olmalıdır.");
        }
        this.maxTokens = maxTokens;
    }

    public KeySourceType getKeySourceType() {
        return keySourceType != null ? keySourceType : KeySourceType.NONE;
    }

    public void setKeySourceType(KeySourceType keySourceType) {
        this.keySourceType = keySourceType != null ? keySourceType : KeySourceType.NONE;
    }

    public String getEnvVarName() {
        return envVarName != null ? envVarName : "";
    }

    public void setEnvVarName(String envVarName) {
        this.envVarName = envVarName != null ? envVarName.trim() : "";
    }

    public String getFallbackProfileId() {
        return fallbackProfileId != null ? fallbackProfileId : "";
    }

    public void setFallbackProfileId(String fallbackProfileId) {
        this.fallbackProfileId = fallbackProfileId != null ? fallbackProfileId.trim() : "";
    }

    public boolean isLocalEndpoint() {
        return localEndpoint;
    }

    public void setLocalEndpoint(boolean localEndpoint) {
        this.localEndpoint = localEndpoint;
    }

    @Override
    public String toString() {
        return displayName + " (" + defaultModel + ")";
    }
}
