package com.xbank.harness.agents.tools;

import com.fasterxml.jackson.databind.JsonNode;
import com.xbank.harness.core.harness.ToolDefinition;
import com.xbank.harness.integration.adapter.out.mock.LocalMockTraceabilityAdapter;
import com.xbank.harness.integration.application.port.out.TraceabilityPort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Tool connector delegating Jama requirement-to-artifact traceability through {@link TraceabilityPort}.
 */
@Component
public class JamaTraceabilityConnector implements ToolDefinition {

    private final TraceabilityPort traceabilityPort;

    public JamaTraceabilityConnector() {
        this(new LocalMockTraceabilityAdapter());
    }

    @Autowired
    public JamaTraceabilityConnector(TraceabilityPort traceabilityPort) {
        this.traceabilityPort = traceabilityPort;
    }

    @Override
    public String getName() {
        return "link_jama_traceability";
    }

    @Override
    public String getDescription() {
        return "Links a requirement identifier to a verified architecture artifact or pull request in Jama.";
    }

    @Override
    public String getInputSchema() {
        return "{\n" +
               "  \"type\": \"object\",\n" +
               "  \"properties\": {\n" +
               "    \"requirementId\": {\"type\": \"string\"},\n" +
               "    \"artifactRef\": {\"type\": \"string\"}\n" +
               "  },\n" +
               "  \"required\": [\"requirementId\", \"artifactRef\"]\n" +
               "}";
    }

    @Override
    public String execute(JsonNode input) {
        if (input == null || !input.hasNonNull("requirementId") || !input.hasNonNull("artifactRef")) {
            throw new IllegalArgumentException(
                    "JamaTraceabilityConnector requires non-null 'requirementId' and 'artifactRef' fields");
        }
        return traceabilityPort.linkRequirementTrace(
                input.get("requirementId").asText(),
                input.get("artifactRef").asText());
    }
}
