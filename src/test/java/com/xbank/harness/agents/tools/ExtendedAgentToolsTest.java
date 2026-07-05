package com.xbank.harness.agents.tools;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExtendedAgentToolsTest {

    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void agent6CreatesAclMediatorAndSilverCopyPlan() throws Exception {
        JsonNode input = mapper.readTree("""
                {
                  "opfDomain": "Payment Execution",
                  "nebrasPeakTps": 1200,
                  "hitlComplexityFactor": 1.5,
                  "downstreamCount": 3,
                  "deploymentTier": "critical"
                }
                """);

        JsonNode result = mapper.readTree(new Agent6OpfMicroservicesArchitect().execute(input));

        assertEquals("Payment Execution", result.get("opfDomain").asText());
        assertEquals("active-active-tier-0", result.get("resilienceProfile").asText());
        assertTrue(result.get("hld").get("aclBoundary").asText().contains("Agent-FTE"));
        assertTrue(result.get("hld").get("mediatorBoundary").asText().contains("mediator"));
        assertTrue(result.get("silverCopy").get("name").asText().contains("SilverCopy"));
    }

    @Test
    void agent7CreatesBrandAgnosticDevSecOpsPipeline() throws Exception {
        JsonNode input = mapper.readTree("""
                {
                  "technologyStack": "Java 26 Spring Boot, PostgreSQL, Kafka",
                  "deploymentDestination": "OpenShift",
                  "cmdbApplicationId": "APP-OPF-401",
                  "internetFacing": true
                }
                """);

        JsonNode result = mapper.readTree(new Agent7DevSecOpsEngineer().execute(input));

        assertEquals("APP-OPF-401", result.get("cmdbApplicationId").asText());
        assertTrue(result.get("pipelineStages").toString().contains("SBOM"));
        assertTrue(result.get("qualityGates").get("secrets").asText().contains("0 allowed"));
        assertTrue(result.get("deploymentControls").toString().contains("CMDB"));
    }

    @Test
    void agent8CreatesRegulatedDataLifecycle() throws Exception {
        JsonNode input = mapper.readTree("""
                {
                  "microserviceName": "payment-execution-service",
                  "lldSummary": "Agent6 hexagonal service with outbox and mediator adapter",
                  "currentDataStructure": "Jira Bible: payment instruction, account ref, consent id",
                  "regulatoryClassification": "PII financial-ledger",
                  "businessCapability": "Payment initiation execution",
                  "consentModel": "Consent-cached ABAC for TPP customer account scope",
                  "queryNeeds": "Search by consent id, payment status, event cursor, and reconciliation date"
                }
                """);

        JsonNode result = mapper.readTree(new Agent8DataArchitect().execute(input));

        assertEquals("payment-execution-service", result.get("microserviceName").asText());
        assertTrue(result.get("regulatedLfiDataLifecycle").get("retain").asText().contains("UAECB"));
        assertTrue(result.get("modelingDecisions").get("readModel").asText().contains("SilverCopy"));
        assertTrue(result.get("microserviceDataPatterns").toString().contains("Database-per-service"));
        assertTrue(result.get("consentAndAccessModel").get("fieldAccess").asText().contains("readRole"));
        assertTrue(result.get("projectionAndIndexingPlan").get("filters").asText().contains("indexed"));
        assertTrue(result.get("controls").toString().contains("Migration scripts"));
    }

    @Test
    void agent9CreatesSreReleaseBacklogAndTShirtSizing() throws Exception {
        JsonNode input = mapper.readTree("""
                {
                  "microserviceName": "payment-execution-service",
                  "peakTps": 2500,
                  "availabilityTarget": 99.95,
                  "mttrMinutes": 20,
                  "changeFailureRate": 0.12,
                  "nebrasDataClass": "Nebras API Hub LFI critical standards flow",
                  "apiHubTrafficClass": "External TPP API Hub traffic",
                  "businessCriticality": "critical payment consent",
                  "dataSensitivity": "PII CDE ledger consent",
                  "p95LatencyMs": 280,
                  "errorBudgetBurnRate": 2.4
                }
                """);

        JsonNode result = mapper.readTree(new Agent9SreReviewer().execute(input));

        assertEquals("payment-execution-service", result.get("microserviceName").asText());
        assertEquals("XL", result.get("tShirtSizing").get("size").asText());
        assertTrue(result.get("tShirtSizing").get("hldDecision").asText().contains("Nebras"));
        assertTrue(result.get("slos").get("errorBudget").asText().contains("tier-0"));
        assertTrue(result.get("jvmOptimization").get("heap").asText().contains("ZGC"));
        assertTrue(result.get("sreAgentWorkflow").get("rca").asText().contains("root-cause"));
        assertTrue(result.get("openFinanceReadiness").get("apiHubFlow").asText().contains("TPP"));
        assertTrue(result.get("jiraAddOnsForNextRelease").toString().contains("Agent7"));
    }

    @Test
    void agent10CreatesBusinessArchitectureHandoff() throws Exception {
        JsonNode input = mapper.readTree("""
                {
                  "opfInitiative": "Payment initiation for premium banking customers",
                  "businessCapability": "Payment initiation execution",
                  "nebrasApiDomain": "Nebras v2.1 Standards and Ozone Connect payment APIs",
                  "customerJourney": "Customer authorizes TPP to initiate payment with LFI account",
                  "tppLfiFlow": "TPP -> API Hub -> LFI payment execution domain",
                  "regulatoryDrivers": "UAECB consent, privacy, audit, resilience",
                  "apiGatewayPattern": "Envoy xDS route, external authz, rate limit, canary",
                  "finosDomainModel": "FDC3 intents, CDM lifecycle, Waltz inventory, CALM architecture as code"
                }
                """);

        JsonNode result = mapper.readTree(new Agent10BusinessArchitect().execute(input));

        assertEquals("Payment initiation execution", result.get("businessCapability").asText());
        assertTrue(result.get("nebrasAlignment").get("apiHubRole").asText().contains("Ozone Connect"));
        assertTrue(result.get("envoyGatewayPolicies").get("xdsStyleConfig").asText().contains("route"));
        assertTrue(result.get("finosAlignment").get("calm").asText().contains("architecture-as-code"));
        assertTrue(result.get("hldInputsForAgents").get("agent9").asText().contains("T-shirt"));
    }

    @Test
    void jiraClassifierDistinguishesBugEpicAndProjectWork() throws Exception {
        JiraWorkItemClassifier classifier = new JiraWorkItemClassifier();

        JsonNode bug = mapper.readTree(classifier.execute(mapper.readTree("""
                {
                  "jiraKey": "EA-401",
                  "title": "Bug: payment authorization fails for valid consent",
                  "description": "Regression after release, actual result is 500 error."
                }
                """)));
        JsonNode epic = mapper.readTree(classifier.execute(mapper.readTree("""
                {
                  "jiraKey": "EA-402",
                  "title": "Epic: Open Finance consent journey",
                  "description": "Capability spanning TPP onboarding, LFI consent, and customer journey."
                }
                """)));
        JsonNode project = mapper.readTree(classifier.execute(mapper.readTree("""
                {
                  "title": "New project setup for EA-Agentive-Platform partner onboarding",
                  "description": "Create project charter, delivery owner, and governance model."
                }
                """)));

        assertEquals("BUG", bug.get("workItemType").asText());
        assertEquals("EPIC", epic.get("workItemType").asText());
        assertEquals("PROJECT", project.get("workItemType").asText());
        assertEquals("PROJECT_CONTAINER", project.get("jiraEntity").asText());
    }

    @Test
    void jiraAgentUpdatePreparesCommitmentAndMasksSensitiveText() throws Exception {
        JiraAgentUpdateTool tool = new JiraAgentUpdateTool();

        JsonNode result = mapper.readTree(tool.execute(mapper.readTree("""
                {
                  "jiraKey": "EA-501",
                  "agentId": "agent9-sre-reviewer",
                  "action": "COMMITMENT",
                  "message": "Follow up load test for ali@example.com and card 4111 1111 1111 1111",
                  "commitment": "Agent9 will add SLO burn-rate dashboard before 2026-07-10",
                  "dueDate": "2026-07-10",
                  "evidencePackReference": "evidence-pack://ea/501"
                }
                """)));

        assertEquals("JIRA_AGENT_UPDATE_PREPARED", result.get("status").asText());
        assertEquals("COMMITMENT", result.get("action").asText());
        assertTrue(result.get("sanitizedMessage").asText().contains("[MASKED_EMAIL]"));
        assertTrue(result.get("sanitizedMessage").asText().contains("[MASKED_PAN:1111]"));
        assertTrue(result.get("timestampEpochMillis").asLong() > 0);
        assertTrue(result.get("requiredPermissions").toString().contains("RECORD_COMMITMENT"));
        assertTrue(result.get("jiraMutation").get("commitment").asText().contains("Agent9"));
    }
}
