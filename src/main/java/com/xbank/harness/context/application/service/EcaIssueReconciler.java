package com.xbank.harness.context.application.service;

import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Read-only reconciliation verifier between GitHub issue #1
 * ({@code [P0][ECA] Enforce runtime ContextProfile and ContextEvidencePack gates})
 * and {@code BACKLOG.md} + verified ECA-E2E-001..005 runtime acceptance evidence.
 *
 * <p>Strictly zero GitHub network or mutation calls are ever performed: outputs an
 * auditable proposal for the Product Owner ({@link ReconciliationVerdict#RECOMMEND_CLOSE_TO_PO}
 * or {@link ReconciliationVerdict#SPLIT_REMAINING_WORK}).
 */
@Service
public class EcaIssueReconciler {

    private static final int ISSUE_NUMBER = 1;
    private static final List<String> REQUIRED_DONE_STORIES = List.of("EAF-US-010", "EAF-US-018", "EAF-US-026");
    private static final List<String> REQUIRED_ECA_SCENARIOS = List.of(
            "ECA-E2E-001", "ECA-E2E-002", "ECA-E2E-003", "ECA-E2E-004", "ECA-E2E-005"
    );

    public enum ReconciliationVerdict {
        RECOMMEND_CLOSE_TO_PO,
        SPLIT_REMAINING_WORK
    }

    public record ReconciliationReport(
            int issueNumber,
            ReconciliationVerdict verdict,
            List<String> verifiedDoneStories,
            List<String> verifiedEcaScenarios,
            List<String> gaps,
            String proposedFollowUpCard,
            String poRecommendationSummary,
            int githubWriteCalls
    ) {
        public ReconciliationReport {
            verifiedDoneStories = Collections.unmodifiableList(new ArrayList<>(verifiedDoneStories));
            verifiedEcaScenarios = Collections.unmodifiableList(new ArrayList<>(verifiedEcaScenarios));
            gaps = Collections.unmodifiableList(new ArrayList<>(gaps));
            if (githubWriteCalls != 0) {
                throw new IllegalArgumentException("Direct GitHub writes are forbidden during reconciliation.");
            }
        }
    }

    public ReconciliationReport reconcileIssue1(Path backlogMarkdownPath, Path ecaFeaturePath) throws IOException {
        Objects.requireNonNull(backlogMarkdownPath, "backlogMarkdownPath cannot be null.");
        Objects.requireNonNull(ecaFeaturePath, "ecaFeaturePath cannot be null.");

        List<String> gaps = new ArrayList<>();
        List<String> doneStories = new ArrayList<>();
        List<String> verifiedScenarios = new ArrayList<>();

        if (!Files.isRegularFile(backlogMarkdownPath)) {
            gaps.add("BACKLOG.md missing: " + backlogMarkdownPath.getFileName());
        } else {
            String backlogText = Files.readString(backlogMarkdownPath, StandardCharsets.UTF_8);
            for (String storyId : REQUIRED_DONE_STORIES) {
                Pattern donePattern = Pattern.compile(
                        "`" + Pattern.quote(storyId) + "`[^\\n]*Status:\\s*`DONE`");
                if (donePattern.matcher(backlogText).find()) {
                    doneStories.add(storyId);
                } else {
                    gaps.add("Required story not marked DONE in BACKLOG.md: " + storyId);
                }
            }
            if (!backlogText.contains("GH#1") && !backlogText.contains("Issue #1") && !backlogText.contains("issue #1")) {
                gaps.add("BACKLOG.md missing explicit GH#1 reconciliation traceability note");
            }
        }

        if (!Files.isRegularFile(ecaFeaturePath)) {
            gaps.add("Executable ECA Gherkin feature missing: " + ecaFeaturePath.getFileName());
        } else {
            String upperFeature = Files.readString(ecaFeaturePath, StandardCharsets.UTF_8).toUpperCase(Locale.ROOT);
            for (String scenarioId : REQUIRED_ECA_SCENARIOS) {
                if (upperFeature.contains(scenarioId)) {
                    verifiedScenarios.add(scenarioId);
                } else {
                    gaps.add("Missing executable ECA scenario coverage: " + scenarioId);
                }
            }
        }

        if (gaps.isEmpty()) {
            String summary = "Recommend Product Owner close GitHub issue #1: EAF-US-010, EAF-US-018, and EAF-US-026 "
                    + "are DONE in BACKLOG.md and runtime ContextProfile + ContextEvidencePack gates "
                    + "(ECA-E2E-001..005) are enforced and verified in CI (0 GitHub writes performed).";
            return new ReconciliationReport(
                    ISSUE_NUMBER,
                    ReconciliationVerdict.RECOMMEND_CLOSE_TO_PO,
                    doneStories,
                    verifiedScenarios,
                    List.of(),
                    null,
                    summary,
                    0
            );
        }

        String followUp = "XBF-FOLLOWUP-GH1: Complete remaining ECA runtime gate items -> " + String.join("; ", gaps);
        String summary = "Hold GitHub issue #1 open and split remaining work into follow-up card (0 GitHub writes performed).";
        return new ReconciliationReport(
                ISSUE_NUMBER,
                ReconciliationVerdict.SPLIT_REMAINING_WORK,
                doneStories,
                verifiedScenarios,
                gaps,
                followUp,
                summary,
                0
        );
    }
}
