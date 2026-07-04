package com.xbank.harness.agents.tools;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.xbank.harness.core.harness.ToolDefinition;
import org.springframework.stereotype.Component;

@Component
public class Agent10BusinessArchitect implements ToolDefinition {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Override
    public String getName() {
        return "agent10_business_architect";
    }

    @Override
    public String getDescription() {
        return "Builds OPF business architecture from Nebras, FINOS, Envoy-style gateway governance, and HLD/LLD context, then feeds Agent6, Agent7, Agent8, and Agent9.";
    }

    @Override
    public String getInputSchema() {
        return """
                {
                  "type": "object",
                  "properties": {
                    "opfInitiative": { "type": "string", "description": "The OPF initiative, journey, or product epic." },
                    "businessCapability": { "type": "string", "description": "Target business capability." },
                    "nebrasApiDomain": { "type": "string", "description": "Nebras Standards, Ozone Connect, or API Hub domain." },
                    "customerJourney": { "type": "string", "description": "Customer, TPP, or LFI business journey." },
                    "tppLfiFlow": { "type": "string", "description": "TPP/API Hub/LFI interaction path." },
                    "regulatoryDrivers": { "type": "string", "description": "UAECB, consent, privacy, audit, resilience, or product obligations." },
                    "apiGatewayPattern": { "type": "string", "description": "Gateway, service mesh, or edge policy pattern." },
                    "finosDomainModel": { "type": "string", "description": "FINOS-aligned model or control family." }
                  },
                  "required": ["opfInitiative"]
                }
                """;
    }

    @Override
    public String execute(JsonNode input) {
        String initiative = text(input, "opfInitiative", "OPF regulated business initiative");
        String capability = text(input, "businessCapability", "Open Finance consented product capability");
        String nebrasDomain = text(input, "nebrasApiDomain", "Nebras v2.1 Standards and Ozone Connect mapping");
        String journey = text(input, "customerJourney", "Customer consents through TPP and LFI executes regulated intent");
        String tppLfiFlow = text(input, "tppLfiFlow", "TPP -> API Hub -> LFI -> OPF domain microservice");
        String regulatoryDrivers = text(input, "regulatoryDrivers", "UAECB open-finance, consent, privacy, audit, resilience, and operational excellence");
        String gatewayPattern = text(input, "apiGatewayPattern", "Envoy-style versioned route, authz, rate-limit, canary, and rollback policy");
        String finosModel = text(input, "finosDomainModel", "FINOS FDC3, CDM, Waltz, Common Cloud Controls, CALM, TRAC D.A.P., and AI governance");

        ObjectNode output = MAPPER.createObjectNode();
        output.put("agent", "Agent10 Business Architect");
        output.put("opfInitiative", initiative);
        output.put("businessCapability", capability);
        output.put("customerJourney", journey);
        output.put("tppLfiFlow", tppLfiFlow);
        output.put("regulatoryDrivers", regulatoryDrivers);

        ObjectNode valueStream = output.putObject("valueStream");
        valueStream.put("discover", "Identify OPF customer need, product obligation, TPP/LFI roles, and Nebras domain scope.");
        valueStream.put("consent", "Capture consent, entitlement, purpose, expiry, revocation, and evidence requirements.");
        valueStream.put("execute", "Route intent through API Hub, ACL, mediator, and service-owned aggregate.");
        valueStream.put("evidence", "Persist audit, data provenance, reliability, security, and business KPI evidence.");
        valueStream.put("iterate", "Feed SRE, DevSecOps, data, and product learning back into Jira and HLD evolution.");

        ArrayNode stakeholders = output.putArray("stakeholderMap");
        addStakeholder(stakeholders, "Customer", "Owns consented financial data and receives service outcome.");
        addStakeholder(stakeholders, "TPP", "Initiates standards-aligned open-finance requests.");
        addStakeholder(stakeholders, "API Hub", "Mediates TPP/LFI standards flow, throttling, observability, and conformance evidence.");
        addStakeholder(stakeholders, "LFI", "Owns regulated execution, customer data, audit evidence, and operational resilience.");
        addStakeholder(stakeholders, "Regulator", "Requires traceability, fairness, privacy, security, and resilience controls.");
        addStakeholder(stakeholders, "Product and Operations", "Own capability lifecycle, roadmap iteration, SLO acceptance, and incident learning.");

        ObjectNode nebras = output.putObject("nebrasAlignment");
        nebras.put("apiDomain", nebrasDomain);
        nebras.put("apiHubRole", "Map external Standards API intent to Ozone Connect/API Hub obligations and internal OPF bounded contexts.");
        nebras.put("versioning", "Track vMAJOR.MINOR and errata release alignment in HLD, API contract, runbook, and test evidence.");
        nebras.put("tppLfiMapping", tppLfiFlow);
        nebras.put("businessTraceability", "Every business capability links to Nebras endpoint family, consent/legal basis, LFI data owner, and SLO tier.");

        ObjectNode envoy = output.putObject("envoyGatewayPolicies");
        envoy.put("pattern", gatewayPattern);
        envoy.put("xdsStyleConfig", "Treat route, cluster, listener, authz, rate-limit, circuit-breaker, and canary policy as versioned deployable contracts.");
        envoy.put("externalAuthz", "Enforce TPP, customer, consent, LFI role, and policy context before the ACL receives a command.");
        envoy.put("rateLimiting", "Define per-TPP, per-consumer, per-endpoint, anonymous, and emergency limit behavior for Agent7 and Agent9.");
        envoy.put("resilience", "Define retries, timeout budgets, fault injection, traffic shadowing, rollback, and brownout strategy.");
        envoy.put("observability", "Emit route-level golden signals, security denials, policy decisions, and business correlation ids.");

        ObjectNode finos = output.putObject("finosAlignment");
        finos.put("domainModel", finosModel);
        finos.put("fdc3", "Use context and intent vocabulary where desktop or partner workflow interoperability is in scope.");
        finos.put("cdm", "Normalize product, lifecycle, event, and financial-object vocabulary where OPF products overlap capital-market or financial-contract semantics.");
        finos.put("waltz", "Register capability, application ownership, data flows, technology stack, and lifecycle metadata for enterprise architecture traceability.");
        finos.put("commonCloudControls", "Map deployable controls and evidence to cloud control objectives before Agent7 release gates.");
        finos.put("calm", "Store HLD/LLD architecture decisions as architecture-as-code that can be reviewed, versioned, and regenerated.");
        finos.put("aiGovernance", "Attach model/agent risks, prompt-injection controls, auditability, source traceability, and HITL decisions.");

        ObjectNode handoff = output.putObject("hldInputsForAgents");
        handoff.put("agent6", "Use capability and Nebras mapping to choose OPF bounded context, ACL vocabulary, mediator command names, saga boundaries, and Silver Copy candidates.");
        handoff.put("agent7", "Use gateway policy, control evidence, CMDB/Waltz metadata, and deployment criticality to prepare DevSecOps gates.");
        handoff.put("agent8", "Use capability, consent, FINOS domain vocabulary, and Nebras data obligations to define service data contracts.");
        handoff.put("agent9", "Use API Hub traffic class, business criticality, gateway policy, Nebras data class, and SLO tier to decide HLD T-shirt size.");

        ArrayNode hitl = output.putArray("hitlFrontDeployedEngineerDecisions");
        hitl.add("Approve business capability ownership, stakeholder map, and TPP/API Hub/LFI flow.");
        hitl.add("Approve Nebras version/errata mapping and internal OPF bounded-context assignment.");
        hitl.add("Approve gateway policy posture for authz, rate limits, retries, canary, and rollback.");
        hitl.add("Approve FINOS/control traceability and Jira epic decomposition before Agent6 generates LLD.");

        return output.toPrettyString();
    }

    private static void addStakeholder(ArrayNode stakeholders, String name, String responsibility) {
        ObjectNode stakeholder = stakeholders.addObject();
        stakeholder.put("name", name);
        stakeholder.put("responsibility", responsibility);
    }

    private static String text(JsonNode input, String field, String fallback) {
        JsonNode value = input == null ? null : input.get(field);
        return value == null || value.asText().isBlank() ? fallback : value.asText();
    }
}
