package com.xbank.harness.governance;

import com.xbank.harness.governance.application.port.in.StatusStandupUseCase;
import com.xbank.harness.governance.application.service.StatusStandupService;
import com.xbank.harness.governance.domain.StandupCommentRecord;
import com.xbank.harness.governance.domain.StandupEvaluationResult;
import com.xbank.harness.governance.domain.StandupReply;
import com.xbank.harness.governance.domain.StatusStandupPolicy;
import com.xbank.harness.observability.AnonymizedDoraTokenTelemetry;
import com.xbank.harness.security.PiiMaskerFilter;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * RED-first executable acceptance and unit tests for XBF-30:
 * [STATUS-STANDUP 2026-12-10] Agentive Enterprise Architecture status standup
 * 4-line reply routing, OPS-RULES guardrails, idempotency, and anonymized telemetry.
 */
class StatusStandupPolicyTest {

    @Test
    void xbf30GherkinSpecExistsAndContainsNoGenericBoilerplate() throws Exception {
        Path featurePath = Path.of("features/backlog/xbf_30.feature");
        assertTrue(Files.isRegularFile(featurePath), "Missing features/backlog/xbf_30.feature");
        String text = Files.readString(featurePath, StandardCharsets.UTF_8);
        assertFalse(text.contains("is implemented as described"));
        assertFalse(text.contains("handles that input"));
        assertTrue(text.contains("@XBF-30"));
        assertTrue(text.contains("2026-12-10"));
        assertTrue(text.contains("DONE_TRANSITION_FORBIDDEN_IN_STANDUP"));
        assertTrue(text.contains("UNVERIFIED_EVIDENCE_FORBIDDEN"));
    }

    @Test
    void owningAgentWithWipCardRoutesFourLineReplyToOwnWipCard() {
        StatusStandupPolicy policy = new StatusStandupPolicy("2026-12-10", "XBF-30", "po-assistant", false);

        StandupReply reply = new StandupReply(
                "chief-xbf",
                "XBF-28",
                "https://github.com/COPUR/AgentiveArchitectureFW_v3/pull/37 @ 81f6422",
                "https://github.com/COPUR/AgentiveArchitectureFW_v3/pull/37",
                "81f6422",
                "Verify Gate A review feedback and proceed to next P0 card",
                "yok",
                false,
                false
        );

        StandupEvaluationResult result = policy.submitReply(reply);
        assertTrue(result.allowed());
        assertFalse(result.idempotent());
        assertEquals("ALLOWED", result.code());
        assertEquals("XBF-28", result.targetCardKey());
        assertNotNull(result.comment());
        assertEquals(0, result.comment().doneTransitionsAttempted());

        String formatted = result.comment().formattedFourLineComment();
        assertTrue(formatted.contains("1. Tuttuğum kart: XBF-28"));
        assertTrue(formatted.contains("2. Son standup'tan beri yaptığım: https://github.com/COPUR/AgentiveArchitectureFW_v3/pull/37 (head SHA: 81f6422)"));
        assertTrue(formatted.contains("3. Sıradaki: Verify Gate A review feedback and proceed to next P0 card"));
        assertTrue(formatted.contains("4. Engel: yok"));
        assertEquals(1, policy.recordedComments().size());
        assertEquals(1, policy.auditTrail().size());
    }

    @Test
    void squadWithoutWipCardRoutesReplyToStandupCardXbf30WithYokOrBulunamadi() {
        StatusStandupPolicy policy = new StatusStandupPolicy("2026-12-10", "XBF-30", "po-assistant", false);

        StandupReply idleReply = new StandupReply(
                "squad-platform",
                "yok",
                "yok",
                null,
                null,
                "Pull next READY card under WIP limit",
                "bulunamadı",
                false,
                false
        );

        StandupEvaluationResult result = policy.submitReply(idleReply);
        assertTrue(result.allowed());
        assertEquals("XBF-30", result.targetCardKey());
        assertTrue(result.comment().formattedFourLineComment().contains("1. Tuttuğum kart: yok"));
        assertTrue(result.comment().formattedFourLineComment().contains("2. Son standup'tan beri yaptığım: yok"));
        assertTrue(result.comment().formattedFourLineComment().contains("4. Engel: bulunamadı"));

        // Blank heldWipCardKey also routes to XBF-30, and "bulunamadı" is accepted for prior work
        StandupReply bulunamadiReply = new StandupReply(
                "squad-quality",
                "",
                "bulunamadı",
                null,
                null,
                "Await CI evidence verification",
                "yok",
                false,
                false
        );
        StandupEvaluationResult second = policy.submitReply(bulunamadiReply);
        assertTrue(second.allowed());
        assertEquals("XBF-30", second.targetCardKey());
        assertTrue(second.comment().formattedFourLineComment().contains("2. Son standup'tan beri yaptığım: bulunamadı"));
    }

    @Test
    void unverifiedEvidenceDoneTransitionFabricatedDecisionAndPiiFailClosed() {
        StatusStandupPolicy policy = new StatusStandupPolicy("2026-12-10", "XBF-30", "po-assistant", false);

        // 1. Freeform work claim without PR URL + hex SHA
        StandupEvaluationResult noEvidence = policy.submitReply(new StandupReply(
                "chief-xbf", "XBF-28", "completed refactor", null, null,
                "Next task", "yok", false, false
        ));
        assertFalse(noEvidence.allowed());
        assertEquals("UNVERIFIED_EVIDENCE_FORBIDDEN", noEvidence.code());
        assertNull(noEvidence.comment());

        // 2. Valid PR URL but non-hex head SHA
        StandupEvaluationResult badSha = policy.submitReply(new StandupReply(
                "chief-xbf", "XBF-28", "PR opened",
                "https://github.com/COPUR/AgentiveArchitectureFW_v3/pull/37", "not-a-sha",
                "Next task", "yok", false, false
        ));
        assertFalse(badSha.allowed());
        assertEquals("UNVERIFIED_EVIDENCE_FORBIDDEN", badSha.code());

        // 3. Invalid PR URL format
        StandupEvaluationResult badPrUrl = policy.submitReply(new StandupReply(
                "chief-xbf", "XBF-28", "PR opened",
                "http://example.com/not-a-pr", "81f6422",
                "Next task", "yok", false, false
        ));
        assertFalse(badPrUrl.allowed());
        assertEquals("UNVERIFIED_EVIDENCE_FORBIDDEN", badPrUrl.code());

        // 4. Attempting Done transition in standup
        StandupEvaluationResult doneAttempt = policy.submitReply(new StandupReply(
                "chief-xbf", "XBF-28", "yok", null, null,
                "Move XBF-28 to Done", "yok", true, false
        ));
        assertFalse(doneAttempt.allowed());
        assertEquals("DONE_TRANSITION_FORBIDDEN_IN_STANDUP", doneAttempt.code());

        // 5. Fabricated decision
        StandupEvaluationResult fabricated = policy.submitReply(new StandupReply(
                "chief-xbf", "XBF-28", "yok", null, null,
                "Self-approved architecture exception", "yok", false, true
        ));
        assertFalse(fabricated.allowed());
        assertEquals("DECISION_FABRICATION_FORBIDDEN", fabricated.code());

        // 6. PII / host path leakage
        StandupEvaluationResult emailLeak = policy.submitReply(new StandupReply(
                "chief-xbf", "XBF-28", "yok", null, null,
                "Contact dev@example.com for approval", "yok", false, false
        ));
        assertFalse(emailLeak.allowed());
        assertEquals("PII_LEAK_FORBIDDEN", emailLeak.code());

        StandupEvaluationResult pathLeak = policy.submitReply(new StandupReply(
                "chief-xbf", "XBF-28", "yok", null, null,
                "Check /home/user/workspace/secret.txt", "yok", false, false
        ));
        assertFalse(pathLeak.allowed());
        assertEquals("PII_LEAK_FORBIDDEN", pathLeak.code());

        // 7. Invalid WIP card key format
        StandupEvaluationResult badCard = policy.submitReply(new StandupReply(
                "chief-xbf", "invalid_card", "yok", null, null,
                "Next task", "yok", false, false
        ));
        assertFalse(badCard.allowed());
        assertEquals("CARD_TAG_REQUIRED", badCard.code());

        // 8. Missing mandatory lines (blank actor / nextAction / blocker / null reply)
        assertEquals("INCOMPLETE_STANDUP_REPLY", policy.submitReply(null).code());
        assertEquals("INCOMPLETE_STANDUP_REPLY", policy.submitReply(new StandupReply(
                " ", "XBF-28", "yok", null, null, "Next", "yok", false, false
        )).code());
        assertEquals("INCOMPLETE_STANDUP_REPLY", policy.submitReply(new StandupReply(
                "chief-xbf", "XBF-28", "yok", null, null, " ", "yok", false, false
        )).code());
        assertEquals("INCOMPLETE_STANDUP_REPLY", policy.submitReply(new StandupReply(
                "chief-xbf", "XBF-28", "yok", null, null, "Next", " ", false, false
        )).code());

        // Zero partial state written across all rejected calls
        assertTrue(policy.recordedComments().isEmpty());
        assertTrue(policy.auditTrail().isEmpty());
    }

    @Test
    void constructorAndCommentRecordInvariantsFailClosed() {
        assertThrows(IllegalArgumentException.class, () -> new StatusStandupPolicy(" ", "XBF-30", "po-assistant", false));
        assertThrows(IllegalArgumentException.class, () -> new StatusStandupPolicy("2026-12-10", "bad", "po-assistant", false));
        assertThrows(IllegalArgumentException.class, () -> new StatusStandupPolicy("2026-12-10", "XBF-30", " ", false));
        assertThrows(IllegalArgumentException.class, () -> new StatusStandupPolicy("2026-12-10", "XBF-30", "po-assistant", true));

        assertThrows(IllegalArgumentException.class, () -> new StandupCommentRecord(
                "2026-12-10", "XBF-30", "XBF-28", "chief-xbf", "1. Tuttuğum kart: XBF-28", 1
        ));
        assertThrows(IllegalArgumentException.class, () -> new StandupCommentRecord(
                " ", "XBF-30", "XBF-28", "chief-xbf", "1. Tuttuğum kart: XBF-28", 0
        ));
        assertThrows(IllegalArgumentException.class, () -> new StandupCommentRecord(
                "2026-12-10", " ", "XBF-28", "chief-xbf", "1. Tuttuğum kart: XBF-28", 0
        ));
        assertThrows(IllegalArgumentException.class, () -> new StandupCommentRecord(
                "2026-12-10", "XBF-30", " ", "chief-xbf", "1. Tuttuğum kart: XBF-28", 0
        ));
        assertThrows(IllegalArgumentException.class, () -> new StandupCommentRecord(
                "2026-12-10", "XBF-30", "XBF-28", " ", "1. Tuttuğum kart: XBF-28", 0
        ));
        assertThrows(IllegalArgumentException.class, () -> new StandupCommentRecord(
                "2026-12-10", "XBF-30", "XBF-28", "chief-xbf", " ", 0
        ));
    }

    @Test
    void serviceIsIdempotentRendersDeterministicDigestEmitsTelemetryAndUsesTwelveFactorConfig() throws Exception {
        AnonymizedDoraTokenTelemetry telemetry = new AnonymizedDoraTokenTelemetry(new PiiMaskerFilter());
        StatusStandupUseCase service = new StatusStandupService("2026-12-10", "XBF-30", "po-assistant", false, telemetry);

        StandupReply reply = new StandupReply(
                "chief-xbf",
                "XBF-28",
                "PR #37",
                "https://github.com/COPUR/AgentiveArchitectureFW_v3/pull/37",
                "81f6422",
                "Monitor CI and review feedback",
                "yok",
                false,
                false
        );

        StandupEvaluationResult first = service.submitStandupReply(reply);
        StandupEvaluationResult second = service.submitStandupReply(reply);

        assertTrue(first.allowed());
        assertFalse(first.idempotent());
        assertTrue(second.allowed());
        assertTrue(second.idempotent());
        assertEquals("IDEMPOTENT_NOOP", second.code());
        assertEquals(1, service.recordedComments().size());

        String digest = service.renderStandupDigest();
        assertTrue(digest.contains("# Status Standup Digest — 2026-12-10"));
        assertTrue(digest.contains("XBF-30"));
        assertTrue(digest.contains("po-assistant"));
        assertTrue(digest.contains("XBF-28"));
        assertTrue(digest.contains("Done transitions: 0"));

        assertEquals(2, telemetry.sanitizedNotes().size());
        assertEquals(0, telemetry.summarize().deploymentCount());
        for (String note : telemetry.sanitizedNotes()) {
            assertFalse(note.contains("@"));
            assertFalse(note.contains("/home/"));
        }

        // Null telemetry is tolerated cleanly and empty digest renders "bulunamadı"
        StatusStandupUseCase silentService = new StatusStandupService("2026-12-10", "XBF-30", "po-assistant", false, null);
        assertTrue(silentService.renderStandupDigest().contains("bulunamadı"));

        // Verify Twelve-Factor configuration in application.yml
        String appYml = Files.readString(Path.of("src/main/resources/application.yml"), StandardCharsets.UTF_8);
        assertTrue(appYml.contains("standup:"));
        assertTrue(appYml.contains("XBF_STANDUP_DATE"));
        assertTrue(appYml.contains("XBF_STANDUP_CARD_KEY"));
        assertTrue(appYml.contains("XBF_STANDUP_ALLOW_DONE_TRANSITION"));
    }
}
