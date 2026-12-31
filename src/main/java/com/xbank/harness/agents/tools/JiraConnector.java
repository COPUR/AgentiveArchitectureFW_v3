package com.xbank.harness.agents.tools;

import com.fasterxml.jackson.databind.JsonNode;
import com.xbank.harness.core.harness.ToolDefinition;
import com.xbank.harness.integration.adapter.out.mock.LocalMockIssueTrackerAdapter;
import com.xbank.harness.integration.application.port.out.IssueTrackerPort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class JiraConnector implements ToolDefinition {

    private final IssueTrackerPort issueTrackerPort;

    public JiraConnector() {
        this(new LocalMockIssueTrackerAdapter());
    }

    @Autowired
    public JiraConnector(IssueTrackerPort issueTrackerPort) {
        this.issueTrackerPort = issueTrackerPort;
    }

    @Override
    public String getName() {
        return "create_jira_ticket";
    }

    @Override
    public String getDescription() {
        return "Creates a Jira ticket for human-in-the-loop review (e.g., CAB approval).";
    }

    @Override
    public String getInputSchema() {
        return "{\n" +
               "  \"type\": \"object\",\n" +
               "  \"properties\": {\n" +
               "    \"title\": {\n" +
               "      \"type\": \"string\",\n" +
               "      \"description\": \"The title of the ticket.\"\n" +
               "    },\n" +
               "    \"description\": {\n" +
               "      \"type\": \"string\",\n" +
               "      \"description\": \"Detailed description of what needs review.\"\n" +
               "    }\n" +
               "  },\n" +
               "  \"required\": [\"title\", \"description\"]\n" +
               "}";
    }

    @Override
    public String execute(JsonNode input) {
        if (input == null || !input.hasNonNull("title") || !input.hasNonNull("description")) {
            throw new IllegalArgumentException("JiraConnector requires non-null 'title' and 'description' fields");
        }
        return issueTrackerPort.createTicket(input.get("title").asText(), input.get("description").asText());
    }
}
