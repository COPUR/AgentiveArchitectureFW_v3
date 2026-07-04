package com.xbank.harness.core.harness;

import com.xbank.harness.core.config.AgentConfiguration;
import com.xbank.harness.context.application.port.out.ContextToolPolicyResult;

import java.util.ArrayList;
import java.util.List;

public class AgentHarnessExecutionContext {
    private final String sessionId;
    private final String agentId;
    private final String contextProfileId;
    private final ContextToolPolicyResult policyCheckResult;
    private final List<String> evidencePackReferences;

    public AgentHarnessExecutionContext(String sessionId, String agentId, String contextProfileId,
                                        ContextToolPolicyResult policyCheckResult, List<String> evidencePackReferences) {
        this.sessionId = sessionId;
        this.agentId = agentId;
        this.contextProfileId = contextProfileId;
        this.policyCheckResult = policyCheckResult;
        this.evidencePackReferences = evidencePackReferences == null ? List.of() : new ArrayList<>(evidencePackReferences);
    }

    public static AgentHarnessExecutionContext from(String sessionId, AgentConfiguration config) {
        return new AgentHarnessExecutionContext(
                sessionId,
                config == null ? null : config.getAgentId(),
                config == null ? null : config.getContextProfileId(),
                config == null ? null : config.getPolicyCheckResult(),
                config == null ? List.of() : config.getEvidencePackReferences());
    }

    public String getSessionId() {
        return sessionId;
    }

    public String getAgentId() {
        return agentId;
    }

    public String getContextProfileId() {
        return contextProfileId;
    }

    public ContextToolPolicyResult getPolicyCheckResult() {
        return policyCheckResult;
    }

    public List<String> getEvidencePackReferences() {
        return evidencePackReferences;
    }

    public boolean hasContextProfile() {
        return contextProfileId != null && !contextProfileId.isBlank();
    }
}
