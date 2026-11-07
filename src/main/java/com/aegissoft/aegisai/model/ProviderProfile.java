package com.aegissoft.aegisai.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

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
    private int timeoutSeconds;
    private KeySourceType keySourceType;
    private String envVarName;
    private String fallbackProfileId;
    private boolean localEndpoint;
    private List<String> cachedModels;
    private Map<String, String> customHeaders;
    private long lastLatencyMs;

    public ProviderProfile() {
        this.id = UUID.randomUUID().toString();
        this.preset = ProviderPreset.OPENROUTER;
        this.protocol = ProviderProtocol.OPENAI_COMPATIBLE;
        this.displayName = ProviderPreset.OPENROUTER.getDisplayName();
        this.baseUrl = ProviderPreset.OPENROUTER.getDefaultBaseUrl();
        this.defaultModel = ProviderPreset.OPENROUTER.getDefaultModel();
        this.reflectionModel = "";
        this.temperature = 0.7;
        this.maxTokens = 4096;
        this.timeoutSeconds = 90;
        this.keySourceType = KeySourceType.ENV_VAR;
        this.envVarName = "OPENROUTER_API_KEY";
        this.fallbackProfileId = "";
        this.localEndpoint = false;
        this.cachedModels = new ArrayList<>();
        this.customHeaders = new LinkedHashMap<>();
        this.lastLatencyMs = -1L;
    }

    public static ProviderProfile fromPreset(String id, ProviderPreset preset) {
        Objects.requireNonNull(preset, "Preset boş olamaz");
        ProviderProfile profile = new ProviderProfile();
        profile.setId(id != null && !id.isBlank() ? id : preset.getProfileId());
        profile.setPreset(preset);
        profile.setProtocol(preset.getProtocol());
        profile.setDisplayName(preset.getDisplayName());
        profile.setBaseUrl(preset.getDefaultBaseUrl());
        profile.setDefaultModel(preset.getDefaultModel());
        profile.setKeySourceType(preset.getDefaultKeySource());
        profile.setEnvVarName(preset.getDefaultEnvVar());
        profile.setLocalEndpoint(preset.isLocalEndpoint());
        profile.setCachedModels(preset.getSuggestedModels());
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
        return displayName != null ? displayName : "Sağlayıcı";
    }

    public void setDisplayName(String displayName) {
        if (displayName == null || displayName.isBlank()) {
            throw new IllegalArgumentException("Profil adı boş olamaz.");
        }
        this.displayName = displayName.trim();
    }

    public ProviderPreset getPreset() {
        return preset != null ? preset : ProviderPreset.CUSTOM_ENDPOINT;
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
        return baseUrl != null ? baseUrl : "";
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
        return defaultModel != null ? defaultModel : "default";
    }

    public void setDefaultModel(String defaultModel) {
        if (defaultModel == null || defaultModel.isBlank()) {
            throw new IllegalArgumentException("Varsayılan model adı boş olamaz.");
        }
        this.defaultModel = defaultModel.trim();
    }

    public String getReflectionModel() {
        return reflectionModel != null && !reflectionModel.isBlank() ? reflectionModel : getDefaultModel();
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
        return maxTokens > 0 ? maxTokens : 4096;
    }

    public void setMaxTokens(int maxTokens) {
        if (maxTokens < 64 || maxTokens > 131072) {
            throw new IllegalArgumentException("Max token değeri 64 ile 131072 arasında olmalıdır.");
        }
        this.maxTokens = maxTokens;
    }

    public int getTimeoutSeconds() {
        return timeoutSeconds > 0 ? timeoutSeconds : 90;
    }

    public void setTimeoutSeconds(int timeoutSeconds) {
        if (timeoutSeconds < 5 || timeoutSeconds > 600) {
            throw new IllegalArgumentException("Timeout 5 ile 600 saniye arasında olmalıdır.");
        }
        this.timeoutSeconds = timeoutSeconds;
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

    public String getKeyReference() {
        return getEnvVarName();
    }

    public void setKeyReference(String keyReference) {
        setEnvVarName(keyReference);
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

    public List<String> getCachedModels() {
        if (cachedModels == null) {
            return List.of();
        }
        return Collections.unmodifiableList(cachedModels);
    }

    public void setCachedModels(List<String> cachedModels) {
        if (cachedModels == null) {
            this.cachedModels = new ArrayList<>();
        } else {
            this.cachedModels = new ArrayList<>(cachedModels);
        }
    }

    public Map<String, String> getCustomHeaders() {
        if (customHeaders == null) {
            return Map.of();
        }
        return Collections.unmodifiableMap(customHeaders);
    }

    public void setCustomHeaders(Map<String, String> customHeaders) {
        if (customHeaders == null) {
            this.customHeaders = new LinkedHashMap<>();
        } else {
            this.customHeaders = new LinkedHashMap<>(customHeaders);
        }
    }

    public long getLastLatencyMs() {
        return lastLatencyMs;
    }

    public void setLastLatencyMs(long lastLatencyMs) {
        this.lastLatencyMs = lastLatencyMs;
    }

    @Override
    public String toString() {
        return getDisplayName();
    }
}
