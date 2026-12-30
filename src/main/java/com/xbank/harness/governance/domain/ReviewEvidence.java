package com.xbank.harness.governance.domain;

import java.util.regex.Pattern;

/**
 * Mandatory pull-request and commit evidence required before moving a card to In Review (Rule 4).
 */
public record ReviewEvidence(
        String actorRole,
        String cardKey,
        String columnTransition,
        String branchName,
        String pullRequestUrl,
        String headCommitSha,
        String ciStatus
) {

    private static final Pattern GITHUB_PR_URL = Pattern.compile("^https://github\\.com/[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+/pull/\\d+$");
    private static final Pattern HEX_SHA = Pattern.compile("^[0-9a-fA-F]{7,40}$");

    public boolean isValidForCard(String expectedCardKey) {
        if (isBlank(actorRole) || isBlank(cardKey) || isBlank(columnTransition)
                || isBlank(branchName) || isBlank(pullRequestUrl) || isBlank(headCommitSha) || isBlank(ciStatus)) {
            return false;
        }
        if (expectedCardKey == null || !cardKey.trim().equalsIgnoreCase(expectedCardKey.trim())) {
            return false;
        }
        return GITHUB_PR_URL.matcher(pullRequestUrl.trim()).matches()
                && HEX_SHA.matcher(headCommitSha.trim()).matches();
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
