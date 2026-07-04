package com.xbank.harness.eca;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EnterpriseContextAcceptanceCriteriaTest {

    private static final Path ACCEPTANCE_DOC = Path.of("x_bank-core", "12_eca_acceptance_and_rollout_v3.md");
    private static final List<String> REQUIRED_SCENARIOS = List.of(
            "ECA-E2E-001",
            "ECA-E2E-002",
            "ECA-E2E-003",
            "ECA-E2E-004",
            "ECA-E2E-005"
    );
    private static final List<String> REQUIRED_ROLLOUT_PHASES = List.of("R0", "R1", "R2", "R3", "R4");
    private static final List<String> REQUIRED_RELEASE_GATES = List.of(
            "Backlog intake",
            "Context profile approval",
            "Policy enforcement",
            "HITL durability",
            "Evidence completeness",
            "Revalidation"
    );

    @Test
    void acceptanceArtifactCoversRequiredEndToEndScenarios() throws IOException {
        String doc = acceptanceDoc();

        assertAll(REQUIRED_SCENARIOS.stream()
                .map(id -> () -> assertTrue(doc.contains(id), "Missing acceptance scenario " + id)));

        assertAll(
                () -> assertTrue(doc.contains("Context assembly"), "Missing context assembly scenario"),
                () -> assertTrue(doc.contains("Policy denial"), "Missing policy denial scenario"),
                () -> assertTrue(doc.contains("Expired context"), "Missing expired context scenario"),
                () -> assertTrue(doc.contains("HITL-required context"), "Missing HITL-required context scenario"),
                () -> assertTrue(doc.contains("Evidence pack attachment"), "Missing evidence pack attachment scenario")
        );
    }

    @Test
    void rolloutChecklistDefinesGatedPromotionAndRollbackCriteria() throws IOException {
        String doc = acceptanceDoc();

        assertAll(REQUIRED_ROLLOUT_PHASES.stream()
                .map(phase -> () -> assertTrue(doc.contains(phase + " -"), "Missing rollout phase " + phase)));
        assertAll(REQUIRED_RELEASE_GATES.stream()
                .map(gate -> () -> assertTrue(doc.contains(gate), "Missing release gate " + gate)));
        assertTrue(doc.contains("Rollback / Hold Trigger"), "Rollout checklist must define rollback or hold triggers");
    }

    @Test
    void knownImplementationGapsStayExplicitUntilRuntimePortsLand() throws IOException {
        String doc = acceptanceDoc();

        assertAll(
                () -> assertTrue(doc.contains("the five ECA-E2E scenarios are not yet enabled as end-to-end runtime acceptance tests"),
                        "The end-to-end acceptance coverage gap should be explicit"),
                () -> assertTrue(doc.contains("a concrete ABAC, DLP, prompt-injection, source allow-list, freshness, and trust-score policy adapter must replace any allow-all fallback"),
                        "The policy-engine adapter gap should be explicit"),
                () -> assertTrue(doc.contains("pre-prompt context denial, memory-write denial, Kafka/event denial, and external side-effect denial still need end-to-end proof"),
                        "The harness integration gap should be explicit"),
                () -> assertTrue(doc.contains("Temporal HITL approval state for ECA context is not yet wired"),
                        "The durable HITL gap should be explicit"),
                () -> assertTrue(doc.contains("do not yet enforce evidence-pack attachment in code"),
                        "The evidence attachment gap should be explicit")
        );
    }

    private String acceptanceDoc() throws IOException {
        assertTrue(Files.exists(ACCEPTANCE_DOC), "Missing ECA acceptance artifact");
        return Files.readString(ACCEPTANCE_DOC);
    }
}
