package com.xbank.harness.core.harness;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class LlmModelProfile implements Serializable {
    private static final long serialVersionUID = 1L;

    private String profileId;
    private String provider;
    private String endpointUrl;
    private String apiKey;
    private String modelName;
    private List<String> capabilities = new ArrayList<>();
    private double qualityScore = 0.5;
    private double benchmarkScore = 0.5;
    private double costPer1kTokensUsd = 0.0;
    private long averageLatencyMs = 1000;
    private int contextWindowTokens = 8192;
    private boolean enabled = true;

    public static LlmModelProfile legacyDefault(String endpointUrl, String apiKey, String modelName) {
        LlmModelProfile profile = new LlmModelProfile();
        profile.setProfileId("legacy-openai-compatible");
        profile.setProvider("openai-compatible");
        profile.setEndpointUrl(endpointUrl);
        profile.setApiKey(apiKey);
        profile.setModelName(modelName);
        profile.setCapabilities(List.of(
                "tool-calling",
                "structured-output",
                "general-reasoning",
                "regulated-architecture"));
        profile.setQualityScore(0.7);
        profile.setBenchmarkScore(0.7);
        profile.setCostPer1kTokensUsd(0.01);
        profile.setAverageLatencyMs(1200);
        profile.setContextWindowTokens(8192);
        return profile;
    }

    public String getProfileId() {
        return profileId;
    }

    public void setProfileId(String profileId) {
        this.profileId = profileId;
    }

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public String getEndpointUrl() {
        return endpointUrl;
    }

    public void setEndpointUrl(String endpointUrl) {
        this.endpointUrl = endpointUrl;
    }

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public String getModelName() {
        return modelName;
    }

    public void setModelName(String modelName) {
        this.modelName = modelName;
    }

    public List<String> getCapabilities() {
        return capabilities == null ? List.of() : capabilities;
    }

    public void setCapabilities(List<String> capabilities) {
        this.capabilities = capabilities == null ? new ArrayList<>() : new ArrayList<>(capabilities);
    }

    public double getQualityScore() {
        return qualityScore;
    }

    public void setQualityScore(double qualityScore) {
        this.qualityScore = qualityScore;
    }

    public double getBenchmarkScore() {
        return benchmarkScore;
    }

    public void setBenchmarkScore(double benchmarkScore) {
        this.benchmarkScore = benchmarkScore;
    }

    public double getCostPer1kTokensUsd() {
        return costPer1kTokensUsd;
    }

    public void setCostPer1kTokensUsd(double costPer1kTokensUsd) {
        this.costPer1kTokensUsd = costPer1kTokensUsd;
    }

    public long getAverageLatencyMs() {
        return averageLatencyMs;
    }

    public void setAverageLatencyMs(long averageLatencyMs) {
        this.averageLatencyMs = averageLatencyMs;
    }

    public int getContextWindowTokens() {
        return contextWindowTokens;
    }

    public void setContextWindowTokens(int contextWindowTokens) {
        this.contextWindowTokens = contextWindowTokens;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
}
