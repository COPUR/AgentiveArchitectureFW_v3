package com.xbank.harness.agents.tools;

import com.fasterxml.jackson.databind.JsonNode;
import com.xbank.harness.core.harness.ToolDefinition;
import com.xbank.harness.integration.adapter.out.mock.LocalMockCmdbAdapter;
import com.xbank.harness.integration.application.port.out.CmdbPort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class AlfabetClient implements ToolDefinition {

    private final CmdbPort cmdbPort;

    public AlfabetClient() {
        this(new LocalMockCmdbAdapter());
    }

    @Autowired
    public AlfabetClient(CmdbPort cmdbPort) {
        this.cmdbPort = cmdbPort;
    }

    @Override
    public String getName() {
        return "query_alfabet_cmdb";
    }

    @Override
    public String getDescription() {
        return "Queries the Alfabet CMDB to retrieve the current topology and LLD schema for a given BIAN domain.";
    }

    @Override
    public String getInputSchema() {
        return "{\n" +
               "  \"type\": \"object\",\n" +
               "  \"properties\": {\n" +
               "    \"domain\": {\n" +
               "      \"type\": \"string\",\n" +
               "      \"description\": \"The BIAN service domain to query (e.g., 'Payment Execution').\"\n" +
               "    }\n" +
               "  },\n" +
               "  \"required\": [\"domain\"]\n" +
               "}";
    }

    @Override
    public String execute(JsonNode input) {
        if (input == null || !input.hasNonNull("domain")) {
            throw new IllegalArgumentException("AlfabetClient requires a non-null 'domain' field");
        }
        return cmdbPort.queryTopology(input.get("domain").asText());
    }
}
