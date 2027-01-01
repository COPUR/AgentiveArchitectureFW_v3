package com.xbank.harness.governance.domain;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Immutable roster reconciliation and blocker audit report for a governed daily standup session
 * (e.g. {@code 2026-12-15 -> XBF-32}) under [OPS-RULES]:
 * <ul>
 *   <li>Unresponsive expected actors are explicitly tagged with {@code bulunamadı}.</li>
 *   <li>Active blockers (Line 4 values other than {@code yok} / {@code bulunamadı}) are surfaced per card.</li>
 *   <li>Done column transitions remain strictly {@code 0}.</li>
 * </ul>
 */
public record StandupRosterAuditReport(
        String standupDate,
        String standupCardKey,
        List<String> reportedActors,
        List<String> missingActors,
        String missingEvidenceMarker,
        List<String> idleSquadsOnStandupCard,
        List<String> carriedOverWipCards,
        Map<String, String> activeBlockersByCard,
        int doneTransitionsAttempted
) {

    public StandupRosterAuditReport {
        if (standupDate == null || standupDate.isBlank()) {
            throw new IllegalArgumentException("standupDate must not be blank.");
        }
        if (standupCardKey == null || standupCardKey.isBlank()) {
            throw new IllegalArgumentException("standupCardKey must not be blank.");
        }
        if (!"bulunamadı".equals(missingEvidenceMarker)) {
            throw new IllegalArgumentException("missingEvidenceMarker must be 'bulunamadı' per [OPS-RULES].");
        }
        if (doneTransitionsAttempted != 0) {
            throw new IllegalArgumentException("doneTransitionsAttempted must be 0 per [OPS-RULES].");
        }
        standupDate = standupDate.trim();
        standupCardKey = standupCardKey.trim();
        reportedActors = List.copyOf(reportedActors == null ? List.of() : reportedActors);
        missingActors = List.copyOf(missingActors == null ? List.of() : missingActors);
        idleSquadsOnStandupCard = List.copyOf(idleSquadsOnStandupCard == null ? List.of() : idleSquadsOnStandupCard);
        carriedOverWipCards = List.copyOf(carriedOverWipCards == null ? List.of() : carriedOverWipCards);
        activeBlockersByCard = Collections.unmodifiableMap(
                new TreeMap<>(activeBlockersByCard == null ? Map.of() : activeBlockersByCard)
        );
    }

    public String renderMarkdownReport() {
        StringBuilder sb = new StringBuilder();
        sb.append("# Status Standup Roster Audit — ").append(standupDate)
                .append(" (").append(standupCardKey).append(")\n\n");
        sb.append("- **Done transitions**: 0\n");
        sb.append("- **Reported actors**: ")
                .append(reportedActors.isEmpty() ? missingEvidenceMarker : String.join(", ", reportedActors))
                .append("\n");
        sb.append("- **Missing actors**: ")
                .append(missingActors.isEmpty()
                        ? "None"
                        : String.join(", ", missingActors) + " (" + missingEvidenceMarker + ")")
                .append("\n");
        sb.append("- **Idle squads on ").append(standupCardKey).append("**: ")
                .append(idleSquadsOnStandupCard.isEmpty() ? "None" : String.join(", ", idleSquadsOnStandupCard))
                .append("\n");
        sb.append("- **Carried-over WIP cards**: ")
                .append(carriedOverWipCards.isEmpty() ? "None" : String.join(", ", carriedOverWipCards))
                .append("\n\n");
        sb.append("Done transitions: 0\n\n");
        sb.append("## Active Blockers\n");
        if (activeBlockersByCard.isEmpty()) {
            sb.append("- None\n");
        } else {
            for (Map.Entry<String, String> entry : activeBlockersByCard.entrySet()) {
                sb.append("- ").append(entry.getKey()).append(": ").append(entry.getValue()).append("\n");
            }
        }
        return sb.toString();
    }
}
