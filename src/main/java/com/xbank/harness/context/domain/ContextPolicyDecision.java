package com.xbank.harness.context.domain;

import java.util.Collection;
import java.util.Objects;

public enum ContextPolicyDecision {
    ALLOW(true, false),
    ALLOW_WITH_HITL(true, true),
    QUARANTINE(false, true),
    DENY(false, false);

    private final boolean usable;
    private final boolean humanApprovalRequired;

    ContextPolicyDecision(boolean usable, boolean humanApprovalRequired) {
        this.usable = usable;
        this.humanApprovalRequired = humanApprovalRequired;
    }

    public boolean permitsUse() {
        return usable;
    }

    public boolean requiresHumanApproval() {
        return humanApprovalRequired;
    }

    public static ContextPolicyDecision combine(Collection<ContextPolicyDecision> decisions) {
        Objects.requireNonNull(decisions, "Policy decisions cannot be null.");
        if (decisions.isEmpty() || decisions.contains(DENY)) {
            return DENY;
        }
        if (decisions.contains(QUARANTINE)) {
            return QUARANTINE;
        }
        if (decisions.contains(ALLOW_WITH_HITL)) {
            return ALLOW_WITH_HITL;
        }
        return ALLOW;
    }
}
