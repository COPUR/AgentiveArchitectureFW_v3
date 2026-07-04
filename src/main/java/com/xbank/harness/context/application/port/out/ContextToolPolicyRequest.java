package com.xbank.harness.context.application.port.out;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;

public class ContextToolPolicyRequest {
    private final String sessionId;
    private final String agentId;
    private final String contextProfileId;
    private final String toolName;
    private final JsonNode toolInput;
    private final List<String> permissions;

    public ContextToolPolicyRequest(String sessionId, String agentId, String contextProfileId, String toolName,
                                    JsonNode toolInput, List<String> permissions) {
        this.sessionId = sessionId;
        this.agentId = agentId;
        this.contextProfileId = contextProfileId;
        this.toolName = toolName;
        this.toolInput = toolInput;
        this.permissions = permissions == null ? List.of() : new ArrayList<>(permissions);
    }

    public String getSessionId() {
        return sessionId;
    }

    public String getAgentId() {
        return agentId;
    }

    public String getContextProfileId() {
        return contextProfileId;
    }

    public String getToolName() {
        return toolName;
    }

    public JsonNode getToolInput() {
        return toolInput;
    }

    public List<String> getPermissions() {
        return permissions;
    }
}
