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
        String profileVersion,
        List<String> requirementIds,
        List<String> provenanceReferences,
        List<String> approvalReferences,
        List<String> sourceLinks,
        Map<String, String> runMetadata,
        Map<String, String> qualityMetrics,
        List<String> exceptions,
        Map<String, ContextPolicyDecision> policyDecisions,
        String correlationId,
        Instant assembledAt
) {

    public ContextEvidencePack {
        evidencePackId = requireNonBlank(evidencePackId, "Evidence pack id cannot be blank.");
        profileId = requireNonBlank(profileId, "Profile id cannot be blank.");
        profileVersion = requireNonBlank(profileVersion, "Profile version cannot be blank.");
        requirementIds = copyList(requirementIds, "Requirement ids cannot be null.");
        provenanceReferences = copyList(provenanceReferences, "Provenance references cannot be null.");
        approvalReferences = copyList(approvalReferences, "Approval references cannot be null.");
        sourceLinks = copyList(sourceLinks, "Source links cannot be null.");
        runMetadata = copyMap(runMetadata, "Run metadata cannot be null.");
        qualityMetrics = copyMap(qualityMetrics, "Quality metrics cannot be null.");
        exceptions = copyList(exceptions, "Exceptions cannot be null.");
        policyDecisions = copyMap(policyDecisions, "Policy decisions cannot be null.");
        correlationId = requireNonBlank(correlationId, "Correlation id cannot be blank.");
        assembledAt = Objects.requireNonNull(assembledAt, "Assembly timestamp cannot be null.");
    }

    public ContextPolicyDecision overallDecision() {
        return ContextPolicyDecision.combine(policyDecisions.values());
    }

    public boolean isCompleteForArtifact(boolean hitlRequired) {
        if (requirementIds.isEmpty() || provenanceReferences.isEmpty() || sourceLinks.isEmpty()) {
            return false;
        }
        if (policyDecisions.isEmpty() || qualityMetrics.isEmpty() || runMetadata.isEmpty()) {
            return false;
        }
        if (hitlRequired && approvalReferences.isEmpty()) {
            return false;
        }
        return overallDecision().permitsUse();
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
