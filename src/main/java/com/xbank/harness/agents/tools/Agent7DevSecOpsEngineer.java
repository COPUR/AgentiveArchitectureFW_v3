package com.xbank.harness.agents.tools;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.xbank.harness.core.harness.ToolDefinition;
import org.springframework.stereotype.Component;

@Component
public class Agent7DevSecOpsEngineer implements ToolDefinition {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Override
    public String getName() {
        return "agent7_fullstack_devsecops";
    }

    @Override
    public String getDescription() {
        return "Creates brand-agnostic DevSecOps plans from HLD/LLD, technology stack, CMDB deployment destination, and regulated banking release controls.";
    }

    @Override
    public String getInputSchema() {
        return """
                {
                  "type": "object",
                  "properties": {
                    "technologyStack": { "type": "string", "description": "Detected stack from HLD/LLD or CMDB." },
                    "deploymentDestination": { "type": "string", "description": "OpenShift, EKS, AKS, GKE, VM, or another CMDB destination." },
                    "cmdbApplicationId": { "type": "string", "description": "CMDB application or service id." },
                    "internetFacing": { "type": "boolean", "description": "Whether the service has public or partner ingress." }
                  },
                  "required": ["technologyStack", "deploymentDestination"]
                }
                """;
    }

    @Override
    public String execute(JsonNode input) {
        String stack = text(input, "technologyStack", "Java 21 Spring Boot");
        String destination = text(input, "deploymentDestination", "OpenShift");
        String cmdbId = text(input, "cmdbApplicationId", "CMDB-UNKNOWN");
        boolean internetFacing = bool(input, "internetFacing", true);

        ObjectNode output = MAPPER.createObjectNode();
        output.put("agent", "Agent7 FullStack Brand-Agnostic DevSecOps Engineer");
        output.put("cmdbApplicationId", cmdbId);
        output.put("technologyStack", stack);
        output.put("deploymentDestination", destination);
        output.put("internetFacing", internetFacing);

        ArrayNode pipeline = output.putArray("pipelineStages");
        addStage(pipeline, "0-architecture-intake", "Parse HLD/LLD, CMDB destination, regulatory classification, and Agent6 OPF boilerplate.");
        addStage(pipeline, "1-threat-model", "Generate abuse cases, trust boundaries, data-flow risks, and required HITL approvals.");
        addStage(pipeline, "2-code-security", "Run SAST, dependency SCA, secret scan, license policy, and unit/security tests.");
        addStage(pipeline, "3-build-evidence", "Create SBOM, provenance attestation, signed artifact, and immutable build metadata.");
        addStage(pipeline, "4-container-iac", "Scan container image, Kubernetes/OpenShift manifests, IaC plans, and runtime policies.");
        addStage(pipeline, "5-api-dast", internetFacing
                ? "Run DAST, FAPI2 conformance, mTLS/DPoP checks, and API schema fuzzing."
                : "Run internal API contract, mTLS, DPoP, and east-west network policy checks.");
        addStage(pipeline, "6-release-gate", "Block release unless quality gate, risk acceptance, CAB/ARB approval, and evidence bundle pass.");
        addStage(pipeline, "7-deploy-observe", "Deploy through GitOps, verify SLOs, attach DORA signals, and open rollback controls.");

        ObjectNode gates = output.putObject("qualityGates");
        gates.put("criticalVulnerabilities", "0 allowed");
        gates.put("highVulnerabilities", "requires remediation or explicit CISO risk acceptance");
        gates.put("secrets", "0 allowed in repository, logs, images, or manifests");
        gates.put("sbom", "required for every deployable artifact");
        gates.put("policyAsCode", "fail closed for CDE, PII, unencrypted traffic, and privileged pods");

        ArrayNode destinations = output.putArray("deploymentControls");
        destinations.add("Derive namespace, service account, network policy, and secret references from CMDB.");
        destinations.add("Use destination-specific adapters while keeping the pipeline evidence schema brand agnostic.");
        destinations.add("Attach release evidence to Jira and make Agent9 SRE review a pre-production gate.");

        return output.toPrettyString();
    }

    private static void addStage(ArrayNode pipeline, String name, String control) {
        ObjectNode stage = pipeline.addObject();
        stage.put("name", name);
        stage.put("control", control);
    }

    private static String text(JsonNode input, String field, String fallback) {
        JsonNode value = input == null ? null : input.get(field);
        return value == null || value.asText().isBlank() ? fallback : value.asText();
    }

    private static boolean bool(JsonNode input, String field, boolean fallback) {
        JsonNode value = input == null ? null : input.get(field);
        return value == null || !value.isBoolean() ? fallback : value.asBoolean();
    }
}
