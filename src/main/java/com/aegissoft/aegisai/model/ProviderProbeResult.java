package com.aegissoft.aegisai.model;

import java.util.List;

public record ProviderProbeResult(
        boolean reachable,
        int httpStatus,
        long latencyMs,
        List<String> discoveredModels,
        String message
) {
    public static ProviderProbeResult success(int httpStatus, long latencyMs, List<String> models, String message) {
        return new ProviderProbeResult(true, httpStatus, latencyMs, models != null ? List.copyOf(models) : List.of(), message);
    }

    public static ProviderProbeResult failure(int httpStatus, long latencyMs, String message) {
        return new ProviderProbeResult(false, httpStatus, latencyMs, List.of(), message);
    }

    public boolean isReachable() {
        return reachable;
    }

    public long getLatencyMs() {
        return latencyMs;
    }

    public List<String> models() {
        return discoveredModels;
    }

    public List<String> getModels() {
        return discoveredModels;
    }

    public String statusSummary() {
        return message;
    }

    public String getMessage() {
        return message;
    }
}
