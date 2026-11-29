package com.xbank.harness.evaluation;

import com.xbank.harness.observability.DebtCalculator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Blocking compliance and Semantic Triangle RTM drift gate for CI/CD promotion.
 * Emits a structured {@link TraReport} for every evaluation.
 */
@Component
public class QualityGates {

    private final TriangleValidator triangleValidator;
    private final DebtCalculator debtCalculator;
    private final Clock clock;

    public QualityGates() {
        this(new TriangleValidator(), new DebtCalculator(), Clock.systemUTC());
    }

    @Autowired
    public QualityGates(TriangleValidator triangleValidator, DebtCalculator debtCalculator) {
        this(triangleValidator, debtCalculator, Clock.systemUTC());
    }

    public QualityGates(TriangleValidator triangleValidator, DebtCalculator debtCalculator, Clock clock) {
        this.triangleValidator = triangleValidator;
        this.debtCalculator = debtCalculator;
        this.clock = clock == null ? Clock.systemUTC() : clock;
    }

    public record GateEvaluation(
            boolean passed,
            String status,
            List<String> blockingReasons,
            String rtmReport,
            TraReport traReport
    ) {
    }

    public GateEvaluation evaluate(
            String workflowId,
            String complianceOutcome,
            List<String> prdReqs,
            List<String> jamaRuns,
            List<String> codeEndpoints,
            List<DebtCalculator.DebtItem> debtItems) {
        double debtIndex = debtCalculator.calculateDebtIndex(debtItems);
        return evaluate(workflowId, complianceOutcome, prdReqs, jamaRuns, codeEndpoints, debtIndex);
    }

    public GateEvaluation evaluate(
            String workflowId,
            String complianceOutcome,
            List<String> prdReqs,
            List<String> jamaRuns,
            List<String> codeEndpoints,
            double debtIndex) {
        String safeWorkflowId = (workflowId == null || workflowId.isBlank()) ? "wf-unknown" : workflowId.trim();
        String normalizedOutcome = complianceOutcome == null ? "" : complianceOutcome.trim().toUpperCase(Locale.ROOT);
        List<String> blockingReasons = new ArrayList<>();
        List<String> findings = new ArrayList<>();

        boolean isPciCdeIssue = normalizedOutcome.contains("CDE") || normalizedOutcome.contains("PCI");
        if (normalizedOutcome.isEmpty()) {
            blockingReasons.add("COMPLIANCE_OUTCOME_MISSING: Compliance gate outcome was null or blank.");
            findings.add("Missing compliance evaluation verdict.");
        } else if (normalizedOutcome.contains("HARD_STOP")
                || normalizedOutcome.contains("VIOLATION")
                || normalizedOutcome.contains("BLOCKED")
                || normalizedOutcome.contains("FAIL")) {
            blockingReasons.add("COMPLIANCE_BLOCKED: " + complianceOutcome);
            findings.add("Blocking compliance outcome detected: " + complianceOutcome);
        } else if (normalizedOutcome.contains("REMEDIATION")) {
            findings.add("Auto-remediation applied during compliance gate: " + complianceOutcome);
        }

        String rtmReport;
        List<String> safePrd = prdReqs == null ? List.of() : prdReqs;
        List<String> safeJama = jamaRuns == null ? List.of() : jamaRuns;
        List<String> safeCode = codeEndpoints == null ? List.of() : codeEndpoints;
        try {
            rtmReport = triangleValidator.generateRTM(safePrd, safeJama, safeCode);
        } catch (IllegalStateException ex) {
            blockingReasons.add("RTM_DRIFT_DETECTED: " + ex.getMessage());
            findings.add("Semantic Triangle RTM drift: " + ex.getMessage());
            rtmReport = "RTM_DRIFT_FAILED";
        }

        boolean passed = blockingReasons.isEmpty();
        String verdict;
        int riskScore;
        if (!passed) {
            verdict = "BLOCKED";
            riskScore = isPciCdeIssue ? 95 : 80;
        } else if (normalizedOutcome.contains("REMEDIATION")) {
            verdict = "PASS_WITH_REMEDIATION";
            riskScore = 25;
        } else {
            verdict = "PASS";
            riskScore = 5;
        }

        String framework = isPciCdeIssue ? "PCI-DSS-V4" : "CBUAE-OPEN-FINANCE";
        String traPrefix = isPciCdeIssue ? "TRA-PCI-" : "TRA-CBUAE-";
        String traId = traPrefix + safeWorkflowId.replaceAll("[^A-Za-z0-9-]", "-");
        Instant now = clock.instant();

        TraReport traReport = TraReport.builder()
                .traId(traId)
                .workflowId(safeWorkflowId)
                .framework(framework)
                .verdict(verdict)
                .riskScore(riskScore)
                .debtIndex(Math.max(0.0, debtIndex))
                .findings(findings)
                .generatedAt(now)
                .build();

        return new GateEvaluation(passed, verdict, List.copyOf(blockingReasons), rtmReport, traReport);
    }

    public GateEvaluation enforceOrThrow(
            String workflowId,
            String complianceOutcome,
            List<String> prdReqs,
            List<String> jamaRuns,
            List<String> codeEndpoints,
            List<DebtCalculator.DebtItem> debtItems) {
        GateEvaluation evaluation = evaluate(workflowId, complianceOutcome, prdReqs, jamaRuns, codeEndpoints, debtItems);
        if (!evaluation.passed()) {
            throw new IllegalStateException(
                    "QualityGate blocked promotion [" + evaluation.traReport().traId() + "]: "
                            + String.join("; ", evaluation.blockingReasons()));
        }
        return evaluation;
    }
}
