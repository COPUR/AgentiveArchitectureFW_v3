package com.xbank.harness.governance;

import com.xbank.harness.governance.application.port.in.StandupSessionRegistryUseCase;
import com.xbank.harness.governance.application.service.StandupSessionRegistryService;
import com.xbank.harness.governance.domain.StandupEvaluationResult;
import com.xbank.harness.governance.domain.StandupReadOnlyEvidenceAudit;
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
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * RED-first executable acceptance and unit tests for XBF-7:
 * [STATUS-STANDUP 2026-12-03] inaugural tribe status standup card (non-closable),
 * read-only gh PR+SHA evidence audit in UTC+3, OPS-RULES guardrails, idempotency,
 * and anonymized DORA/token telemetry.
 */
class StandupReadOnlyEvidenceAuditTest {

    @Test
    void xbf7GherkinSpecExistsAndDeclaresTraceabilityWithoutBoilerplate() throws Exception {
        Path path = Path.of("features/backlog/xbf_7.feature");
        assertTrue(Files.isRegularFile(path), "Missing Gherkin spec: features/backlog/xbf_7.feature");
        String text = Files.readString(path, StandardCharsets.UTF_8);
        assertFalse(text.contains("is implemented as described"));
        assertFalse(text.contains("handles that input"));
        assertTrue(text.contains("@XBF-7"));
        assertTrue(text.contains("@UC-XBF-BACKLOG"));
        assertTrue(text.contains("@XBF-FS-BACKLOG"));
        assertTrue(text.contains("@XBF-F-7"));
        assertTrue(text.contains("2026-12-03"));
        assertTrue(text.contains("XBF-7"));
        assertTrue(text.contains("UTC+3"));
        assertTrue(text.contains("bulunamadı"));
        assertTrue(text.contains("IDEMPOTENT_NOOP"));
    }

    @Test
    void genesis20261203StandupRoutesRepliesAuditsReadOnlyGhSnapshotsAndEnforcesNonClosableCard() {
        StandupSessionRegistry registry = new StandupSessionRegistry("po-assistant");
        registry.registerSession(new StandupSessionDescriptor("2026-12-03", "XBF-7"));

        // Non-closable standing tribe status card ("Bu kart iş değildir; kapatılmaz")
        assertFalse(registry.isStandupCardClosable("XBF-7"));
        IllegalStateException closeErr = assertThrows(
                IllegalStateException.class,
                () -> registry.assertStandupCardCannotBeClosed("XBF-7")
        );
        assertTrue(closeErr.getMessage().contains("NON_CLOSABLE_STANDUP_CARD_FORBIDDEN"));
        assertTrue(registry.isStandupCardClosable("XBF-10"));

        // Verified PR+SHA reply on WIP card XBF-10
        StandupEvaluationResult chief = registry.submitReply("2026-12-03", new StandupReply(
                "chief-xbf", "XBF-10", "PR #10",
                "https://github.com/COPUR/AgentiveArchitectureFW_v3/pull/10", "a1b2c3d",
                "Prepare next slice", "yok", false, false
        ));
        assertTrue(chief.allowed());
        assertEquals("XBF-10", chief.targetCardKey());

        // Unmatched PR+SHA reply on WIP card XBF-11 (SHA mismatch vs read-only gh snapshot)
        StandupEvaluationResult runtime = registry.submitReply("2026-12-03", new StandupReply(
                "squad-runtime", "XBF-11", "PR #11",
                "https://github.com/COPUR/AgentiveArchitectureFW_v3/pull/11", "deadbee",
                "Fix CI build", "Waiting for runner", false, false
        ));
        assertTrue(runtime.allowed());
        assertEquals("XBF-11", runtime.targetCardKey());

        // Idle squad routes to standing tribe status card XBF-7
        StandupEvaluationResult idle = registry.submitReply("2026-12-03", new StandupReply(
                "squad-data", "yok", "yok", null, null,
                "Pull next READY card", "bulunamadı", false, false
        ));
        assertTrue(idle.allowed());
        assertEquals("XBF-7", idle.targetCardKey());

        StandupReadOnlyEvidenceAudit audit = registry.auditReadOnlyEvidence(
                "2026-12-03",
                Map.of(
                        "https://github.com/COPUR/AgentiveArchitectureFW_v3/pull/10", "a1b2c3d",
                        "https://github.com/COPUR/AgentiveArchitectureFW_v3/pull/11", "9999999"
                ),
                "UTC+3"
        );

        assertEquals("2026-12-03", audit.standupDate());
        assertEquals("XBF-7", audit.standupCardKey());
        assertEquals("UTC+3", audit.verificationTimezone());
        assertTrue(audit.readOnlyVerified());
        assertFalse(audit.standupCardClosable());
        assertEquals(0, audit.writeOperationsCount());
        assertEquals(0, audit.doneTransitionsAttempted());
        assertEquals("bulunamadı", audit.missingEvidenceMarker());
        assertEquals(1, audit.verifiedEvidenceByActor().size());
        assertTrue(audit.verifiedEvidenceByActor().get("chief-xbf").contains("a1b2c3d"));
        assertEquals(Map.of("squad-runtime", "bulunamadı"), audit.unverifiedClaimsByActor());
        assertEquals(List.of("squad-data"), audit.noWorkReportedActors());

        String md = audit.renderMarkdownAudit();
        assertTrue(md.contains("2026-12-03"));
        assertTrue(md.contains("XBF-7"));
        assertTrue(md.contains("UTC+3"));
        assertTrue(md.contains("Read-only gh verified: true"));
        assertTrue(md.contains("Card closable: false"));
        assertTrue(md.contains("chief-xbf"));
        assertTrue(md.contains("squad-runtime"));
        assertTrue(md.contains("squad-data"));
        assertTrue(md.contains("Done transitions: 0"));
    }

    @Test
    void auditRecordAndRegistryFailClosedOnMutatingFlagsClosableCardsInvalidInputsAndOpsViolations() {
        assertThrows(IllegalArgumentException.class, () -> new StandupReadOnlyEvidenceAudit(
                " ", "XBF-7", "UTC+3", true, false, 0, 0, Map.of(), Map.of(), List.of(), "bulunamadı"
        ));
        assertThrows(IllegalArgumentException.class, () -> new StandupReadOnlyEvidenceAudit(
                "2026-12-03", " ", "UTC+3", true, false, 0, 0, Map.of(), Map.of(), List.of(), "bulunamadı"
        ));
        assertThrows(IllegalArgumentException.class, () -> new StandupReadOnlyEvidenceAudit(
                "2026-12-03", "XBF-7", " ", true, false, 0, 0, Map.of(), Map.of(), List.of(), "bulunamadı"
        ));
        assertThrows(IllegalArgumentException.class, () -> new StandupReadOnlyEvidenceAudit(
                "2026-12-03", "XBF-7", "UTC+3", false, false, 0, 0, Map.of(), Map.of(), List.of(), "bulunamadı"
        ));
        assertThrows(IllegalArgumentException.class, () -> new StandupReadOnlyEvidenceAudit(
                "2026-12-03", "XBF-7", "UTC+3", true, true, 0, 0, Map.of(), Map.of(), List.of(), "bulunamadı"
        ));
        assertThrows(IllegalArgumentException.class, () -> new StandupReadOnlyEvidenceAudit(
                "2026-12-03", "XBF-7", "UTC+3", true, false, 1, 0, Map.of(), Map.of(), List.of(), "bulunamadı"
        ));
        assertThrows(IllegalArgumentException.class, () -> new StandupReadOnlyEvidenceAudit(
                "2026-12-03", "XBF-7", "UTC+3", true, false, 0, 1, Map.of(), Map.of(), List.of(), "bulunamadı"
        ));
        assertThrows(IllegalArgumentException.class, () -> new StandupReadOnlyEvidenceAudit(
                "2026-12-03", "XBF-7", "UTC+3", true, false, 0, 0, Map.of(), Map.of(), List.of(), "wrong"
        ));

        StandupSessionRegistry registry = new StandupSessionRegistry("po-assistant");
        registry.registerSession(new StandupSessionDescriptor("2026-12-03", "XBF-7"));

        assertThrows(IllegalArgumentException.class, () ->
                registry.auditReadOnlyEvidence("2026-12-03", null, "UTC+3"));
        assertThrows(IllegalArgumentException.class, () ->
                registry.auditReadOnlyEvidence("2026-12-03", Map.of(), " "));
        assertThrows(IllegalArgumentException.class, () ->
                registry.auditReadOnlyEvidence("2026-12-99", Map.of(), "UTC+3"));
        assertThrows(IllegalArgumentException.class, () ->
                registry.auditReadOnlyEvidence("2026-12-03", Map.of(" ", "a1b2c3d"), "UTC+3"));
        assertThrows(IllegalArgumentException.class, () ->
                registry.auditReadOnlyEvidence("2026-12-03", Map.of("https://github.com/COPUR/x/pull/1", " "), "UTC+3"));

        // OPS-RULES rejections leave zero partial state
        assertEquals("DONE_TRANSITION_FORBIDDEN_IN_STANDUP", registry.submitReply("2026-12-03", new StandupReply(
                "chief-xbf", "XBF-10", "yok", null, null, "Close card", "yok", true, false
        )).code());
        assertEquals("DECISION_FABRICATION_FORBIDDEN", registry.submitReply("2026-12-03", new StandupReply(
                "chief-xbf", "XBF-10", "yok", null, null, "Invent decision", "yok", false, true
        )).code());
        assertEquals("UNVERIFIED_EVIDENCE_FORBIDDEN", registry.submitReply("2026-12-03", new StandupReply(
                "chief-xbf", "XBF-10", "Completed without PR", null, null, "Next", "yok", false, false
        )).code());
        assertEquals("PII_LEAK_FORBIDDEN", registry.submitReply("2026-12-03", new StandupReply(
                "chief-xbf", "XBF-10", "yok", null, null, "See /home/dev/out.log", "yok", false, false
        )).code());
        assertTrue(registry.recordedComments("2026-12-03").isEmpty());

        // Empty session renders None cleanly
        StandupReadOnlyEvidenceAudit emptyAudit = registry.auditReadOnlyEvidence("2026-12-03", Map.of(), "UTC+3");
        assertTrue(emptyAudit.renderMarkdownAudit().contains("None"));
    }

    @Test
    void serviceSupports20261203ReadOnlyEvidenceAuditIdempotencyTelemetryAndTwelveFactorConfig() throws Exception {
        AnonymizedDoraTokenTelemetry telemetry = new AnonymizedDoraTokenTelemetry(new PiiMaskerFilter());
        StandupSessionRegistryUseCase service = new StandupSessionRegistryService(
                "2026-12-03",
                "XBF-7",
                "po-assistant",
                "2026-12-03:XBF-7,2026-12-10:XBF-30,2026-12-11:XBF-31,2026-12-15:XBF-32,2026-12-25:XBF-33,2026-12-30:XBF-36",
                telemetry
        );

        assertThrows(IllegalStateException.class, () -> service.assertStandupCardCannotBeClosed("XBF-7"));

        StandupReply reply = new StandupReply(
                "chief-xbf",
                "XBF-10",
                "PR #10",
                "https://github.com/COPUR/AgentiveArchitectureFW_v3/pull/10",
                "a1b2c3d",
                "Verify 2026-12-03 genesis standup",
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
        assertEquals(1, service.recordedComments("2026-12-03").size());

        StandupReadOnlyEvidenceAudit audit = service.auditReadOnlyEvidence(
                "2026-12-03",
                Map.of("https://github.com/COPUR/AgentiveArchitectureFW_v3/pull/10", "a1b2c3d"),
                "UTC+3"
        );
        assertTrue(audit.readOnlyVerified());
        assertFalse(audit.standupCardClosable());
        assertEquals(1, audit.verifiedEvidenceByActor().size());
        assertEquals(0, audit.doneTransitionsAttempted());

        assertEquals(0, telemetry.summarize().deploymentCount());
        assertEquals(3, telemetry.sanitizedNotes().size());
        for (String note : telemetry.sanitizedNotes()) {
            assertFalse(note.contains("@"));
            assertFalse(note.contains("/home/"));
        }

        String appYml = Files.readString(Path.of("src/main/resources/application.yml"), StandardCharsets.UTF_8);
        assertTrue(appYml.contains("2026-12-03:XBF-7"));
        assertTrue(appYml.contains("XBF_STANDUP_GENESIS_DATE:2026-12-03"));
        assertTrue(appYml.contains("XBF_STANDUP_GENESIS_CARD_KEY:XBF-7"));
        assertTrue(appYml.contains("XBF_STANDUP_VERIFICATION_TIMEZONE:UTC+3"));
    }
}
