package com.xbank.harness.context.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

public record ContextRequirement(
        String contextRequirementId,
        String businessIntent,
        ContextDomain contextDomain,
        ContextSource source,
        String authoritativeOwner,
        ContextClassification classification,
        Instant validFrom,
        Instant validUntil,
        Duration freshnessSlo,
        TrustScore trustScore,
        Set<String> semanticTags,
        String provenance,
        Set<String> allowedConsumers,
        Set<String> usagePolicies,
        boolean hitlRequired
) {

    public ContextRequirement {
        contextRequirementId = requireNonBlank(contextRequirementId, "Context requirement id cannot be blank.");
        businessIntent = requireNonBlank(businessIntent, "Business intent cannot be blank.");
        contextDomain = Objects.requireNonNull(contextDomain, "Context domain cannot be null.");
        source = Objects.requireNonNull(source, "Context source cannot be null.");
        authoritativeOwner = requireNonBlank(authoritativeOwner, "Authoritative owner cannot be blank.");
        classification = Objects.requireNonNull(classification, "Context classification cannot be null.");
        validFrom = Objects.requireNonNull(validFrom, "Valid-from timestamp cannot be null.");
        validUntil = Objects.requireNonNull(validUntil, "Valid-until timestamp cannot be null.");
        freshnessSlo = Objects.requireNonNull(freshnessSlo, "Freshness SLO cannot be null.");
        trustScore = Objects.requireNonNull(trustScore, "Trust score cannot be null.");
        semanticTags = copySet(semanticTags, "Semantic tags cannot be null.");
        provenance = requireNonBlank(provenance, "Provenance cannot be blank.");
        allowedConsumers = copySet(allowedConsumers, "Allowed consumers cannot be null.");
        usagePolicies = copySet(usagePolicies, "Usage policies cannot be null.");

        if (!validUntil.isAfter(validFrom)) {
            throw new IllegalArgumentException("Valid-until timestamp must be after valid-from timestamp.");
        }
        if (freshnessSlo.isZero() || freshnessSlo.isNegative()) {
            throw new IllegalArgumentException("Freshness SLO must be positive.");
        }
    }

    public boolean isValidAt(Instant instant) {
        Objects.requireNonNull(instant, "Validation timestamp cannot be null.");
        return !instant.isBefore(validFrom) && !instant.isAfter(validUntil);
    }

    public boolean isFreshAt(Instant instant) {
        Objects.requireNonNull(instant, "Freshness timestamp cannot be null.");
        return !source.retrievedAt().plus(freshnessSlo).isBefore(instant);
    }

    public boolean requiresHumanApproval() {
        return hitlRequired || classification.requiresHumanApproval();
    }

    private static Set<String> copySet(Set<String> values, String message) {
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
