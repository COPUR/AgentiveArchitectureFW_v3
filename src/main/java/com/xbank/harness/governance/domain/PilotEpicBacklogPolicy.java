package com.xbank.harness.governance.domain;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Pure hexagonal domain policy governing GitHub P0 epic issue #11 (XBF-28):
 * links all ten child backlog issues (#1..#10) to their canonical Kaneo XBF cards,
 * enforces sequential release-gate progression (G1 Governed Core before G2 Bounded Pilot),
 * and produces deterministic read-only Product Owner reconciliation reports.
 */
public class PilotEpicBacklogPolicy {

    public static final int DEFAULT_EPIC_ISSUE_NUMBER = 11;
    public static final String DEFAULT_EPIC_CARD_KEY = "XBF-28";

    private static final Set<Integer> REQUIRED_CHILD_ISSUES = Set.of(1, 2, 3, 4, 5, 6, 7, 8, 9, 10);

    private final int epicIssueNumber;
    private final String epicCardKey;
    private final boolean enforceG1BeforeG2;
    private final boolean requireEvidenceForDone;

    public PilotEpicBacklogPolicy(
            int epicIssueNumber,
            String epicCardKey,
            boolean enforceG1BeforeG2,
            boolean requireEvidenceForDone
    ) {
        if (epicIssueNumber <= 0) {
            throw new IllegalArgumentException("epicIssueNumber must be positive.");
        }
        if (epicCardKey == null || epicCardKey.isBlank()) {
            throw new IllegalArgumentException("epicCardKey must not be blank.");
        }
        this.epicIssueNumber = epicIssueNumber;
        this.epicCardKey = epicCardKey.trim();
        this.enforceG1BeforeG2 = enforceG1BeforeG2;
        this.requireEvidenceForDone = requireEvidenceForDone;
    }

    /**
     * Canonical reconciliation mapping of GitHub child issues #1..#10 to Kaneo XBF cards
     * established on 3 Dec 2026 under epic #11 (XBF-28).
     */
    public static List<EpicChildLink> canonicalPilotChildren() {
        return List.of(
                new EpicChildLink(
                        1, "XBF-19", "P0", "ECA", PilotReleaseGate.G1_GOVERNED_CORE,
                        EpicChildStatus.RECONCILED_DONE,
                        List.of("BACKLOG.md", "features/backlog/xbf_19.feature"),
                        List.of("PR #32 (a3a3267)", "RuntimeContextGatesAndIssue1ReconciliationTest", "ECA-E2E-001..005"),
                        ""
                ),
                new EpicChildLink(
                        10, "XBF-17", "P0", "Economy", PilotReleaseGate.G1_GOVERNED_CORE,
                        EpicChildStatus.OPEN,
                        List.of("BACKLOG.md", "features/backlog/xbf_17.feature"),
                        List.of("Gherkin spec features/backlog/xbf_17.feature present; ledger persistence pending"),
                        ""
                ),
                new EpicChildLink(
                        8, "XBF-18", "P0", "Security", PilotReleaseGate.G1_GOVERNED_CORE,
                        EpicChildStatus.OPEN,
                        List.of("BACKLOG.md", "ARCHITECTURE_REVIEW_AND_REFACTOR_PLAN.md"),
                        List.of("Pending security hardening reconciliation for GH#8"),
                        ""
                ),
                new EpicChildLink(
                        6, "XBF-26", "P1", "Runtime", PilotReleaseGate.G2_BOUNDED_PILOT,
                        EpicChildStatus.OPEN,
                        List.of("BACKLOG.md", "ARCHITECTURE_REVIEW_AND_REFACTOR_PLAN.md"),
                        List.of("Pending legacy scaffolding retirement reconciliation for GH#6"),
                        ""
                ),
                new EpicChildLink(
                        4, "XBF-24", "P1", "Platform", PilotReleaseGate.G2_BOUNDED_PILOT,
                        EpicChildStatus.OPEN,
                        List.of("BACKLOG.md", "infrastructure/k8s/01-deployment.yaml"),
                        List.of("Pending actuator probe & K8s hardening reconciliation for GH#4"),
                        ""
                ),
                new EpicChildLink(
                        7, "XBF-16", "P1", "Docs/CI", PilotReleaseGate.G2_BOUNDED_PILOT,
                        EpicChildStatus.RECONCILED_DONE,
                        List.of("BACKLOG.md", "features/backlog/xbf_16.feature", ".github/workflows/ci.yml"),
                        List.of("PR #31 (2134bed)", "CiGovernanceArtifactValidatorTest", "scripts/ci-governance-checks.py"),
                        "Duplicate GitHub issue #7 linked directly to XBF-16 (no duplicate Kaneo card created)"
                ),
                new EpicChildLink(
                        2, "XBF-22", "P2", "Data", PilotReleaseGate.G3_CONTROLLED_SCALE,
                        EpicChildStatus.RECONCILED_DONE,
                        List.of("BACKLOG.md", "features/backlog/xbf_22.feature"),
                        List.of("PR #35 (cbc411f)", "FlywayPgVectorAndTypedContractsTest", "V1..V4 Flyway migrations"),
                        ""
                ),
                new EpicChildLink(
                        9, "XBF-27", "P2", "Integrations", PilotReleaseGate.G3_CONTROLLED_SCALE,
                        EpicChildStatus.OPEN,
                        List.of("BACKLOG.md", "features/backlog/xbf_10.feature"),
                        List.of("Hexagonal outbound ports landed in XBF-10 (PR #29); GH#9 full adapter reconciliation pending"),
                        ""
                ),
                new EpicChildLink(
                        3, "XBF-23", "P2", "Quality", PilotReleaseGate.G3_CONTROLLED_SCALE,
                        EpicChildStatus.OPEN,
                        List.of("BACKLOG.md", ".github/workflows/ci.yml"),
                        List.of("Pending CI maturity reconciliation for GH#3"),
                        ""
                ),
                new EpicChildLink(
                        5, "XBF-25", "P3", "Governance", PilotReleaseGate.G4_INDUSTRIAL_ADOPTION,
                        EpicChildStatus.OPEN,
                        List.of("BACKLOG.md", "strategy_and_governance_v3.md"),
                        List.of("Pending executive TRA/DORA/Tech Radar/CAB artifact reconciliation for GH#5"),
                        ""
                )
        );
    }

    public EpicGateProgressionDecision evaluateGateProgression(
            List<EpicChildLink> children,
            PilotReleaseGate targetGate
    ) {
        Objects.requireNonNull(targetGate, "targetGate must not be null.");
        validateChildSet(children);

        if (targetGate == PilotReleaseGate.G1_GOVERNED_CORE) {
            return new EpicGateProgressionDecision(
                    targetGate,
                    true,
                    List.of(),
                    "G1_GOVERNED_CORE is the entry release gate and is eligible for execution."
            );
        }

        List<Integer> blocking = new ArrayList<>();
        List<PilotReleaseGate> unmetGates = new ArrayList<>();
        for (PilotReleaseGate priorGate : PilotReleaseGate.values()) {
            if (priorGate.sequenceOrder() >= targetGate.sequenceOrder()) {
                continue;
            }
            if (priorGate == PilotReleaseGate.G1_GOVERNED_CORE && !enforceG1BeforeG2) {
                continue;
            }
            List<Integer> openInPrior = children.stream()
                    .filter(c -> c.releaseGate() == priorGate && c.status() != EpicChildStatus.RECONCILED_DONE)
                    .map(EpicChildLink::issueNumber)
                    .sorted()
                    .toList();
            if (!openInPrior.isEmpty()) {
                unmetGates.add(priorGate);
                blocking.addAll(openInPrior);
            }
        }

        if (blocking.isEmpty()) {
            return new EpicGateProgressionDecision(
                    targetGate,
                    true,
                    List.of(),
                    "All preceding release gates are RECONCILED_DONE with verified evidence; progression to "
                            + targetGate.name() + " is allowed."
            );
        }

        blocking.sort(Integer::compareTo);
        return new EpicGateProgressionDecision(
                targetGate,
                false,
                blocking,
                "Blocked progression to " + targetGate.name()
                        + ": preceding gate(s) " + unmetGates + " have incomplete child issue(s) " + blocking + "."
        );
    }

    public EpicReconciliationReport reconcile(List<EpicChildLink> children, List<String> externalGaps) {
        validateChildSet(children);

        List<EpicChildLink> sorted = children.stream()
                .sorted(Comparator.comparingInt(EpicChildLink::issueNumber))
                .toList();

        List<String> gaps = new ArrayList<>();
        if (externalGaps != null) {
            for (String g : externalGaps) {
                if (g != null && !g.isBlank()) {
                    gaps.add(g.trim());
                }
            }
        }

        List<Integer> completed = new ArrayList<>();
        List<Integer> open = new ArrayList<>();
        for (EpicChildLink child : sorted) {
            if (child.status() == EpicChildStatus.RECONCILED_DONE) {
                if (requireEvidenceForDone && child.validationEvidence().isEmpty()) {
                    gaps.add("Child issue #" + child.issueNumber() + " lacks validation evidence.");
                } else {
                    completed.add(child.issueNumber());
                }
            } else {
                open.add(child.issueNumber());
            }
        }

        EpicGateProgressionDecision g2Decision = evaluateGateProgression(sorted, PilotReleaseGate.G2_BOUNDED_PILOT);
        boolean g1Complete = sorted.stream()
                .filter(c -> c.releaseGate() == PilotReleaseGate.G1_GOVERNED_CORE)
                .allMatch(c -> c.status() == EpicChildStatus.RECONCILED_DONE);

        Map<PilotReleaseGate, String> gateSummary = new LinkedHashMap<>();
        for (PilotReleaseGate gate : PilotReleaseGate.values()) {
            long totalInGate = sorted.stream().filter(c -> c.releaseGate() == gate).count();
            long doneInGate = sorted.stream()
                    .filter(c -> c.releaseGate() == gate && c.status() == EpicChildStatus.RECONCILED_DONE)
                    .count();
            gateSummary.put(gate, doneInGate + "/" + totalInGate + " RECONCILED_DONE");
        }

        EpicReconciliationVerdict verdict = (open.isEmpty() && gaps.isEmpty())
                ? EpicReconciliationVerdict.RECOMMEND_CLOSE_TO_PO
                : EpicReconciliationVerdict.HOLD_EPIC_OPEN_TRACK_REMAINING_CHILDREN;

        String summary = verdict == EpicReconciliationVerdict.RECOMMEND_CLOSE_TO_PO
                ? "Recommend Product Owner close GitHub epic issue #" + epicIssueNumber + " (" + epicCardKey
                + "): all 10 child issues (#1..#10) across G1..G4 are RECONCILED_DONE with verified evidence (0 GitHub writes performed)."
                : "Hold GitHub epic issue #" + epicIssueNumber + " (" + epicCardKey + ") open: "
                + completed.size() + "/10 child issues reconciled (" + completed + "); remaining open children "
                + open + "; g1Complete=" + g1Complete + ", g2ExpansionAllowed=" + g2Decision.allowed()
                + " (0 GitHub writes performed).";

        return new EpicReconciliationReport(
                epicIssueNumber,
                epicCardKey,
                verdict,
                sorted,
                completed,
                open,
                g1Complete,
                g2Decision.allowed(),
                gateSummary,
                gaps,
                summary,
                0
        );
    }

    private void validateChildSet(List<EpicChildLink> children) {
        if (children == null || children.isEmpty()) {
            throw new IllegalArgumentException("Epic child backlog list must not be null or empty.");
        }
        Set<Integer> seenIssues = new LinkedHashSet<>();
        for (EpicChildLink child : children) {
            if (child == null) {
                throw new IllegalArgumentException("Epic child backlog entry must not be null.");
            }
            if (!seenIssues.add(child.issueNumber())) {
                throw new IllegalArgumentException("Duplicate child issue number in epic #" + epicIssueNumber + ": #" + child.issueNumber());
            }
        }
        if (!seenIssues.equals(REQUIRED_CHILD_ISSUES)) {
            List<Integer> missing = REQUIRED_CHILD_ISSUES.stream()
                    .filter(num -> !seenIssues.contains(num))
                    .sorted()
                    .toList();
            throw new IllegalArgumentException("Epic #" + epicIssueNumber + " missing required child issues: " + missing);
        }
    }
}
