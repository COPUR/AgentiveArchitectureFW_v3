package com.xbank.harness.governance;

import com.xbank.harness.governance.application.port.in.PilotEpicReconciliationUseCase;
import com.xbank.harness.governance.application.service.PilotEpicReconcilerService;
import com.xbank.harness.governance.domain.EpicChildLink;
import com.xbank.harness.governance.domain.EpicChildStatus;
import com.xbank.harness.governance.domain.EpicGateProgressionDecision;
import com.xbank.harness.governance.domain.EpicReconciliationReport;
import com.xbank.harness.governance.domain.EpicReconciliationVerdict;
import com.xbank.harness.governance.domain.PilotEpicBacklogPolicy;
import com.xbank.harness.governance.domain.PilotReleaseGate;
import com.xbank.harness.observability.AnonymizedDoraTokenTelemetry;
import com.xbank.harness.security.PiiMaskerFilter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * RED-first executable acceptance and unit tests for XBF-28 (reconciliation of GitHub P0 epic issue #11:
 * Governed v3 pilot backlog for EA-Agentive-Platform) and continued compliance with Gate A debt checks
 * (DEBT-XBF-4AF6F10F, DEBT-XBF-D343F3B7, DEBT-XBF-3F89A76B).
 */
class PilotEpicReconciliationTest {

    @Test
    void xbf28AndDebtRelatedGherkinSpecsExistAndContainNoGenericBoilerplate() throws Exception {
        for (String rel : List.of(
                "features/backlog/xbf_28.feature",
                "features/backlog/xbf_1.feature",
                "features/backlog/xbf_17.feature"
        )) {
            Path path = Path.of(rel);
            assertTrue(Files.isRegularFile(path), "Missing Gherkin spec: " + rel);
            String text = Files.readString(path, StandardCharsets.UTF_8);
            assertFalse(text.contains("is implemented as described"), "Boilerplate forbidden in " + rel);
            assertFalse(text.contains("handles that input"), "Boilerplate forbidden in " + rel);
            assertTrue(text.contains("Feature:"));
            assertTrue(text.contains("Scenario:"));
        }
        String xbf28 = Files.readString(Path.of("features/backlog/xbf_28.feature"), StandardCharsets.UTF_8);
        assertTrue(xbf28.contains("@XBF-28"));
        assertTrue(xbf28.contains("@GH-11"));
        assertTrue(xbf28.contains("G1 Governed Core"));
        assertTrue(xbf28.contains("XBF-19"));
        assertTrue(xbf28.contains("XBF-16"));
        assertTrue(xbf28.contains("XBF-17"));
    }

    @Test
    void canonicalChildMappingLinksAllTenIssuesWithExactKaneoCardsAndMetadata() {
        List<EpicChildLink> canonical = PilotEpicBacklogPolicy.canonicalPilotChildren();
        assertEquals(10, canonical.size(), "Epic #11 must link exactly child issues #1..#10");

        Map<Integer, String> expectedMapping = Map.of(
                1, "XBF-19",
                2, "XBF-22",
                3, "XBF-23",
                4, "XBF-24",
                5, "XBF-25",
                6, "XBF-26",
                7, "XBF-16",
                8, "XBF-18",
                9, "XBF-27",
                10, "XBF-17"
        );
        for (EpicChildLink child : canonical) {
            assertEquals(expectedMapping.get(child.issueNumber()), child.kaneoCardKey(),
                    "Mismatch for issue #" + child.issueNumber());
            assertFalse(child.priority().isBlank());
            assertFalse(child.workstream().isBlank());
            assertFalse(child.sourceDocuments().isEmpty());
        }
        EpicChildLink issue7 = canonical.stream().filter(c -> c.issueNumber() == 7).findFirst().orElseThrow();
        assertTrue(issue7.duplicateLinkNote().toLowerCase().contains("xbf-16"),
                "Issue #7 must record duplicate linkage to XBF-16 without creating a duplicate card");
    }

    @Test
    void g1GovernedCoreMustCompleteBeforeG2ExpansionIsAllowed() {
        PilotEpicBacklogPolicy policy = new PilotEpicBacklogPolicy(11, "XBF-28", true, true);
        List<EpicChildLink> baseline = PilotEpicBacklogPolicy.canonicalPilotChildren();

        // In current baseline, #1 (XBF-19) is DONE while #8 (XBF-18) and #10 (XBF-17) remain OPEN -> G2 blocked!
        EpicGateProgressionDecision blockedG2 = policy.evaluateGateProgression(baseline, PilotReleaseGate.G2_BOUNDED_PILOT);
        assertFalse(blockedG2.allowed());
        assertEquals(List.of(8, 10), blockedG2.blockingIssues());
        assertTrue(blockedG2.reason().contains("G1_GOVERNED_CORE"));

        // G1 itself is always allowed to execute
        EpicGateProgressionDecision allowedG1 = policy.evaluateGateProgression(baseline, PilotReleaseGate.G1_GOVERNED_CORE);
        assertTrue(allowedG1.allowed());
        assertTrue(allowedG1.blockingIssues().isEmpty());

        // Once #8 and #10 are completed with verified evidence, G2 becomes allowed (while G3 remains blocked by G2!)
        List<EpicChildLink> g1Done = baseline.stream()
                .map(c -> (c.issueNumber() == 8 || c.issueNumber() == 10)
                        ? c.withCompletedEvidence(List.of("CI verified test suite and PR evidence for GH#" + c.issueNumber()))
                        : c)
                .toList();
        EpicGateProgressionDecision allowedG2 = policy.evaluateGateProgression(g1Done, PilotReleaseGate.G2_BOUNDED_PILOT);
        assertTrue(allowedG2.allowed());
        assertTrue(allowedG2.blockingIssues().isEmpty());

        EpicGateProgressionDecision blockedG3 = policy.evaluateGateProgression(g1Done, PilotReleaseGate.G3_CONTROLLED_SCALE);
        assertFalse(blockedG3.allowed());
        assertEquals(List.of(4, 6), blockedG3.blockingIssues());
    }

    @Test
    void policyAndRecordsFailClosedOnMissingChildDuplicateIssueFabricatedDoneOrGithubWrites() {
        PilotEpicBacklogPolicy policy = new PilotEpicBacklogPolicy(11, "XBF-28", true, true);
        List<EpicChildLink> valid = PilotEpicBacklogPolicy.canonicalPilotChildren();

        // 1. Missing child issue fails closed
        List<EpicChildLink> missingChild = new ArrayList<>(valid.subList(0, 9));
        assertThrows(IllegalArgumentException.class, () -> policy.reconcile(missingChild, List.of()));

        // 2. Duplicate issue number fails closed
        List<EpicChildLink> duplicate = new ArrayList<>(valid);
        duplicate.set(9, valid.get(0));
        assertThrows(IllegalArgumentException.class, () -> policy.reconcile(duplicate, List.of()));

        // 3. Fabricated RECONCILED_DONE with empty validationEvidence fails closed
        assertThrows(IllegalArgumentException.class, () -> new EpicChildLink(
                8, "XBF-18", "P0", "Security", PilotReleaseGate.G1_GOVERNED_CORE,
                EpicChildStatus.RECONCILED_DONE, List.of("BACKLOG.md"), List.of(), ""
        ));

        // 4. Invalid priority / blank workstream / invalid card key fail closed
        assertThrows(IllegalArgumentException.class, () -> new EpicChildLink(
                8, "BAD-18", "P0", "Security", PilotReleaseGate.G1_GOVERNED_CORE,
                EpicChildStatus.OPEN, List.of("BACKLOG.md"), List.of(), ""
        ));
        assertThrows(IllegalArgumentException.class, () -> new EpicChildLink(
                8, "XBF-18", "P9", "Security", PilotReleaseGate.G1_GOVERNED_CORE,
                EpicChildStatus.OPEN, List.of("BACKLOG.md"), List.of(), ""
        ));
        assertThrows(IllegalArgumentException.class, () -> new EpicChildLink(
                8, "XBF-18", "P0", "  ", PilotReleaseGate.G1_GOVERNED_CORE,
                EpicChildStatus.OPEN, List.of("BACKLOG.md"), List.of(), ""
        ));
        assertThrows(IllegalArgumentException.class, () -> new EpicChildLink(
                8, "XBF-18", "P0", "Security", PilotReleaseGate.G1_GOVERNED_CORE,
                EpicChildStatus.OPEN, List.of(), List.of(), ""
        ));

        // 5. Non-zero githubWriteCalls and invalid metadata fail closed in EpicReconciliationReport
        assertThrows(IllegalArgumentException.class, () -> new EpicReconciliationReport(
                11, "XBF-28", EpicReconciliationVerdict.HOLD_EPIC_OPEN_TRACK_REMAINING_CHILDREN,
                valid, List.of(1, 2, 7), List.of(3, 4, 5, 6, 8, 9, 10),
                false, false, Map.of(), List.of(), "summary", 1
        ));
        assertThrows(IllegalArgumentException.class, () -> new EpicReconciliationReport(
                0, "XBF-28", EpicReconciliationVerdict.HOLD_EPIC_OPEN_TRACK_REMAINING_CHILDREN,
                valid, List.of(), List.of(), false, false, Map.of(), List.of(), "summary", 0
        ));
        assertThrows(IllegalArgumentException.class, () -> new EpicReconciliationReport(
                11, " ", EpicReconciliationVerdict.HOLD_EPIC_OPEN_TRACK_REMAINING_CHILDREN,
                valid, List.of(), List.of(), false, false, Map.of(), List.of(), "summary", 0
        ));
        assertThrows(IllegalArgumentException.class, () -> new EpicReconciliationReport(
                11, "XBF-28", EpicReconciliationVerdict.HOLD_EPIC_OPEN_TRACK_REMAINING_CHILDREN,
                valid, List.of(), List.of(), false, false, Map.of(), List.of(), " ", 0
        ));

        // 6. EpicGateProgressionDecision defensive validation and null-list normalization
        EpicGateProgressionDecision normalizedDecision = new EpicGateProgressionDecision(
                PilotReleaseGate.G1_GOVERNED_CORE, true, null, "Allowed"
        );
        assertTrue(normalizedDecision.blockingIssues().isEmpty());
        assertEquals("G1 Governed Core", PilotReleaseGate.G1_GOVERNED_CORE.displayName());
        assertThrows(IllegalArgumentException.class, () -> new EpicGateProgressionDecision(
                PilotReleaseGate.G2_BOUNDED_PILOT, false, List.of(8), " "
        ));

        // 7. Policy constructor, null/empty child list, and external gap propagation fail closed
        assertThrows(IllegalArgumentException.class, () -> new PilotEpicBacklogPolicy(0, "XBF-28", true, true));
        assertThrows(IllegalArgumentException.class, () -> new PilotEpicBacklogPolicy(11, " ", true, true));
        assertThrows(IllegalArgumentException.class, () -> policy.reconcile(null, List.of()));
        assertThrows(IllegalArgumentException.class, () -> policy.reconcile(List.of(), List.of()));
        List<EpicChildLink> withNull = new ArrayList<>(valid);
        withNull.set(0, null);
        assertThrows(IllegalArgumentException.class, () -> policy.reconcile(withNull, List.of()));

        // External gap keeps verdict HOLD even when all 10 children have evidence
        List<EpicChildLink> allDone = valid.stream()
                .map(c -> c.status() == EpicChildStatus.RECONCILED_DONE
                        ? c
                        : c.withCompletedEvidence(List.of("Evidence for #" + c.issueNumber())))
                .toList();
        EpicReconciliationReport withGap = policy.reconcile(allDone, List.of("External audit gap"));
        assertEquals(EpicReconciliationVerdict.HOLD_EPIC_OPEN_TRACK_REMAINING_CHILDREN, withGap.verdict());
        assertEquals(List.of("External audit gap"), withGap.gaps());

        // Non-enforcing G1-before-G2 override (configurable via Twelve-Factor property) allows G2 when disabled
        PilotEpicBacklogPolicy relaxed = new PilotEpicBacklogPolicy(11, "XBF-28", false, true);
        assertTrue(relaxed.evaluateGateProgression(valid, PilotReleaseGate.G2_BOUNDED_PILOT).allowed());
    }

    @Test
    void serviceGateProgressionAndPartialRepoBacklogGapsAreVerified(@TempDir Path tempDir) throws Exception {
        PilotEpicReconciliationUseCase service = new PilotEpicReconcilerService(11, "XBF-28", true, true, null);
        Path repoRoot = Path.of("").toAbsolutePath();

        EpicGateProgressionDecision g2 = service.evaluateGateProgression(repoRoot, PilotReleaseGate.G2_BOUNDED_PILOT);
        assertFalse(g2.allowed());
        assertEquals(List.of(8, 10), g2.blockingIssues());

        EpicGateProgressionDecision g1 = service.evaluateGateProgression(repoRoot, PilotReleaseGate.G1_GOVERNED_CORE);
        assertTrue(g1.allowed());

        // BACKLOG.md exists but lacks GH#11 reference and child feature files -> downgrades DONE children & records gaps
        Files.writeString(tempDir.resolve("BACKLOG.md"), "# Backlog\nUnrelated ledger\n", StandardCharsets.UTF_8);
        EpicReconciliationReport report = service.reconcileRepository(tempDir);
        assertEquals(EpicReconciliationVerdict.HOLD_EPIC_OPEN_TRACK_REMAINING_CHILDREN, report.verdict());
        assertEquals(0, report.githubWriteCalls());
        assertTrue(report.gaps().stream().anyMatch(g -> g.contains("GH#11")));
        assertTrue(report.completedChildren().isEmpty(),
                "Reconciled children missing live feature files must downgrade to OPEN");

        // Twelve-Factor configuration keys must be externalized in application.yml
        String appYml = Files.readString(repoRoot.resolve("src/main/resources/application.yml"), StandardCharsets.UTF_8);
        assertTrue(appYml.contains("pilot-epic:"));
        assertTrue(appYml.contains("XBF_PILOT_EPIC_ISSUE_NUMBER"));
        assertTrue(appYml.contains("XBF_ENFORCE_G1_BEFORE_G2"));
        assertTrue(appYml.contains("XBF_REQUIRE_EVIDENCE_FOR_DONE"));
    }

    @Test
    void allTenChildrenCompletedTransitionsVerdictToRecommendCloseToPoWithZeroGithubWrites() {
        PilotEpicBacklogPolicy policy = new PilotEpicBacklogPolicy(11, "XBF-28", true, true);
        List<EpicChildLink> allDone = PilotEpicBacklogPolicy.canonicalPilotChildren().stream()
                .map(c -> c.status() == EpicChildStatus.RECONCILED_DONE
                        ? c
                        : c.withCompletedEvidence(List.of("Verified CI build and PR evidence for GH#" + c.issueNumber())))
                .toList();

        EpicReconciliationReport report = policy.reconcile(allDone, List.of());
        assertEquals(EpicReconciliationVerdict.RECOMMEND_CLOSE_TO_PO, report.verdict());
        assertTrue(report.g1Complete());
        assertTrue(report.g2ExpansionAllowed());
        assertEquals(10, report.completedChildren().size());
        assertTrue(report.openChildren().isEmpty());
        assertEquals(0, report.githubWriteCalls());
        assertTrue(report.poRecommendationSummary().contains("issue #11"));
    }

    @Test
    void liveRepositoryReconciliationIsDeterministicZeroWriteAndEmitsAnonymizedTelemetry(@TempDir Path tempDir) throws Exception {
        AnonymizedDoraTokenTelemetry telemetry = new AnonymizedDoraTokenTelemetry(new PiiMaskerFilter());
        PilotEpicReconciliationUseCase service = new PilotEpicReconcilerService(11, "XBF-28", true, true, telemetry);

        Path repoRoot = Path.of("").toAbsolutePath();
        EpicReconciliationReport first = service.reconcileRepository(repoRoot);
        EpicReconciliationReport second = service.reconcileRepository(repoRoot);

        assertEquals(first, second, "Re-running reconciliation on unchanged repo must be deterministic/idempotent");
        assertEquals(11, first.epicIssueNumber());
        assertEquals("XBF-28", first.epicCardKey());
        assertEquals(0, first.githubWriteCalls());
        assertEquals(EpicReconciliationVerdict.HOLD_EPIC_OPEN_TRACK_REMAINING_CHILDREN, first.verdict());
        assertTrue(first.completedChildren().containsAll(List.of(1, 2, 7)),
                "Expected verified reconciled children #1 (XBF-19), #2 (XBF-22), and #7 (XBF-16) to be detected as DONE");
        assertFalse(first.g1Complete(), "G1 is not complete while #8 (XBF-18) and #10 (XBF-17) remain open");
        assertFalse(first.g2ExpansionAllowed(), "G2 expansion must remain blocked until G1 completes");
        assertTrue(first.gaps().isEmpty(), "Live repo BACKLOG.md and xbf_28.feature must have zero governance ledger gaps: " + first.gaps());

        AnonymizedDoraTokenTelemetry.TelemetrySummary summary = telemetry.summarize();
        assertEquals(0, summary.deploymentCount(), "Read-only reconciliation never records a deployment");
        assertEquals(2, telemetry.sanitizedNotes().size());
        for (String note : telemetry.sanitizedNotes()) {
            assertFalse(note.contains("@"), "Telemetry note must not leak email addresses");
            assertFalse(note.contains("/home/"), "Telemetry note must not leak host paths");
        }

        // Repo missing BACKLOG.md or xbf_28.feature records explicit reconciliation gaps without throwing or writing
        EpicReconciliationReport missingReport = service.reconcileRepository(tempDir);
        assertEquals(EpicReconciliationVerdict.HOLD_EPIC_OPEN_TRACK_REMAINING_CHILDREN, missingReport.verdict());
        assertFalse(missingReport.gaps().isEmpty());
        assertEquals(0, missingReport.githubWriteCalls());
    }
}
