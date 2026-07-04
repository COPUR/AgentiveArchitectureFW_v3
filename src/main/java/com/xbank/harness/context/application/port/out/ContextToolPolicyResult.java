package com.xbank.harness.context.application.port.out;

import com.xbank.harness.context.domain.ContextPolicyDecision;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class ContextToolPolicyResult implements Serializable {
    private static final long serialVersionUID = 1L;

    private String contextProfileId;
    private ContextPolicyDecision decision;
    private String reason;
    private List<String> evidencePackReferences = new ArrayList<>();

    public ContextToolPolicyResult() {
    }

    public ContextToolPolicyResult(String contextProfileId, ContextPolicyDecision decision, String reason,
                                   List<String> evidencePackReferences) {
        this.contextProfileId = contextProfileId;
        this.decision = Objects.requireNonNull(decision, "Context policy decision cannot be null.");
        this.reason = reason;
        setEvidencePackReferences(evidencePackReferences);
    }

    public static ContextToolPolicyResult allowed(String contextProfileId, String reason, List<String> evidencePackReferences) {
        return new ContextToolPolicyResult(contextProfileId, ContextPolicyDecision.ALLOW, reason, evidencePackReferences);
    }

    public static ContextToolPolicyResult denied(String contextProfileId, String reason, List<String> evidencePackReferences) {
        return new ContextToolPolicyResult(contextProfileId, ContextPolicyDecision.DENY, reason, evidencePackReferences);
    }

    public boolean permitsUse() {
        return decision != null && decision.permitsUse();
    }

    public String getContextProfileId() {
        return contextProfileId;
    }

    public void setContextProfileId(String contextProfileId) {
        this.contextProfileId = contextProfileId;
    }

    public ContextPolicyDecision getDecision() {
        return decision;
    }

    public void setDecision(ContextPolicyDecision decision) {
        this.decision = decision;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public List<String> getEvidencePackReferences() {
        return evidencePackReferences == null ? List.of() : evidencePackReferences;
    }

    public void setEvidencePackReferences(List<String> evidencePackReferences) {
        this.evidencePackReferences = evidencePackReferences == null
                ? new ArrayList<>()
                : new ArrayList<>(evidencePackReferences);
    }
}
