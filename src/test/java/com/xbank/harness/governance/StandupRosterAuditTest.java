package com.xbank.harness.governance;

import com.xbank.harness.governance.application.port.in.StandupSessionRegistryUseCase;
import com.xbank.harness.governance.application.service.StandupSessionRegistryService;
import com.xbank.harness.governance.domain.StandupEvaluationResult;
import com.xbank.harness.governance.domain.StandupReply;
import com.xbank.harness.governance.domain.StandupRosterAuditReport;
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
 * RED-first executable acceptance and unit tests for XBF-32:
 * [STATUS-STANDUP 2026-12-15] multi-session standup governance, expected-squad roster audit,
 * active blocker surfacing, carryover from 2026-12-11, and OPS-RULES guardrails.
 */
class StandupRosterAuditTest {

    @Test
    void xbf32GherkinSpecExistsAndContainsNoBoilerplate() throws Exception {
        Path path = Path.of("features/backlog/xbf_32.feature");
        assertTrue(Files.isRegularFile(path), "Missing Gherkin spec: features/backlog/xbf_32.feature");
        String text = Files.readString(path, StandardCharsets.UTF_8);
        assertFalse(text.contains("is implemented as described"));
        assertFalse(text.contains("handles that input"));
        assertTrue(text.contains("@XBF-32"));
        assertTrue(text.contains("2026-12-15"));
        assertTrue(text.contains("XBF-32"));
        assertTrue(text.contains("bulunamadı"));
        assertTrue(text.contains("IDEMPOTENT_NOOP"));
    }

    @Test
    void rosterAuditReconciles20261215RepliesBlockersMissingActorsAndCarryoverFrom20261211() {
        StandupSessionRegistry registry = new StandupSessionRegistry("po-assistant");
        registry.registerSession(new StandupSessionDescriptor("2026-12-10", "XBF-30"));
        registry.registerSession(new StandupSessionDescriptor("2026-12-11", "XBF-31"));
        registry.registerSession(new StandupSessionDescriptor("2026-12-15", "XBF-32"));

        // Prior session (2026-12-11 / XBF-31)
        assertTrue(registry.submitReply("2026-12-11", new StandupReply(
                "chief-xbf", "XBF-28", "PR #37",
                "https://github.com/COPUR/AgentiveArchitectureFW_v3/pull/37", "81f6422",
                "Await review", "yok", false, false
        )).allowed());

        // Active session (2026-12-15 / XBF-32)
        StandupEvaluationResult chief = registry.submitReply("2026-12-15", new StandupReply(
                "chief-xbf", "XBF-28", "PR #39",
                "https://github.com/COPUR/AgentiveArchitectureFW_v3/pull/39", "a65035c",
                "Prepare next backlog card", "yok", false, false
        ));
        assertTrue(chief.allowed());
        assertEquals("XBF-28", chief.targetCardKey());

        StandupEvaluationResult sec = registry.submitReply("2026-12-15", new StandupReply(
                "squad-security", "XBF-18", "yok", null, null,
                "Complete vault check", "Awaiting KMS key policy confirmation", false, false
        ));
        assertTrue(sec.allowed());
        assertEquals("XBF-18", sec.targetCardKey());

        StandupEvaluationResult idle = registry.submitReply("2026-12-15", new StandupReply(
                "squad-data", "yok", "bulunamadı", null, null,
                "Claim next READY data card", "bulunamadı", false, false
        ));
        assertTrue(idle.allowed());
        assertEquals("XBF-32", idle.targetCardKey());

        StandupRosterAuditReport report = registry.auditSessionRoster(
                "2026-12-15",
                "2026-12-11",
                List.of("chief-xbf", "squad-security", "squad-data", "squad-runtime")
        );
        assertEquals("2026-12-15", report.standupDate());
        assertEquals("XBF-32", report.standupCardKey());
        assertEquals(List.of("chief-xbf", "squad-data", "squad-security"), report.reportedActors());
        assertEquals(List.of("squad-runtime"), report.missingActors());
        assertEquals("bulunamadı", report.missingEvidenceMarker());
        assertEquals(List.of("squad-data"), report.idleSquadsOnStandupCard());
        assertEquals(List.of("XBF-28"), report.carriedOverWipCards());
        assertEquals(Map.of("XBF-18", "Awaiting KMS key policy confirmation"), report.activeBlockersByCard());
        assertEquals(0, report.doneTransitionsAttempted());

        String md = report.renderMarkdownReport();
        assertTrue(md.contains("2026-12-15"));
        assertTrue(md.contains("XBF-32"));
        assertTrue(md.contains("Done transitions: 0"));
        assertTrue(md.contains("squad-runtime"));
        assertTrue(md.contains("bulunamadı"));
        assertTrue(md.contains("Awaiting KMS key policy confirmation"));
        assertTrue(md.contains("XBF-28"));

        // Null previousDate skips carryover computation cleanly
        StandupRosterAuditReport noPrev = registry.auditSessionRoster(
                "2026-12-15", null, List.of("chief-xbf", "squad-data", "squad-security")
        );
        assertTrue(noPrev.carriedOverWipCards().isEmpty());
        assertTrue(noPrev.missingActors().isEmpty());
        assertTrue(noPrev.renderMarkdownReport().contains("None"));
    }

    @Test
    void rosterAuditAndReportFailClosedOnInvalidInputsAndOpsRuleViolations() {
        assertThrows(IllegalArgumentException.class, () -> new StandupRosterAuditReport(
                " ", "XBF-32", List.of(), List.of(), "bulunamadı", List.of(), List.of(), Map.of(), 0
        ));
        assertThrows(IllegalArgumentException.class, () -> new StandupRosterAuditReport(
                "2026-12-15", " ", List.of(), List.of(), "bulunamadı", List.of(), List.of(), Map.of(), 0
        ));
        assertThrows(IllegalArgumentException.class, () -> new StandupRosterAuditReport(
                "2026-12-15", "XBF-32", List.of(), List.of(), "fabricated", List.of(), List.of(), Map.of(), 0
        ));
        assertThrows(IllegalArgumentException.class, () -> new StandupRosterAuditReport(
                "2026-12-15", "XBF-32", List.of(), List.of(), "bulunamadı", List.of(), List.of(), Map.of(), 1
        ));

        StandupSessionRegistry registry = new StandupSessionRegistry("po-assistant");
        registry.registerSession(new StandupSessionDescriptor("2026-12-15", "XBF-32"));

        assertThrows(IllegalArgumentException.class, () ->
                registry.auditSessionRoster("2026-12-15", null, List.of()));
        assertThrows(IllegalArgumentException.class, () ->
                registry.auditSessionRoster("2026-12-15", null, null));
        assertThrows(IllegalArgumentException.class, () ->
                registry.auditSessionRoster("2026-12-15", null, List.of(" ")));
        assertThrows(IllegalArgumentException.class, () ->
                registry.auditSessionRoster("2026-12-99", null, List.of("chief-xbf")));
        assertThrows(IllegalArgumentException.class, () ->
                registry.auditSessionRoster("2026-12-15", "2026-12-99", List.of("chief-xbf")));

        // OPS-RULES rejections inside 2026-12-15 session leave zero recorded comments
        assertEquals("DONE_TRANSITION_FORBIDDEN_IN_STANDUP", registry.submitReply("2026-12-15", new StandupReply(
                "chief-xbf", "XBF-28", "yok", null, null, "Close card", "yok", true, false
        )).code());
        assertEquals("DECISION_FABRICATION_FORBIDDEN", registry.submitReply("2026-12-15", new StandupReply(
                "chief-xbf", "XBF-28", "yok", null, null, "Decide solo", "yok", false, true
        )).code());
        assertEquals("UNVERIFIED_EVIDENCE_FORBIDDEN", registry.submitReply("2026-12-15", new StandupReply(
                "chief-xbf", "XBF-28", "Merged PR without link", null, null, "Next", "yok", false, false
        )).code());
        assertEquals("PII_LEAK_FORBIDDEN", registry.submitReply("2026-12-15", new StandupReply(
                "chief-xbf", "XBF-28", "yok", null, null, "See /Users/dev/notes", "yok", false, false
        )).code());
        assertTrue(registry.recordedComments("2026-12-15").isEmpty());
    }

    @Test
    void serviceSupportsActive20261215RosterAuditIdempotencyTelemetryAndTwelveFactorConfig() throws Exception {
        AnonymizedDoraTokenTelemetry telemetry = new AnonymizedDoraTokenTelemetry(new PiiMaskerFilter());
        StandupSessionRegistryUseCase service = new StandupSessionRegistryService(
                "2026-12-15",
                "XBF-32",
                "po-assistant",
                "2026-12-10:XBF-30,2026-12-11:XBF-31,2026-12-15:XBF-32",
                telemetry
        );

        StandupReply reply = new StandupReply(
                "chief-xbf",
                "XBF-28",
                "PR #39",
                "https://github.com/COPUR/AgentiveArchitectureFW_v3/pull/39",
                "a65035c",
                "Verify standup roster",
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
        assertEquals(1, service.recordedComments("2026-12-15").size());

        StandupRosterAuditReport audit = service.auditActiveStandupRoster(
                "2026-12-11",
                List.of("chief-xbf", "squad-ops")
        );
        assertEquals("2026-12-15", audit.standupDate());
        assertEquals("XBF-32", audit.standupCardKey());
        assertEquals(List.of("chief-xbf"), audit.reportedActors());
        assertEquals(List.of("squad-ops"), audit.missingActors());
        assertEquals(0, audit.doneTransitionsAttempted());

        assertEquals(0, telemetry.summarize().deploymentCount());
        assertEquals(3, telemetry.sanitizedNotes().size());
        for (String note : telemetry.sanitizedNotes()) {
            assertFalse(note.contains("@"));
            assertFalse(note.contains("/home/"));
        }

        // Twelve-Factor application.yml includes 2026-12-15 / XBF-32 active session
        String appYml = Files.readString(Path.of("src/main/resources/application.yml"), StandardCharsets.UTF_8);
        assertTrue(appYml.contains("XBF_STANDUP_ACTIVE_DATE:2026-12-15"));
        assertTrue(appYml.contains("XBF_STANDUP_ACTIVE_CARD_KEY:XBF-32"));
        assertTrue(appYml.contains("2026-12-15:XBF-32"));
    }
}
