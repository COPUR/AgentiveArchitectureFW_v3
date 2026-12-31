package com.xbank.harness.agents.tools;

import com.fasterxml.jackson.databind.JsonNode;
import com.xbank.harness.core.harness.ToolDefinition;
import com.xbank.harness.integration.adapter.out.mock.LocalMockDocumentationAdapter;
import com.xbank.harness.integration.application.port.out.DocumentationPort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class ConfluenceConnector implements ToolDefinition {

    private final DocumentationPort documentationPort;

    public ConfluenceConnector() {
        this(new LocalMockDocumentationAdapter());
    }

    @Autowired
    public ConfluenceConnector(DocumentationPort documentationPort) {
        this.documentationPort = documentationPort;
    }

    @Override
    public String getName() {
        return "search_confluence_docs";
    }

    @Override
    public String getDescription() {
        return "Retrieves documentation and existing architecture decisions from the Confluence knowledge base.";
    }

    @Override
    public String getInputSchema() {
        return "{\n" +
               "  \"type\": \"object\",\n" +
               "  \"properties\": {\n" +
               "    \"pageTitle\": {\n" +
               "      \"type\": \"string\",\n" +
               "      \"description\": \"The title of the Confluence page to search for.\"\n" +
               "    }\n" +
               "  },\n" +
               "  \"required\": [\"pageTitle\"]\n" +
               "}";
    }

    @Override
    public String execute(JsonNode input) {
        if (input == null || !input.hasNonNull("pageTitle")) {
            throw new IllegalArgumentException("ConfluenceConnector requires a non-null 'pageTitle' field");
        }
        return documentationPort.searchDocumentation(input.get("pageTitle").asText());
    }
}
