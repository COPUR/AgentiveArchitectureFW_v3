package com.xbank.harness.data.domain;

import java.util.List;

/**
 * Typed compliance gate decision record produced by ComplianceService (EAF-US-015).
 */
public record ComplianceDecision(
        String decisionId,
        ComplianceVerdict verdict,
        List<String> matchedRuleCodes,
        List<String> remediationNotes,
        boolean cdeBlocked
) {
    public ComplianceDecision {
        matchedRuleCodes = matchedRuleCodes == null ? List.of() : List.copyOf(matchedRuleCodes);
        remediationNotes = remediationNotes == null ? List.of() : List.copyOf(remediationNotes);
    }
}
