package com.xbank.harness.governance;

import com.xbank.harness.governance.application.port.in.StandupSessionRegistryUseCase;
import com.xbank.harness.governance.application.service.StandupSessionRegistryService;
import com.xbank.harness.governance.domain.StandupContinuityReport;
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
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * RED-first executable acceptance and unit tests for XBF-33:
 * [STATUS-STANDUP 2026-12-25] multi-session continuity report, stale-WIP detection,
 * persistent blocker surfacing, verified PR counting, OPS-RULES guardrails, and Gate A debt checks
 * (DEBT-XBF-4AF6F10F, DEBT-XBF-D343F3B7, DEBT-XBF-3F89A76B).
 */
class StandupContinuityReportTest {

    @Test
    void xbf33AndGateADebtGherkinSpecsExistWithoutBoilerplate() throws Exception {
        for (String rel : List.of(
                "features/backlog/xbf_1.feature",
                "features/backlog/xbf_17.feature",
                "features/backlog/xbf_30.feature",
                "features/backlog/xbf_31.feature",
                "features/backlog/xbf_32.feature",
                "features/backlog/xbf_33.feature"
        )) {
            Path path = Path.of(rel);
            assertTrue(Files.isRegularFile(path), "Missing Gherkin spec: " + rel);
            String text = Files.readString(path, StandardCharsets.UTF_8);
            assertFalse(text.contains("is implemented as described"), "Boilerplate forbidden in " + rel);
            assertFalse(text.contains("handles that input"), "Boilerplate forbidden in " + rel);
            assertTrue(text.contains("Feature:"));
            assertTrue(text.contains("Scenario:"));
        }
        String xbf33 = Files.readString(Path.of("features/backlog/xbf_33.feature"), StandardCharsets.UTF_8);
        assertTrue(xbf33.contains("@XBF-33"));
        assertTrue(xbf33.contains("2026-12-25"));
        assertTrue(xbf33.contains("XBF-33"));
        assertTrue(xbf33.contains("bulunamadı"));
        assertTrue(xbf33.contains("IDEMPOTENT_NOOP"));
    }

    @Test
    void continuityReportTracksStaleWipPersistentBlockersVerifiedPrsAndSilentActorsAcross20261225() {
        StandupSessionRegistry registry = new StandupSessionRegistry("po-assistant");
        registry.registerSession(new StandupSessionDescriptor("2026-12-10", "XBF-30"));
        registry.registerSession(new StandupSessionDescriptor("2026-12-11", "XBF-31"));
        registry.registerSession(new StandupSessionDescriptor("2026-12-15", "XBF-32"));
        registry.registerSession(new StandupSessionDescriptor("2026-12-25", "XBF-33"));

        // 2026-12-15 session
        assertTrue(registry.submitReply("2026-12-15", new StandupReply(
                "chief-xbf", "XBF-28", "PR #40",
                "https://github.com/COPUR/AgentiveArchitectureFW_v3/pull/40", "63c69da",
                "Keep XBF-28 moving", "yok", false, false
        )).allowed());
        assertTrue(registry.submitReply("2026-12-15", new StandupReply(
                "squad-security", "XBF-18", "yok", null, null,
                "Verify key policy", "Awaiting KMS policy sign-off", false, false
        )).allowed());

        // 2026-12-25 session (10 days later)
        StandupEvaluationResult chief = registry.submitReply("2026-12-25", new StandupReply(
                "chief-xbf", "XBF-28", "PR #41",
                "https://github.com/COPUR/AgentiveArchitectureFW_v3/pull/41", "deadbee",
                "Close review comments", "yok", false, false
        ));
        assertTrue(chief.allowed());
        assertEquals("XBF-28", chief.targetCardKey());

        StandupEvaluationResult sec = registry.submitReply("2026-12-25", new StandupReply(
                "squad-security", "XBF-18", "bulunamadı", null, null,
                "Follow up with security owner", "Awaiting KMS policy sign-off", false, false
        ));
        assertTrue(sec.allowed());
        assertEquals("XBF-18", sec.targetCardKey());

        StandupEvaluationResult idle = registry.submitReply("2026-12-25", new StandupReply(
                "squad-data", "yok", "yok", null, null,
                "Pick next READY data card", "bulunamadı", false, false
        ));
        assertTrue(idle.allowed());
        assertEquals("XBF-33", idle.targetCardKey());

        StandupContinuityReport report = registry.buildContinuityReport(
                "2026-12-15",
                "2026-12-25",
                7,
                List.of("chief-xbf", "squad-security", "squad-data", "squad-runtime")
        );

        assertEquals("2026-12-15", report.fromDate());
        assertEquals("2026-12-25", report.toDate());
        assertEquals(10L, report.cadenceGapDays());
        assertEquals(7, report.staleWipThresholdDays());
        assertEquals(List.of("XBF-32", "XBF-33"), report.sessionCardKeys());
        assertEquals(List.of("XBF-18", "XBF-28"), report.staleWipCards());
        assertEquals(List.of("XBF-18: Awaiting KMS policy sign-off"), report.persistentBlockers());
        assertEquals(Map.of("chief-xbf", 2), report.verifiedPrCountByActor());
        assertEquals(List.of("squad-runtime"), report.unverifiedOrSilentActors());
        assertEquals("bulunamadı", report.missingEvidenceMarker());
        assertEquals(0, report.doneTransitionsAttempted());

        String md = report.renderMarkdownSummary();
        assertTrue(md.contains("2026-12-15"));
        assertTrue(md.contains("2026-12-25"));
        assertTrue(md.contains("XBF-33"));
        assertTrue(md.contains("10 day(s)"));
        assertTrue(md.contains("XBF-28"));
        assertTrue(md.contains("Awaiting KMS policy sign-off"));
        assertTrue(md.contains("squad-runtime"));
        assertTrue(md.contains("bulunamadı"));
        assertTrue(md.contains("Done transitions: 0"));

        // Higher threshold (30 days) marks zero stale WIP cards cleanly
        StandupContinuityReport nonStale = registry.buildContinuityReport(
                "2026-12-15", "2026-12-25", 30, List.of("chief-xbf", "squad-security", "squad-data")
        );
        assertTrue(nonStale.staleWipCards().isEmpty());
        assertTrue(nonStale.unverifiedOrSilentActors().isEmpty());
        assertTrue(nonStale.renderMarkdownSummary().contains("None"));
    }

    @Test
    void continuityReportAndRegistryFailClosedOnInvalidWindowsThresholdsAndOpsRuleViolations() {
        assertThrows(IllegalArgumentException.class, () -> new StandupContinuityReport(
                " ", "2026-12-25", 10, 7, List.of(), List.of(), List.of(), Map.of(), List.of(), "bulunamadı", 0
        ));
        assertThrows(IllegalArgumentException.class, () -> new StandupContinuityReport(
                "2026-12-25", "2026-12-15", 0, 7, List.of(), List.of(), List.of(), Map.of(), List.of(), "bulunamadı", 0
        ));
        assertThrows(IllegalArgumentException.class, () -> new StandupContinuityReport(
                "2026-12-15", "2026-12-25", 9, 7, List.of(), List.of(), List.of(), Map.of(), List.of(), "bulunamadı", 0
        ));
        assertThrows(IllegalArgumentException.class, () -> new StandupContinuityReport(
                "2026-12-15", "2026-12-25", 10, 0, List.of(), List.of(), List.of(), Map.of(), List.of(), "bulunamadı", 0
        ));
        assertThrows(IllegalArgumentException.class, () -> new StandupContinuityReport(
                "2026-12-15", "2026-12-25", 10, 7, List.of(), List.of(), List.of(), Map.of(), List.of(), "fabricated", 0
        ));
        assertThrows(IllegalArgumentException.class, () -> new StandupContinuityReport(
                "2026-12-15", "2026-12-25", 10, 7, List.of(), List.of(), List.of(), Map.of(), List.of(), "bulunamadı", 1
        ));

        StandupSessionRegistry registry = new StandupSessionRegistry("po-assistant");
        registry.registerSession(new StandupSessionDescriptor("2026-12-15", "XBF-32"));
        registry.registerSession(new StandupSessionDescriptor("2026-12-25", "XBF-33"));

        assertThrows(IllegalArgumentException.class, () ->
                registry.buildContinuityReport("2026-12-25", "2026-12-15", 7, List.of("chief-xbf")));
        assertThrows(IllegalArgumentException.class, () ->
                registry.buildContinuityReport("2026-12-15", "2026-12-25", 0, List.of("chief-xbf")));
        assertThrows(IllegalArgumentException.class, () ->
                registry.buildContinuityReport("2026-12-15", "2026-12-25", 7, List.of()));
        assertThrows(IllegalArgumentException.class, () ->
                registry.buildContinuityReport("2026-12-15", "2026-12-25", 7, List.of(" ")));
        assertThrows(IllegalArgumentException.class, () ->
                registry.buildContinuityReport("2026-12-99", "2026-12-25", 7, List.of("chief-xbf")));

        // OPS-RULES rejections inside 2026-12-25 leave zero recorded comments
        assertEquals("DONE_TRANSITION_FORBIDDEN_IN_STANDUP", registry.submitReply("2026-12-25", new StandupReply(
                "chief-xbf", "XBF-28", "yok", null, null, "Close card", "yok", true, false
        )).code());
        assertEquals("DECISION_FABRICATION_FORBIDDEN", registry.submitReply("2026-12-25", new StandupReply(
                "chief-xbf", "XBF-28", "yok", null, null, "Fabricate PO decision", "yok", false, true
        )).code());
        assertEquals("UNVERIFIED_EVIDENCE_FORBIDDEN", registry.submitReply("2026-12-25", new StandupReply(
                "chief-xbf", "XBF-28", "Shipped without PR link", null, null, "Next", "yok", false, false
        )).code());
        assertEquals("PII_LEAK_FORBIDDEN", registry.submitReply("2026-12-25", new StandupReply(
                "chief-xbf", "XBF-28", "yok", null, null, "Check /home/dev/file", "yok", false, false
        )).code());
        assertTrue(registry.recordedComments("2026-12-25").isEmpty());
    }

    @Test
    void serviceSupports20261225ContinuityAuditIdempotencyTelemetryAndTwelveFactorConfig() throws Exception {
        AnonymizedDoraTokenTelemetry telemetry = new AnonymizedDoraTokenTelemetry(new PiiMaskerFilter());
        StandupSessionRegistryUseCase service = new StandupSessionRegistryService(
                "2026-12-25",
                "XBF-33",
                "po-assistant",
                "2026-12-10:XBF-30,2026-12-11:XBF-31,2026-12-15:XBF-32,2026-12-25:XBF-33",
                telemetry
        );

        StandupReply reply = new StandupReply(
                "chief-xbf",
                "XBF-28",
                "PR #40",
                "https://github.com/COPUR/AgentiveArchitectureFW_v3/pull/40",
                "63c69da",
                "Verify continuity report",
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
        assertEquals(1, service.recordedComments("2026-12-25").size());

        StandupContinuityReport continuity = service.buildContinuityReport(
                "2026-12-15", "2026-12-25", 7, List.of("chief-xbf", "squad-ops")
        );
        assertEquals("2026-12-15", continuity.fromDate());
        assertEquals("2026-12-25", continuity.toDate());
        assertEquals(List.of("XBF-32", "XBF-33"), continuity.sessionCardKeys());
        assertEquals(Map.of("chief-xbf", 1), continuity.verifiedPrCountByActor());
        assertEquals(List.of("squad-ops"), continuity.unverifiedOrSilentActors());
        assertEquals(0, continuity.doneTransitionsAttempted());

        assertEquals(0, telemetry.summarize().deploymentCount());
        assertEquals(3, telemetry.sanitizedNotes().size());
        for (String note : telemetry.sanitizedNotes()) {
            assertFalse(note.contains("@"));
            assertFalse(note.contains("/home/"));
        }

        // Twelve-Factor application.yml includes 2026-12-25 / XBF-33 while keeping existing keys intact
        String appYml = Files.readString(Path.of("src/main/resources/application.yml"), StandardCharsets.UTF_8);
        assertTrue(appYml.contains("2026-12-25:XBF-33"));
        assertTrue(appYml.contains("XBF_STANDUP_LATEST_DATE:2026-12-25"));
        assertTrue(appYml.contains("XBF_STANDUP_LATEST_CARD_KEY:XBF-33"));
        assertTrue(appYml.contains("XBF_STANDUP_STALE_WIP_THRESHOLD_DAYS:7"));
    }
}
