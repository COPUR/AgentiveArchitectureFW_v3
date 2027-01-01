package com.xbank.harness.governance.application.service;

import com.xbank.harness.governance.application.port.in.PilotEpicReconciliationUseCase;
import com.xbank.harness.governance.domain.EpicChildLink;
import com.xbank.harness.governance.domain.EpicChildStatus;
import com.xbank.harness.governance.domain.EpicGateProgressionDecision;
import com.xbank.harness.governance.domain.EpicReconciliationReport;
import com.xbank.harness.governance.domain.PilotEpicBacklogPolicy;
import com.xbank.harness.governance.domain.PilotReleaseGate;
import com.xbank.harness.observability.AnonymizedDoraTokenTelemetry;
import com.xbank.harness.observability.AnonymizedDoraTokenTelemetry.TelemetryEntry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Application service reconciling GitHub P0 epic issue #11 (XBF-28) against repository
 * {@code BACKLOG.md} and executable Gherkin specs in strictly read-only mode (0 GitHub writes)
 * while emitting anonymized DORA/token telemetry.
 */
@Service
public class PilotEpicReconcilerService implements PilotEpicReconciliationUseCase {

    private final PilotEpicBacklogPolicy policy;
    private final String epicCardKey;
    private final AnonymizedDoraTokenTelemetry telemetry;

    public PilotEpicReconcilerService(
            @Value("${governance.pilot-epic.epic-issue-number:11}") int epicIssueNumber,
            @Value("${governance.pilot-epic.epic-card-key:XBF-28}") String epicCardKey,
            @Value("${governance.pilot-epic.enforce-g1-before-g2:true}") boolean enforceG1BeforeG2,
            @Value("${governance.pilot-epic.require-evidence-for-done:true}") boolean requireEvidenceForDone,
            AnonymizedDoraTokenTelemetry telemetry
    ) {
        this.policy = new PilotEpicBacklogPolicy(epicIssueNumber, epicCardKey, enforceG1BeforeG2, requireEvidenceForDone);
        this.epicCardKey = epicCardKey;
        this.telemetry = telemetry;
    }

    @Override
    public EpicReconciliationReport reconcileRepository(Path repoRoot) throws IOException {
        Objects.requireNonNull(repoRoot, "repoRoot must not be null.");

        List<String> gaps = new ArrayList<>();
        List<EpicChildLink> resolvedChildren = resolveChildrenFromRepo(repoRoot, gaps);
        EpicReconciliationReport report = policy.reconcile(resolvedChildren, gaps);

        if (telemetry != null) {
            telemetry.record(new TelemetryEntry(
                    epicCardKey,
                    "governance_reconciler",
                    false,
                    0L,
                    false,
                    0L,
                    0L,
                    0L,
                    0L,
                    0.0,
                    "Read-only reconciliation of epic issue #" + report.epicIssueNumber()
                            + ": verdict=" + report.verdict().name()
                            + ", completed=" + report.completedChildren().size() + "/10"
            ));
        }
        return report;
    }

    @Override
    public EpicGateProgressionDecision evaluateGateProgression(Path repoRoot, PilotReleaseGate targetGate) throws IOException {
        Objects.requireNonNull(repoRoot, "repoRoot must not be null.");
        Objects.requireNonNull(targetGate, "targetGate must not be null.");
        List<EpicChildLink> resolvedChildren = resolveChildrenFromRepo(repoRoot, new ArrayList<>());
        return policy.evaluateGateProgression(resolvedChildren, targetGate);
    }

    private List<EpicChildLink> resolveChildrenFromRepo(Path repoRoot, List<String> gaps) throws IOException {
        Path backlogPath = repoRoot.resolve("BACKLOG.md");
        String backlogText = "";
        if (!Files.isRegularFile(backlogPath)) {
            gaps.add("BACKLOG.md missing at repository root");
        } else {
            backlogText = Files.readString(backlogPath, StandardCharsets.UTF_8);
            if (!backlogText.contains("GH#11") && !backlogText.contains("Issue #11")) {
                gaps.add("BACKLOG.md missing GH#11 epic reconciliation ledger entry");
            }
        }

        Path epicFeature = repoRoot.resolve("features/backlog/xbf_28.feature");
        if (!Files.isRegularFile(epicFeature)) {
            gaps.add("Executable Gherkin feature missing: features/backlog/xbf_28.feature");
        }

        List<EpicChildLink> children = new ArrayList<>();
        for (EpicChildLink canonical : PilotEpicBacklogPolicy.canonicalPilotChildren()) {
            String featureFile = "features/backlog/" + canonical.kaneoCardKey().toLowerCase().replace('-', '_') + ".feature";
            boolean hasFeature = Files.isRegularFile(repoRoot.resolve(featureFile));
            boolean inBacklog = !backlogText.isEmpty() && backlogText.contains(canonical.kaneoCardKey());

            if (canonical.status() == EpicChildStatus.RECONCILED_DONE && (!hasFeature || !inBacklog)) {
                gaps.add("Child issue #" + canonical.issueNumber() + " (" + canonical.kaneoCardKey()
                        + ") missing live repo verification artifact (" + featureFile + " or BACKLOG.md reference)");
                children.add(new EpicChildLink(
                        canonical.issueNumber(),
                        canonical.kaneoCardKey(),
                        canonical.priority(),
                        canonical.workstream(),
                        canonical.releaseGate(),
                        EpicChildStatus.OPEN,
                        canonical.sourceDocuments(),
                        List.of(),
                        canonical.duplicateLinkNote()
                ));
            } else {
                children.add(canonical);
            }
        }
        return children;
    }
}
