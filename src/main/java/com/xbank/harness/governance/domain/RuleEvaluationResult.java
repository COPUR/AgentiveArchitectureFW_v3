package com.xbank.harness.governance.domain;

/**
 * Deterministic verdict emitted by {@link OperatingRulesPolicy}.
 */
public record RuleEvaluationResult(
        boolean allowed,
        String code,
        String message,
        boolean idempotent
) {

    public static RuleEvaluationResult allow(String message) {
        return new RuleEvaluationResult(true, "ALLOWED", message, false);
    }

    public static RuleEvaluationResult idempotentAllow(String message) {
        return new RuleEvaluationResult(true, "ALLOWED", message, true);
    }

    public static RuleEvaluationResult reject(String code, String message) {
        return new RuleEvaluationResult(false, code, message, false);
    }
}
