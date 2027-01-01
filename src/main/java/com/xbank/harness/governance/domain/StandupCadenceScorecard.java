package com.xbank.harness.governance.domain;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Immutable cadence-wide governance scorecard across a chronological window of
 * Agentive Enterprise Architecture status standup sessions (XBF-36).
 */
public record StandupCadenceScorecard(
        String fromDate,
        String toDate,
        int sessionCount,
        List<String> sessionCardKeys,
        int totalRepliesRecorded,
        int wipRoutedReplies,
        int idleSquadReplies,
        int verifiedEvidenceReplies,
        int missingEvidenceReplies,
        Map<String, Integer> chronicBlockersByCard,
        List<String> unresponsiveExpectedActors,
        String missingEvidenceMarker,
        int doneTransitionsAttempted
) {

    public StandupCadenceScorecard {
        if (fromDate == null || fromDate.isBlank()) {
            throw new IllegalArgumentException("fromDate must not be blank.");
        }
        if (toDate == null || toDate.isBlank()) {
            throw new IllegalArgumentException("toDate must not be blank.");
        }
        fromDate = fromDate.trim();
        toDate = toDate.trim();
        LocalDate start = LocalDate.parse(fromDate);
        LocalDate end = LocalDate.parse(toDate);
        if (end.isBefore(start)) {
            throw new IllegalArgumentException("toDate must not precede fromDate.");
        }

        sessionCardKeys = sessionCardKeys == null ? List.of() : List.copyOf(sessionCardKeys);
        if (sessionCount < 0 || sessionCount != sessionCardKeys.size()) {
            throw new IllegalArgumentException("sessionCount must equal sessionCardKeys.size().");
        }
        if (totalRepliesRecorded < 0 || wipRoutedReplies < 0 || idleSquadReplies < 0) {
            throw new IllegalArgumentException("Reply tallies must be non-negative.");
        }
        if (wipRoutedReplies + idleSquadReplies != totalRepliesRecorded) {
            throw new IllegalArgumentException("wipRoutedReplies + idleSquadReplies must equal totalRepliesRecorded.");
        }
        if (verifiedEvidenceReplies < 0 || missingEvidenceReplies < 0) {
            throw new IllegalArgumentException("Evidence tallies must be non-negative.");
        }
        if (verifiedEvidenceReplies + missingEvidenceReplies != totalRepliesRecorded) {
            throw new IllegalArgumentException("verifiedEvidenceReplies + missingEvidenceReplies must equal totalRepliesRecorded.");
        }
        if (!"bulunamadı".equals(missingEvidenceMarker)) {
            throw new IllegalArgumentException("missingEvidenceMarker must be 'bulunamadı' per [OPS-RULES].");
        }
        if (doneTransitionsAttempted != 0) {
            throw new IllegalArgumentException("doneTransitionsAttempted must be 0 per [OPS-RULES].");
        }

        chronicBlockersByCard = chronicBlockersByCard == null
                ? Map.of()
                : Collections.unmodifiableMap(new TreeMap<>(chronicBlockersByCard));
        unresponsiveExpectedActors = unresponsiveExpectedActors == null
                ? List.of()
                : List.copyOf(unresponsiveExpectedActors);
    }

    public String renderMarkdownScorecard() {
        StringBuilder sb = new StringBuilder();
        sb.append("# Standup Cadence Scorecard (").append(fromDate).append(" .. ").append(toDate).append(")\n");
        sb.append("- Sessions (").append(sessionCount).append("): ")
                .append(sessionCardKeys.isEmpty() ? "None" : String.join(", ", sessionCardKeys)).append('\n');
        sb.append("- Replies: total=").append(totalRepliesRecorded)
                .append(", wip=").append(wipRoutedReplies)
                .append(", idle=").append(idleSquadReplies).append('\n');
        sb.append("- Evidence: verified=").append(verifiedEvidenceReplies)
                .append(", missing=").append(missingEvidenceReplies)
                .append(" (marker: ").append(missingEvidenceMarker).append(")\n");
        sb.append("- Chronic blockers (>= 2 sessions): ");
        if (chronicBlockersByCard.isEmpty()) {
            sb.append("None\n");
        } else {
            sb.append('\n');
            for (Map.Entry<String, Integer> entry : chronicBlockersByCard.entrySet()) {
                sb.append("  - ").append(entry.getKey()).append(": ").append(entry.getValue()).append(" sessions\n");
            }
        }
        sb.append("- Unresponsive expected actors (").append(missingEvidenceMarker).append("): ");
        if (unresponsiveExpectedActors.isEmpty()) {
            sb.append("None\n");
        } else {
            sb.append(String.join(", ", unresponsiveExpectedActors)).append('\n');
        }
        sb.append("- Done transitions: ").append(doneTransitionsAttempted).append('\n');
        return sb.toString();
    }
}
