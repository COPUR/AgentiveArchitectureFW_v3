package com.xbank.harness.data;

import com.pgvector.PGvector;
import com.xbank.harness.compliance.adapter.out.embedding.LocalDeterministicEmbeddingAdapter;
import com.xbank.harness.compliance.adapter.out.embedding.RestEmbeddingAdapter;
import com.xbank.harness.compliance.adapter.out.persistence.RegulatoryRuleEntity;
import com.xbank.harness.compliance.adapter.out.persistence.RegulatoryRuleRepository;
import com.xbank.harness.compliance.adapter.out.persistence.VectorRuleAdapter;
import com.xbank.harness.compliance.application.port.out.EmbeddingPort;
import com.xbank.harness.compliance.application.service.ComplianceService;
import com.xbank.harness.compliance.domain.EmbeddingVector;
import com.xbank.harness.compliance.domain.RegulatoryRuleMatch;
import com.xbank.harness.config.DataSchemaGovernanceValidator;
import com.xbank.harness.data.application.service.DataIssueReconciler;
import com.xbank.harness.data.domain.BianMappingContract;
import com.xbank.harness.data.domain.BianServiceDomain;
import com.xbank.harness.data.domain.ComplianceDecision;
import com.xbank.harness.data.domain.ComplianceVerdict;
import com.xbank.harness.data.domain.DataArtifactSchemaValidator;
import com.xbank.harness.data.domain.LldSchemaContract;
import com.xbank.harness.data.domain.PrdTaskContract;
import com.xbank.harness.data.domain.RtmEntryContract;
import com.xbank.harness.data.domain.SchemaValidationResult;
import com.xbank.harness.evaluation.TraReport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.springframework.context.annotation.Profile;
import org.springframework.mock.env.MockEnvironment;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Red-first TDD acceptance and unit tests for XBF-22 / GH#2:
 * Flyway migrations, non-local schema governance, pgvector embedding port,
 * typed domain contracts, and read-only GitHub issue #2 reconciliation.
 */
class FlywayPgVectorAndTypedContractsTest {

    @TempDir
    Path tempDir;

    @Test
    void gherkinFeatureFileExistsWithExecutableScenariosAndTraceTags() throws Exception {
        Path featurePath = Path.of("features/backlog/xbf_22.feature");
        assertTrue(Files.isRegularFile(featurePath), "features/backlog/xbf_22.feature must exist");
        String text = Files.readString(featurePath, StandardCharsets.UTF_8);
        assertTrue(text.contains("@XBF-22"));
        assertTrue(text.contains("@EAF-US-012"));
        assertTrue(text.contains("@EAF-US-013"));
        assertTrue(text.contains("@EAF-US-015"));
        assertTrue(text.contains("DataSchemaGovernanceValidator"));
        assertTrue(text.contains("EmbeddingPort"));
        assertTrue(text.contains("DataIssueReconciler"));
        assertFalse(text.contains("is implemented as described"), "Boilerplate Gherkin is forbidden");
    }

    @Test
    void nonLocalProfileEnforcesValidatedFlywayMigrationsAndBlocksMockAdapters() {
        MockEnvironment prodEnv = new MockEnvironment()
                .withProperty("spring.jpa.hibernate.ddl-auto", "validate")
                .withProperty("spring.flyway.enabled", "true");
        prodEnv.setActiveProfiles("openshift");

        RestEmbeddingAdapter prodEmbedding = new RestEmbeddingAdapter("https://embeddings.internal/v1", "token", "text-embedding-3-small");
        DataSchemaGovernanceValidator validProd = new DataSchemaGovernanceValidator(prodEnv, List.of(prodEmbedding));
        assertDoesNotThrow(validProd::validateGovernance);

        // Production with ddl-auto: update fails closed
        MockEnvironment badDdl = new MockEnvironment()
                .withProperty("spring.jpa.hibernate.ddl-auto", "update")
                .withProperty("spring.flyway.enabled", "true");
        badDdl.setActiveProfiles("prod");
        DataSchemaGovernanceValidator ddlValidator = new DataSchemaGovernanceValidator(badDdl, List.of(prodEmbedding));
        IllegalStateException ddlErr = assertThrows(IllegalStateException.class, ddlValidator::validateGovernance);
        assertTrue(ddlErr.getMessage().contains("ddl-auto"));

        // Production with flyway disabled fails closed
        MockEnvironment noFlyway = new MockEnvironment()
                .withProperty("spring.jpa.hibernate.ddl-auto", "validate")
                .withProperty("spring.flyway.enabled", "false");
        noFlyway.setActiveProfiles("prod");
        DataSchemaGovernanceValidator flywayValidator = new DataSchemaGovernanceValidator(noFlyway, List.of(prodEmbedding));
        IllegalStateException flywayErr = assertThrows(IllegalStateException.class, flywayValidator::validateGovernance);
        assertTrue(flywayErr.getMessage().contains("flyway"));

        // Production with mock/local deterministic adapter fails closed
        LocalDeterministicEmbeddingAdapter localAdapter = new LocalDeterministicEmbeddingAdapter();
        DataSchemaGovernanceValidator mockInProd = new DataSchemaGovernanceValidator(prodEnv, List.of(localAdapter));
        IllegalStateException mockErr = assertThrows(IllegalStateException.class, mockInProd::validateGovernance);
        assertTrue(mockErr.getMessage().contains("LocalDeterministicEmbeddingAdapter"));

        // Local profile permits local dev ddl-auto: update and local deterministic adapter
        MockEnvironment localEnv = new MockEnvironment()
                .withProperty("spring.jpa.hibernate.ddl-auto", "update")
                .withProperty("spring.flyway.enabled", "false");
        localEnv.setActiveProfiles("local");
        assertDoesNotThrow(() -> new DataSchemaGovernanceValidator(localEnv, List.of(localAdapter)).validateGovernance());
    }

    @Test
    void embeddingPortPgVectorMappingAndProfileAnnotationsAreEnforced() {
        Profile localProfile = LocalDeterministicEmbeddingAdapter.class.getAnnotation(Profile.class);
        assertNotNull(localProfile);
        assertEquals(Set.of("local", "test"), Set.of(localProfile.value()));

        Profile prodProfile = RestEmbeddingAdapter.class.getAnnotation(Profile.class);
        assertNotNull(prodProfile);
        assertEquals("!local & !test", prodProfile.value()[0]);

        LocalDeterministicEmbeddingAdapter localAdapter = new LocalDeterministicEmbeddingAdapter();
        EmbeddingVector v1 = localAdapter.embed("Open Finance FAPI2 mTLS consent");
        EmbeddingVector v2 = localAdapter.embed("Open Finance FAPI2 mTLS consent");
        assertEquals(EmbeddingVector.EXPECTED_DIMENSIONS, v1.dimensions());
        assertEquals(v1, v2, "Deterministic local embedding must be idempotent");

        String literal = v1.toPgVectorLiteral();
        assertTrue(literal.startsWith("[") && literal.endsWith("]"));
        PGvector pgv = new PGvector(v1.toFloatArray());
        assertEquals(EmbeddingVector.EXPECTED_DIMENSIONS, pgv.toArray().length);
        assertEquals(v1, EmbeddingVector.parsePgVectorLiteral(literal));
        assertTrue(v1.cosineSimilarity(v2) > 0.9999);

        // Wrong dimension or NaN fails closed
        assertThrows(IllegalArgumentException.class, () -> new EmbeddingVector(new float[]{0.1f, 0.2f}));
        float[] nanVec = new float[EmbeddingVector.EXPECTED_DIMENSIONS];
        nanVec[0] = Float.NaN;
        assertThrows(IllegalArgumentException.class, () -> new EmbeddingVector(nanVec));

        // RegulatoryRuleEntity PGvector roundtrip + VectorRuleAdapter typed match query
        RegulatoryRuleEntity entity = new RegulatoryRuleEntity();
        entity.setId(UUID.randomUUID());
        entity.setRuleCode("CBUAE-3-2025-OF-01");
        entity.setFramework("CBUAE");
        entity.setSeverity("CRITICAL");
        entity.setDescription("FAPI 2.0 mTLS + DPoP mandatory");
        entity.setPgVector(pgv);
        assertEquals(EmbeddingVector.EXPECTED_DIMENSIONS, entity.toPgVector().toArray().length);

        RegulatoryRuleRepository repo = mock(RegulatoryRuleRepository.class);
        when(repo.findSimilarRules(anyString(), anyInt())).thenReturn(List.of(entity));

        VectorRuleAdapter adapter = new VectorRuleAdapter(repo, localAdapter);
        List<RegulatoryRuleMatch> matches = adapter.retrieveRelevantRuleMatches("Open Finance FAPI2 mTLS consent", 3);
        assertEquals(1, matches.size());
        assertEquals("CBUAE-3-2025-OF-01", matches.get(0).ruleCode());
        assertEquals("CBUAE", matches.get(0).framework());
        assertEquals("CRITICAL", matches.get(0).severity());

        ArgumentCaptor<String> literalCaptor = ArgumentCaptor.forClass(String.class);
        verify(repo).findSimilarRules(literalCaptor.capture(), anyInt());
        assertEquals(EmbeddingVector.EXPECTED_DIMENSIONS, EmbeddingVector.parsePgVectorLiteral(literalCaptor.getValue()).dimensions());

        // Blank query fails closed
        assertThrows(IllegalArgumentException.class, () -> adapter.retrieveRelevantRuleMatches("   ", 3));
        assertThrows(IllegalArgumentException.class, () -> adapter.retrieveRelevantRuleMatches("valid", 0));

        // RestEmbeddingAdapter fails closed when production embedding endpoint or key is missing
        RestEmbeddingAdapter unconfigured = new RestEmbeddingAdapter("", "", "text-embedding-3-small");
        assertThrows(IllegalStateException.class, () -> unconfigured.embed("query"));
        assertThrows(IllegalArgumentException.class, () -> unconfigured.embed("   "));
        assertThrows(IllegalArgumentException.class, () -> localAdapter.embed("  "));

        // RestEmbeddingAdapter parses 1536-dim response from mocked RestClient and rejects malformed payloads
        org.springframework.web.client.RestClient restClient = mock(org.springframework.web.client.RestClient.class);
        org.springframework.web.client.RestClient.RequestBodyUriSpec uriSpec =
                mock(org.springframework.web.client.RestClient.RequestBodyUriSpec.class);
        org.springframework.web.client.RestClient.RequestBodySpec bodySpec =
                mock(org.springframework.web.client.RestClient.RequestBodySpec.class);
        org.springframework.web.client.RestClient.ResponseSpec responseSpec =
                mock(org.springframework.web.client.RestClient.ResponseSpec.class);
        when(restClient.post()).thenReturn(uriSpec);
        when(uriSpec.uri(anyString())).thenReturn(bodySpec);
        when(bodySpec.header(anyString(), anyString())).thenReturn(bodySpec);
        when(bodySpec.contentType(org.springframework.http.MediaType.APPLICATION_JSON)).thenReturn(bodySpec);
        when(bodySpec.body(org.mockito.ArgumentMatchers.any(Object.class))).thenReturn(bodySpec);
        when(bodySpec.retrieve()).thenReturn(responseSpec);

        List<Double> dims = java.util.Collections.nCopies(EmbeddingVector.EXPECTED_DIMENSIONS, 0.05d);
        when(responseSpec.body(java.util.Map.class))
                .thenReturn(java.util.Map.of("data", List.of(java.util.Map.of("embedding", dims))))
                .thenReturn(java.util.Map.of())
                .thenReturn(java.util.Map.of("data", List.of(java.util.Map.of("missing", "x"))));

        RestEmbeddingAdapter configured = new RestEmbeddingAdapter(
                "https://embeddings.internal/v1/", "secret-token", "text-embedding-3-small", restClient);
        EmbeddingVector remoteVec = configured.embed("CBUAE circular 3/2025");
        assertEquals(EmbeddingVector.EXPECTED_DIMENSIONS, remoteVec.dimensions());
        assertThrows(IllegalStateException.class, () -> configured.embed("empty"));
        assertThrows(IllegalStateException.class, () -> configured.embed("malformed"));
    }

    @Test
    void typedDomainContractsAndSchemaValidatorCoverPrdBianLldComplianceTraAndRtm() {
        ComplianceService complianceService = new ComplianceService();
        ComplianceDecision passDecision = complianceService.evaluateCompliance("tbl_accounts clean schema");
        assertEquals(ComplianceVerdict.PASS, passDecision.verdict());
        assertFalse(passDecision.cdeBlocked());

        ComplianceDecision piiDecision = complianceService.evaluateCompliance("PII_RISK raw emirates_id");
        assertEquals(ComplianceVerdict.PASS_WITH_REMEDIATION, piiDecision.verdict());
        assertFalse(piiDecision.remediationNotes().isEmpty());

        ComplianceDecision stopDecision = complianceService.evaluateCompliance("PUBLIC_S3_BUCKET card_pan");
        assertEquals(ComplianceVerdict.HARD_STOP_CDE_VIOLATION, stopDecision.verdict());
        assertTrue(stopDecision.cdeBlocked());

        PrdTaskContract prd = new PrdTaskContract(
                "TASK-DATA-01",
                "open-finance-agent-1",
                "compliance-review",
                "Add Flyway migrations and pgvector compliance query adapter",
                BianServiceDomain.REGULATORY_COMPLIANCE,
                List.of("Migrations V1..V4 reproducible", "No ddl-auto update outside local"),
                "P2"
        );
        BianMappingContract bian = new BianMappingContract(
                "REQ-OF-01",
                BianServiceDomain.CARD_AUTHORIZATION,
                "CardAuthorizationRecord",
                "card-cde-service",
                true
        );
        LldSchemaContract lld = new LldSchemaContract(
                "LLD-DATA-01",
                "compliance-service",
                "regulatory_rules",
                "V1",
                List.of("id", "rule_code", "framework", "severity", "description", "embedding"),
                List.of(),
                1536
        );
        TraReport tra = TraReport.builder()
                .traId("TRA-DATA-001")
                .workflowId("wf-data-01")
                .framework("PCI-DSS-V4")
                .verdict("PASS")
                .riskScore(12)
                .debtIndex(0.5)
                .addFinding("Zero cross-database foreign keys between tbl_accounts and tbl_cards")
                .generatedAt(Instant.parse("2027-01-01T00:00:00Z"))
                .build();
        RtmEntryContract rtm = new RtmEntryContract(
                "RTM-001",
                "REQ-OF-01",
                BianServiceDomain.REGULATORY_COMPLIANCE,
                lld.schemaId(),
                tra.traId(),
                "FlywayPgVectorAndTypedContractsTest",
                "VERIFIED"
        );

        DataArtifactSchemaValidator validator = new DataArtifactSchemaValidator();
        SchemaValidationResult ok = validator.validateArtifactBundle(prd, bian, lld, passDecision, tra, rtm);
        assertTrue(ok.valid(), "Expected valid bundle: " + ok.errors());
        assertTrue(ok.errors().isEmpty());

        // Negative cases: cross-DB FK on CDE table, wrong pgvector dim, null/invalid contracts, mismatched RTM refs
        LldSchemaContract badLld = new LldSchemaContract(
                "LLD-BAD-01",
                "card-cde-service",
                "tbl_cards",
                "V2",
                List.of("card_id", "account_ref_id"),
                List.of("tbl_accounts.account_id"),
                3
        );
        SchemaValidationResult badResult = validator.validateLldSchema(badLld);
        assertFalse(badResult.valid());
        assertTrue(badResult.errors().stream().anyMatch(e -> e.contains("cross-database")));
        assertTrue(badResult.errors().stream().anyMatch(e -> e.contains("1536")));

        assertFalse(validator.validateArtifactBundle(null, null, null, null, null, null).valid());
        assertFalse(validator.validatePrdTask(new PrdTaskContract("", "", "", "", null, List.of(), "P9")).valid());
        assertFalse(validator.validateBianMapping(new BianMappingContract("", null, "", "", false)).valid());
        assertFalse(validator.validateLldSchema(new LldSchemaContract("", "", "", "bad", List.of(), List.of(), null)).valid());
        assertFalse(validator.validateComplianceDecision(new ComplianceDecision("", ComplianceVerdict.HARD_STOP_CDE_VIOLATION, List.of(), List.of(), false)).valid());
        assertFalse(validator.validateComplianceDecision(new ComplianceDecision("D1", null, List.of(), List.of(), false)).valid());
        assertFalse(validator.validateTraReport(TraReport.builder().traId("T1").workflowId("W1").framework("F").verdict("PASS").riskScore(0).debtIndex(0).build()).valid());
        assertFalse(validator.validateRtmEntry(new RtmEntryContract("", "", null, "", "", "", "UNKNOWN")).valid());
        assertFalse(validator.validateArtifactBundle(
                prd, bian, lld, passDecision, tra,
                new RtmEntryContract("R2", "REQ-OF-01", BianServiceDomain.REGULATORY_COMPLIANCE, "OTHER-LLD", "OTHER-TRA", "Test", "VERIFIED")
        ).valid());
    }

    @Test
    void readOnlyIssue2ReconcilerIsDeterministicIdempotentAndFailsClosedOnGaps() throws Exception {
        DataIssueReconciler reconciler = new DataIssueReconciler();

        DataIssueReconciler.DataReconciliationReport first = reconciler.reconcileIssue2(Path.of("."));
        DataIssueReconciler.DataReconciliationReport second = reconciler.reconcileIssue2(Path.of("."));

        assertEquals(first, second, "Reconciliation must be deterministic and idempotent");
        assertEquals(2, first.issueNumber());
        assertEquals(0, first.githubWriteCalls(), "Zero direct GitHub writes permitted");
        assertEquals(DataIssueReconciler.ReconciliationVerdict.RECOMMEND_CLOSE_TO_PO, first.verdict(),
                () -> "Unexpected reconciliation gaps: " + first.gaps());
        assertEquals(List.of("EAF-US-012", "EAF-US-013", "EAF-US-015"), first.verifiedDoneStories());
        assertEquals(4, first.verifiedMigrations().size());
        assertNull(first.proposedFollowUpCard());

        // Negative: incomplete repository tree fails closed with SPLIT_REMAINING_WORK
        DataIssueReconciler.DataReconciliationReport missing = reconciler.reconcileIssue2(tempDir);
        assertEquals(DataIssueReconciler.ReconciliationVerdict.SPLIT_REMAINING_WORK, missing.verdict());
        assertFalse(missing.gaps().isEmpty());
        assertNotNull(missing.proposedFollowUpCard());
        assertEquals(0, missing.githubWriteCalls());
    }
}
