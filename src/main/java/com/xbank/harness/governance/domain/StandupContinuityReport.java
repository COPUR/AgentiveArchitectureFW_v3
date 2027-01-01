package com.xbank.harness.governance.domain;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Immutable multi-session standup continuity and stale-WIP audit report across an ISO date window
 * (e.g. {@code 2026-12-15 -> 2026-12-25}, XBF-33) under [OPS-RULES]:
 * <ul>
 *   <li>Computes exact cadence gap days and flags WIP cards aged {@code >= staleWipThresholdDays}.</li>
 *   <li>Tracks verified GitHub PR+SHA evidence counts per actor and persistent blockers.</li>
 *   <li>Marks silent/unresponsive expected actors with explicit {@code bulunamadı}.</li>
 *   <li>Enforces zero Done column transitions ({@code doneTransitionsAttempted == 0}).</li>
 * </ul>
 */
public record StandupContinuityReport(
        String fromDate,
        String toDate,
        long cadenceGapDays,
        int staleWipThresholdDays,
        List<String> sessionCardKeys,
        List<String> staleWipCards,
        List<String> persistentBlockers,
        Map<String, Integer> verifiedPrCountByActor,
        List<String> unverifiedOrSilentActors,
        String missingEvidenceMarker,
        int doneTransitionsAttempted
) {

    public StandupContinuityReport {
        if (fromDate == null || fromDate.isBlank() || toDate == null || toDate.isBlank()) {
            throw new IllegalArgumentException("fromDate and toDate must not be blank.");
        }
        LocalDate start = parseIsoDate(fromDate, "fromDate");
        LocalDate end = parseIsoDate(toDate, "toDate");
        if (end.isBefore(start)) {
            throw new IllegalArgumentException("toDate must not precede fromDate.");
        }
        long expectedGap = ChronoUnit.DAYS.between(start, end);
        if (cadenceGapDays != expectedGap) {
            throw new IllegalArgumentException(
                    "cadenceGapDays must match exact day difference (" + expectedGap + "), got " + cadenceGapDays
            );
        }
        if (staleWipThresholdDays < 1) {
            throw new IllegalArgumentException("staleWipThresholdDays must be >= 1.");
        }
        if (!"bulunamadı".equals(missingEvidenceMarker)) {
            throw new IllegalArgumentException("missingEvidenceMarker must be 'bulunamadı' per [OPS-RULES].");
        }
        if (doneTransitionsAttempted != 0) {
            throw new IllegalArgumentException("doneTransitionsAttempted must be 0 per [OPS-RULES].");
        }
        fromDate = fromDate.trim();
        toDate = toDate.trim();
        sessionCardKeys = List.copyOf(sessionCardKeys == null ? List.of() : sessionCardKeys);
        staleWipCards = List.copyOf(staleWipCards == null ? List.of() : staleWipCards);
        persistentBlockers = List.copyOf(persistentBlockers == null ? List.of() : persistentBlockers);
        verifiedPrCountByActor = Collections.unmodifiableMap(
                new TreeMap<>(verifiedPrCountByActor == null ? Map.of() : verifiedPrCountByActor)
        );
        unverifiedOrSilentActors = List.copyOf(unverifiedOrSilentActors == null ? List.of() : unverifiedOrSilentActors);
    }

    private static LocalDate parseIsoDate(String raw, String field) {
        try {
            return LocalDate.parse(raw.trim());
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException(field + " must be ISO-8601 (YYYY-MM-DD): " + raw, ex);
        }
    }

    public String renderMarkdownSummary() {
        StringBuilder sb = new StringBuilder();
        sb.append("# Status Standup Continuity Report — ")
                .append(fromDate).append(" to ").append(toDate).append("\n\n");
        sb.append("- **Cadence gap**: ").append(cadenceGapDays).append(" day(s)\n");
        sb.append("- **Sessions covered**: ")
                .append(sessionCardKeys.isEmpty() ? "None" : String.join(", ", sessionCardKeys))
                .append("\n");
        sb.append("- **Stale WIP cards (>= ").append(staleWipThresholdDays).append(" days)**: ")
                .append(staleWipCards.isEmpty() ? "None" : String.join(", ", staleWipCards))
                .append("\n");
        sb.append("- **Silent actors**: ")
                .append(unverifiedOrSilentActors.isEmpty()
                        ? "None"
                        : String.join(", ", unverifiedOrSilentActors) + " (" + missingEvidenceMarker + ")")
                .append("\n");
        sb.append("- **Done transitions**: 0\n\n");
        sb.append("Done transitions: 0\n\n");
        sb.append("## Persistent Blockers\n");
        if (persistentBlockers.isEmpty()) {
            sb.append("- None\n");
        } else {
            for (String b : persistentBlockers) {
                sb.append("- ").append(b).append("\n");
            }
        }
        return sb.toString();
    }
}
