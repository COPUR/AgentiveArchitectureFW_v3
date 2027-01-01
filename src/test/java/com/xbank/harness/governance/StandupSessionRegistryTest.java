package com.xbank.harness.governance;

import com.xbank.harness.governance.application.port.in.StandupSessionRegistryUseCase;
import com.xbank.harness.governance.application.service.StandupSessionRegistryService;
import com.xbank.harness.governance.domain.StandupCarryoverDelta;
import com.xbank.harness.governance.domain.StandupEvaluationResult;
import com.xbank.harness.governance.domain.StandupReply;
import com.xbank.harness.governance.domain.StandupSessionDescriptor;
import com.xbank.harness.governance.domain.StandupSessionRegistry;
import com.xbank.harness.observability.AnonymizedDoraTokenTelemetry;
import com.xbank.harness.security.PiiMaskerFilter;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * RED-first executable acceptance and unit tests for XBF-31:
 * [STATUS-STANDUP 2026-12-11] multi-session standup registry, cross-day carryover delta,
 * OPS-RULES guardrails, and verification of Gate A debt checks
 * (DEBT-XBF-4AF6F10F, DEBT-XBF-D343F3B7, DEBT-XBF-3F89A76B).
 */
class StandupSessionRegistryTest {

    @Test
    void xbf31AndDebtRelatedGherkinSpecsExistAndContainNoGenericBoilerplate() throws Exception {
        for (String rel : List.of(
                "features/backlog/xbf_1.feature",
                "features/backlog/xbf_17.feature",
                "features/backlog/xbf_30.feature",
                "features/backlog/xbf_31.feature"
        )) {
            Path path = Path.of(rel);
            assertTrue(Files.isRegularFile(path), "Missing Gherkin spec: " + rel);
            String text = Files.readString(path, StandardCharsets.UTF_8);
            assertFalse(text.contains("is implemented as described"), "Boilerplate forbidden in " + rel);
            assertFalse(text.contains("handles that input"), "Boilerplate forbidden in " + rel);
            assertTrue(text.contains("Feature:"));
            assertTrue(text.contains("Scenario:"));
        }
        String xbf31 = Files.readString(Path.of("features/backlog/xbf_31.feature"), StandardCharsets.UTF_8);
        assertTrue(xbf31.contains("@XBF-31"));
        assertTrue(xbf31.contains("2026-12-11"));
        assertTrue(xbf31.contains("bulunamadı"));
        assertTrue(xbf31.contains("IDEMPOTENT_NOOP"));
    }

    @Test
    void registryRoutes20261211RepliesComputesCrossDayCarryoverAndEnforcesZeroDoneTransitions() {
        StandupSessionRegistry registry = new StandupSessionRegistry("po-assistant");
        registry.registerSession(new StandupSessionDescriptor("2026-12-10", "XBF-30"));
        registry.registerSession(new StandupSessionDescriptor("2026-12-11", "XBF-31"));

        // Day 1 (2026-12-10 / XBF-30) replies
        StandupEvaluationResult d1Chief = registry.submitReply("2026-12-10", new StandupReply(
                "chief-xbf", "XBF-28", "PR #37",
                "https://github.com/COPUR/AgentiveArchitectureFW_v3/pull/37", "81f6422",
                "Follow up Gate A review", "yok", false, false
        ));
        assertTrue(d1Chief.allowed());
        assertEquals("XBF-28", d1Chief.targetCardKey());

        StandupEvaluationResult d1Sec = registry.submitReply("2026-12-10", new StandupReply(
                "squad-security", "XBF-18", "yok", null, null,
                "Audit secret handling", "bulunamadı", false, false
        ));
        assertTrue(d1Sec.allowed());
        assertEquals("XBF-18", d1Sec.targetCardKey());

        // Day 2 (2026-12-11 / XBF-31) replies: chief-xbf continues XBF-28, squad-data idle routes to XBF-31, squad-security missing
        StandupEvaluationResult d2Chief = registry.submitReply("2026-12-11", new StandupReply(
                "chief-xbf", "XBF-28", "PR #38",
                "https://github.com/COPUR/AgentiveArchitectureFW_v3/pull/38", "c824756",
                "Start next G1 card after review", "yok", false, false
        ));
        assertTrue(d2Chief.allowed());
        assertEquals("XBF-28", d2Chief.targetCardKey());
        assertEquals(0, d2Chief.comment().doneTransitionsAttempted());

        StandupEvaluationResult d2Idle = registry.submitReply("2026-12-11", new StandupReply(
                "squad-data", "yok", "yok", null, null,
                "Pull next READY data card", "bulunamadı", false, false
        ));
        assertTrue(d2Idle.allowed());
        assertEquals("XBF-31", d2Idle.targetCardKey());

        StandupEvaluationResult d2New = registry.submitReply("2026-12-11", new StandupReply(
                "squad-runtime", "XBF-26", "bulunamadı", null, null,
                "Investigate legacy quarantine", "yok", false, false
        ));
        assertTrue(d2New.allowed());
        assertEquals("XBF-26", d2New.targetCardKey());

        // Cross-day carryover delta
        StandupCarryoverDelta delta = registry.computeCarryoverDelta("2026-12-10", "2026-12-11");
        assertEquals("2026-12-10", delta.previousDate());
        assertEquals("2026-12-11", delta.currentDate());
        assertEquals(List.of("XBF-28"), delta.continuedWipCards());
        assertEquals(List.of("XBF-26"), delta.newlyActiveWipCards());
        assertEquals(List.of("squad-security"), delta.missingActors());
        assertEquals("bulunamadı", delta.missingActorStatusMarker());
        assertEquals(0, delta.doneTransitionsAttempted());

        String digest = registry.renderSessionDigest("2026-12-11");
        assertTrue(digest.contains("2026-12-11"));
        assertTrue(digest.contains("XBF-31"));
        assertTrue(digest.contains("XBF-28"));
        assertTrue(digest.contains("Done transitions: 0"));
        assertEquals(2, registry.registeredSessions().size());
    }

    @Test
    void registryAndDescriptorsFailClosedOnInvalidDatesDuplicatesUnknownSessionsAndOpsRuleViolations() {
        assertThrows(IllegalArgumentException.class, () -> new StandupSessionRegistry(" "));
        assertThrows(IllegalArgumentException.class, () -> new StandupSessionDescriptor("2026-13-45", "XBF-31"));
        assertThrows(IllegalArgumentException.class, () -> new StandupSessionDescriptor("2026-12-11", "bad-card"));
        assertThrows(IllegalArgumentException.class, () -> new StandupSessionDescriptor(" ", "XBF-31"));

        assertThrows(IllegalArgumentException.class, () -> new StandupCarryoverDelta(
                "2026-12-10", "2026-12-11", List.of(), List.of(), List.of(), "bulunamadı", 1
        ));
        assertThrows(IllegalArgumentException.class, () -> new StandupCarryoverDelta(
                "2026-12-10", "2026-12-11", List.of(), List.of(), List.of(), "fabricated", 0
        ));
        assertThrows(IllegalArgumentException.class, () -> new StandupCarryoverDelta(
                " ", "2026-12-11", List.of(), List.of(), List.of(), "bulunamadı", 0
        ));
        assertThrows(IllegalArgumentException.class, () -> new StandupCarryoverDelta(
                "2026-12-10", " ", List.of(), List.of(), List.of(), "bulunamadı", 0
        ));

        StandupSessionRegistry registry = new StandupSessionRegistry("po-assistant");
        registry.registerSession(new StandupSessionDescriptor("2026-12-11", "XBF-31"));

        // Duplicate date or duplicate standup card fails closed
        assertThrows(IllegalArgumentException.class, () ->
                registry.registerSession(new StandupSessionDescriptor("2026-12-11", "XBF-32")));
        assertThrows(IllegalArgumentException.class, () ->
                registry.registerSession(new StandupSessionDescriptor("2026-12-12", "XBF-31")));
        assertThrows(IllegalArgumentException.class, () -> registry.registerSession(null));

        // Unknown session date fails closed on submit, digest, and carryover delta
        StandupReply validReply = new StandupReply(
                "chief-xbf", "XBF-28", "yok", null, null, "Next", "yok", false, false
        );
        assertThrows(IllegalArgumentException.class, () -> registry.submitReply("2026-12-99", validReply));
        assertThrows(IllegalArgumentException.class, () -> registry.renderSessionDigest("2026-12-99"));
        assertThrows(IllegalArgumentException.class, () -> registry.computeCarryoverDelta("2026-12-10", "2026-12-11"));
        assertThrows(IllegalArgumentException.class, () -> registry.computeCarryoverDelta("2026-12-11", "2026-12-12"));

        // OPS-RULES rejections inside registered 2026-12-11 session
        assertEquals("DONE_TRANSITION_FORBIDDEN_IN_STANDUP", registry.submitReply("2026-12-11", new StandupReply(
                "chief-xbf", "XBF-28", "yok", null, null, "Close card", "yok", true, false
        )).code());
        assertEquals("DECISION_FABRICATION_FORBIDDEN", registry.submitReply("2026-12-11", new StandupReply(
                "chief-xbf", "XBF-28", "yok", null, null, "Invent decision", "yok", false, true
        )).code());
        assertEquals("UNVERIFIED_EVIDENCE_FORBIDDEN", registry.submitReply("2026-12-11", new StandupReply(
                "chief-xbf", "XBF-28", "Finished everything", null, null, "Next", "yok", false, false
        )).code());
        assertEquals("PII_LEAK_FORBIDDEN", registry.submitReply("2026-12-11", new StandupReply(
                "chief-xbf", "XBF-28", "yok", null, null, "Check /home/user/file", "yok", false, false
        )).code());
        assertTrue(registry.recordedComments("2026-12-11").isEmpty());
    }

    @Test
    void serviceIsIdempotentEmitsAnonymizedTelemetryAndUsesTwelveFactorActiveStandupConfig() throws Exception {
        AnonymizedDoraTokenTelemetry telemetry = new AnonymizedDoraTokenTelemetry(new PiiMaskerFilter());
        StandupSessionRegistryUseCase service = new StandupSessionRegistryService(
                "2026-12-11",
                "XBF-31",
                "po-assistant",
                "2026-12-10:XBF-30,2026-12-11:XBF-31",
                telemetry
        );

        StandupReply reply = new StandupReply(
                "chief-xbf",
                "XBF-28",
                "PR #37",
                "https://github.com/COPUR/AgentiveArchitectureFW_v3/pull/37",
                "81f6422",
                "Verify review checks",
                "yok",
                false,
                false
        );

        StandupEvaluationResult first = service.submitActiveStandupReply(reply);
        StandupEvaluationResult second = service.submitActiveStandupReply(reply);

        assertTrue(first.allowed());
        assertFalse(first.idempotent());
        assertTrue(second.allowed());
        assertTrue(second.idempotent());
        assertEquals("IDEMPOTENT_NOOP", second.code());
        assertEquals(1, service.recordedComments("2026-12-11").size());

        // PII rejection redacts actor in telemetry safely
        StandupEvaluationResult piiReject = service.submitStandupReply("2026-12-11", new StandupReply(
                "dev@example.com", "XBF-28", "yok", null, null, "Next", "yok", false, false
        ));
        assertFalse(piiReject.allowed());
        assertEquals("PII_LEAK_FORBIDDEN", piiReject.code());

        assertEquals(0, telemetry.summarize().deploymentCount());
        assertEquals(3, telemetry.sanitizedNotes().size());
        for (String note : telemetry.sanitizedNotes()) {
            assertFalse(note.contains("@"));
            assertFalse(note.contains("/home/"));
        }

        StandupCarryoverDelta delta = service.computeCarryoverDelta("2026-12-10", "2026-12-11");
        assertEquals(List.of("XBF-28"), delta.newlyActiveWipCards());
        assertTrue(service.renderActiveStandupDigest().contains("2026-12-11"));
        assertTrue(service.renderSessionDigest("2026-12-10").contains("bulunamadı"));

        // Null telemetry and blank session CSV fallback to active session cleanly
        StandupSessionRegistryUseCase minimal = new StandupSessionRegistryService(
                "2026-12-11", "XBF-31", "po-assistant", "", null
        );
        assertEquals(1, minimal.registeredSessions().size());
        assertTrue(minimal.submitActiveStandupReply(reply).allowed());

        // Twelve-Factor configuration keys in application.yml
        String appYml = Files.readString(Path.of("src/main/resources/application.yml"), StandardCharsets.UTF_8);
        assertTrue(appYml.contains("XBF_STANDUP_ACTIVE_DATE"));
        assertTrue(appYml.contains("XBF_STANDUP_ACTIVE_CARD_KEY"));
        assertTrue(appYml.contains("XBF_STANDUP_SESSIONS"));
    }
}
