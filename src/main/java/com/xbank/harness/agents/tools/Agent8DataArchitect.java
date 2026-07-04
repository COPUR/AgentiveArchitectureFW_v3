package com.xbank.harness.agents.tools;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.xbank.harness.core.harness.ToolDefinition;
import org.springframework.stereotype.Component;

@Component
public class Agent8DataArchitect implements ToolDefinition {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Override
    public String getName() {
        return "agent8_data_architect";
    }

    @Override
    public String getDescription() {
        return "Analyzes Agent6 LLD output and Jira/Confluence data bibles, then produces regulated LFI data requirements, contracts, lifecycle controls, and Silver Copy guidance.";
    }

    @Override
    public String getInputSchema() {
        return """
                {
                  "type": "object",
                  "properties": {
                    "microserviceName": { "type": "string", "description": "The OPF microservice or bounded context." },
                    "lldSummary": { "type": "string", "description": "Agent6 low-level design summary." },
                    "currentDataStructure": { "type": "string", "description": "Observed data structures from Jira/Confluence bibles." },
                    "regulatoryClassification": { "type": "string", "description": "PII, CDE, financial-ledger, audit, or internal." },
                    "businessCapability": { "type": "string", "description": "Business capability supplied by Agent10 or HLD." },
                    "consentModel": { "type": "string", "description": "Consent or entitlement model for the data domain." },
                    "queryNeeds": { "type": "string", "description": "Known filter, sort, pagination, reporting, or analytics needs." }
                  },
                  "required": ["microserviceName"]
                }
                """;
    }

    @Override
    public String execute(JsonNode input) {
        String service = text(input, "microserviceName", "opf-domain-service");
        String lld = text(input, "lldSummary", "Agent6 LLD pending");
        String currentStructure = text(input, "currentDataStructure", "Jira/Confluence bible not attached");
        String classification = text(input, "regulatoryClassification", "regulated-lfi");
        String businessCapability = text(input, "businessCapability", "OPF capability pending Agent10 business architecture");
        String consentModel = text(input, "consentModel", "Consent-cached ABAC with short TTL and revocation on attribute change");
        String queryNeeds = text(input, "queryNeeds", "API search, operational reporting, reconciliation, and audit evidence");

        ObjectNode output = MAPPER.createObjectNode();
        output.put("agent", "Agent8 DATA Architect");
        output.put("microserviceName", service);
        output.put("regulatoryClassification", classification);
        output.put("businessCapability", businessCapability);
        output.put("sourceLldSummary", lld);
        output.put("currentDataStructure", currentStructure);

        ArrayNode requirements = output.putArray("dataRequirements");
        requirements.add("Define service-owned write model with migration-backed schema evolution.");
        requirements.add("Define API/event contracts for every inbound command and outbound event.");
        requirements.add("Classify PII, CDE, financial ledger, operational telemetry, and audit evidence separately.");
        requirements.add("Define Silver Copy projection with provenance, trust score, reconciliation lag, and retention tags.");

        ObjectNode lifecycle = output.putObject("regulatedLfiDataLifecycle");
        lifecycle.put("create", "Validate source, purpose, consent/legal basis, schema version, and classification before persistence.");
        lifecycle.put("process", "Apply minimization, tokenization, field-level masking, and deterministic domain invariants.");
        lifecycle.put("share", "Publish through outbox and mediator contracts only; prohibit ad hoc cross-service database access.");
        lifecycle.put("retain", "Use retention classes tied to UAECB/LFI recordkeeping, PCI, privacy, and audit requirements.");
        lifecycle.put("archive", "Move cold records to encrypted archive with immutable lineage and legal hold support.");
        lifecycle.put("delete", "Honor approved deletion or anonymization workflows while preserving required audit evidence.");

        ObjectNode model = output.putObject("modelingDecisions");
        model.put("writeModel", service + "Aggregate with value objects for identifiers, money, dates, and regulated references.");
        model.put("readModel", service + "SilverCopy generated from outbox events.");
        model.put("repositoryPort", service + "Repository owned by application/domain boundary.");
        model.put("mapper", "Explicit Data Mapper between domain, JPA entity, API DTO, event payload, and Silver Copy projection.");

        ArrayNode microservicePatterns = output.putArray("microserviceDataPatterns");
        microservicePatterns.add("Database-per-service: no OPF domain may read or join another domain's transactional schema.");
        microservicePatterns.add("Saga consistency: every cross-domain command must publish state-transition events and compensating actions.");
        microservicePatterns.add("CQRS projection: operational query needs are served through Silver Copies, not source-of-record tables.");
        microservicePatterns.add("Event-sourced audit: regulated state changes carry event id, schema version, actor, timestamp, and purpose.");
        microservicePatterns.add("API gateway aggregation is read-only and never becomes the owner of regulated data.");

        ObjectNode consent = output.putObject("consentAndAccessModel");
        consent.put("model", consentModel);
        consent.put("abacDecisionCache", "Create short-lived consent evidence after ABAC evaluation, with explicit account/resource list and source=ABAC_GENERATED.");
        consent.put("fieldAccess", "Every restricted field declares readRole and writeRole; reads omit unauthorized fields and writes reject unauthorized restricted changes.");
        consent.put("provenance", "Server stamps user, role, source system, updated_at, and optional evidence metadata for regulated field changes.");
        consent.put("revocation", "Revoke cached consent and rebuild affected projections when user, account, context, or entitlement attributes change.");

        ObjectNode projection = output.putObject("projectionAndIndexingPlan");
        projection.put("queryNeeds", queryNeeds);
        projection.put("silverCopyShape", service + "SilverCopy with typed projection tables, event cursor, trust score, reconciliation status, and lag timestamp.");
        projection.put("filters", "Approve only indexed filter/sort fields; reject non-indexed regulated queries with a deterministic 400 design decision.");
        projection.put("readiness", "Expose projection status as READY, PENDING_REBUILD, STALE, or FAILED and return operational evidence to Agent9.");
        projection.put("pagination", "Cursor-based pagination for high-volume Nebras/API Hub flows; stable sort keys required for audit exports.");

        ObjectNode contract = output.putObject("serviceDataContract");
        contract.put("owner", service + " product/data owner");
        contract.put("schemaVersioning", "Semantic schema version on API DTOs, events, migrations, and Silver Copy projections.");
        contract.put("retentionClass", classification.contains("audit") || classification.contains("financial") ? "regulated-financial-audit" : "regulated-operational");
        contract.put("lineage", "Capture source Jira/Confluence bible, Agent6 LLD version, Agent10 business capability, event id, and projection cursor.");
        contract.put("downstreamSharing", "Publish through outbox, mediator, approved APIs, or governed Silver Copy extracts only.");

        ArrayNode controls = output.putArray("controls");
        controls.add("No raw PAN, IBAN, national id, or customer secrets in logs, memory, vector stores, or Jira text.");
        controls.add("Migration scripts required for every schema change.");
        controls.add("Data contracts must include owner, schema version, classification, retention, and lineage.");
        controls.add("Query/filter/sort fields must be explicitly indexed or rejected before implementation.");
        controls.add("Field-level provenance and consent evidence must be testable in integration and audit scenarios.");
        controls.add("Agent9 must receive SLI/SLO and reconciliation-lag fields for operability review.");

        return output.toPrettyString();
    }

    private static String text(JsonNode input, String field, String fallback) {
        JsonNode value = input == null ? null : input.get(field);
        return value == null || value.asText().isBlank() ? fallback : value.asText();
    }
}
