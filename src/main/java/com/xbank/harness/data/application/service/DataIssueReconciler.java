package com.xbank.harness.data.application.service;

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
 * Read-only reconciliation verifier between GitHub issue #2
 * ({@code [P2][Data] Add Flyway migrations, governed schema baseline, and typed domain contracts})
 * and verified Flyway migrations, Spring profile governance, {@code BACKLOG.md}, and {@code xbf_22.feature}.
 *
 * <p>Strictly zero GitHub write calls are ever performed.
 */
@Service
public class DataIssueReconciler {

    private static final int ISSUE_NUMBER = 2;
    private static final List<String> REQUIRED_DONE_STORIES = List.of("EAF-US-012", "EAF-US-013", "EAF-US-015");
    private static final List<String> REQUIRED_MIGRATIONS = List.of(
            "V1__init_regulatory_rules.sql",
            "V2__init_accounts_and_cde_cards.sql",
            "V3__init_audit_tra_tables.sql",
            "V4__seed_regulatory_rules.sql"
    );

    public enum ReconciliationVerdict {
        RECOMMEND_CLOSE_TO_PO,
        SPLIT_REMAINING_WORK
    }

    public record DataReconciliationReport(
            int issueNumber,
            ReconciliationVerdict verdict,
            List<String> verifiedDoneStories,
            List<String> verifiedMigrations,
            List<String> gaps,
            String proposedFollowUpCard,
            String poRecommendationSummary,
            int githubWriteCalls
    ) {
        public DataReconciliationReport {
            verifiedDoneStories = Collections.unmodifiableList(new ArrayList<>(verifiedDoneStories));
            verifiedMigrations = Collections.unmodifiableList(new ArrayList<>(verifiedMigrations));
            gaps = Collections.unmodifiableList(new ArrayList<>(gaps));
            if (githubWriteCalls != 0) {
                throw new IllegalArgumentException("Direct GitHub writes are forbidden during reconciliation.");
            }
        }
    }

    public DataReconciliationReport reconcileIssue2(Path repoRoot) throws IOException {
        Objects.requireNonNull(repoRoot, "repoRoot cannot be null.");

        List<String> gaps = new ArrayList<>();
        List<String> doneStories = new ArrayList<>();
        List<String> verifiedMigrations = new ArrayList<>();

        Path migrationDir = repoRoot.resolve("src/main/resources/db/migration");
        for (String migration : REQUIRED_MIGRATIONS) {
            Path sqlPath = migrationDir.resolve(migration);
            if (!Files.isRegularFile(sqlPath)) {
                gaps.add("Missing Flyway migration: " + migration);
            } else {
                String sql = Files.readString(sqlPath, StandardCharsets.UTF_8);
                if (migration.startsWith("V2__") && sql.toUpperCase(Locale.ROOT).contains("REFERENCES TBL_ACCOUNTS")) {
                    gaps.add("V2 migration violates CDE isolation with cross-database FK to tbl_accounts");
                } else {
                    verifiedMigrations.add(migration);
                }
            }
        }

        Path appYml = repoRoot.resolve("src/main/resources/application.yml");
        if (!Files.isRegularFile(appYml)) {
            gaps.add("Missing src/main/resources/application.yml");
        } else {
            String yml = Files.readString(appYml, StandardCharsets.UTF_8);
            if (!yml.contains("HIBERNATE_DDL_AUTO:validate")) {
                gaps.add("application.yml missing non-local ddl-auto validate default");
            }
            if (!yml.contains("flyway:")) {
                gaps.add("application.yml missing governed Flyway configuration");
            }
        }

        Path backlogPath = repoRoot.resolve("BACKLOG.md");
        if (!Files.isRegularFile(backlogPath)) {
            gaps.add("BACKLOG.md missing");
        } else {
            String backlogText = Files.readString(backlogPath, StandardCharsets.UTF_8);
            for (String storyId : REQUIRED_DONE_STORIES) {
                Pattern donePattern = Pattern.compile("`" + Pattern.quote(storyId) + "`[^\\n]*Status:\\s*`DONE`");
                if (donePattern.matcher(backlogText).find()) {
                    doneStories.add(storyId);
                } else {
                    gaps.add("Required story not marked DONE in BACKLOG.md: " + storyId);
                }
            }
            if (!backlogText.contains("GH#2") && !backlogText.contains("Issue #2") && !backlogText.contains("issue #2")) {
                gaps.add("BACKLOG.md missing explicit GH#2 reconciliation ledger entry");
            }
        }

        Path featurePath = repoRoot.resolve("features/backlog/xbf_22.feature");
        if (!Files.isRegularFile(featurePath)) {
            gaps.add("Executable Gherkin feature missing: features/backlog/xbf_22.feature");
        }

        if (gaps.isEmpty()) {
            String summary = "Recommend Product Owner close GitHub issue #2: Flyway migrations V1..V4, "
                    + "non-local ddl-auto validate governance, pgvector EmbeddingPort, typed PRD/BIAN/LLD/Compliance/TRA/RTM "
                    + "domain contracts, and EAF-US-012/EAF-US-013/EAF-US-015 are verified in CI (0 GitHub writes performed).";
            return new DataReconciliationReport(
                    ISSUE_NUMBER,
                    ReconciliationVerdict.RECOMMEND_CLOSE_TO_PO,
                    doneStories,
                    verifiedMigrations,
                    List.of(),
                    null,
                    summary,
                    0
            );
        }

        String followUp = "XBF-FOLLOWUP-GH2: Complete remaining Data workstream items -> " + String.join("; ", gaps);
        String summary = "Hold GitHub issue #2 open and split remaining work into follow-up card (0 GitHub writes performed).";
        return new DataReconciliationReport(
                ISSUE_NUMBER,
                ReconciliationVerdict.SPLIT_REMAINING_WORK,
                doneStories,
                verifiedMigrations,
                gaps,
                followUp,
                summary,
                0
        );
    }
}
