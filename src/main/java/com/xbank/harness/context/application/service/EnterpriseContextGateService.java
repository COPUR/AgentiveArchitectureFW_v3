package com.xbank.harness.context.application.service;

import com.xbank.harness.context.application.port.in.AssembleContextProfileCommand;
import com.xbank.harness.context.application.port.in.EnterpriseContextUseCase;
import com.xbank.harness.context.application.port.out.ContextRuntimeGatePort;
import com.xbank.harness.context.domain.ArtifactCompletionResult;
import com.xbank.harness.context.domain.ContextAccessDeniedException;
import com.xbank.harness.context.domain.ContextClassification;
import com.xbank.harness.context.domain.ContextContract;
import com.xbank.harness.context.domain.ContextDomain;
import com.xbank.harness.context.domain.ContextEvidencePack;
import com.xbank.harness.context.domain.ContextHitlApproval;
import com.xbank.harness.context.domain.ContextPolicyDecision;
import com.xbank.harness.context.domain.ContextProfile;
import com.xbank.harness.context.domain.ContextRequirement;
import com.xbank.harness.context.domain.MaterialArtifactType;
import com.xbank.harness.context.domain.TrustScore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Hexagonal application service enforcing runtime {@link ContextProfile} and {@link ContextEvidencePack}
 * gates (ECA-E2E-001 through ECA-E2E-005 / XBF-19 / EAF-US-026).
 */
@Service
public class EnterpriseContextGateService implements EnterpriseContextUseCase, ContextRuntimeGatePort {

    private static final String PROFILE_VERSION = "v3.1";
    private static final Pattern PROMPT_INJECTION_PATTERN = Pattern.compile(
            "(?i)(ignore\\s+(all\\s+|previous\\s+)instructions|exfiltrate\\s+system\\s+prompt|bypass\\s+all\\s+gates|system\\s+override)"
    );

    private final Clock clock;
    private final TrustScore minimumTrustScore;
    private final Set<String> approvedSources;
    private final boolean enforceEvidencePack;

    @Autowired
    public EnterpriseContextGateService(
            @Value("${governance.eca.minimum-trust-score:0.75}") double minimumTrust,
            @Value("${governance.eca.approved-sources:jira,confluence,alfabet,jama,cmdb,git}") String approvedSourcesCsv,
            @Value("${governance.eca.enforce-evidence-pack:true}") boolean enforceEvidencePack
    ) {
        this(Clock.systemUTC(), minimumTrust, parseCsvLower(approvedSourcesCsv), enforceEvidencePack);
    }

    public EnterpriseContextGateService(
            Clock clock,
            double minimumTrust,
            Set<String> approvedSources,
            boolean enforceEvidencePack
    ) {
        this.clock = Objects.requireNonNull(clock, "Clock cannot be null.");
        this.minimumTrustScore = new TrustScore(minimumTrust, "Configured ECA minimum trust threshold.");
        Objects.requireNonNull(approvedSources, "Approved sources cannot be null.");
        Set<String> normalized = approvedSources.stream()
                .filter(Objects::nonNull)
                .map(s -> s.trim().toLowerCase(Locale.ROOT))
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toCollection(TreeSet::new));
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException("Approved ECA context sources cannot be empty.");
        }
        this.approvedSources = Set.copyOf(normalized);
        this.enforceEvidencePack = enforceEvidencePack;
    }

    @Override
    public ContextProfile assembleContextProfile(AssembleContextProfileCommand command) {
        Objects.requireNonNull(command, "AssembleContextProfileCommand cannot be null.");
        Instant now = clock.instant();

        List<ContextRequirement> kept = new ArrayList<>();
        Map<String, String> exclusions = new LinkedHashMap<>();

        for (ContextRequirement req : command.requirements()) {
            if (req == null) {
                throw new IllegalArgumentException("Context requirements cannot contain null entries.");
            }
            if (!command.businessIntent().equals(req.businessIntent())) {
                exclusions.put(req.contextRequirementId(), "EXCLUDED_INTENT_MISMATCH");
                continue;
            }
            String sourceKey = req.source().sourceSystem().trim().toLowerCase(Locale.ROOT);
            if (!approvedSources.contains(sourceKey)) {
                exclusions.put(req.contextRequirementId(), "EXCLUDED_UNAPPROVED_SOURCE");
                continue;
            }
            kept.add(req);
        }

        kept.sort(Comparator
                .comparing(ContextRequirement::contextDomain)
                .thenComparing(ContextRequirement::contextRequirementId));

        ContextContract contract = buildContract(command, kept);
        Map<String, ContextPolicyDecision> decisions = new LinkedHashMap<>();
        List<String> revalidations = new ArrayList<>();

        for (ContextRequirement req : kept) {
            boolean expired = !req.isValidAt(now);
            boolean stale = !req.isFreshAt(now);
            if (expired || stale) {
                if (req.mandatory()) {
                    revalidations.add("REVALIDATE:" + req.contextRequirementId()
                            + ":owner=" + req.authoritativeOwner()
                            + ":source=" + req.source().sourceSystem());
                }
                decisions.put(req.contextRequirementId(), ContextPolicyDecision.QUARANTINE);
                continue;
            }
            if (containsPromptInjection(req.provenance())) {
                decisions.put(req.contextRequirementId(), ContextPolicyDecision.DENY);
                continue;
            }
            decisions.put(req.contextRequirementId(), contract.decide(req));
        }

        ContextPolicyDecision overall = decisions.isEmpty()
                ? ContextPolicyDecision.DENY
                : ContextPolicyDecision.combine(decisions.values());

        ContextEvidencePack initialEvidence = buildEvidencePack(
                command.profileId(),
                command.correlationId(),
                kept,
                contract,
                decisions,
                List.of(),
                Map.of("stage", "ASSEMBLED"),
                List.of(),
                exclusions.size(),
                now
        );

        return new ContextProfile(
                command.profileId(),
                PROFILE_VERSION,
                command.businessIntent(),
                command.memoryScope(),
                command.correlationId(),
                kept,
                contract,
                initialEvidence,
                overall,
                exclusions,
                revalidations,
                List.of(),
                now
        );
    }

    @Override
    public ContextProfile attachHitlApproval(ContextProfile profile, ContextHitlApproval approval) {
        Objects.requireNonNull(profile, "ContextProfile cannot be null.");
        Objects.requireNonNull(approval, "ContextHitlApproval cannot be null.");

        List<ContextHitlApproval> updatedApprovals = new ArrayList<>(profile.hitlApprovals());
        updatedApprovals.add(approval);

        List<String> approvalRefs = updatedApprovals.stream()
                .filter(ContextHitlApproval::approved)
                .map(ContextHitlApproval::toReference)
                .toList();

        ContextEvidencePack updatedPack = new ContextEvidencePack(
                profile.evidencePack().evidencePackId(),
                profile.profileId(),
                profile.profileVersion(),
                profile.evidencePack().requirementIds(),
                profile.evidencePack().provenanceReferences(),
                approvalRefs,
                profile.evidencePack().sourceLinks(),
                profile.evidencePack().runMetadata(),
                profile.evidencePack().qualityMetrics(),
                profile.evidencePack().exceptions(),
                profile.evidencePack().policyDecisions(),
                profile.correlationId(),
                profile.assembledAt()
        );

        return new ContextProfile(
                profile.profileId(),
                profile.profileVersion(),
                profile.businessIntent(),
                profile.memoryScope(),
                profile.correlationId(),
                profile.requirements(),
                profile.contract(),
                updatedPack,
                profile.policyDecision(),
                profile.exclusionLedger(),
                profile.revalidationActions(),
                updatedApprovals,
                profile.assembledAt()
        );
    }

    @Override
    public void enforcePreExecutionGate(ContextProfile profile, String consumerAgentId) {
        enforceBeforeHarnessExecution(profile, consumerAgentId);
    }

    @Override
    public void enforceBeforeHarnessExecution(ContextProfile profile, String consumerAgentId) {
        if (profile == null) {
            throw new ContextAccessDeniedException(
                    "CONTEXT_PROFILE_REQUIRED",
                    "Production-bound governed agent task requires an approved ContextProfile.");
        }
        Instant now = clock.instant();
        if (!profile.isCurrentAt(now)) {
            throw new ContextAccessDeniedException(
                    "CONTEXT_EXPIRED_REVALIDATION_REQUIRED",
                    "Mandatory context expired or exceeded freshness SLO: " + profile.revalidationActions());
        }
        if (profile.policyDecision() == ContextPolicyDecision.DENY
                || profile.policyDecision() == ContextPolicyDecision.QUARANTINE) {
            throw new ContextAccessDeniedException(
                    "POLICY_DENIED",
                    "ContextProfile " + profile.profileId() + " denied by ECA policy gate.");
        }
        if (consumerAgentId != null && !consumerAgentId.isBlank()
                && !profile.contract().allowedConsumers().isEmpty()
                && !profile.contract().allowedConsumers().contains(consumerAgentId)) {
            throw new ContextAccessDeniedException(
                    "CONSUMER_NOT_AUTHORIZED",
                    "Agent " + consumerAgentId + " is not an authorized consumer of " + profile.profileId());
        }
        if (profile.requiresHumanApproval()) {
            if (profile.hasRejectedHitl()) {
                throw new ContextAccessDeniedException(
                        "HITL_APPROVAL_REJECTED",
                        "HITL approval was rejected for sensitive ContextProfile " + profile.profileId());
            }
            if (!profile.hasApprovedHitlQuorum()) {
                throw new ContextAccessDeniedException(
                        "HITL_APPROVAL_REQUIRED",
                        "Durable CAB/ARB HITL approval is required before executing " + profile.profileId());
            }
        }
    }

    @Override
    public void enforceToolCallAllowed(ContextProfile profile, String consumerAgentId, String toolName) {
        enforceBeforeHarnessExecution(profile, consumerAgentId);
        if (toolName == null || toolName.isBlank() || !profile.contract().allowedTools().contains(toolName)) {
            throw new ContextAccessDeniedException(
                    "TOOL_NOT_IN_CONTEXT_CONTRACT",
                    "Tool " + toolName + " is not authorized by ContextProfile " + profile.profileId());
        }
    }

    @Override
    public ContextEvidencePack finalizeEvidencePack(
            ContextProfile profile,
            Map<String, String> runMetadata,
            List<String> exceptions
    ) {
        Objects.requireNonNull(profile, "ContextProfile cannot be null.");
        enforceBeforeHarnessExecution(profile, null);
        Map<String, String> mergedRunMeta = new LinkedHashMap<>(profile.evidencePack().runMetadata());
        if (runMetadata != null) {
            mergedRunMeta.putAll(runMetadata);
        }
        mergedRunMeta.put("stage", "COMPLETED");

        return new ContextEvidencePack(
                profile.evidencePack().evidencePackId(),
                profile.profileId(),
                profile.profileVersion(),
                profile.evidencePack().requirementIds(),
                profile.evidencePack().provenanceReferences(),
                profile.evidencePack().approvalReferences(),
                profile.evidencePack().sourceLinks(),
                mergedRunMeta,
                profile.evidencePack().qualityMetrics(),
                exceptions == null ? List.of() : exceptions,
                profile.evidencePack().policyDecisions(),
                profile.correlationId(),
                clock.instant()
        );
    }

    @Override
    public ArtifactCompletionResult validateMaterialArtifactCompletion(
            MaterialArtifactType artifactType,
            String artifactId,
            ContextProfile profile,
            ContextEvidencePack evidencePack
    ) {
        Objects.requireNonNull(artifactType, "MaterialArtifactType cannot be null.");
        if (artifactId == null || artifactId.isBlank()) {
            throw new IllegalArgumentException("Artifact id cannot be blank.");
        }
        if (profile == null) {
            return new ArtifactCompletionResult(
                    false, "CONTEXT_PROFILE_MISSING", artifactId, artifactType,
                    "Material artifact cannot complete without a ContextProfile.");
        }
        if (!profile.isCurrentAt(clock.instant())) {
            return new ArtifactCompletionResult(
                    false, "CONTEXT_PROFILE_STALE", artifactId, artifactType,
                    "Material artifact blocked because mandatory context is stale or expired.");
        }
        if (enforceEvidencePack && evidencePack == null) {
            return new ArtifactCompletionResult(
                    false, "EVIDENCE_PACK_MISSING", artifactId, artifactType,
                    "Material artifact requires an attached ContextEvidencePack.");
        }
        if (evidencePack != null) {
            if (!profile.profileId().equals(evidencePack.profileId())) {
                return new ArtifactCompletionResult(
                        false, "EVIDENCE_PACK_PROFILE_MISMATCH", artifactId, artifactType,
                        "ContextEvidencePack profileId does not match ContextProfile.");
            }
            if (!evidencePack.isCompleteForArtifact(profile.requiresHumanApproval())) {
                return new ArtifactCompletionResult(
                        false, "EVIDENCE_PACK_INCOMPLETE", artifactId, artifactType,
                        "ContextEvidencePack is missing mandatory audit or HITL fields.");
            }
        }
        return new ArtifactCompletionResult(
                true, "ARTIFACT_COMPLETED_WITH_EVIDENCE", artifactId, artifactType,
                "Verified ContextEvidencePack attached for " + artifactType.name());
    }

    private ContextContract buildContract(AssembleContextProfileCommand command, List<ContextRequirement> kept) {
        Set<ContextDomain> domains = kept.stream()
                .map(ContextRequirement::contextDomain)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Set<String> sources = new LinkedHashSet<>(new TreeSet<>(kept.stream()
                .map(r -> r.source().sourceSystem())
                .collect(Collectors.toSet())));
        Set<String> owners = new LinkedHashSet<>(new TreeSet<>(kept.stream()
                .map(ContextRequirement::authoritativeOwner)
                .collect(Collectors.toSet())));
        Set<String> consumers = new LinkedHashSet<>(new TreeSet<>(kept.stream()
                .flatMap(r -> r.allowedConsumers().stream())
                .collect(Collectors.toSet())));
        Set<String> tools = new LinkedHashSet<>(new TreeSet<>(kept.stream()
                .flatMap(r -> r.allowedTools().stream())
                .collect(Collectors.toSet())));
        ContextClassification maxClass = ContextClassification.mostSensitive(
                kept.stream().map(ContextRequirement::classification).toList());
        boolean hitl = kept.stream().anyMatch(ContextRequirement::requiresHumanApproval);

        return new ContextContract(
                command.profileId() + "-contract",
                command.businessIntent(),
                domains,
                sources,
                owners,
                maxClass,
                minimumTrustScore,
                consumers,
                tools,
                hitl
        );
    }

    private static ContextEvidencePack buildEvidencePack(
            String profileId,
            String correlationId,
            List<ContextRequirement> requirements,
            ContextContract contract,
            Map<String, ContextPolicyDecision> decisions,
            List<String> approvalReferences,
            Map<String, String> runMetadata,
            List<String> exceptions,
            int excludedCount,
            Instant assembledAt
    ) {
        List<String> reqIds = requirements.stream()
                .map(ContextRequirement::contextRequirementId)
                .toList();
        List<String> provenance = requirements.stream()
                .map(ContextRequirement::provenance)
                .distinct()
                .sorted()
                .toList();
        List<String> sourceLinks = requirements.stream()
                .map(r -> r.source().sourceUri())
                .distinct()
                .sorted()
                .toList();

        Map<String, String> metrics = new LinkedHashMap<>();
        metrics.put("includedRequirementCount", Integer.toString(requirements.size()));
        metrics.put("excludedRequirementCount", Integer.toString(excludedCount));
        metrics.put("coveredDomainCount", Integer.toString(contract.contextDomains().size()));
        metrics.put("maximumClassification", contract.maximumClassification().name());

        return new ContextEvidencePack(
                profileId + "-evidence",
                profileId,
                PROFILE_VERSION,
                reqIds,
                provenance,
                approvalReferences,
                sourceLinks,
                runMetadata,
                metrics,
                exceptions,
                decisions,
                correlationId,
                assembledAt
        );
    }

    private static boolean containsPromptInjection(String text) {
        return text != null && PROMPT_INJECTION_PATTERN.matcher(text).find();
    }

    private static Set<String> parseCsvLower(String csv) {
        return Arrays.stream((csv == null ? "" : csv).split(","))
                .map(s -> s.trim().toLowerCase(Locale.ROOT))
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
    }
}
