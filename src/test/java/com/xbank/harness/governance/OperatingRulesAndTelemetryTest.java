package com.xbank.harness.governance;

import com.xbank.harness.governance.application.service.OperatingRulesService;
import com.xbank.harness.governance.domain.OperatingRulesConfig;
import com.xbank.harness.governance.domain.OperatingRulesPolicy;
import com.xbank.harness.governance.domain.ReviewEvidence;
import com.xbank.harness.governance.domain.RuleEvaluationResult;
import com.xbank.harness.observability.AnonymizedDoraTokenTelemetry;
import com.xbank.harness.observability.AnonymizedDoraTokenTelemetry.TelemetryEntry;
import com.xbank.harness.observability.AnonymizedDoraTokenTelemetry.TelemetrySummary;
import com.xbank.harness.security.PiiMaskerFilter;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * RED-first executable acceptance and unit tests for XBF-1 operating rules,
 * anonymized DORA/token telemetry (DEBT-XBF-D343F3B7), and non-boilerplate Gherkin specs
 * (DEBT-XBF-4AF6F10F, DEBT-XBF-3F89A76B).
 */
class OperatingRulesAndTelemetryTest {

    @Test
    void gherkinFeatureFilesExistAndContainNoGenericBoilerplate() throws Exception {
        for (String rel : List.of("features/backlog/xbf_1.feature", "features/backlog/xbf_17.feature")) {
            Path path = Path.of(rel);
            assertTrue(Files.isRegularFile(path), "Missing Gherkin spec: " + rel);
            String content = Files.readString(path);
            assertFalse(content.contains("is implemented as described"), "Boilerplate phrase forbidden in " + rel);
            assertFalse(content.contains("handles that input"), "Boilerplate phrase forbidden in " + rel);
            assertTrue(content.contains("Feature:"), "Missing Feature header in " + rel);
            assertTrue(content.contains("Scenario:"), "Missing Scenario in " + rel);
        }
        String xbf1 = Files.readString(Path.of("features/backlog/xbf_1.feature"));
        assertTrue(xbf1.contains("@XBF-1"));
        assertTrue(xbf1.contains("@telemetry"));
        assertTrue(xbf1.contains("WIP_LIMIT_EXCEEDED"));
        assertTrue(xbf1.contains("FINAL_COLUMN_RESTRICTED"));
        assertTrue(xbf1.contains("DIRECT_PUSH_TO_MAIN_FORBIDDEN"));

        String xbf17 = Files.readString(Path.of("features/backlog/xbf_17.feature"));
        assertTrue(xbf17.contains("@XBF-17"));
        assertTrue(xbf17.contains("issue #10"));
    }

    @Test
    void rule1ValidatesCardTagOnBranchAndPullRequestTitle() {
        OperatingRulesPolicy policy = new OperatingRulesPolicy(OperatingRulesConfig.defaults());

        RuleEvaluationResult ok = policy.validateBranchAndPr(
                "XBF-1", "feat/xbf_1-operating-rules", "feat(xbf-1): enforce operating rules");
        assertTrue(ok.allowed());
        assertEquals("ALLOWED", ok.code());

        RuleEvaluationResult badBranch = policy.validateBranchAndPr(
                "XBF-1", "misc/untracked-fix", "feat(xbf-1): enforce operating rules");
        assertFalse(badBranch.allowed());
        assertEquals("CARD_TAG_REQUIRED", badBranch.code());

        RuleEvaluationResult badTitle = policy.validateBranchAndPr(
                "XBF-1", "feat/xbf-1-rules", "update docs");
        assertFalse(badTitle.allowed());
        assertEquals("CARD_TAG_REQUIRED", badTitle.code());

        RuleEvaluationResult blankCard = policy.validateBranchAndPr("", "feat/xbf-1", "feat(xbf-1): ok");
        assertFalse(blankCard.allowed());
        assertEquals("CARD_TAG_REQUIRED", blankCard.code());
    }

    @Test
    void rule2EnforcesPullWipLimitOfTwoAndIdempotentClaim() {
        OperatingRulesPolicy policy = new OperatingRulesPolicy(OperatingRulesConfig.defaults());

        assertTrue(policy.claimCard("chief-xbf", "XBF-1").allowed());
        assertTrue(policy.claimCard("chief-xbf", "XBF-2").allowed());
        assertEquals(2, policy.activeWipCount("chief-xbf"));

        // Idempotent re-claim of already-held card does not duplicate audit log or fail
        int auditBefore = policy.auditTrail().size();
        RuleEvaluationResult repeat = policy.claimCard("chief-xbf", "XBF-1");
        assertTrue(repeat.allowed());
        assertTrue(repeat.idempotent());
        assertEquals(auditBefore, policy.auditTrail().size());

        // 3rd concurrent card exceeds WIP = 2 and writes no partial state
        RuleEvaluationResult third = policy.claimCard("chief-xbf", "XBF-3");
        assertFalse(third.allowed());
        assertEquals("WIP_LIMIT_EXCEEDED", third.code());
        assertEquals(2, policy.activeWipCount("chief-xbf"));
    }

    @Test
    void rule3RestrictsFinalDoneColumnToCiCdAndProductOwner() {
        OperatingRulesPolicy policy = new OperatingRulesPolicy(OperatingRulesConfig.defaults());
        policy.claimCard("chief-xbf", "XBF-1");

        ReviewEvidence validEvidence = new ReviewEvidence(
                "chief-xbf",
                "XBF-1",
                "In Progress -> In Review",
                "feat/xbf_1-backlog",
                "https://github.com/COPUR/AgentiveArchitectureFW_v3/pull/17",
                "a1b2c3d4e5f67890",
                "GREEN"
        );
        assertTrue(policy.moveToInReview("chief-xbf", "XBF-1", validEvidence).allowed());

        // Agent and member roles are forbidden from moving cards to Done
        RuleEvaluationResult agentDone = policy.moveToDone("agent", "XBF-1");
        assertFalse(agentDone.allowed());
        assertEquals("FINAL_COLUMN_RESTRICTED", agentDone.code());

        RuleEvaluationResult memberDone = policy.moveToDone("member", "XBF-1");
        assertFalse(memberDone.allowed());
        assertEquals("FINAL_COLUMN_RESTRICTED", memberDone.code());

        // ci-cd and product-owner roles are allowed; closing frees WIP slot
        RuleEvaluationResult ciDone = policy.moveToDone("ci-cd", "XBF-1");
        assertTrue(ciDone.allowed());
        assertEquals("ALLOWED", ciDone.code());
        assertEquals(0, policy.activeWipCount("chief-xbf"));

        // Re-closing Done is idempotent
        RuleEvaluationResult repeatDone = policy.moveToDone("product-owner", "XBF-1");
        assertTrue(repeatDone.allowed());
        assertTrue(repeatDone.idempotent());
    }

    @Test
    void rule4RequiresValidPrUrlHeadShaAndStructuredCommentForInReview() {
        OperatingRulesPolicy policy = new OperatingRulesPolicy(OperatingRulesConfig.defaults());
        policy.claimCard("chief-xbf", "XBF-2");

        ReviewEvidence badSha = new ReviewEvidence(
                "chief-xbf",
                "XBF-2",
                "In Progress -> In Review",
                "feat/xbf_2-backlog",
                "https://github.com/COPUR/AgentiveArchitectureFW_v3/pull/18",
                "not-a-sha",
                "GREEN"
        );
        RuleEvaluationResult resSha = policy.moveToInReview("chief-xbf", "XBF-2", badSha);
        assertFalse(resSha.allowed());
        assertEquals("REVIEW_EVIDENCE_INCOMPLETE", resSha.code());

        ReviewEvidence badPr = new ReviewEvidence(
                "chief-xbf",
                "XBF-2",
                "In Progress -> In Review",
                "feat/xbf_2-backlog",
                "http://invalid",
                "deadbeef1234",
                "GREEN"
        );
        RuleEvaluationResult resPr = policy.moveToInReview("chief-xbf", "XBF-2", badPr);
        assertFalse(resPr.allowed());
        assertEquals("REVIEW_EVIDENCE_INCOMPLETE", resPr.code());

        assertFalse(policy.moveToInReview("chief-xbf", "XBF-2", null).allowed());

        // Mismatched cardKey and blank field fail closed
        ReviewEvidence wrongCard = new ReviewEvidence(
                "chief-xbf", "XBF-9", "In Progress -> In Review", "feat/xbf_2",
                "https://github.com/COPUR/AgentiveArchitectureFW_v3/pull/18", "deadbeef1234", "GREEN");
        assertFalse(wrongCard.isValidForCard("XBF-2"));
        ReviewEvidence blankField = new ReviewEvidence("", "XBF-2", "t", "b", "u", "deadbeef", "GREEN");
        assertFalse(blankField.isValidForCard("XBF-2"));
    }

    @Test
    void rule5ForbidsDirectPushToProtectedBranchesAndServiceDelegatesCleanly() {
        OperatingRulesService service = new OperatingRulesService(2, true, "main, master");

        RuleEvaluationResult pushMain = service.validatePushTarget("main");
        assertFalse(pushMain.allowed());
        assertEquals("DIRECT_PUSH_TO_MAIN_FORBIDDEN", pushMain.code());

        RuleEvaluationResult pushFeat = service.validatePushTarget("feat/xbf_1-backlog");
        assertTrue(pushFeat.allowed());
        assertEquals("ALLOWED", pushFeat.code());

        assertTrue(service.validateBranchAndPr("XBF-1", "feat/xbf_1-backlog", "feat(xbf-1): rules").allowed());
        assertTrue(service.claimCard("chief-xbf", "XBF-1").allowed());
        ReviewEvidence ev = new ReviewEvidence(
                "chief-xbf", "XBF-1", "In Progress -> In Review", "feat/xbf_1-backlog",
                "https://github.com/COPUR/AgentiveArchitectureFW_v3/pull/17", "a1b2c3d4e5f67890", "GREEN");
        assertTrue(service.moveToInReview("chief-xbf", "XBF-1", ev).allowed());
        assertTrue(service.moveToDone("ci-cd", "XBF-1").allowed());

        assertThrows(IllegalArgumentException.class, () ->
                new OperatingRulesConfig(0, true, Set.of("main"), Set.of("Done"), Set.of("ci-cd")));
    }

    @Test
    void anonymizedDoraAndTokenTelemetryAggregatesWithoutPiiAndFailsClosedOnInvalidInputs() {
        AnonymizedDoraTokenTelemetry telemetry = new AnonymizedDoraTokenTelemetry(new PiiMaskerFilter());

        telemetry.record(new TelemetryEntry(
                "XBF-1",
                "chief-xbf",
                true,
                3600L,
                false,
                0L,
                12000,
                3500,
                4000,
                0.24,
                "Merged clean PR"
        ));
        telemetry.record(new TelemetryEntry(
                "XBF-2",
                "chief-xbf",
                true,
                7200L,
                true,
                1800L,
                8000,
                2500,
                2000,
                0.16,
                "Contact dev.user@example.com at /home/operator/secret.key"
        ));

        TelemetrySummary summary = telemetry.summarize();
        assertEquals(2, summary.deploymentCount());
        assertEquals(5400.0, summary.meanLeadTimeSeconds(), 0.01);
        assertEquals(0.5, summary.changeFailureRate(), 0.001);
        assertEquals(1800.0, summary.meanRecoveryTimeSeconds(), 0.01);
        assertEquals(32000L, summary.totalTokens());
        assertEquals(0.40, summary.totalCostUsd(), 0.001);

        // Notes scrubbed of PII and host paths; personal emails rejected as logical roles
        String allNotes = String.join(" ", telemetry.sanitizedNotes());
        assertFalse(allNotes.contains("dev.user@example.com"));
        assertFalse(allNotes.contains("/home/operator"));

        assertThrows(IllegalArgumentException.class, () ->
                telemetry.record(new TelemetryEntry(
                        "XBF-3", "person@gmail.com", true, 100L, false, 0L, 10, 10, 0, 0.01, "bad actor")));
        assertThrows(IllegalArgumentException.class, () ->
                telemetry.record(new TelemetryEntry(
                        "XBF-3", "chief-xbf", true, -5L, false, 0L, 10, 10, 0, 0.01, "negative lead time")));
        assertThrows(IllegalArgumentException.class, () ->
                telemetry.record(new TelemetryEntry(
                        "XBF-3", "chief-xbf", true, 10L, false, 0L, -1, 10, 0, 0.01, "negative tokens")));
    }
}
