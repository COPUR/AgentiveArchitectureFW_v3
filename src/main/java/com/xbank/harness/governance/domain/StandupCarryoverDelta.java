package com.xbank.harness.governance.domain;

import java.util.List;

/**
 * Immutable cross-day standup carryover delta comparing a previous standup session
 * against the current standup session under [OPS-RULES] (zero Done transitions,
 * missing actors flagged with explicit {@code bulunamadı} marker).
 */
public record StandupCarryoverDelta(
        String previousDate,
        String currentDate,
        List<String> continuedWipCards,
        List<String> newlyActiveWipCards,
        List<String> missingActors,
        String missingActorStatusMarker,
        int doneTransitionsAttempted
) {

    public StandupCarryoverDelta {
        if (previousDate == null || previousDate.isBlank()) {
            throw new IllegalArgumentException("previousDate must not be blank.");
        }
        if (currentDate == null || currentDate.isBlank()) {
            throw new IllegalArgumentException("currentDate must not be blank.");
        }
        if (!"bulunamadı".equals(missingActorStatusMarker)) {
            throw new IllegalArgumentException("missingActorStatusMarker must be 'bulunamadı' per [OPS-RULES].");
        }
        if (doneTransitionsAttempted != 0) {
            throw new IllegalArgumentException("doneTransitionsAttempted must be 0 per [OPS-RULES].");
        }
        previousDate = previousDate.trim();
        currentDate = currentDate.trim();
        continuedWipCards = List.copyOf(continuedWipCards == null ? List.of() : continuedWipCards);
        newlyActiveWipCards = List.copyOf(newlyActiveWipCards == null ? List.of() : newlyActiveWipCards);
        missingActors = List.copyOf(missingActors == null ? List.of() : missingActors);
    }
}
