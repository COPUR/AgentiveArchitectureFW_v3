package com.xbank.harness.compliance.application.service;

import com.xbank.harness.compliance.application.port.in.ComplianceUseCase;
import com.xbank.harness.data.domain.ComplianceDecision;
import com.xbank.harness.data.domain.ComplianceVerdict;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ComplianceService implements ComplianceUseCase {

    @Override
    public ComplianceDecision evaluateCompliance(String schema) {
        if (schema == null || schema.isEmpty()) {
            throw new IllegalArgumentException("Schema cannot be null or empty.");
        }
        if (schema.contains("PUBLIC_S3_BUCKET")) {
            return new ComplianceDecision(
                    "DEC-CDE-STOP",
                    ComplianceVerdict.HARD_STOP_CDE_VIOLATION,
                    List.of("PCI-DSS-V4-REQ-1-CDE", "PCI-DSS-V4-REQ-3"),
                    List.of("Remove public storage exposure and isolate Cardholder Data Environment."),
                    true
            );
        }
        if (schema.contains("PII_RISK")) {
            return new ComplianceDecision(
                    "DEC-PII-REMEDIATE",
                    ComplianceVerdict.PASS_WITH_REMEDIATION,
                    List.of("CBUAE-3-2025-PII-02", "GDPR-ART-32-ENC"),
                    List.of("Apply PiiMaskerFilter and AES-256-GCM encryption before persistence."),
                    false
            );
        }
        return new ComplianceDecision(
                "DEC-PASS",
                ComplianceVerdict.PASS,
                List.of("CBUAE-3-2025-OF-01", "FAPI2-DPOP-REPLAY-01"),
                List.of(),
                false
        );
    }

    @Override
    public String runComplianceGate(String schema) {
        return evaluateCompliance(schema).verdict().legacyCode();
    }
}
