package com.xbank.harness.governance;

import com.xbank.harness.governance.application.port.in.StandupSessionRegistryUseCase;
import com.xbank.harness.governance.application.service.StandupSessionRegistryService;
import com.xbank.harness.governance.domain.StandupCadenceScorecard;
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
 * RED-first executable acceptance and unit tests for XBF-36:
 * [STATUS-STANDUP 2026-12-30] governed status standup session, cadence-wide scorecard,
 * chronic blocker detection, OPS-RULES guardrails, idempotency, and anonymized telemetry.
 */
class StandupCadenceScorecardTest {

    @Test
    void xbf36GherkinSpecExistsAndDeclaresTraceabilityWithoutBoilerplate() throws Exception {
        Path path = Path.of("features/backlog/xbf_36.feature");
        assertTrue(Files.isRegularFile(path), "Missing Gherkin spec: features/backlog/xbf_36.feature");
        String text = Files.readString(path, StandardCharsets.UTF_8);
        assertFalse(text.contains("is implemented as described"));
        assertFalse(text.contains("handles that input"));
        assertTrue(text.contains("@XBF-36"));
        assertTrue(text.contains("@UC-XBF-BACKLOG"));
        assertTrue(text.contains("@XBF-FS-BACKLOG"));
        assertTrue(text.contains("@XBF-F-36"));
        assertTrue(text.contains("2026-12-30"));
        assertTrue(text.contains("XBF-36"));
        assertTrue(text.contains("bulunamadı"));
        assertTrue(text.contains("IDEMPOTENT_NOOP"));
    }

    @Test
    void cadenceScorecardTalliesRepliesEvidenceChronicBlockersAndSilentActorsThrough20261230() {
        StandupSessionRegistry registry = new StandupSessionRegistry("po-assistant");
        registry.registerSession(new StandupSessionDescriptor("2026-12-10", "XBF-30"));
        registry.registerSession(new StandupSessionDescriptor("2026-12-11", "XBF-31"));
        registry.registerSession(new StandupSessionDescriptor("2026-12-15", "XBF-32"));
        registry.registerSession(new StandupSessionDescriptor("2026-12-25", "XBF-33"));
        registry.registerSession(new StandupSessionDescriptor("2026-12-30", "XBF-36"));

        // 2026-12-25 replies
        assertTrue(registry.submitReply("2026-12-25", new StandupReply(
                "chief-xbf", "XBF-28", "PR #41",
                "https://github.com/COPUR/AgentiveArchitectureFW_v3/pull/41", "72993f8",
                "Continue XBF-28", "yok", false, false
        )).allowed());
        assertTrue(registry.submitReply("2026-12-25", new StandupReply(
                "squad-security", "XBF-18", "yok", null, null,
                "Review KMS policy", "Awaiting KMS sign-off", false, false
        )).allowed());

        // 2026-12-30 replies (XBF-36)
        StandupEvaluationResult chief = registry.submitReply("2026-12-30", new StandupReply(
                "chief-xbf", "XBF-28", "PR #42",
                "https://github.com/COPUR/AgentiveArchitectureFW_v3/pull/42", "abc1234",
                "Finalize review", "yok", false, false
        ));
        assertTrue(chief.allowed());
        assertEquals("XBF-28", chief.targetCardKey());

        StandupEvaluationResult sec = registry.submitReply("2026-12-30", new StandupReply(
                "squad-security", "XBF-18", "bulunamadı", null, null,
                "Escalate KMS sign-off", "Awaiting KMS sign-off", false, false
        ));
        assertTrue(sec.allowed());
        assertEquals("XBF-18", sec.targetCardKey());

        StandupEvaluationResult idle = registry.submitReply("2026-12-30", new StandupReply(
                "squad-data", "yok", "yok", null, null,
                "Pick next READY card", "bulunamadı", false, false
        ));
        assertTrue(idle.allowed());
        assertEquals("XBF-36", idle.targetCardKey());

        StandupCadenceScorecard scorecard = registry.buildCadenceScorecard(
                "2026-12-10",
                "2026-12-30",
                List.of("chief-xbf", "squad-security", "squad-data", "squad-runtime")
        );

        assertEquals("2026-12-10", scorecard.fromDate());
        assertEquals("2026-12-30", scorecard.toDate());
        assertEquals(5, scorecard.sessionCount());
        assertEquals(List.of("XBF-30", "XBF-31", "XBF-32", "XBF-33", "XBF-36"), scorecard.sessionCardKeys());
        assertEquals(5, scorecard.totalRepliesRecorded());
        assertEquals(4, scorecard.wipRoutedReplies());
        assertEquals(1, scorecard.idleSquadReplies());
        assertEquals(2, scorecard.verifiedEvidenceReplies());
        assertEquals(3, scorecard.missingEvidenceReplies());
        assertEquals(Map.of("XBF-18", 2), scorecard.chronicBlockersByCard());
        assertEquals(List.of("squad-runtime"), scorecard.unresponsiveExpectedActors());
        assertEquals("bulunamadı", scorecard.missingEvidenceMarker());
        assertEquals(0, scorecard.doneTransitionsAttempted());

        String md = scorecard.renderMarkdownScorecard();
        assertTrue(md.contains("2026-12-10"));
        assertTrue(md.contains("2026-12-30"));
        assertTrue(md.contains("XBF-36"));
        assertTrue(md.contains("XBF-18"));
        assertTrue(md.contains("squad-runtime"));
        assertTrue(md.contains("bulunamadı"));
        assertTrue(md.contains("Done transitions: 0"));

        // Narrow window (2026-12-30 only) has 0 chronic blockers and 0 silent actors when all 3 expected reported
        StandupCadenceScorecard singleDay = registry.buildCadenceScorecard(
                "2026-12-30", "2026-12-30", List.of("chief-xbf", "squad-security", "squad-data")
        );
        assertEquals(1, singleDay.sessionCount());
        assertTrue(singleDay.chronicBlockersByCard().isEmpty());
        assertTrue(singleDay.unresponsiveExpectedActors().isEmpty());
        assertTrue(singleDay.renderMarkdownScorecard().contains("None"));
    }

    @Test
    void cadenceScorecardAndRegistryFailClosedOnInvalidInputsAndOpsRuleViolations() {
        assertThrows(IllegalArgumentException.class, () -> new StandupCadenceScorecard(
                " ", "2026-12-30", 1, List.of("XBF-36"), 0, 0, 0, 0, 0, Map.of(), List.of(), "bulunamadı", 0
        ));
        assertThrows(IllegalArgumentException.class, () -> new StandupCadenceScorecard(
                "2026-12-30", "2026-12-10", 1, List.of("XBF-36"), 0, 0, 0, 0, 0, Map.of(), List.of(), "bulunamadı", 0
        ));
        assertThrows(IllegalArgumentException.class, () -> new StandupCadenceScorecard(
                "2026-12-10", "2026-12-30", 2, List.of("XBF-36"), 0, 0, 0, 0, 0, Map.of(), List.of(), "bulunamadı", 0
        ));
        assertThrows(IllegalArgumentException.class, () -> new StandupCadenceScorecard(
                "2026-12-10", "2026-12-30", 1, List.of("XBF-36"), 3, 1, 1, 1, 2, Map.of(), List.of(), "bulunamadı", 0
        ));
        assertThrows(IllegalArgumentException.class, () -> new StandupCadenceScorecard(
                "2026-12-10", "2026-12-30", 1, List.of("XBF-36"), 3, 2, 1, 1, 1, Map.of(), List.of(), "bulunamadı", 0
        ));
        assertThrows(IllegalArgumentException.class, () -> new StandupCadenceScorecard(
                "2026-12-10", "2026-12-30", 1, List.of("XBF-36"), 0, 0, 0, 0, 0, Map.of(), List.of(), "wrong", 0
        ));
        assertThrows(IllegalArgumentException.class, () -> new StandupCadenceScorecard(
                "2026-12-10", "2026-12-30", 1, List.of("XBF-36"), 0, 0, 0, 0, 0, Map.of(), List.of(), "bulunamadı", 1
        ));

        StandupSessionRegistry registry = new StandupSessionRegistry("po-assistant");
        registry.registerSession(new StandupSessionDescriptor("2026-12-25", "XBF-33"));
        registry.registerSession(new StandupSessionDescriptor("2026-12-30", "XBF-36"));

        assertThrows(IllegalArgumentException.class, () ->
                registry.buildCadenceScorecard("2026-12-30", "2026-12-25", List.of("chief-xbf")));
        assertThrows(IllegalArgumentException.class, () ->
                registry.buildCadenceScorecard("2026-12-25", "2026-12-30", List.of()));
        assertThrows(IllegalArgumentException.class, () ->
                registry.buildCadenceScorecard("2026-12-25", "2026-12-30", List.of(" ")));
        assertThrows(IllegalArgumentException.class, () ->
                registry.buildCadenceScorecard("2026-12-99", "2026-12-30", List.of("chief-xbf")));

        assertEquals("DONE_TRANSITION_FORBIDDEN_IN_STANDUP", registry.submitReply("2026-12-30", new StandupReply(
                "chief-xbf", "XBF-28", "yok", null, null, "Close card", "yok", true, false
        )).code());
        assertEquals("DECISION_FABRICATION_FORBIDDEN", registry.submitReply("2026-12-30", new StandupReply(
                "chief-xbf", "XBF-28", "yok", null, null, "Fabricate PO decision", "yok", false, true
        )).code());
        assertEquals("UNVERIFIED_EVIDENCE_FORBIDDEN", registry.submitReply("2026-12-30", new StandupReply(
                "chief-xbf", "XBF-28", "Shipped without PR link", null, null, "Next", "yok", false, false
        )).code());
        assertEquals("PII_LEAK_FORBIDDEN", registry.submitReply("2026-12-30", new StandupReply(
                "chief-xbf", "XBF-28", "yok", null, null, "Check /home/dev/file", "yok", false, false
        )).code());
        assertTrue(registry.recordedComments("2026-12-30").isEmpty());
    }

    @Test
    void serviceSupports20261230CadenceScorecardIdempotencyTelemetryAndTwelveFactorConfig() throws Exception {
        AnonymizedDoraTokenTelemetry telemetry = new AnonymizedDoraTokenTelemetry(new PiiMaskerFilter());
        StandupSessionRegistryUseCase service = new StandupSessionRegistryService(
                "2026-12-30",
                "XBF-36",
                "po-assistant",
                "2026-12-10:XBF-30,2026-12-11:XBF-31,2026-12-15:XBF-32,2026-12-25:XBF-33,2026-12-30:XBF-36",
                telemetry
        );

        StandupReply reply = new StandupReply(
                "chief-xbf",
                "XBF-28",
                "PR #41",
                "https://github.com/COPUR/AgentiveArchitectureFW_v3/pull/41",
                "72993f8",
                "Verify year-end cadence scorecard",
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
        assertEquals(1, service.recordedComments("2026-12-30").size());

        StandupCadenceScorecard scorecard = service.buildCadenceScorecard(
                "2026-12-10", "2026-12-30", List.of("chief-xbf", "squad-ops")
        );
        assertEquals(5, scorecard.sessionCount());
        assertEquals(1, scorecard.totalRepliesRecorded());
        assertEquals(1, scorecard.verifiedEvidenceReplies());
        assertEquals(List.of("squad-ops"), scorecard.unresponsiveExpectedActors());
        assertEquals(0, scorecard.doneTransitionsAttempted());

        assertEquals(0, telemetry.summarize().deploymentCount());
        assertEquals(3, telemetry.sanitizedNotes().size());
        for (String note : telemetry.sanitizedNotes()) {
            assertFalse(note.contains("@"));
            assertFalse(note.contains("/home/"));
        }

        String appYml = Files.readString(Path.of("src/main/resources/application.yml"), StandardCharsets.UTF_8);
        assertTrue(appYml.contains("2026-12-30:XBF-36"));
        assertTrue(appYml.contains("XBF_STANDUP_YEAR_END_DATE:2026-12-30"));
        assertTrue(appYml.contains("XBF_STANDUP_YEAR_END_CARD_KEY:XBF-36"));
    }
}
