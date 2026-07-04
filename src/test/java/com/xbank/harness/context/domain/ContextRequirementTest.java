package com.xbank.harness.context.domain;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class ContextRequirementTest {

    private static final Instant NOW = Instant.parse("2026-07-04T08:00:00Z");

    @Test
    public void testRequirementValidityFreshnessAndApprovalSignals() {
        ContextRequirement requirement = requirement(
                "ctx-pii",
                ContextDomain.INFORMATION,
                ContextClassification.PII,
                0.91d,
                NOW.minus(Duration.ofMinutes(15)),
                Duration.ofHours(2),
                false
        );

        assertTrue(requirement.isValidAt(NOW));
        assertTrue(requirement.isFreshAt(NOW));
        assertFalse(requirement.isFreshAt(NOW.plus(Duration.ofHours(3))));
        assertTrue(requirement.requiresHumanApproval());
    }

    @Test
    public void testRequirementRejectsInvalidValidityWindow() {
        ContextSource source = new ContextSource(
                "Jira",
                "https://jira.example/browse/OPF-1",
                "product-owner",
                NOW
        );

        assertThrows(IllegalArgumentException.class, () -> new ContextRequirement(
                "ctx-invalid",
                "Open finance consent journey",
                ContextDomain.BUSINESS,
                source,
                "product-owner",
                ContextClassification.INTERNAL,
                NOW,
                NOW,
                Duration.ofHours(1),
                new TrustScore(0.80d, "approved backlog item"),
                Set.of("opf"),
                "jira:OPF-1",
                Set.of("Agent10"),
                Set.of("retrieval"),
                false
        ));
    }

    @Test
    public void testContractDeniesDisallowedRequirementSource() {
        ContextRequirement requirement = requirement(
                "ctx-cmdb",
                ContextDomain.TECHNOLOGY,
                ContextClassification.INTERNAL,
                0.88d,
                NOW,
                Duration.ofHours(1),
                false
        );
        ContextContract contract = new ContextContract(
                "contract-opf",
                "Open finance consent journey",
                Set.of(ContextDomain.TECHNOLOGY),
                Set.of("Jira"),
                Set.of("platform-owner"),
                ContextClassification.INTERNAL,
                new TrustScore(0.70d, "minimum threshold"),
                Set.of("Agent6"),
                Set.of("retrieval"),
                false
        );

        assertEquals(ContextPolicyDecision.DENY, contract.decide(requirement));
    }

    private static ContextRequirement requirement(
            String id,
            ContextDomain domain,
            ContextClassification classification,
            double trust,
            Instant retrievedAt,
            Duration freshnessSlo,
            boolean hitlRequired
    ) {
        return new ContextRequirement(
                id,
                "Open finance consent journey",
                domain,
                new ContextSource(
                        domain == ContextDomain.TECHNOLOGY ? "CMDB" : "Confluence",
                        "https://context.example/" + id,
                        "platform-owner",
                        retrievedAt
                ),
                "platform-owner",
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
