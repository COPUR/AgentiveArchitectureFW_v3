package com.xbank.harness.context.application.service;

import com.xbank.harness.context.application.port.in.AssembleContextProfileCommand;
import com.xbank.harness.context.domain.ContextClassification;
import com.xbank.harness.context.domain.ContextDomain;
import com.xbank.harness.context.domain.ContextPolicyDecision;
import com.xbank.harness.context.domain.ContextProfile;
import com.xbank.harness.context.domain.ContextRequirement;
import com.xbank.harness.context.domain.ContextSource;
import com.xbank.harness.context.domain.TrustScore;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class EnterpriseContextServiceTest {

    private static final Instant NOW = Instant.parse("2026-07-04T08:00:00Z");
    private static final String INTENT = "Open finance consent journey";

    private final EnterpriseContextService service =
            new EnterpriseContextService(Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    public void testAssembleContextProfileBuildsDeterministicContractAndEvidence() {
        ContextRequirement technology = requirement(
                "ctx-technology",
                ContextDomain.TECHNOLOGY,
                "CMDB",
                ContextClassification.INTERNAL,
                0.88d,
                NOW.minus(Duration.ofMinutes(10)),
                Duration.ofHours(2),
                false
        );
        ContextRequirement information = requirement(
                "ctx-information",
                ContextDomain.INFORMATION,
                "DataCatalog",
                ContextClassification.PII,
                0.93d,
                NOW.minus(Duration.ofMinutes(5)),
                Duration.ofHours(2),
                false
        );
        ContextRequirement business = requirement(
                "ctx-business",
                ContextDomain.BUSINESS,
                "Jira",
                ContextClassification.INTERNAL,
                0.95d,
                NOW.minus(Duration.ofMinutes(1)),
                Duration.ofHours(2),
                false
        );

        ContextProfile profile = service.assembleContextProfile(new AssembleContextProfileCommand(
                "profile-opf",
                INTENT,
                List.of(technology, information, business)
        ));

        assertEquals("profile-opf-contract", profile.contract().contextContractId());
        assertEquals("profile-opf-evidence", profile.evidencePack().evidencePackId());
        assertEquals(ContextClassification.PII, profile.contract().maximumClassification());
        assertEquals(ContextPolicyDecision.ALLOW_WITH_HITL, profile.policyDecision());
        assertTrue(profile.requiresHumanApproval());
        assertEquals(List.of("ctx-business", "ctx-information", "ctx-technology"), profile.requirements().stream()
                .map(ContextRequirement::contextRequirementId)
                .toList());
        assertEquals("3", profile.evidencePack().metrics().get("requirementCount"));
        assertEquals(ContextPolicyDecision.ALLOW_WITH_HITL,
                profile.evidencePack().policyDecisions().get("ctx-information"));
    }

    @Test
    public void testLowTrustRequirementQuarantinesProfile() {
        ContextRequirement lowTrust = requirement(
                "ctx-low-trust",
                ContextDomain.GOVERNANCE,
                "PolicyStore",
                ContextClassification.CONFIDENTIAL,
                0.52d,
                NOW.minus(Duration.ofMinutes(5)),
                Duration.ofHours(2),
                false
        );

        ContextProfile profile = service.assembleContextProfile(new AssembleContextProfileCommand(
                "profile-low-trust",
                INTENT,
                List.of(lowTrust)
        ));

        assertEquals(ContextPolicyDecision.QUARANTINE, profile.policyDecision());
        assertEquals(ContextPolicyDecision.QUARANTINE,
                profile.evidencePack().policyDecisions().get("ctx-low-trust"));
    }

    @Test
    public void testStaleRequirementQuarantinesProfile() {
        ContextRequirement stale = requirement(
                "ctx-stale",
                ContextDomain.OPERATIONAL,
                "Telemetry",
                ContextClassification.INTERNAL,
                0.84d,
                NOW.minus(Duration.ofHours(3)),
                Duration.ofHours(1),
                false
        );

        ContextProfile profile = service.assembleContextProfile(new AssembleContextProfileCommand(
                "profile-stale",
                INTENT,
                List.of(stale)
        ));

        assertEquals(ContextPolicyDecision.QUARANTINE, profile.policyDecision());
    }

    @Test
    public void testMismatchedBusinessIntentIsRejected() {
        ContextRequirement requirement = new ContextRequirement(
                "ctx-other",
                "Different intent",
                ContextDomain.BUSINESS,
                new ContextSource("Jira", "https://context.example/ctx-other", "product-owner", NOW),
                "product-owner",
                ContextClassification.INTERNAL,
                NOW.minus(Duration.ofDays(1)),
                NOW.plus(Duration.ofDays(1)),
                Duration.ofHours(2),
                new TrustScore(0.90d, "approved backlog item"),
                Set.of("opf"),
                "prov:ctx-other",
                Set.of("Agent10"),
                Set.of("retrieval"),
                false
        );

        assertThrows(IllegalArgumentException.class, () -> service.assembleContextProfile(
                new AssembleContextProfileCommand("profile-mismatch", INTENT, List.of(requirement))
        ));
    }

    private static ContextRequirement requirement(
            String id,
            ContextDomain domain,
            String sourceSystem,
            ContextClassification classification,
            double trust,
            Instant retrievedAt,
            Duration freshnessSlo,
            boolean hitlRequired
    ) {
        return new ContextRequirement(
                id,
                INTENT,
                domain,
                new ContextSource(
                        sourceSystem,
                        "https://context.example/" + id,
                        "owner-" + sourceSystem.toLowerCase(),
                        retrievedAt
                ),
                "owner-" + sourceSystem.toLowerCase(),
                classification,
                NOW.minus(Duration.ofDays(1)),
                NOW.plus(Duration.ofDays(1)),
                freshnessSlo,
                new TrustScore(trust, "approved enterprise source"),
                Set.of("opf", domain.name()),
                "prov:" + id,
                Set.of("Agent6", "Agent10"),
                Set.of("retrieval", "masked-prompt"),
                hitlRequired
        );
    }
}
