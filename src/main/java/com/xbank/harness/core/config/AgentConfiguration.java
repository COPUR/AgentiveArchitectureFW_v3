package com.xbank.harness.core.config;

import com.xbank.harness.context.application.port.out.ContextToolPolicyResult;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Declarative configuration for an Agent, fulfilling the "Configuration-Driven Orchestration" requirement.
 * This replaces hardcoded manual setup, defining behavior, tools, and system instructions.
 */
public class AgentConfiguration implements Serializable {
    private static final long serialVersionUID = 1L;

    private String agentId;
    private String systemPrompt;
    private List<String> enabledTools;
    private List<String> permissions;
    private String contextProfileId;
    private ContextToolPolicyResult policyCheckResult;
    private List<String> evidencePackReferences = new ArrayList<>();
    private String workItemReference;
    private String traceparent;
    private String tracestate;
    private long startedEpochMillis;
    private String pinnedModelProfileId;
    private List<String> allowedModelProfileIds = new ArrayList<>();
    private List<String> requiredModelCapabilities = new ArrayList<>();
    private double qualityWeight = 0.35;
    private double benchmarkWeight = 0.25;
    private double economyWeight = 0.20;
    private double latencyWeight = 0.10;
    private double contextWindowWeight = 0.10;
    private String selectedModelProfileId;
    private String selectedModelReason;
    private int maxInputTokens = 24000;
    private int maxOutputTokens = 4096;
    private int maxTotalTokens = 0;
    private double maxEstimatedCostUsd = 0.0;
    private boolean promptOptimizationEnabled = true;

    public AgentConfiguration() {}

    public AgentConfiguration(String agentId, String systemPrompt, List<String> enabledTools, List<String> permissions) {
        this.agentId = agentId;
        this.systemPrompt = systemPrompt;
        this.enabledTools = enabledTools;
        this.permissions = permissions;
    }

    public String getAgentId() {
        return agentId;
    }

    public void setAgentId(String agentId) {
        this.agentId = agentId;
    }

    public String getSystemPrompt() {
        return systemPrompt;
    }

    public void setSystemPrompt(String systemPrompt) {
        this.systemPrompt = systemPrompt;
    }

    public List<String> getEnabledTools() {
        return enabledTools;
    }

    public void setEnabledTools(List<String> enabledTools) {
        this.enabledTools = enabledTools;
    }

    public List<String> getPermissions() {
        return permissions;
    }

    public void setPermissions(List<String> permissions) {
        this.permissions = permissions;
    }

    public String getContextProfileId() {
        return contextProfileId;
    }

    public void setContextProfileId(String contextProfileId) {
        this.contextProfileId = contextProfileId;
    }

    public ContextToolPolicyResult getPolicyCheckResult() {
        return policyCheckResult;
    }

    public void setPolicyCheckResult(ContextToolPolicyResult policyCheckResult) {
        this.policyCheckResult = policyCheckResult;
    }

    public List<String> getEvidencePackReferences() {
        return evidencePackReferences == null ? List.of() : evidencePackReferences;
    }

    public void setEvidencePackReferences(List<String> evidencePackReferences) {
        this.evidencePackReferences = evidencePackReferences == null
                ? new ArrayList<>()
                : new ArrayList<>(evidencePackReferences);
    }

    public boolean hasContextProfile() {
        return contextProfileId != null && !contextProfileId.isBlank();
    }

    public String getWorkItemReference() {
        return workItemReference;
    }

    public void setWorkItemReference(String workItemReference) {
        this.workItemReference = workItemReference;
    }

    public String getTraceparent() {
        return traceparent;
    }

    public void setTraceparent(String traceparent) {
        this.traceparent = traceparent;
    }

    public String getTracestate() {
        return tracestate;
    }

    public void setTracestate(String tracestate) {
        this.tracestate = tracestate;
    }

    public long getStartedEpochMillis() {
        return startedEpochMillis;
    }

    public void setStartedEpochMillis(long startedEpochMillis) {
        this.startedEpochMillis = Math.max(0L, startedEpochMillis);
    }

    public String getPinnedModelProfileId() {
        return pinnedModelProfileId;
    }

    public void setPinnedModelProfileId(String pinnedModelProfileId) {
        this.pinnedModelProfileId = pinnedModelProfileId;
    }

    public boolean hasPinnedModelProfile() {
        return pinnedModelProfileId != null && !pinnedModelProfileId.isBlank();
    }

    public List<String> getAllowedModelProfileIds() {
        return allowedModelProfileIds == null ? List.of() : allowedModelProfileIds;
    }

    public void setAllowedModelProfileIds(List<String> allowedModelProfileIds) {
        this.allowedModelProfileIds = allowedModelProfileIds == null
                ? new ArrayList<>()
                : new ArrayList<>(allowedModelProfileIds);
    }

    public List<String> getRequiredModelCapabilities() {
        return requiredModelCapabilities == null ? List.of() : requiredModelCapabilities;
    }

    public void setRequiredModelCapabilities(List<String> requiredModelCapabilities) {
        this.requiredModelCapabilities = requiredModelCapabilities == null
                ? new ArrayList<>()
                : new ArrayList<>(requiredModelCapabilities);
    }

    public double getQualityWeight() {
        return qualityWeight;
    }

    public void setQualityWeight(double qualityWeight) {
        this.qualityWeight = qualityWeight;
    }

    public double getBenchmarkWeight() {
        return benchmarkWeight;
    }

    public void setBenchmarkWeight(double benchmarkWeight) {
        this.benchmarkWeight = benchmarkWeight;
    }

    public double getEconomyWeight() {
        return economyWeight;
    }

    public void setEconomyWeight(double economyWeight) {
        this.economyWeight = economyWeight;
    }

    public double getLatencyWeight() {
        return latencyWeight;
    }

    public void setLatencyWeight(double latencyWeight) {
        this.latencyWeight = latencyWeight;
    }

    public double getContextWindowWeight() {
        return contextWindowWeight;
    }

    public void setContextWindowWeight(double contextWindowWeight) {
        this.contextWindowWeight = contextWindowWeight;
    }

    public String getSelectedModelProfileId() {
        return selectedModelProfileId;
    }

    public void setSelectedModelProfileId(String selectedModelProfileId) {
        this.selectedModelProfileId = selectedModelProfileId;
    }

    public String getSelectedModelReason() {
        return selectedModelReason;
    }

    public void setSelectedModelReason(String selectedModelReason) {
        this.selectedModelReason = selectedModelReason;
    }

    public int getMaxInputTokens() {
        return maxInputTokens;
    }

    public void setMaxInputTokens(int maxInputTokens) {
        this.maxInputTokens = Math.max(0, maxInputTokens);
    }

    public int getMaxOutputTokens() {
        return maxOutputTokens;
    }

    public void setMaxOutputTokens(int maxOutputTokens) {
        this.maxOutputTokens = Math.max(0, maxOutputTokens);
    }

    public int getMaxTotalTokens() {
        return maxTotalTokens;
    }

    public void setMaxTotalTokens(int maxTotalTokens) {
        this.maxTotalTokens = Math.max(0, maxTotalTokens);
    }

    public double getMaxEstimatedCostUsd() {
        return maxEstimatedCostUsd;
    }

    public void setMaxEstimatedCostUsd(double maxEstimatedCostUsd) {
        this.maxEstimatedCostUsd = Math.max(0.0, maxEstimatedCostUsd);
    }

    public boolean isPromptOptimizationEnabled() {
        return promptOptimizationEnabled;
    }

    public void setPromptOptimizationEnabled(boolean promptOptimizationEnabled) {
        this.promptOptimizationEnabled = promptOptimizationEnabled;
    }
}
