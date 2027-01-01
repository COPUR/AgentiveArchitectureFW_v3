package com.xbank.harness.governance.application.port.in;

import com.xbank.harness.governance.domain.EpicGateProgressionDecision;
import com.xbank.harness.governance.domain.EpicReconciliationReport;
import com.xbank.harness.governance.domain.PilotReleaseGate;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Inbound hexagonal use-case port for read-only reconciliation of GitHub epic issue #11 (XBF-28).
 */
public interface PilotEpicReconciliationUseCase {

    EpicReconciliationReport reconcileRepository(Path repoRoot) throws IOException;

    EpicGateProgressionDecision evaluateGateProgression(Path repoRoot, PilotReleaseGate targetGate) throws IOException;
}
