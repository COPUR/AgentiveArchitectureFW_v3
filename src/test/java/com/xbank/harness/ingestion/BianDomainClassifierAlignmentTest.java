package com.xbank.harness.ingestion;

import com.xbank.harness.data.domain.BianMappingContract;
import com.xbank.harness.data.domain.BianServiceDomain;
import com.xbank.harness.data.domain.DataArtifactSchemaValidator;
import com.xbank.harness.ingestion.application.port.in.IngestionUseCase;
import com.xbank.harness.ingestion.application.service.IngestionService;
import com.xbank.harness.ingestion.domain.BianClassificationResult;
import com.xbank.harness.ingestion.domain.IngestionBianDomain;
import com.xbank.harness.ingestion.domain.Requirement;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * RED-first executable acceptance and unit tests for XBF-9 (EAF-US-007):
 * Align IngestionService BIAN domain classifier with Consumer Account and Card Authorization
 * service domains using a typed BIAN domain enum instead of raw substring matching.
 */
class BianDomainClassifierAlignmentTest {

    private final IngestionUseCase ingestionService = new IngestionService();
    private final DataArtifactSchemaValidator schemaValidator = new DataArtifactSchemaValidator();

    @Test
    void xbf9GherkinSpecExistsAndDeclaresTraceabilityWithoutBoilerplate() throws Exception {
        Path path = Path.of("features/backlog/xbf_9.feature");
        assertTrue(Files.isRegularFile(path), "Missing Gherkin spec: features/backlog/xbf_9.feature");
        String text = Files.readString(path, StandardCharsets.UTF_8);
        assertFalse(text.contains("is implemented as described"));
        assertFalse(text.contains("handles that input"));
        assertTrue(text.contains("@XBF-9"));
        assertTrue(text.contains("@UC-XBF-BACKLOG"));
        assertTrue(text.contains("@XBF-FS-BACKLOG"));
        assertTrue(text.contains("@XBF-F-9"));
        assertTrue(text.contains("@EAF-US-007"));
        assertTrue(text.contains("CONSUMER_ACCOUNT"));
        assertTrue(text.contains("CARD_AUTHORIZATION"));
        assertTrue(text.contains("OPEN_FINANCE_CONSENT"));
    }

    @Test
    void typedBianEnumReplacesRawStringListInIngestionService() {
        for (Field field : IngestionService.class.getDeclaredFields()) {
            assertFalse(
                    List.class.isAssignableFrom(field.getType()),
                    "IngestionService must not retain raw List<String> substring domain tables: " + field.getName()
            );
        }
    }

    @Test
    void classifiesAccountBalanceFlowsToConsumerAccountServiceDomain() {
        for (String prd : List.of(
                "Expose FAPI2 retail account balance endpoint for mobile banking customers.",
                "Implement Consumer Account real-time balance inquiry with read-only transaction boundary.",
                "Retrieve available and ledger account balance under CBUAE Open Finance standards."
        )) {
            BianClassificationResult res = ingestionService.classify(prd);
            assertEquals(IngestionBianDomain.CONSUMER_ACCOUNT, res.domain());
            assertEquals(BianServiceDomain.CURRENT_ACCOUNT, res.alignedDataDomain());
            assertEquals("Consumer Account", res.canonicalDomainName());
            assertEquals("ConsumerAccountFacility", res.controlRecord());
            assertEquals("retail-accounts", res.boundedContext());
            assertFalse(res.cdeScoped());
            assertEquals("MAPPED_BIAN_DOMAIN: Consumer Account", ingestionService.ingestAndMap(prd));

            BianMappingContract contract = res.toBianMappingContract("REQ-BAL-01");
            assertDoesNotThrow(() -> schemaValidator.validateBianMapping(contract));
        }
    }

    @Test
    void classifiesCardAuthFlowsToCdeScopedCardAuthorizationServiceDomain() {
        for (String prd : List.of(
                "Enforce 3DS2 challenge during real-time Card Auth processing.",
                "Route tokenized PAN payload to Card Authorization service inside PCI-DSS v4 CDE.",
                "Perform debit card authorization hold and reversal compensation."
        )) {
            BianClassificationResult res = ingestionService.classify(prd);
            assertEquals(IngestionBianDomain.CARD_AUTHORIZATION, res.domain());
            assertEquals(BianServiceDomain.CARD_AUTHORIZATION, res.alignedDataDomain());
            assertEquals("Card Authorization", res.canonicalDomainName());
            assertEquals("CardTransactionAuthorization", res.controlRecord());
            assertEquals("cde-card-authorization", res.boundedContext());
            assertTrue(res.cdeScoped(), "Card Authorization must be marked CDE-scoped");
            assertEquals("MAPPED_BIAN_DOMAIN: Card Authorization", ingestionService.ingestAndMap(prd));

            BianMappingContract contract = res.toBianMappingContract("REQ-CARD-01");
            assertDoesNotThrow(() -> schemaValidator.validateBianMapping(contract));
        }
    }

    @Test
    void classifiesOpenFinanceConsentFlowsAndPreservesCoreStandardDomains() {
        for (String prd : List.of(
                "Manage Open Finance Consent grant, expiration, and immediate revocation.",
                "Validate FAPI2 consent token scope before AISP data sharing.",
                "Persist Customer Access Consent lifecycle transitions in outbox."
        )) {
            BianClassificationResult res = ingestionService.classify(prd);
            assertEquals(IngestionBianDomain.OPEN_FINANCE_CONSENT, res.domain());
            assertEquals(BianServiceDomain.OPEN_FINANCE_CONSENT, res.alignedDataDomain());
            assertEquals("Open Finance Consent", res.canonicalDomainName());
            assertEquals("CustomerAccessConsent", res.controlRecord());
            assertFalse(res.cdeScoped());
            assertEquals("MAPPED_BIAN_DOMAIN: Open Finance Consent", ingestionService.ingestAndMap(prd));
        }

        assertEquals(
                IngestionBianDomain.CURRENT_ACCOUNT,
                ingestionService.classify("Corporate Current Account overdraft facility.").domain()
        );
        assertEquals(
                IngestionBianDomain.PAYMENT_EXECUTION,
                ingestionService.classify("Domestic instant Payment Execution rail.").domain()
        );
        assertEquals(
                IngestionBianDomain.PARTY_ROUTING_PROFILE,
                ingestionService.classify("Update customer Party Routing preferences.").domain()
        );
        assertEquals(
                IngestionBianDomain.CUSTOMER_OFFER,
                ingestionService.classify("Present pre-approved Customer Offer campaign.").domain()
        );
    }

    @Test
    void rejectsAccidentalSubstringsBlankInputsAndAmbiguousMultiDomainPrdsFailClosed() {
        // Substring traps that naive String.contains() would misclassify if matched loosely
        for (String trap : List.of(
                "Discard temporary build artifacts and scorecard drafts.",
                "Placard layout for branch lobby signage.",
                "Unaccountable latency spikes in batch reporting.",
                "Consenting reviewers signed the architecture minutes."
        )) {
            IllegalArgumentException ex = assertThrows(
                    IllegalArgumentException.class,
                    () -> ingestionService.classify(trap),
                    "Expected substring trap to fail closed: " + trap
            );
            assertTrue(ex.getMessage().contains("COMPLIANCE VIOLATION"));
        }

        // Ambiguous PRD spanning two distinct BIAN Service Domains violates single-domain boundary
        IllegalArgumentException multi = assertThrows(
                IllegalArgumentException.class,
                () -> ingestionService.classify(
                        "Combine Card Authorization PAN validation and Consumer Account balance inquiry in one transaction."
                )
        );
        assertTrue(multi.getMessage().contains("Ambiguous"));

        // Invalid BianClassificationResult constructor guards
        assertThrows(IllegalArgumentException.class, () -> new BianClassificationResult(
                null, BianServiceDomain.CURRENT_ACCOUNT, "Consumer Account", "CR", "ctx", false, "account balance"
        ));
        assertThrows(IllegalArgumentException.class, () -> new BianClassificationResult(
                IngestionBianDomain.CONSUMER_ACCOUNT, null, "Consumer Account", "CR", "ctx", false, "account balance"
        ));
        assertThrows(IllegalArgumentException.class, () -> new BianClassificationResult(
                IngestionBianDomain.CONSUMER_ACCOUNT, BianServiceDomain.CURRENT_ACCOUNT, " ", "CR", "ctx", false, "account balance"
        ));
        assertThrows(IllegalArgumentException.class, () -> new BianClassificationResult(
                IngestionBianDomain.CONSUMER_ACCOUNT, BianServiceDomain.CURRENT_ACCOUNT, "Consumer Account", "", "ctx", false, "account balance"
        ));
        assertThrows(IllegalArgumentException.class, () -> new BianClassificationResult(
                IngestionBianDomain.CONSUMER_ACCOUNT, BianServiceDomain.CURRENT_ACCOUNT, "Consumer Account", "CR", " ", false, "account balance"
        ));
        assertThrows(IllegalArgumentException.class, () -> new BianClassificationResult(
                IngestionBianDomain.CONSUMER_ACCOUNT, BianServiceDomain.CURRENT_ACCOUNT, "Consumer Account", "CR", "ctx", false, " "
        ));

        BianClassificationResult valid = ingestionService.classify("Consumer Account balance inquiry");
        assertThrows(IllegalArgumentException.class, () -> valid.toBianMappingContract(" "));
    }

    @Test
    void classifyRequirementPopulatesTypedRequirementIdempotently() {
        Requirement first = ingestionService.classifyRequirement(
                "REQ-OF-701",
                "Provide FAPI2 account balance read endpoint for retail mobile app."
        );
        Requirement second = ingestionService.classifyRequirement(
                "REQ-OF-701",
                "Provide FAPI2 account balance read endpoint for retail mobile app."
        );

        assertEquals("REQ-OF-701", first.getId());
        assertEquals(IngestionBianDomain.CONSUMER_ACCOUNT, first.getMappedBianDomain());
        assertEquals("Consumer Account", first.getMappedDomain());
        assertNotNull(first.getClassificationResult());
        assertEquals(first.getClassificationResult(), second.getClassificationResult());

        assertThrows(
                IllegalArgumentException.class,
                () -> ingestionService.classifyRequirement(" ", "Consumer Account balance inquiry")
        );
    }
}
