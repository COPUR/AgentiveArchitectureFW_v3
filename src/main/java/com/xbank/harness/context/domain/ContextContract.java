package com.xbank.harness.context.domain;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

public record ContextContract(
        String contextContractId,
        String businessIntent,
        Set<ContextDomain> contextDomains,
        Set<String> allowedSourceSystems,
        Set<String> authoritativeOwners,
        ContextClassification maximumClassification,
        TrustScore minimumTrustScore,
        Set<String> allowedConsumers,
        Set<String> usagePolicies,
        boolean hitlRequired
) {

    public ContextContract {
        contextContractId = requireNonBlank(contextContractId, "Context contract id cannot be blank.");
        businessIntent = requireNonBlank(businessIntent, "Business intent cannot be blank.");
        contextDomains = copySet(contextDomains, "Context domains cannot be null.");
        allowedSourceSystems = copySet(allowedSourceSystems, "Allowed source systems cannot be null.");
        authoritativeOwners = copySet(authoritativeOwners, "Authoritative owners cannot be null.");
        maximumClassification = Objects.requireNonNull(maximumClassification, "Maximum classification cannot be null.");
        minimumTrustScore = Objects.requireNonNull(minimumTrustScore, "Minimum trust score cannot be null.");
        allowedConsumers = copySet(allowedConsumers, "Allowed consumers cannot be null.");
        usagePolicies = copySet(usagePolicies, "Usage policies cannot be null.");
    }

    public ContextPolicyDecision decide(ContextRequirement requirement) {
        Objects.requireNonNull(requirement, "Context requirement cannot be null.");
        if (!businessIntent.equals(requirement.businessIntent())) {
            return ContextPolicyDecision.DENY;
        }
        if (!contextDomains.contains(requirement.contextDomain())) {
            return ContextPolicyDecision.DENY;
        }
        if (!allowedSourceSystems.contains(requirement.source().sourceSystem())) {
            return ContextPolicyDecision.DENY;
        }
        if (!requirement.classification().isAtMost(maximumClassification)) {
            return ContextPolicyDecision.DENY;
        }
        if (!requirement.trustScore().meets(minimumTrustScore)) {
            return ContextPolicyDecision.QUARANTINE;
        }
        if (hitlRequired || requirement.requiresHumanApproval()) {
            return ContextPolicyDecision.ALLOW_WITH_HITL;
        }
        return ContextPolicyDecision.ALLOW;
    }

    private static <T> Set<T> copySet(Set<T> values, String message) {
        Objects.requireNonNull(values, message);
        return Collections.unmodifiableSet(new LinkedHashSet<>(values));
    }

    private static String requireNonBlank(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value;
    }
}
