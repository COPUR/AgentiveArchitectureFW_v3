package com.xbank.harness.evaluation;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TriangleValidatorTest {

    private final TriangleValidator validator = new TriangleValidator();

    @Test
    void confirmsFullTraceabilityWhenPrdJamaAndCodeMatch() {
        String rtm = validator.generateRTM(
                List.of("REQ-001", "REQ-002"),
                List.of("REQ-001", "REQ-002", "REQ-EXTRA"),
                List.of("REQ-001", "REQ-002"));

        assertTrue(rtm.contains("Req: REQ-001 -> Jama: true -> Code: true"));
        assertTrue(rtm.contains("Req: REQ-002 -> Jama: true -> Code: true"));
        assertTrue(rtm.contains("100% Traceability Confirmed"));
    }

    @Test
    void throwsComplianceViolationWhenJamaTestCaseIsMissing() {
        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> validator.generateRTM(
                List.of("REQ-001", "REQ-002"),
                List.of("REQ-001"),
                List.of("REQ-001", "REQ-002")));

        assertTrue(ex.getMessage().contains("COMPLIANCE VIOLATION"));
    }

    @Test
    void throwsComplianceViolationWhenCodeEndpointIsMissing() {
        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> validator.generateRTM(
                List.of("REQ-001", "REQ-002"),
                List.of("REQ-001", "REQ-002"),
                List.of("REQ-001")));

        assertTrue(ex.getMessage().contains("COMPLIANCE VIOLATION"));
    }
}
