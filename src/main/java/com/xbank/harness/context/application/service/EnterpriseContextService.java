package com.xbank.harness.context.application.service;

import com.xbank.harness.context.application.port.in.AssembleContextProfileCommand;
import com.xbank.harness.context.application.port.in.EnterpriseContextUseCase;
import com.xbank.harness.context.domain.ContextClassification;
import com.xbank.harness.context.domain.ContextContract;
import com.xbank.harness.context.domain.ContextDomain;
import com.xbank.harness.context.domain.ContextEvidencePack;
import com.xbank.harness.context.domain.ContextPolicyDecision;
import com.xbank.harness.context.domain.ContextProfile;
import com.xbank.harness.context.domain.ContextRequirement;
import com.xbank.harness.context.domain.TrustScore;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

@Service
public class EnterpriseContextService implements EnterpriseContextUseCase {

    private static final TrustScore DEFAULT_MINIMUM_TRUST_SCORE =
            new TrustScore(0.70d, "Default ECA minimum trust threshold.");

    private final Clock clock;

    public EnterpriseContextService() {
        this(Clock.systemUTC());
    }

    public EnterpriseContextService(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "Clock cannot be null.");
    }

    @Override
    public ContextProfile assembleContextProfile(AssembleContextProfileCommand command) {
        Objects.requireNonNull(command, "Assemble context profile command cannot be null.");
        Instant assembledAt = clock.instant();
        List<ContextRequirement> orderedRequirements = orderRequirements(command);
        ContextContract contract = buildContract(command, orderedRequirements);
        ContextEvidencePack evidencePack = buildEvidencePack(command.profileId(), orderedRequirements, contract, assembledAt);

        return new ContextProfile(
                command.profileId(),
                command.businessIntent(),
                orderedRequirements,
                contract,
                evidencePack,
                evidencePack.overallDecision(),
                assembledAt
        );
    }

    private List<ContextRequirement> orderRequirements(AssembleContextProfileCommand command) {
        List<ContextRequirement> orderedRequirements = new ArrayList<>(command.requirements());
        if (orderedRequirements.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("Context requirements cannot contain null entries.");
        }
        orderedRequirements.forEach(requirement -> {
            if (!command.businessIntent().equals(requirement.businessIntent())) {
                throw new IllegalArgumentException("All context requirements must match the requested business intent.");
            }
        });
        orderedRequirements.sort(Comparator
                .comparing(ContextRequirement::contextDomain)
                .thenComparing(ContextRequirement::contextRequirementId));
        return List.copyOf(orderedRequirements);
    }

    private ContextContract buildContract(
            AssembleContextProfileCommand command,
            List<ContextRequirement> requirements
    ) {
        Set<ContextDomain> domains = requirements.stream()
                .map(ContextRequirement::contextDomain)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Set<String> sourceSystems = sortedSet(requirements.stream()
                .map(requirement -> requirement.source().sourceSystem())
                .collect(Collectors.toSet()));
        Set<String> owners = sortedSet(requirements.stream()
                .map(ContextRequirement::authoritativeOwner)
                .collect(Collectors.toSet()));
        Set<String> consumers = sortedSet(requirements.stream()
                .flatMap(requirement -> requirement.allowedConsumers().stream())
                .collect(Collectors.toSet()));
        Set<String> usagePolicies = sortedSet(requirements.stream()
                .flatMap(requirement -> requirement.usagePolicies().stream())
                .collect(Collectors.toSet()));
        ContextClassification maximumClassification = ContextClassification.mostSensitive(requirements.stream()
                .map(ContextRequirement::classification)
                .toList());
        boolean hitlRequired = requirements.stream().anyMatch(ContextRequirement::requiresHumanApproval);

        return new ContextContract(
                command.profileId() + "-contract",
                command.businessIntent(),
                domains,
                sourceSystems,
                owners,
                maximumClassification,
                DEFAULT_MINIMUM_TRUST_SCORE,
                consumers,
                usagePolicies,
                hitlRequired
        );
    }

    private ContextEvidencePack buildEvidencePack(
            String profileId,
            List<ContextRequirement> requirements,
            ContextContract contract,
            Instant assembledAt
    ) {
        List<String> provenanceReferences = requirements.stream()
                .map(ContextRequirement::provenance)
                .distinct()
                .sorted()
                .toList();
        List<String> sourceLinks = requirements.stream()
                .map(requirement -> requirement.source().sourceUri())
                .distinct()
                .sorted()
                .toList();
        Map<String, ContextPolicyDecision> decisions = new LinkedHashMap<>();
        requirements.forEach(requirement -> decisions.put(
                requirement.contextRequirementId(),
                decideRequirement(requirement, contract, assembledAt)
        ));
        Map<String, String> metrics = new LinkedHashMap<>();
        metrics.put("requirementCount", Integer.toString(requirements.size()));
        metrics.put("coveredDomainCount", Integer.toString(contract.contextDomains().size()));
        metrics.put("sourceCount", Integer.toString(contract.allowedSourceSystems().size()));
        metrics.put("maximumClassification", contract.maximumClassification().name());

        return new ContextEvidencePack(
                profileId + "-evidence",
                profileId,
                provenanceReferences,
                List.of(),
                sourceLinks,
                metrics,
                decisions,
                assembledAt
        );
    }

    private ContextPolicyDecision decideRequirement(
            ContextRequirement requirement,
            ContextContract contract,
            Instant assembledAt
    ) {
        if (!requirement.isValidAt(assembledAt)) {
            return ContextPolicyDecision.DENY;
        }
        if (!requirement.isFreshAt(assembledAt)) {
            return ContextPolicyDecision.QUARANTINE;
        }
        return contract.decide(requirement);
    }

    private static Set<String> sortedSet(Set<String> values) {
        return new LinkedHashSet<>(new TreeSet<>(values));
    }
}
