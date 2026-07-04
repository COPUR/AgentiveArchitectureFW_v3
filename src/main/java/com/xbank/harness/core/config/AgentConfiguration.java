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
}
