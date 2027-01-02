package com.xbank.harness.governance.domain;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Immutable year-end status standup closeout and next-year rollover handover
 * with anonymized DORA and token telemetry totals (XBF-38 / DEBT-XBF-D343F3B7).
 */
public record StandupYearEndHandover(
        String fromDate,
        String closingDate,
        String closingCardKey,
        int targetRolloverYear,
        int sessionCount,
        List<String> sessionCardKeys,
        List<String> carriedOverWipCards,
        Map<String, String> unresolvedBlockersByCard,
        List<String> silentExpectedActors,
        String missingEvidenceMarker,
        int doneTransitionsAttempted,
        boolean decisionFabricationAllowed,
        boolean closingCardClosable,
        int doraDeploymentCount,
        long doraTotalTokens,
        double doraTotalCostUsd
) {

    public StandupYearEndHandover {
        if (fromDate == null || fromDate.isBlank()) {
            throw new IllegalArgumentException("fromDate must not be blank.");
        }
        if (closingDate == null || closingDate.isBlank()) {
            throw new IllegalArgumentException("closingDate must not be blank.");
        }
        if (closingCardKey == null || closingCardKey.isBlank()) {
            throw new IllegalArgumentException("closingCardKey must not be blank.");
        }
        fromDate = fromDate.trim();
        closingDate = closingDate.trim();
        closingCardKey = closingCardKey.trim();

        LocalDate start = LocalDate.parse(fromDate);
        LocalDate end = LocalDate.parse(closingDate);
        if (end.isBefore(start)) {
            throw new IllegalArgumentException("closingDate must not precede fromDate.");
        }
        if (targetRolloverYear <= end.getYear()) {
            throw new IllegalArgumentException("targetRolloverYear must be strictly greater than closingDate year.");
        }

        sessionCardKeys = sessionCardKeys == null ? List.of() : List.copyOf(sessionCardKeys);
        if (sessionCount < 0 || sessionCount != sessionCardKeys.size()) {
            throw new IllegalArgumentException("sessionCount must equal sessionCardKeys.size().");
        }
        if (!"bulunamadı".equals(missingEvidenceMarker)) {
            throw new IllegalArgumentException("missingEvidenceMarker must be 'bulunamadı' per [OPS-RULES].");
        }
        if (doneTransitionsAttempted != 0) {
            throw new IllegalArgumentException("doneTransitionsAttempted must be 0 per [OPS-RULES].");
        }
        if (decisionFabricationAllowed) {
            throw new IllegalArgumentException("decisionFabricationAllowed must be false per [OPS-RULES].");
        }
        if (closingCardClosable) {
            throw new IllegalArgumentException("closingCardClosable must be false for standing standup cards.");
        }
        if (doraDeploymentCount < 0 || doraTotalTokens < 0L) {
            throw new IllegalArgumentException("DORA deployment and token counts must be non-negative.");
        }
        if (Double.isNaN(doraTotalCostUsd) || Double.isInfinite(doraTotalCostUsd) || doraTotalCostUsd < 0.0) {
            throw new IllegalArgumentException("doraTotalCostUsd must be finite and non-negative.");
        }

        carriedOverWipCards = carriedOverWipCards == null ? List.of() : List.copyOf(carriedOverWipCards);
        unresolvedBlockersByCard = unresolvedBlockersByCard == null
                ? Map.of()
                : Collections.unmodifiableMap(new TreeMap<>(unresolvedBlockersByCard));
        silentExpectedActors = silentExpectedActors == null ? List.of() : List.copyOf(silentExpectedActors);
    }

    public String renderMarkdownHandover() {
        StringBuilder sb = new StringBuilder();
        sb.append("# Year-End Standup Rollover Handover (")
                .append(fromDate).append(" .. ").append(closingDate)
                .append(" -> ").append(targetRolloverYear).append(")\n");
        sb.append("- Closing Card: ").append(closingCardKey)
                .append(" (closable=").append(closingCardClosable).append(")\n");
        sb.append("- Sessions (").append(sessionCount).append("): ")
                .append(sessionCardKeys.isEmpty() ? "None" : String.join(", ", sessionCardKeys)).append('\n');
        sb.append("- Carried-over WIP cards: ")
                .append(carriedOverWipCards.isEmpty() ? "None" : String.join(", ", carriedOverWipCards)).append('\n');
        sb.append("- Unresolved blockers: ");
        if (unresolvedBlockersByCard.isEmpty()) {
            sb.append("None\n");
        } else {
            sb.append('\n');
            for (Map.Entry<String, String> entry : unresolvedBlockersByCard.entrySet()) {
                sb.append("  - ").append(entry.getKey()).append(": ").append(entry.getValue()).append('\n');
            }
        }
        sb.append("- Silent expected actors (").append(missingEvidenceMarker).append("): ")
                .append(silentExpectedActors.isEmpty() ? "None" : String.join(", ", silentExpectedActors)).append('\n');
        sb.append("- Anonymized DORA/Token Telemetry: deployments=").append(doraDeploymentCount)
                .append(", totalTokens=").append(doraTotalTokens)
                .append(", totalCostUsd=").append(doraTotalCostUsd).append('\n');
        sb.append("- Done transitions: ").append(doneTransitionsAttempted)
                .append(" | decisionFabricationAllowed=").append(decisionFabricationAllowed).append('\n');
        return sb.toString();
    }
}
