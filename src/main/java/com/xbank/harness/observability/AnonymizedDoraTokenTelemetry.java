package com.xbank.harness.observability;

import com.xbank.harness.security.PiiMaskerFilter;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Anonymized DORA and token telemetry aggregator (DEBT-XBF-D343F3B7).
 * Keyed strictly by logical role and card key; scrubs PII and host paths before retention.
 */
@Component
public class AnonymizedDoraTokenTelemetry {

    private static final Pattern LOGICAL_ROLE_PATTERN = Pattern.compile("^[a-z][a-z0-9_-]{1,31}$");
    private static final Pattern HOST_PATH_PATTERN = Pattern.compile(
            "(?:/(?:home|Users|opt|var|etc|tmp|private|root)/[^\\s'\"`)]+)|(?:~/[^\\s'\"`)]+)");

    public record TelemetryEntry(
            String cardKey,
            String actorRole,
            boolean deployed,
            long leadTimeSeconds,
            boolean changeFailed,
            long recoveryTimeSeconds,
            long inputTokens,
            long outputTokens,
            long thinkingTokens,
            double estimatedCostUsd,
            String note
    ) {
        public TelemetryEntry {
            if (cardKey == null || cardKey.isBlank()) {
                throw new IllegalArgumentException("cardKey must not be blank");
            }
            if (actorRole == null || !LOGICAL_ROLE_PATTERN.matcher(actorRole.trim()).matches()) {
                throw new IllegalArgumentException("actorRole must be an anonymized logical role (no PII/emails)");
            }
            if (leadTimeSeconds < 0 || recoveryTimeSeconds < 0) {
                throw new IllegalArgumentException("DORA durations must be non-negative");
            }
            if (inputTokens < 0 || outputTokens < 0 || thinkingTokens < 0) {
                throw new IllegalArgumentException("Token counts must be non-negative");
            }
            if (Double.isNaN(estimatedCostUsd) || Double.isInfinite(estimatedCostUsd) || estimatedCostUsd < 0.0) {
                throw new IllegalArgumentException("estimatedCostUsd must be finite and non-negative");
            }
            cardKey = cardKey.trim();
            actorRole = actorRole.trim();
            note = note == null ? "" : note;
        }

        public long totalTokens() {
            return inputTokens + outputTokens + thinkingTokens;
        }
    }

    public record TelemetrySummary(
            int deploymentCount,
            double meanLeadTimeSeconds,
            double changeFailureRate,
            double meanRecoveryTimeSeconds,
            long totalTokens,
            double totalCostUsd
    ) {
    }

    private final PiiMaskerFilter piiMaskerFilter;
    private final List<TelemetryEntry> entries = new ArrayList<>();

    public AnonymizedDoraTokenTelemetry(PiiMaskerFilter piiMaskerFilter) {
        this.piiMaskerFilter = piiMaskerFilter == null ? new PiiMaskerFilter() : piiMaskerFilter;
    }

    public void record(TelemetryEntry entry) {
        if (entry == null) {
            throw new IllegalArgumentException("TelemetryEntry must not be null");
        }
        String scrubbedNote = HOST_PATH_PATTERN.matcher(piiMaskerFilter.mask(entry.note())).replaceAll("[MASKED_PATH]");
        entries.add(new TelemetryEntry(
                entry.cardKey(),
                entry.actorRole(),
                entry.deployed(),
                entry.leadTimeSeconds(),
                entry.changeFailed(),
                entry.recoveryTimeSeconds(),
                entry.inputTokens(),
                entry.outputTokens(),
                entry.thinkingTokens(),
                entry.estimatedCostUsd(),
                scrubbedNote
        ));
    }

    public TelemetrySummary summarize() {
        int deployments = 0;
        long totalLeadTime = 0;
        int failedChanges = 0;
        long totalRecoveryTime = 0;
        long tokens = 0;
        double cost = 0.0;

        for (TelemetryEntry e : entries) {
            if (e.deployed()) {
                deployments++;
                totalLeadTime += e.leadTimeSeconds();
            }
            if (e.changeFailed()) {
                failedChanges++;
                totalRecoveryTime += e.recoveryTimeSeconds();
            }
            tokens += e.totalTokens();
            cost += e.estimatedCostUsd();
        }

        double meanLead = deployments == 0 ? 0.0 : (double) totalLeadTime / deployments;
        double cfr = deployments == 0 ? 0.0 : (double) failedChanges / deployments;
        double meanMttr = failedChanges == 0 ? 0.0 : (double) totalRecoveryTime / failedChanges;
        double roundedCost = Math.round(cost * 10000.0) / 10000.0;
        return new TelemetrySummary(deployments, meanLead, cfr, meanMttr, tokens, roundedCost);
    }

    public List<String> sanitizedNotes() {
        return Collections.unmodifiableList(entries.stream().map(TelemetryEntry::note).toList());
    }
}
