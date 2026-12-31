package com.xbank.harness.compliance.application.port.in;

import com.xbank.harness.data.domain.ComplianceDecision;

public interface ComplianceUseCase {

    ComplianceDecision evaluateCompliance(String schema);

    String runComplianceGate(String schema);
}
