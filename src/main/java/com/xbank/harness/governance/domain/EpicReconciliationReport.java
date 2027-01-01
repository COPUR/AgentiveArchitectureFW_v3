package com.xbank.harness.governance.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Immutable read-only reconciliation report for GitHub epic #11 (XBF-28).
 * Enforces strictly zero direct GitHub write calls.
 */
public record EpicReconciliationReport(
        int epicIssueNumber,
        String epicCardKey,
        EpicReconciliationVerdict verdict,
        List<EpicChildLink> linkedChildren,
        List<Integer> completedChildren,
        List<Integer> openChildren,
        boolean g1Complete,
        boolean g2ExpansionAllowed,
        Map<PilotReleaseGate, String> gateSummary,
        List<String> gaps,
        String poRecommendationSummary,
        int githubWriteCalls
) {
    public EpicReconciliationReport {
        if (epicIssueNumber <= 0) {
            throw new IllegalArgumentException("epicIssueNumber must be positive.");
        }
        if (epicCardKey == null || epicCardKey.isBlank()) {
            throw new IllegalArgumentException("epicCardKey must not be blank.");
        }
        Objects.requireNonNull(verdict, "verdict must not be null.");
        if (githubWriteCalls != 0) {
            throw new IllegalArgumentException("Direct GitHub writes are forbidden during epic reconciliation.");
        }
        linkedChildren = Collections.unmodifiableList(new ArrayList<>(Objects.requireNonNull(linkedChildren)));
        completedChildren = Collections.unmodifiableList(new ArrayList<>(Objects.requireNonNull(completedChildren)));
        openChildren = Collections.unmodifiableList(new ArrayList<>(Objects.requireNonNull(openChildren)));
        gateSummary = Collections.unmodifiableMap(new LinkedHashMap<>(Objects.requireNonNull(gateSummary)));
        gaps = Collections.unmodifiableList(new ArrayList<>(Objects.requireNonNull(gaps)));
        if (poRecommendationSummary == null || poRecommendationSummary.isBlank()) {
            throw new IllegalArgumentException("poRecommendationSummary must not be blank.");
        }
    }
}
