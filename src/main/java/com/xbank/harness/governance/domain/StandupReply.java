package com.xbank.harness.governance.domain;

/**
 * Immutable domain input representing a four-line status standup reply (XBF-30).
 */
public record StandupReply(
        String actorRole,
        String heldWipCardKey,
        String sinceLastStandup,
        String pullRequestUrl,
        String headCommitSha,
        String nextAction,
        String blocker,
        boolean requestedDoneTransition,
        boolean fabricatedDecision
) {
}
