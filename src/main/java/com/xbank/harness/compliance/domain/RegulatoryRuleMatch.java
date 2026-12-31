package com.xbank.harness.compliance.domain;

/**
 * Typed regulatory rule match returned by vector similarity retrieval.
 */
public record RegulatoryRuleMatch(
        String ruleCode,
        String framework,
        String severity,
        String description
) {
    public RegulatoryRuleMatch {
        if (ruleCode == null || ruleCode.isBlank()) {
            throw new IllegalArgumentException("ruleCode must not be blank.");
        }
        framework = (framework == null || framework.isBlank()) ? "GENERAL" : framework.trim();
        severity = (severity == null || severity.isBlank()) ? "HIGH" : severity.trim();
        description = description == null ? "" : description.trim();
    }
}
