package com.xbank.harness.context.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

public record ContextProfile(
        String profileId,
        String profileVersion,
        String businessIntent,
        String memoryScope,
        String correlationId,
        List<ContextRequirement> requirements,
        ContextContract contract,
        ContextEvidencePack evidencePack,
        ContextPolicyDecision policyDecision,
        Map<String, String> exclusionLedger,
        List<String> revalidationActions,
        List<ContextHitlApproval> hitlApprovals,
        Instant assembledAt
) {

    public ContextProfile {
        profileId = requireNonBlank(profileId, "Profile id cannot be blank.");
        profileVersion = requireNonBlank(profileVersion, "Profile version cannot be blank.");
        businessIntent = requireNonBlank(businessIntent, "Business intent cannot be blank.");
        memoryScope = requireNonBlank(memoryScope, "Memory scope cannot be blank.");
        correlationId = requireNonBlank(correlationId, "Correlation id cannot be blank.");
        requirements = copyList(requirements, "Context requirements cannot be null.");
        contract = Objects.requireNonNull(contract, "Context contract cannot be null.");
        evidencePack = Objects.requireNonNull(evidencePack, "Context evidence pack cannot be null.");
        policyDecision = Objects.requireNonNull(policyDecision, "Context policy decision cannot be null.");
        exclusionLedger = copyMap(exclusionLedger, "Exclusion ledger cannot be null.");
        revalidationActions = copyList(revalidationActions, "Revalidation actions cannot be null.");
        hitlApprovals = copyList(hitlApprovals, "HITL approvals cannot be null.");
        assembledAt = Objects.requireNonNull(assembledAt, "Assembly timestamp cannot be null.");
    }

    public boolean requiresHumanApproval() {
        return policyDecision.requiresHumanApproval() || contract.hitlRequired();
    }

    public boolean hasApprovedHitlQuorum() {
        if (!requiresHumanApproval()) {
            return true;
        }
        return !hitlApprovals.isEmpty()
                && hitlApprovals.stream().noneMatch(a -> !a.approved())
                && hitlApprovals.stream().anyMatch(ContextHitlApproval::approved);
    }

    public boolean hasRejectedHitl() {
        return hitlApprovals.stream().anyMatch(a -> !a.approved());
    }

    public boolean isCurrentAt(Instant evaluationTime) {
        Objects.requireNonNull(evaluationTime, "Evaluation time cannot be null.");
        if (!revalidationActions.isEmpty()) {
            return false;
        }
        return requirements.stream()
                .filter(ContextRequirement::mandatory)
                .allMatch(r -> r.isValidAt(evaluationTime) && r.isFreshAt(evaluationTime));
    }

    public Set<ContextDomain> coveredDomains() {
        return requirements.stream()
                .map(ContextRequirement::contextDomain)
                .collect(Collectors.collectingAndThen(
                        Collectors.toCollection(LinkedHashSet::new),
                        Collections::unmodifiableSet
                ));
    }

    private static <T> List<T> copyList(List<T> values, String message) {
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
