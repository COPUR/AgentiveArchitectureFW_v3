package com.xbank.harness.evaluation;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class QualityGates {

    public QualityGateResult evaluate(QualityGateEvidence evidence) {
        if (evidence == null) {
            return QualityGateResult.fail(List.of("Quality gate evidence is missing."));
        }

        List<String> failures = new ArrayList<>();
        if (!evidence.rtmComplete()) {
            failures.add("Requirements traceability is incomplete.");
        }
        if (!evidence.testsPassing()) {
            failures.add("Automated tests are not passing.");
        }
        if (!evidence.securityEvidencePassing()) {
            failures.add("Security evidence gate is not passing.");
        }
        if (!evidence.contextEvidencePackAttached()) {
            failures.add("Context Evidence Pack is missing.");
        }

        if (failures.isEmpty()) {
            return QualityGateResult.pass();
        }
        return QualityGateResult.fail(failures);
    }

    public void requirePass(QualityGateEvidence evidence) {
        QualityGateResult result = evaluate(evidence);
        if (!result.passed()) {
            throw new IllegalStateException("Quality gates failed: " + String.join(" ", result.failures()));
        }
    }

    public record QualityGateEvidence(
            boolean rtmComplete,
            boolean testsPassing,
            boolean securityEvidencePassing,
            boolean contextEvidencePackAttached) {
    }

    public record QualityGateResult(boolean passed, List<String> failures) {
        static QualityGateResult pass() {
            return new QualityGateResult(true, List.of());
        }

        static QualityGateResult fail(List<String> failures) {
            return new QualityGateResult(false, List.copyOf(failures));
        }
    }
}
