package com.xbank.harness.governance.domain;

/**
 * Immutable validated standup comment record routed to either the owning agent's WIP card
 * or the standup card (XBF-30) when the squad holds no WIP card.
 * Enforces zero Done column transitions per [OPS-RULES].
 */
public record StandupCommentRecord(
        String standupDate,
        String standupCardKey,
        String targetCardKey,
        String actorRole,
        String formattedFourLineComment,
        int doneTransitionsAttempted
) {
    public StandupCommentRecord {
        if (standupDate == null || standupDate.isBlank()) {
            throw new IllegalArgumentException("standupDate must not be blank.");
        }
        if (standupCardKey == null || standupCardKey.isBlank()) {
            throw new IllegalArgumentException("standupCardKey must not be blank.");
        }
        if (targetCardKey == null || targetCardKey.isBlank()) {
            throw new IllegalArgumentException("targetCardKey must not be blank.");
        }
        if (actorRole == null || actorRole.isBlank()) {
            throw new IllegalArgumentException("actorRole must not be blank.");
        }
        if (formattedFourLineComment == null || formattedFourLineComment.isBlank()) {
            throw new IllegalArgumentException("formattedFourLineComment must not be blank.");
        }
        if (doneTransitionsAttempted != 0) {
            throw new IllegalArgumentException("Standup updates must never attempt Done column transitions.");
        }
    }
}
