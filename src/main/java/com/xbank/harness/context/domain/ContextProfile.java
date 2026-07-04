package com.xbank.harness.context.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

public record ContextProfile(
        String profileId,
        String businessIntent,
        List<ContextRequirement> requirements,
        ContextContract contract,
        ContextEvidencePack evidencePack,
        ContextPolicyDecision policyDecision,
        Instant assembledAt
) {

    public ContextProfile {
        profileId = requireNonBlank(profileId, "Profile id cannot be blank.");
        businessIntent = requireNonBlank(businessIntent, "Business intent cannot be blank.");
        requirements = copyList(requirements, "Context requirements cannot be null.");
        contract = Objects.requireNonNull(contract, "Context contract cannot be null.");
        evidencePack = Objects.requireNonNull(evidencePack, "Context evidence pack cannot be null.");
        policyDecision = Objects.requireNonNull(policyDecision, "Context policy decision cannot be null.");
        assembledAt = Objects.requireNonNull(assembledAt, "Assembly timestamp cannot be null.");
    }

    public boolean requiresHumanApproval() {
        return policyDecision.requiresHumanApproval() || contract.hitlRequired();
    }

    public Set<ContextDomain> coveredDomains() {
        return requirements.stream()
                .map(ContextRequirement::contextDomain)
                .collect(Collectors.collectingAndThen(
                        Collectors.toCollection(LinkedHashSet::new),
                        Collections::unmodifiableSet
                ));
    }

    private static List<ContextRequirement> copyList(List<ContextRequirement> values, String message) {
        Objects.requireNonNull(values, message);
        return Collections.unmodifiableList(new ArrayList<>(values));
    }

    private static String requireNonBlank(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value;
    }
}
