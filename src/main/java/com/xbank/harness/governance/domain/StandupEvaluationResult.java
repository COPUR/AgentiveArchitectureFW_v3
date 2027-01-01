package com.xbank.harness.governance.domain;

/**
 * Deterministic evaluation outcome for a status standup reply submission (XBF-30).
 */
public record StandupEvaluationResult(
        boolean allowed,
        boolean idempotent,
        String code,
        String targetCardKey,
        String message,
        StandupCommentRecord comment
) {
    public static StandupEvaluationResult allow(String targetCardKey, String message, StandupCommentRecord comment) {
        return new StandupEvaluationResult(true, false, "ALLOWED", targetCardKey, message, comment);
    }

    public static StandupEvaluationResult idempotentAllow(String targetCardKey, String message, StandupCommentRecord comment) {
        return new StandupEvaluationResult(true, true, "IDEMPOTENT_NOOP", targetCardKey, message, comment);
    }

    public static StandupEvaluationResult reject(String code, String message) {
        return new StandupEvaluationResult(false, false, code, null, message, null);
    }
}
