package com.xbank.harness.context.domain;

import java.util.Collection;
import java.util.Comparator;
import java.util.Objects;

public enum ContextClassification {
    PUBLIC(0, false),
    INTERNAL(1, false),
    CONFIDENTIAL(2, false),
    PII(3, true),
    CDE(4, true),
    REGULATED_LFI(5, true),
    AUDIT(6, true);

    private final int sensitivityRank;
    private final boolean humanApprovalRequired;

    ContextClassification(int sensitivityRank, boolean humanApprovalRequired) {
        this.sensitivityRank = sensitivityRank;
        this.humanApprovalRequired = humanApprovalRequired;
    }

    public int sensitivityRank() {
        return sensitivityRank;
    }

    public boolean requiresHumanApproval() {
        return humanApprovalRequired;
    }

    public boolean isAtMost(ContextClassification maximumClassification) {
        Objects.requireNonNull(maximumClassification, "Maximum classification cannot be null.");
        return sensitivityRank <= maximumClassification.sensitivityRank;
    }

    public static ContextClassification mostSensitive(Collection<ContextClassification> classifications) {
        Objects.requireNonNull(classifications, "Classifications cannot be null.");
        return classifications.stream()
                .filter(Objects::nonNull)
                .max(Comparator.comparingInt(ContextClassification::sensitivityRank))
                .orElse(INTERNAL);
    }
}
