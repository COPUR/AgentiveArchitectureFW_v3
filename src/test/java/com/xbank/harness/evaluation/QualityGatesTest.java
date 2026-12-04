package com.xbank.harness.evaluation;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xbank.harness.observability.DebtCalculator;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QualityGatesTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-11-29T12:00:00Z"), ZoneOffset.UTC);

    @Test
    void passesWhenComplianceAndRtmAreFullyAlignedAndEmitsStructuredTraJson() throws Exception {
        QualityGates gates = new QualityGates(new TriangleValidator(), new DebtCalculator(), FIXED_CLOCK);
        List<DebtCalculator.DebtItem> debtItems = List.of(
                new DebtCalculator.DebtItem("AccountBalanceController", 6, 1.5, "API"));

        QualityGates.GateEvaluation result = gates.evaluate(
                "WF-2026-01",
                "PASS_COMPLIANCE",
                List.of("REQ-101", "REQ-102"),
                List.of("REQ-101", "REQ-102"),
                List.of("REQ-101", "REQ-102"),
                debtItems);

        assertTrue(result.passed());
        assertEquals("PASS", result.status());
        assertTrue(result.blockingReasons().isEmpty());
        assertEquals("TRA-CBUAE-WF-2026-01", result.traReport().traId());
        assertEquals(9.0, result.traReport().debtIndex());

        JsonNode json = new ObjectMapper().readTree(result.traReport().toJson());
        assertEquals("TRA-CBUAE-WF-2026-01", json.get("tra_id").asText());
        assertEquals("WF-2026-01", json.get("workflow_id").asText());
        assertEquals("CBUAE-OPEN-FINANCE", json.get("framework").asText());
        assertEquals("PASS", json.get("verdict").asText());
        assertEquals("2026-11-29T12:00:00Z", json.get("generated_at").asText());
    }

    @Test
    void blocksPromotionOnCdeComplianceHardStopAndEmitsPciTraReport() {
        QualityGates gates = new QualityGates(new TriangleValidator(), new DebtCalculator(), FIXED_CLOCK);

        QualityGates.GateEvaluation result = gates.evaluate(
                "WF-CDE-99",
                "HARD_STOP_CDE_VIOLATION",
                List.of("REQ-201"),
                List.of("REQ-201"),
                List.of("REQ-201"),
                42.5);

        assertFalse(result.passed());
        assertEquals("BLOCKED", result.status());
        assertEquals("TRA-PCI-WF-CDE-99", result.traReport().traId());
        assertEquals("PCI-DSS-V4", result.traReport().framework());
        assertEquals(95, result.traReport().riskScore());
        assertTrue(result.blockingReasons().stream().anyMatch(r -> r.contains("HARD_STOP_CDE_VIOLATION")));
    }

    @Test
    void blocksPromotionWhenSemanticTriangleRtmDriftIsDetected() {
        QualityGates gates = new QualityGates(new TriangleValidator(), new DebtCalculator(), FIXED_CLOCK);

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> gates.enforceOrThrow(
                "WF-DRIFT-7",
                "PASS_COMPLIANCE",
                List.of("REQ-1", "REQ-2"),
                List.of("REQ-1", "REQ-2"),
                List.of("REQ-1"),
                List.of()));

        assertTrue(ex.getMessage().contains("TRA-CBUAE-WF-DRIFT-7"));
        assertTrue(ex.getMessage().contains("RTM_DRIFT_DETECTED"));
    }

    @Test
    void recordsAutoRemediationWithoutBlockingWhenRtmMatches() {
        QualityGates gates = new QualityGates(new TriangleValidator(), new DebtCalculator(), FIXED_CLOCK);

        QualityGates.GateEvaluation result = gates.evaluate(
                "WF-REM-3",
                "PASS_COMPLIANCE_WITH_REMEDIATION",
                List.of("REQ-301"),
                List.of("REQ-301"),
                List.of("REQ-301"),
                15.0);

        assertTrue(result.passed());
        assertEquals("PASS_WITH_REMEDIATION", result.status());
        assertEquals(25, result.traReport().riskScore());
        assertFalse(result.traReport().findings().isEmpty());
    }

    @Test
    void blocksBlankComplianceOutcomeAndHandlesDefaultConstructor() {
        QualityGates defaultGates = new QualityGates();
        QualityGates.GateEvaluation blankRes = defaultGates.evaluate(
                " ",
                "   ",
                null,
                null,
                null,
                0.0);

        assertFalse(blankRes.passed());
        assertEquals("BLOCKED", blankRes.status());
        assertEquals("wf-unknown", blankRes.traReport().workflowId());
        assertEquals(80, blankRes.traReport().riskScore());
        assertTrue(blankRes.blockingReasons().stream().anyMatch(r -> r.contains("COMPLIANCE_OUTCOME_MISSING")));
    }
}
