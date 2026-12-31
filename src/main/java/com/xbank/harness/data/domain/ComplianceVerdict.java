package com.xbank.harness.data.domain;

/**
 * Typed compliance gate verdicts replacing raw string literals.
 */
public enum ComplianceVerdict {
    PASS("PASS_COMPLIANCE"),
    PASS_WITH_REMEDIATION("PASS_COMPLIANCE_WITH_REMEDIATION"),
    HARD_STOP_CDE_VIOLATION("HARD_STOP_CDE_VIOLATION");

    private final String legacyCode;

    ComplianceVerdict(String legacyCode) {
        this.legacyCode = legacyCode;
    }

    public String legacyCode() {
        return legacyCode;
    }
}
