package com.xbank.harness.agents.tools;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.xbank.harness.architecture.skillset.AgentivePattern;
import com.xbank.harness.architecture.skillset.OpfArchitectureSkillset;
import com.xbank.harness.core.harness.ToolDefinition;
import org.springframework.stereotype.Component;

@Component
public class Agent6OpfMicroservicesArchitect implements ToolDefinition {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Override
    public String getName() {
        return "agent6_opf_microservice_architect";
    }

    @Override
    public String getDescription() {
        return "Designs OPF domain microservice HLD/LLD boilerplate, ACL mappings, mediator commands, Silver Copies, and JVM/resilience guidance from Nebras load reports and HITL estimates.";
    }

    @Override
    public String getInputSchema() {
        return """
                {
                  "type": "object",
                  "properties": {
                    "opfDomain": { "type": "string", "description": "Target OPF domain or BIAN service domain." },
                    "nebrasPeakTps": { "type": "number", "description": "Observed or estimated peak TPS from Nebras reports." },
                    "hitlComplexityFactor": { "type": "number", "description": "Multiplier from human front deployed engineer estimates." },
                    "downstreamCount": { "type": "integer", "description": "Number of downstream systems or aggregates." },
                    "deploymentTier": { "type": "string", "description": "critical, high, standard, or sandbox." }
                  },
                  "required": ["opfDomain"]
                }
                """;
    }

    @Override
    public String execute(JsonNode input) {
        String domain = text(input, "opfDomain", "Unknown OPF Domain");
        double nebrasPeakTps = number(input, "nebrasPeakTps", 250.0);
        double hitlFactor = number(input, "hitlComplexityFactor", 1.25);
        int downstreamCount = Math.max(1, integer(input, "downstreamCount", 2));
        String deploymentTier = text(input, "deploymentTier", "standard");

        long estimatedPeakTps = Math.round(nebrasPeakTps * hitlFactor * downstreamCount * 1.2);
        String resilienceProfile = estimatedPeakTps >= 5000 || "critical".equalsIgnoreCase(deploymentTier)
                ? "active-active-tier-0"
                : estimatedPeakTps >= 1500 ? "active-passive-tier-1" : "standard-tier-2";

        ObjectNode output = MAPPER.createObjectNode();
        output.put("agent", "Agent6 OPF Microservices Layer HLD/LLD Software Architect");
        output.put("opfDomain", domain);
        output.put("estimatedPeakTps", estimatedPeakTps);
        output.put("resilienceProfile", resilienceProfile);

        ArrayNode patterns = output.putArray("appliedPatterns");
        for (AgentivePattern pattern : OpfArchitectureSkillset.allPatterns()) {
            if (pattern.key().equals("hexagonal-ddd")
                    || pattern.key().equals("anti-corruption-layer")
                    || pattern.key().equals("mediator")
                    || pattern.key().equals("cqrs-outbox")
                    || pattern.key().equals("silver-copy")
                    || pattern.key().equals("circuit-breaker-bulkhead-backpressure")) {
                ObjectNode patternNode = patterns.addObject();
                patternNode.put("key", pattern.key());
                patternNode.put("usage", pattern.opfUsage());
            }
        }

        ObjectNode hld = output.putObject("hld");
        hld.put("boundedContext", domain);
        hld.put("serviceShape", "Spring Boot Java 21 microservice using ports and adapters");
        hld.put("aclBoundary", "Translate Agent-FTE, Nebras, CMDB, Jira, and Confluence vocabulary into OPF domain commands before domain execution.");
        hld.put("mediatorBoundary", "Publish mediator commands and outbox events instead of direct cross-domain calls.");

        ObjectNode lld = output.putObject("lld");
        lld.put("primaryPorts", "Create" + compact(domain) + "UseCase, Query" + compact(domain) + "UseCase");
        lld.put("secondaryPorts", "AclMappingPort, DownstreamMediatorPort, SilverCopyPublisher, DomainEventPublisher");
        lld.put("adaptersIn", "REST/FAPI2 controller, Kafka intent listener, Temporal activity adapter");
        lld.put("adaptersOut", "JPA repository adapter, mediator event adapter, CMDB/Nebras report adapter, Jira evidence adapter");

        ObjectNode silverCopy = output.putObject("silverCopy");
        silverCopy.put("name", compact(domain) + "SilverCopy");
        silverCopy.put("refreshMode", "transactional-outbox-event");
        silverCopy.put("reconciliation", "source hash, event id, version, trust score, and regulated lineage check");

        ObjectNode jvm = output.putObject("jvmGuidance");
        jvm.put("runtime", "Java 21 LTS");
        jvm.put("gc", estimatedPeakTps >= 1500 ? "ZGC or tuned G1 with container-aware memory limits" : "G1 with explicit max heap percentage");
        jvm.put("resilience", "bounded executor pools, per-downstream circuit breakers, timeout budgets, and backpressure queues");

        ArrayNode hitl = output.putArray("hitlFrontDeployedEngineerTasks");
        hitl.add("Approve load estimate and downstream criticality.");
        hitl.add("Confirm ACL vocabulary mappings and mediator command names.");
        hitl.add("Approve Silver Copy retention and reconciliation policy.");

        return output.toPrettyString();
    }

    private static String text(JsonNode input, String field, String fallback) {
        JsonNode value = input == null ? null : input.get(field);
        return value == null || value.asText().isBlank() ? fallback : value.asText();
    }

    private static double number(JsonNode input, String field, double fallback) {
        JsonNode value = input == null ? null : input.get(field);
        return value == null || !value.isNumber() ? fallback : value.asDouble();
    }

    private static int integer(JsonNode input, String field, int fallback) {
        JsonNode value = input == null ? null : input.get(field);
        return value == null || !value.canConvertToInt() ? fallback : value.asInt();
    }

    private static String compact(String value) {
        String compacted = value.replaceAll("[^A-Za-z0-9]", "");
        return compacted.isBlank() ? "OpfDomain" : compacted;
    }
}
