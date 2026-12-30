package com.xbank.harness.governance.domain;

import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Immutable Twelve-Factor configuration for tribe operating rules (XBF-1).
 */
public record OperatingRulesConfig(
        int wipLimit,
        boolean restrictFinalColumns,
        Set<String> protectedBranches,
        Set<String> finalColumns,
        Set<String> finalColumnApproverRoles
) {

    public OperatingRulesConfig {
        if (wipLimit < 1) {
            throw new IllegalArgumentException("wipLimit must be >= 1");
        }
        if (protectedBranches == null || protectedBranches.isEmpty()) {
            throw new IllegalArgumentException("protectedBranches must not be empty");
        }
        if (finalColumns == null || finalColumns.isEmpty()) {
            throw new IllegalArgumentException("finalColumns must not be empty");
        }
        if (finalColumnApproverRoles == null || finalColumnApproverRoles.isEmpty()) {
            throw new IllegalArgumentException("finalColumnApproverRoles must not be empty");
        }
        protectedBranches = normalizeSet(protectedBranches);
        finalColumns = normalizeSet(finalColumns);
        finalColumnApproverRoles = normalizeSet(finalColumnApproverRoles);
    }

    public static OperatingRulesConfig defaults() {
        return new OperatingRulesConfig(
                2,
                true,
                Set.of("main", "master"),
                Set.of("done"),
                Set.of("ci-cd", "product-owner")
        );
    }

    private static Set<String> normalizeSet(Set<String> raw) {
        return raw.stream()
                .filter(v -> v != null && !v.isBlank())
                .map(v -> v.trim().toLowerCase(Locale.ROOT))
                .collect(Collectors.toUnmodifiableSet());
    }
}
