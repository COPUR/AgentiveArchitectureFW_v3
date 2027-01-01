package com.xbank.harness.governance.domain;

import java.util.List;
import java.util.Map;

/**
 * Immutable read-only GitHub evidence verification audit for a governed tribe status standup
 * session (XBF-7: 2026-12-03 inaugural standup, non-closable standing card, UTC+3 audit stamp).
 */
public record StandupReadOnlyEvidenceAudit(
        String standupDate,
        String standupCardKey,
        String verificationTimezone,
        boolean readOnlyVerified,
        boolean standupCardClosable,
        int writeOperationsCount,
        int doneTransitionsAttempted,
        Map<String, String> verifiedEvidenceByActor,
        Map<String, String> unverifiedClaimsByActor,
        List<String> noWorkReportedActors,
        String missingEvidenceMarker
) {
    public StandupReadOnlyEvidenceAudit {
        if (standupDate == null || standupDate.isBlank()) {
            throw new IllegalArgumentException("standupDate must not be blank.");
        }
        if (standupCardKey == null || standupCardKey.isBlank()) {
            throw new IllegalArgumentException("standupCardKey must not be blank.");
        }
        if (verificationTimezone == null || verificationTimezone.isBlank()) {
            throw new IllegalArgumentException("verificationTimezone must not be blank.");
        }
        if (!readOnlyVerified) {
            throw new IllegalArgumentException("Read-only gh verification must be true.");
        }
        if (standupCardClosable) {
            throw new IllegalArgumentException("Standing tribe status card must never be closable.");
        }
        if (writeOperationsCount != 0) {
            throw new IllegalArgumentException("writeOperationsCount must remain 0 during read-only gh audit.");
        }
        if (doneTransitionsAttempted != 0) {
            throw new IllegalArgumentException("doneTransitionsAttempted must remain 0 under [OPS-RULES].");
        }
        if (!"bulunamadı".equals(missingEvidenceMarker)) {
            throw new IllegalArgumentException("missingEvidenceMarker must be 'bulunamadı'.");
        }
        standupDate = standupDate.trim();
        standupCardKey = standupCardKey.trim();
        verificationTimezone = verificationTimezone.trim();
        verifiedEvidenceByActor = verifiedEvidenceByActor == null ? Map.of() : Map.copyOf(verifiedEvidenceByActor);
        unverifiedClaimsByActor = unverifiedClaimsByActor == null ? Map.of() : Map.copyOf(unverifiedClaimsByActor);
        noWorkReportedActors = noWorkReportedActors == null ? List.of() : List.copyOf(noWorkReportedActors);
    }

    public String renderMarkdownAudit() {
        StringBuilder sb = new StringBuilder();
        sb.append("# Read-Only GitHub Evidence Audit (").append(standupDate)
                .append(" / ").append(standupCardKey)
                .append(" / ").append(verificationTimezone).append(")\n");
        sb.append("- Read-only gh verified: ").append(readOnlyVerified).append("\n");
        sb.append("- Card closable: ").append(standupCardClosable).append("\n");
        sb.append("- Write operations: ").append(writeOperationsCount).append("\n");
        sb.append("- Done transitions: ").append(doneTransitionsAttempted).append("\n");
        sb.append("- Verified PR+SHA evidence:\n");
        if (verifiedEvidenceByActor.isEmpty()) {
            sb.append("  - None\n");
        } else {
            verifiedEvidenceByActor.forEach((actor, ev) ->
                    sb.append("  - ").append(actor).append(": ").append(ev).append("\n"));
        }
        sb.append("- Unverified claims (").append(missingEvidenceMarker).append("):\n");
        if (unverifiedClaimsByActor.isEmpty()) {
            sb.append("  - None\n");
        } else {
            unverifiedClaimsByActor.forEach((actor, marker) ->
                    sb.append("  - ").append(actor).append(": ").append(marker).append("\n"));
        }
        sb.append("- No work reported (yok):\n");
        if (noWorkReportedActors.isEmpty()) {
            sb.append("  - None\n");
        } else {
            for (String actor : noWorkReportedActors) {
                sb.append("  - ").append(actor).append("\n");
            }
        }
        return sb.toString();
    }
}
