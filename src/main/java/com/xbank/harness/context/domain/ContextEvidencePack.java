package com.xbank.harness.context.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public record ContextEvidencePack(
        String evidencePackId,
        String profileId,
        List<String> provenanceReferences,
        List<String> approvalReferences,
        List<String> sourceLinks,
        Map<String, String> metrics,
        Map<String, ContextPolicyDecision> policyDecisions,
        Instant assembledAt
) {

    public ContextEvidencePack {
        evidencePackId = requireNonBlank(evidencePackId, "Evidence pack id cannot be blank.");
        profileId = requireNonBlank(profileId, "Profile id cannot be blank.");
        provenanceReferences = copyList(provenanceReferences, "Provenance references cannot be null.");
        approvalReferences = copyList(approvalReferences, "Approval references cannot be null.");
        sourceLinks = copyList(sourceLinks, "Source links cannot be null.");
        metrics = copyMap(metrics, "Metrics cannot be null.");
        policyDecisions = copyMap(policyDecisions, "Policy decisions cannot be null.");
        assembledAt = Objects.requireNonNull(assembledAt, "Assembly timestamp cannot be null.");
    }

    public ContextPolicyDecision overallDecision() {
        return ContextPolicyDecision.combine(policyDecisions.values());
    }

    private static List<String> copyList(List<String> values, String message) {
        Objects.requireNonNull(values, message);
        return Collections.unmodifiableList(new ArrayList<>(values));
    }

    private static <V> Map<String, V> copyMap(Map<String, V> values, String message) {
        Objects.requireNonNull(values, message);
        return Collections.unmodifiableMap(new LinkedHashMap<>(values));
    }

    private static String requireNonBlank(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value;
    }
}
