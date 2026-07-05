package com.xbank.harness.evaluation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QualityGatesTest {

    @Test
    void passesWhenAllEvidenceIsPresent() {
        QualityGates gates = new QualityGates();

        var result = gates.evaluate(new QualityGates.QualityGateEvidence(true, true, true, true));

        assertTrue(result.passed());
    }

    @Test
    void failsWhenEvidenceIsMissing() {
        QualityGates gates = new QualityGates();

        var result = gates.evaluate(new QualityGates.QualityGateEvidence(true, false, true, false));

        assertFalse(result.passed());
        assertFalse(result.failures().isEmpty());
        assertThrows(IllegalStateException.class,
                () -> gates.requirePass(new QualityGates.QualityGateEvidence(true, false, true, false)));
    }
}
