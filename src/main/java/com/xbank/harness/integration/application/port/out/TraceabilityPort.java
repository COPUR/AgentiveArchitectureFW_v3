package com.xbank.harness.integration.application.port.out;

/**
 * Hexagonal outbound port for requirements-to-artifact traceability (Jama).
 */
public interface TraceabilityPort {

    String linkRequirementTrace(String requirementId, String artifactRef);
}
