package com.xbank.harness.agents.tools;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.xbank.harness.core.harness.ToolDefinition;
import com.xbank.harness.observability.EpochTimestamp;
import com.xbank.harness.security.PiiMaskerFilter;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class JiraAgentUpdateTool implements ToolDefinition {

    private final ObjectMapper mapper = new ObjectMapper();
    private final PiiMaskerFilter piiMaskerFilter = new PiiMaskerFilter();

    @Override
    public String getName() {
        return "record_jira_agent_update";
    }

    @Override
    public String getDescription() {
        return "Records an agent discussion, follow-up, assignment, commitment, status note, issue link, or blocker update against an opened Jira work item.";
    }

    @Override
    public String getInputSchema() {
        return """
                {
                  "type": "object",
                  "properties": {
                    "jiraKey": { "type": "string", "description": "Existing Jira issue key to update." },
                    "agentId": { "type": "string", "description": "Agent producing the update." },
                    "action": { "type": "string", "enum": ["COMMENT", "FOLLOW_UP", "ASSIGN", "COMMITMENT", "STATUS", "LINK", "BLOCKER"] },
                    "message": { "type": "string", "description": "Agent discussion note, follow-up text, or status message." },
                    "assignee": { "type": "string", "description": "Target assignee for ASSIGN actions." },
                    "commitment": { "type": "string", "description": "Promise, decision, or obligation being committed." },
                    "dueDate": { "type": "string", "description": "Due date for commitment or follow-up." },
                    "status": { "type": "string", "description": "Target or reported Jira status." },
                    "relatedKey": { "type": "string", "description": "Related Jira key for LINK actions." },
                    "evidencePackReference": { "type": "string", "description": "Context Evidence Pack or architecture evidence reference." }
                  },
                  "required": ["jiraKey", "agentId", "action", "message"]
                }
                """;
    }

    @Override
    public String execute(JsonNode input) {
        String jiraKey = text(input, "jiraKey", "");
        String action = text(input, "action", "COMMENT").toUpperCase(Locale.ROOT);
        String agentId = text(input, "agentId", "unknown-agent");
        String message = piiMaskerFilter.mask(text(input, "message", ""));
        EpochTimestamp timestamp = EpochTimestamp.now();

        ObjectNode output = mapper.createObjectNode();
        output.put("status", "JIRA_AGENT_UPDATE_PREPARED");
        output.put("jiraKey", jiraKey);
        output.put("agentId", agentId);
        output.put("action", action);
        output.put("sanitizedMessage", message);
        output.put("timestampEpochMillis", timestamp.epochMillis());
        output.put("timestampEpochSeconds", timestamp.epochSeconds());
        output.put("timestampIsoUtc", timestamp.instant().toString());
        output.put("requiresExternalJiraAdapter", true);
        output.put("auditNote", "Prepared update is side-effect safe until a real Jira adapter signs and submits it.");

        ObjectNode mutation = output.putObject("jiraMutation");
        mutation.put("type", action);
        mutation.put("comment", message);
        putIfPresent(mutation, "assignee", input, "assignee");
        putIfPresent(mutation, "commitment", input, "commitment");
        putIfPresent(mutation, "dueDate", input, "dueDate");
        putIfPresent(mutation, "status", input, "status");
        putIfPresent(mutation, "relatedKey", input, "relatedKey");
        putIfPresent(mutation, "evidencePackReference", input, "evidencePackReference");

        ArrayNode requiredPermissions = output.putArray("requiredPermissions");
        requiredPermissions.add("READ_JIRA");
        switch (action) {
            case "ASSIGN" -> requiredPermissions.add("ASSIGN_JIRA");
            case "COMMITMENT" -> requiredPermissions.add("RECORD_COMMITMENT");
            default -> requiredPermissions.add("COMMENT_JIRA");
        }

        return output.toPrettyString();
    }

    private void putIfPresent(ObjectNode target, String outputField, JsonNode input, String inputField) {
        String value = text(input, inputField, "");
        if (!value.isBlank()) {
            target.put(outputField, piiMaskerFilter.mask(value));
        }
    }

    private String text(JsonNode input, String field, String fallback) {
        JsonNode value = input == null ? null : input.get(field);
        return value == null || value.isNull() ? fallback : value.asText(fallback);
    }
}
