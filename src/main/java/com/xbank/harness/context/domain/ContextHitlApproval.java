package com.xbank.harness.context.domain;

import java.time.Instant;
import java.util.Objects;

public record ContextHitlApproval(
        String approvalId,
        String approverRole,
        boolean approved,
        String rationale,
        Instant decidedAt
) {

    public ContextHitlApproval {
        approvalId = requireNonBlank(approvalId, "Approval id cannot be blank.");
        approverRole = requireNonBlank(approverRole, "Approver role cannot be blank.");
        rationale = requireNonBlank(rationale, "Approval rationale cannot be blank.");
        decidedAt = Objects.requireNonNull(decidedAt, "Decision timestamp cannot be null.");
    }

    public String toReference() {
        return approvalId + ":" + approverRole;
    }

    private static String requireNonBlank(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value;
    }
}
